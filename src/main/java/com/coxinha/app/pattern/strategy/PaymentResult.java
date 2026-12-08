package com.coxinha.app.pattern.strategy;

import java.math.BigDecimal;

public record PaymentResult(
        BigDecimal subtotal,
        BigDecimal deliveryFee,
        BigDecimal discount,
        BigDecimal fee,
        BigDecimal total,
        String summary
) {
}
