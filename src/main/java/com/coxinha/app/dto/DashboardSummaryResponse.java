package com.coxinha.app.dto;

import com.coxinha.app.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardSummaryResponse(
        LocalDate referenceDate,
        BigDecimal totalRevenue,
        BigDecimal todayRevenue,
        long validOrdersCount,
        long todayOrdersCount,
        long cancelledOrdersCount,
        long activeKitchenOrdersCount,
        BigDecimal averageTicket,
        BigDecimal totalPendingCaderneta,
        List<PaymentBreakdownItem> paymentBreakdown,
        List<PaymentBreakdownItem> todayPaymentBreakdown,
        List<AbcProductItem> abcCurve,
        int expiringBatchesCount,
        List<FrozenBatchResponse> expiringBatches
) {
    public record PaymentBreakdownItem(
            PaymentMethod method,
            long ordersCount,
            BigDecimal totalAmount,
            BigDecimal sharePercent
    ) {
    }

    public record AbcProductItem(
            Long productId,
            String productName,
            String category,
            long quantitySold,
            BigDecimal revenue,
            BigDecimal revenueSharePercent,
            BigDecimal cumulativeSharePercent,
            String classification
    ) {
    }
}
