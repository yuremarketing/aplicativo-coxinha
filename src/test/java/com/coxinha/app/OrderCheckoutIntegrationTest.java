package com.coxinha.app;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.dto.OrderResponse;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.OrderStatus;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.pattern.facade.OrderCheckoutFacade;
import com.coxinha.app.pattern.observer.KitchenNotificationListener;
import com.coxinha.app.pattern.observer.OrderAuditLogListener;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OrderCheckoutIntegrationTest {

    @Autowired
    private OrderCheckoutFacade checkoutFacade;

    @Autowired
    private KitchenNotificationListener kitchenNotificationListener;

    @Autowired
    private OrderAuditLogListener orderAuditLogListener;

    @Test
    void shouldCreateOrderViaFacadeWithPixDiscountAndFreeDelivery() {
        int previousKitchenNotifications = kitchenNotificationListener.getNotifiedOrders().size();
        int previousAuditEntries = orderAuditLogListener.getAuditTrail().size();

        // Produto 4 = Combo Festa (R$ 35.00) x 2 = R$ 70.00 -> frete grátis + 5% desconto PIX (R$ 3.50) = R$ 66.50
        CreateOrderRequest request = new CreateOrderRequest(
                1L,
                PaymentMethod.PIX,
                List.of(new OrderItemRequest(4L, 2))
        );

        OrderResponse response = checkoutFacade.checkout(request);

        assertNotNull(response.id());
        assertEquals(OrderStatus.CONFIRMED, response.status());
        assertEquals(new BigDecimal("70.00"), response.subtotal());
        assertEquals(new BigDecimal("0.00"), response.deliveryFee());
        assertEquals(new BigDecimal("3.50"), response.discount());
        assertEquals(new BigDecimal("66.50"), response.total());

        // Verifica o padrão Observer (Spring Events) disparando múltiplos listeners desacoplados
        assertEquals(previousKitchenNotifications + 1, kitchenNotificationListener.getNotifiedOrders().size());
        assertTrue(kitchenNotificationListener.getNotifiedOrders().stream()
                .anyMatch(event -> event.orderId().equals(response.id()) && event.totalItems() == 2));

        assertEquals(previousAuditEntries + 1, orderAuditLogListener.getAuditTrail().size());
        assertTrue(orderAuditLogListener.getAuditTrail().stream()
                .anyMatch(entry -> entry.contains("Pedido #" + response.id()) && entry.contains("PIX")));
    }

    @Test
    void shouldRejectOrderWithInactiveProductViaChainOfResponsibility() {
        // Produto 5 é semeado como active = false
        CreateOrderRequest request = new CreateOrderRequest(
                1L,
                PaymentMethod.CASH,
                List.of(new OrderItemRequest(5L, 1))
        );

        assertThrows(BusinessException.class, () -> checkoutFacade.checkout(request));
    }

    @Test
    void shouldRejectOrderWithUnknownUserViaChainOfResponsibility() {
        CreateOrderRequest request = new CreateOrderRequest(
                999L,
                PaymentMethod.CREDIT_CARD,
                List.of(new OrderItemRequest(1L, 2))
        );

        assertThrows(ResourceNotFoundException.class, () -> checkoutFacade.checkout(request));
    }
}
