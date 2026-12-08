package com.coxinha.app.dto;

import com.coxinha.app.model.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateOrderRequest(
        @NotNull(message = "userId é obrigatório")
        Long userId,

        @NotNull(message = "paymentMethod é obrigatório (PIX, CREDIT_CARD, CASH ou CADERNETA_PENDURA)")
        PaymentMethod paymentMethod,

        @NotEmpty(message = "O pedido deve conter pelo menos um item")
        List<@Valid OrderItemRequest> items
) {
}
