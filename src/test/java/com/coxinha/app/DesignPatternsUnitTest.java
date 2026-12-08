package com.coxinha.app;

import com.coxinha.app.model.Order;
import com.coxinha.app.model.OrderItem;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.Product;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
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
}
