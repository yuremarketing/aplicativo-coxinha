package com.coxinha.app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateFrozenBatchRequest(
        @NotBlank(message = "batchCode é obrigatório")
        String batchCode,

        @NotNull(message = "productId é obrigatório")
        Long productId,

        @NotNull(message = "originUnitId é obrigatório")
        Long originUnitId,

        @NotNull(message = "productionDate é obrigatório")
        LocalDate productionDate,

        @NotNull(message = "expirationDate é obrigatório")
        LocalDate expirationDate,

        @NotNull(message = "initialQuantity é obrigatório")
        @Positive(message = "initialQuantity deve ser maior que zero")
        Integer initialQuantity,

        BigDecimal storageTempCelsius
) {
}
