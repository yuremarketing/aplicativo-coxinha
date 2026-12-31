package com.coxinha.app.dto;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PaymentConfigResponse(
        PaymentMethod method,
        String displayName,
        boolean enabled,
        BigDecimal discountPercent,
        BigDecimal feePercent,
        List<String> acceptedBrands,
        LocalDateTime updatedAt
) {
    public static PaymentConfigResponse from(PaymentMethodConfig config) {
        return new PaymentConfigResponse(
                config.getMethod(),
                config.getDisplayName(),
                config.isEnabled(),
                config.getDiscountPercent(),
                config.getFeePercent(),
                config.getAcceptedBrandsList(),
                config.getUpdatedAt()
        );
    }
}
