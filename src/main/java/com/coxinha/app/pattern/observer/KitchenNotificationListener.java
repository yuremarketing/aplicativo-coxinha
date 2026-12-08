package com.coxinha.app.pattern.observer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Padrão GoF: Observer (Spring {@code @EventListener}).
 *
 * Observa eventos de pedidos confirmados e mudanças de status operacional para acionar
 * a fila de preparo da cozinha de forma totalmente desacoplada do {@code OrderCheckoutFacade}.
 */
@Component
public class KitchenNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenNotificationListener.class);
    private final List<OrderConfirmedEvent> notifiedOrders = new CopyOnWriteArrayList<>();
    private final List<OrderStatusChangedEvent> statusNotifications = new CopyOnWriteArrayList<>();

    @EventListener
    public void onOrderConfirmed(OrderConfirmedEvent event) {
        notifiedOrders.add(event);
        log.info(
                "[COZINHA] Novo pedido #{} confirmado para {} ({} unidade(s)) — iniciar preparo.",
                event.orderId(),
                event.customerName(),
                event.totalItems()
        );
    }

    @EventListener
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        statusNotifications.add(event);
        log.info(
                "[COZINHA] Pedido #{} ({}) atualizado: {} -> {}.",
                event.orderId(),
                event.customerName(),
                event.previousStatus(),
                event.newStatus()
        );
    }

    public List<OrderConfirmedEvent> getNotifiedOrders() {
        return Collections.unmodifiableList(notifiedOrders);
    }

    public List<OrderStatusChangedEvent> getStatusNotifications() {
        return Collections.unmodifiableList(statusNotifications);
    }
}
