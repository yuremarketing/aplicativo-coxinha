package com.coxinha.app.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record UpdatePaymentConfigRequest(
        @Size(max = 80, message = "Nome de exibição deve ter no máximo 80 caracteres")
        String displayName,

        @NotNull(message = "Campo 'enabled' é obrigatório")
        Boolean enabled,

        @NotNull(message = "Campo 'discountPercent' é obrigatório")
        @DecimalMin(value = "0.00", message = "Desconto não pode ser negativo")
        @DecimalMax(value = "100.00", message = "Desconto não pode ultrapassar 100%")
        BigDecimal discountPercent,

        @NotNull(message = "Campo 'feePercent' é obrigatório")
        @DecimalMin(value = "0.00", message = "Taxa não pode ser negativa")
        @DecimalMax(value = "100.00", message = "Taxa não pode ultrapassar 100%")
        BigDecimal feePercent,

        List<String> acceptedBrands
) {
}
