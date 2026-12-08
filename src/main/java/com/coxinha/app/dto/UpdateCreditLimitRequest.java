package com.coxinha.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateCreditLimitRequest(
        @NotNull(message = "creditLimit é obrigatório")
        @DecimalMin(value = "0.00", message = "creditLimit não pode ser negativo")
        BigDecimal creditLimit
) {
}
