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
 * Registra trilha de auditoria financeira e operacional a cada pedido confirmado
 * ou transição de status, demonstrando múltiplos observadores reagindo ao mesmo evento.
 */
@Component
public class OrderAuditLogListener {

    private static final Logger log = LoggerFactory.getLogger(OrderAuditLogListener.class);
    private final List<String> auditTrail = new CopyOnWriteArrayList<>();

    @EventListener
    public void onOrderConfirmed(OrderConfirmedEvent event) {
        String entry = String.format(
                "Pedido #%d | Cliente: %s | Pagamento: %s | Total: R$ %s",
                event.orderId(),
                event.customerName(),
                event.paymentMethod(),
                event.total()
        );
        auditTrail.add(entry);
        log.info("[AUDITORIA] {}", entry);
    }

    @EventListener
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        String entry = String.format(
                "Pedido #%d | Status: %s -> %s | Cliente: %s",
                event.orderId(),
                event.previousStatus(),
                event.newStatus(),
                event.customerName()
        );
        auditTrail.add(entry);
        log.info("[AUDITORIA] {}", entry);
    }

    public List<String> getAuditTrail() {
        return Collections.unmodifiableList(auditTrail);
    }
}
