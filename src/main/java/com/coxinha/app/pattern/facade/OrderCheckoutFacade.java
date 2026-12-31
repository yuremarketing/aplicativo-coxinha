package com.coxinha.app.pattern.facade;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.dto.OrderResponse;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.Order;
import com.coxinha.app.model.OrderItem;
import com.coxinha.app.model.OrderStatus;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.User;
import com.coxinha.app.pattern.chain.OrderValidationChain;
import com.coxinha.app.pattern.chain.OrderValidationContext;
import com.coxinha.app.pattern.observer.OrderConfirmedEvent;
import com.coxinha.app.pattern.observer.OrderStatusChangedEvent;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
import com.coxinha.app.pattern.strategy.PaymentResult;
import com.coxinha.app.pattern.strategy.PaymentStrategy;
import com.coxinha.app.pattern.strategy.PaymentStrategyFactory;
import com.coxinha.app.repository.OrderRepository;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.PaymentConfigService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Padrão GoF: Facade (também gerenciado como Singleton pelo Spring via @Service).
 *
 * Fornece uma interface simplificada para o fluxo completo de checkout de pedidos,
 * escondendo dos controllers a complexidade de validação (Chain of Responsibility),
 * precificação (Singleton), cálculo de pagamento (Strategy), persistência (Repository)
 * e notificação de eventos de domínio (Observer via Spring Events).
 */
@Service
public class OrderCheckoutFacade {

    private final OrderValidationChain validationChain;
    private final PaymentStrategyFactory paymentStrategyFactory;
    private final PaymentConfigService paymentConfigService;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderCheckoutFacade(
            OrderValidationChain validationChain,
            PaymentStrategyFactory paymentStrategyFactory,
            PaymentConfigService paymentConfigService,
            OrderRepository orderRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.validationChain = validationChain;
        this.paymentStrategyFactory = paymentStrategyFactory;
        this.paymentConfigService = paymentConfigService;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse checkout(CreateOrderRequest request) {
        // 1. Executa a Chain of Responsibility para validar usuário, itens e produtos ativos
        OrderValidationContext context = new OrderValidationContext(request);
        validationChain.validate(context);

        // 2. Monta o pedido e calcula o subtotal
        Order order = Order.builder()
                .user(context.getUser())
                .paymentMethod(request.paymentMethod())
                .status(OrderStatus.CONFIRMED)
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItemRequest itemReq : request.items()) {
            Product product = context.getResolvedProducts().get(itemReq.productId());
            OrderItem item = OrderItem.builder()
                    .product(product)
                    .quantity(itemReq.quantity())
                    .unitPrice(product.getPrice())
                    .build();
            order.addItem(item);
            subtotal = subtotal.add(item.getLineTotal());
        }

        // 3. Consulta o Singleton de precificação para calcular o frete
        BigDecimal deliveryFee = DeliveryPricingConfig.getInstance().calculateDeliveryFee(subtotal);

        // 4. Seleciona e executa a Strategy de pagamento com a configuração comercial dinâmica (Issue #23)
        PaymentStrategy strategy = paymentStrategyFactory.getStrategy(request.paymentMethod());
        PaymentMethodConfig paymentConfig = paymentConfigService.findEntityOrDefault(request.paymentMethod());
        PaymentResult paymentResult = strategy.calculate(subtotal, deliveryFee, paymentConfig);

        order.setSubtotal(paymentResult.subtotal());
        order.setDeliveryFee(paymentResult.deliveryFee());
        order.setDiscount(paymentResult.discount());
        order.setFee(paymentResult.fee());
        order.setTotal(paymentResult.total());
        order.setPaymentSummary(paymentResult.summary());

        // 5. Atualiza saldo da Caderneta de Pendura na mesma transação, se aplicável
        if (request.paymentMethod() == PaymentMethod.CADERNETA_PENDURA) {
            User user = context.getUser();
            BigDecimal currentBalance = user.getPendingBalance() != null
                    ? user.getPendingBalance()
                    : BigDecimal.ZERO;
            user.setPendingBalance(currentBalance.add(paymentResult.total()).setScale(2, RoundingMode.HALF_UP));
            userRepository.save(user);
        }

        // 6. Persiste o pedido e notifica observadores (Observer / Spring Events)
        Order savedOrder = orderRepository.save(order);
        OrderResponse response = OrderResponse.from(savedOrder);
        eventPublisher.publishEvent(OrderConfirmedEvent.from(response));
        return response;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return findAll(null);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll(OrderStatus status) {
        List<Order> orders = status != null
                ? orderRepository.findByStatusOrderByIdDesc(status)
                : orderRepository.findAllByOrderByIdDesc();
        return orders.stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com id: " + id));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com id: " + id));

        OrderStatus previousStatus = order.getStatus();
        if (!previousStatus.canTransitionTo(newStatus)) {
            throw new BusinessException(String.format(
                    "Transição de status inválida para o pedido #%d: %s -> %s.",
                    id, previousStatus, newStatus
            ));
        }

        order.setStatus(newStatus);

        if (newStatus == OrderStatus.CANCELLED && order.getPaymentMethod() == PaymentMethod.CADERNETA_PENDURA) {
            User user = order.getUser();
            BigDecimal currentBalance = user.getPendingBalance() != null
                    ? user.getPendingBalance()
                    : BigDecimal.ZERO;
            BigDecimal refundedBalance = currentBalance
                    .subtract(order.getTotal())
                    .max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            user.setPendingBalance(refundedBalance);
            userRepository.save(user);
        }

        Order savedOrder = orderRepository.save(order);
        OrderResponse response = OrderResponse.from(savedOrder);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                savedOrder.getId(),
                savedOrder.getUser().getName(),
                previousStatus,
                newStatus,
                LocalDateTime.now()
        ));
        return response;
    }
}
