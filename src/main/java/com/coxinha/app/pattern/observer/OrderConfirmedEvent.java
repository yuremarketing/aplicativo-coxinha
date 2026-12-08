package com.coxinha.app.pattern.observer;

import com.coxinha.app.dto.OrderItemResponse;
import com.coxinha.app.dto.OrderResponse;
import com.coxinha.app.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Evento de domínio publicado pelo {@code OrderCheckoutFacade} ao confirmar um pedido.
 *
 * Representa o payload do padrão GoF Observer implementado nativamente via Spring Events
 * ({@code ApplicationEventPublisher} + {@code @EventListener}).
 */
public record OrderConfirmedEvent(
        Long orderId,
        String customerName,
        PaymentMethod paymentMethod,
        BigDecimal total,
        int totalItems,
        LocalDateTime confirmedAt
) {
    public static OrderConfirmedEvent from(OrderResponse response) {
        int itemsCount = response.items().stream()
                .mapToInt(OrderItemResponse::quantity)
                .sum();

        return new OrderConfirmedEvent(
                response.id(),
                response.userName(),
                response.paymentMethod(),
                response.total(),
                itemsCount,
                response.createdAt()
        );
    }
}
