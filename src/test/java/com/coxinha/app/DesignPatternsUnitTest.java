package com.coxinha.app;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.model.Order;
import com.coxinha.app.model.OrderItem;
import com.coxinha.app.model.OrderStatus;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.User;
import com.coxinha.app.pattern.chain.CreditLimitValidator;
import com.coxinha.app.pattern.chain.OrderValidationContext;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
import com.coxinha.app.pattern.strategy.CadernetaPenduraPaymentStrategy;
import com.coxinha.app.pattern.strategy.CashPaymentStrategy;
import com.coxinha.app.pattern.strategy.CreditCardPaymentStrategy;
import com.coxinha.app.pattern.strategy.PaymentResult;
import com.coxinha.app.pattern.strategy.PixPaymentStrategy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class DesignPatternsUnitTest {

    @Test
    void singletonShouldReturnSameInstanceAndCalculateDeliveryFee() {
        DeliveryPricingConfig instance1 = DeliveryPricingConfig.getInstance();
        DeliveryPricingConfig instance2 = DeliveryPricingConfig.getInstance();

        assertSame(instance1, instance2, "Singleton deve retornar sempre a mesma instância");
        assertEquals(new BigDecimal("7.50"), instance1.calculateDeliveryFee(new BigDecimal("40.00")));
        assertEquals(new BigDecimal("0.00"), instance1.calculateDeliveryFee(new BigDecimal("60.00")));
    }

    @Test
    void pixStrategyShouldApplyFivePercentDiscount() {
        PixPaymentStrategy strategy = new PixPaymentStrategy();
        PaymentResult result = strategy.calculate(new BigDecimal("100.00"), BigDecimal.ZERO);

        assertEquals(new BigDecimal("5.00"), result.discount());
        assertEquals(new BigDecimal("0.00"), result.fee());
        assertEquals(new BigDecimal("95.00"), result.total());
    }

    @Test
    void creditCardStrategyShouldApplyThreePercentFee() {
        CreditCardPaymentStrategy strategy = new CreditCardPaymentStrategy();
        PaymentResult result = strategy.calculate(new BigDecimal("100.00"), BigDecimal.ZERO);

        assertEquals(new BigDecimal("0.00"), result.discount());
        assertEquals(new BigDecimal("3.00"), result.fee());
        assertEquals(new BigDecimal("103.00"), result.total());
    }

    @Test
    void cashStrategyShouldHaveNoDiscountAndNoFee() {
        CashPaymentStrategy strategy = new CashPaymentStrategy();
        PaymentResult result = strategy.calculate(new BigDecimal("50.00"), new BigDecimal("7.50"));

        assertEquals(new BigDecimal("0.00"), result.discount());
        assertEquals(new BigDecimal("0.00"), result.fee());
        assertEquals(new BigDecimal("57.50"), result.total());
    }

    @Test
    void orderAndOrderItemBidirectionalLinkShouldNotCauseStackOverflow() {
        Product product = Product.builder()
                .id(1L)
                .name("Coxinha Tradicional")
                .price(new BigDecimal("8.50"))
                .build();

        Order order = Order.builder()
                .id(10L)
                .paymentMethod(PaymentMethod.PIX)
                .build();

        OrderItem item = OrderItem.builder()
                .id(100L)
                .product(product)
                .quantity(2)
                .unitPrice(product.getPrice())
                .build();

        order.addItem(item);

        assertDoesNotThrow(order::toString);
        assertDoesNotThrow(order::hashCode);
        assertDoesNotThrow(item::toString);
        assertDoesNotThrow(item::hashCode);
    }

    @Test
    void cadernetaPenduraStrategyShouldNotApplyDiscountOrFee() {
        CadernetaPenduraPaymentStrategy strategy = new CadernetaPenduraPaymentStrategy();
        PaymentResult result = strategy.calculate(new BigDecimal("40.00"), new BigDecimal("7.50"));

        assertEquals(PaymentMethod.CADERNETA_PENDURA, strategy.getMethod());
        assertEquals(new BigDecimal("0.00"), result.discount());
        assertEquals(new BigDecimal("0.00"), result.fee());
        assertEquals(new BigDecimal("47.50"), result.total());
    }

    @Test
    void creditLimitValidatorShouldSumRepeatedProductIdsCorrectly() {
        Product coxinha = Product.builder()
                .id(1L)
                .name("Coxinha Tradicional")
                .price(new BigDecimal("20.00"))
                .active(true)
                .build();

        User user = User.builder()
                .id(1L)
                .name("Cliente Teste")
                .creditLimit(new BigDecimal("45.00"))
                .pendingBalance(new BigDecimal("0.00"))
                .build();

        // Mesmo productId repetido em duas linhas: 20 + 20 = 40 + 7.50 frete = 47.50 > 45.00
        CreateOrderRequest request = new CreateOrderRequest(
                1L,
                PaymentMethod.CADERNETA_PENDURA,
                java.util.List.of(
                        new OrderItemRequest(1L, 1),
                        new OrderItemRequest(1L, 1)
                )
        );
        OrderValidationContext context = new OrderValidationContext(request);
        context.setUser(user);
        context.getResolvedProducts().put(1L, coxinha);

        CreditLimitValidator validator = new CreditLimitValidator();
        assertThrows(BusinessException.class, () -> validator.validate(context));
    }

    @Test
    void orderStatusStateMachineShouldEnforceValidTransitionsOnly() {
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.CONFIRMED));
        assertTrue(OrderStatus.CREATED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.CREATED.canTransitionTo(OrderStatus.DELIVERED));

        assertTrue(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.PREPARING));
        assertTrue(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.CONFIRMED.canTransitionTo(OrderStatus.OUT_FOR_DELIVERY));

        assertTrue(OrderStatus.PREPARING.canTransitionTo(OrderStatus.OUT_FOR_DELIVERY));
        assertTrue(OrderStatus.PREPARING.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.PREPARING.canTransitionTo(OrderStatus.DELIVERED));

        assertTrue(OrderStatus.OUT_FOR_DELIVERY.canTransitionTo(OrderStatus.DELIVERED));
        assertFalse(OrderStatus.OUT_FOR_DELIVERY.canTransitionTo(OrderStatus.CANCELLED));

        assertFalse(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.CONFIRMED));
        assertFalse(OrderStatus.CONFIRMED.canTransitionTo(null));
    }
}
