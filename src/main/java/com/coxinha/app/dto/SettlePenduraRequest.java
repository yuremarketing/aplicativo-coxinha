package com.coxinha.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SettlePenduraRequest(
        @NotNull(message = "amount é obrigatório")
        @DecimalMin(value = "0.01", message = "O valor da quitação deve ser maior que zero")
        BigDecimal amount
) {
}
