package com.coxinha.app.service;

import com.coxinha.app.dto.DashboardSummaryResponse;
import com.coxinha.app.dto.DashboardSummaryResponse.AbcProductItem;
import com.coxinha.app.dto.DashboardSummaryResponse.PaymentBreakdownItem;
import com.coxinha.app.dto.FrozenBatchResponse;
import com.coxinha.app.model.*;
import com.coxinha.app.repository.OrderRepository;
import com.coxinha.app.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * Serviço de consolidação executiva (Dashboard Gerencial PROPAN, Curva ABC e Fechamento de Caixa do PDV).
 */
@Service
public class DashboardService {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal CLASS_A_LIMIT = new BigDecimal("80.00");
    private static final BigDecimal CLASS_B_LIMIT = new BigDecimal("95.00");

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final FrozenBatchService frozenBatchService;

    public DashboardService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            FrozenBatchService frozenBatchService
    ) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.frozenBatchService = frozenBatchService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary(int expiringDays) {
        // Reutiliza validação DRY (days < 0 -> BusinessException 400) e filtro de lotes disponíveis
        List<FrozenBatchResponse> expiringBatches = frozenBatchService.findExpiring(expiringDays);

        LocalDate today = LocalDate.now();
        List<Order> allOrders = orderRepository.findAll();

        List<Order> validOrders = new ArrayList<>();
        List<Order> todayValidOrders = new ArrayList<>();
        long cancelledOrdersCount = 0L;
        long activeKitchenOrdersCount = 0L;

        for (Order order : allOrders) {
            OrderStatus status = order.getStatus();
            if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                activeKitchenOrdersCount++;
            }
            if (status == OrderStatus.CANCELLED) {
                cancelledOrdersCount++;
                continue;
            }
            validOrders.add(order);
            if (order.getCreatedAt() != null && today.equals(order.getCreatedAt().toLocalDate())) {
                todayValidOrders.add(order);
            }
        }

        BigDecimal totalRevenue = sumOrderTotals(validOrders);
        BigDecimal todayRevenue = sumOrderTotals(todayValidOrders);
        long validOrdersCount = validOrders.size();
        long todayOrdersCount = todayValidOrders.size();

        BigDecimal averageTicket = validOrdersCount > 0
                ? totalRevenue.divide(BigDecimal.valueOf(validOrdersCount), 2, RoundingMode.HALF_UP)
                : zeroMoney();

        BigDecimal totalPendingCaderneta = userRepository.findAll().stream()
                .map(User::getPendingBalance)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<PaymentBreakdownItem> paymentBreakdown = buildPaymentBreakdown(validOrders, totalRevenue);
        List<PaymentBreakdownItem> todayPaymentBreakdown = buildPaymentBreakdown(todayValidOrders, todayRevenue);
        List<AbcProductItem> abcCurve = buildAbcCurve(validOrders);

        return new DashboardSummaryResponse(
                today,
                totalRevenue,
                todayRevenue,
                validOrdersCount,
                todayOrdersCount,
                cancelledOrdersCount,
                activeKitchenOrdersCount,
                averageTicket,
                totalPendingCaderneta,
                paymentBreakdown,
                todayPaymentBreakdown,
                abcCurve,
                expiringBatches.size(),
                expiringBatches
        );
    }

    private BigDecimal sumOrderTotals(List<Order> orders) {
        return orders.stream()
                .map(Order::getTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<PaymentBreakdownItem> buildPaymentBreakdown(List<Order> orders, BigDecimal totalBase) {
        Map<PaymentMethod, Long> counts = new EnumMap<>(PaymentMethod.class);
        Map<PaymentMethod, BigDecimal> totals = new EnumMap<>(PaymentMethod.class);

        for (PaymentMethod method : PaymentMethod.values()) {
            counts.put(method, 0L);
            totals.put(method, BigDecimal.ZERO);
        }

        for (Order order : orders) {
            PaymentMethod method = order.getPaymentMethod();
            if (method != null) {
                counts.put(method, counts.get(method) + 1L);
                BigDecimal orderTotal = order.getTotal() != null ? order.getTotal() : BigDecimal.ZERO;
                totals.put(method, totals.get(method).add(orderTotal));
            }
        }

        List<PaymentBreakdownItem> result = new ArrayList<>();
        for (PaymentMethod method : PaymentMethod.values()) {
            BigDecimal amount = totals.get(method).setScale(2, RoundingMode.HALF_UP);
            BigDecimal share = totalBase.compareTo(BigDecimal.ZERO) > 0
                    ? amount.multiply(HUNDRED).divide(totalBase, 2, RoundingMode.HALF_UP)
                    : zeroMoney();
            result.add(new PaymentBreakdownItem(method, counts.get(method), amount, share));
        }
        return result;
    }

    private List<AbcProductItem> buildAbcCurve(List<Order> validOrders) {
        Map<Long, ProductAccumulator> accumulators = new HashMap<>();
        BigDecimal totalGrossItemsRevenue = BigDecimal.ZERO;

        for (Order order : validOrders) {
            if (order.getItems() == null) {
                continue;
            }
            for (OrderItem item : order.getItems()) {
                Product product = item.getProduct();
                if (product == null || product.getId() == null) {
                    continue;
                }
                BigDecimal lineTotal = item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO;
                long qty = item.getQuantity() != null ? item.getQuantity() : 0L;

                ProductAccumulator acc = accumulators.computeIfAbsent(
                        product.getId(),
                        id -> new ProductAccumulator(id, product.getName(), product.getCategory())
                );
                acc.quantitySold += qty;
                acc.revenue = acc.revenue.add(lineTotal);
                totalGrossItemsRevenue = totalGrossItemsRevenue.add(lineTotal);
            }
        }

        if (accumulators.isEmpty()) {
            return List.of();
        }

        List<ProductAccumulator> sorted = new ArrayList<>(accumulators.values());
        sorted.sort((a, b) -> {
            int revCmp = b.revenue.compareTo(a.revenue);
            if (revCmp != 0) {
                return revCmp;
            }
            int qtyCmp = Long.compare(b.quantitySold, a.quantitySold);
            if (qtyCmp != 0) {
                return qtyCmp;
            }
            return Long.compare(a.productId, b.productId);
        });

        List<AbcProductItem> curve = new ArrayList<>(sorted.size());
        BigDecimal cumulativeRevenue = BigDecimal.ZERO;

        for (int i = 0; i < sorted.size(); i++) {
            ProductAccumulator acc = sorted.get(i);
            BigDecimal itemRevenue = acc.revenue.setScale(2, RoundingMode.HALF_UP);
            cumulativeRevenue = cumulativeRevenue.add(acc.revenue);

            BigDecimal sharePercent = totalGrossItemsRevenue.compareTo(BigDecimal.ZERO) > 0
                    ? acc.revenue.multiply(HUNDRED).divide(totalGrossItemsRevenue, 2, RoundingMode.HALF_UP)
                    : zeroMoney();
            BigDecimal cumulativePercent = totalGrossItemsRevenue.compareTo(BigDecimal.ZERO) > 0
                    ? cumulativeRevenue.multiply(HUNDRED).divide(totalGrossItemsRevenue, 2, RoundingMode.HALF_UP)
                    : zeroMoney();

            String classification;
            if (i == 0 || cumulativePercent.compareTo(CLASS_A_LIMIT) <= 0) {
                classification = "A";
            } else if (cumulativePercent.compareTo(CLASS_B_LIMIT) <= 0) {
                classification = "B";
            } else {
                classification = "C";
            }

            curve.add(new AbcProductItem(
                    acc.productId,
                    acc.productName,
                    acc.category,
                    acc.quantitySold,
                    itemRevenue,
                    sharePercent,
                    cumulativePercent,
                    classification
            ));
        }

        return curve;
    }

    private static BigDecimal zeroMoney() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private static final class ProductAccumulator {
        private final Long productId;
        private final String productName;
        private final String category;
        private long quantitySold = 0L;
        private BigDecimal revenue = BigDecimal.ZERO;

        private ProductAccumulator(Long productId, String productName, String category) {
            this.productId = productId;
            this.productName = productName;
            this.category = category;
        }
    }
}
