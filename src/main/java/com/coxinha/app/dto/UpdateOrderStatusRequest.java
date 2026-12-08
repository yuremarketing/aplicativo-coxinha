package com.coxinha.app.dto;

import com.coxinha.app.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "status é obrigatório (CREATED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED ou CANCELLED)")
        OrderStatus status
) {
}
