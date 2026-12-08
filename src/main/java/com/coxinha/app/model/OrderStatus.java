package com.coxinha.app.model;

public enum OrderStatus {
    CREATED,
    CONFIRMED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    /**
     * Valida transições permitidas no ciclo de vida operacional do pedido.
     * Estados terminais (DELIVERED e CANCELLED) não aceitam novas transições.
     */
    public boolean canTransitionTo(OrderStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case CREATED -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == PREPARING || target == CANCELLED;
            case PREPARING -> target == OUT_FOR_DELIVERY || target == CANCELLED;
            case OUT_FOR_DELIVERY -> target == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
