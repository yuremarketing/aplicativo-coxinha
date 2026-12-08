package com.coxinha.app.pattern.observer;

import com.coxinha.app.model.OrderStatus;

import java.time.LocalDateTime;

/**
 * Evento de domínio publicado pelo {@code OrderCheckoutFacade} a cada mudança de status
 * operacional de um pedido (padrão GoF Observer via Spring Events).
 */
public record OrderStatusChangedEvent(
        Long orderId,
        String customerName,
        OrderStatus previousStatus,
        OrderStatus newStatus,
        LocalDateTime changedAt
) {
}
