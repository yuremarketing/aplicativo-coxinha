package com.coxinha.app.pattern.singleton;

import java.math.BigDecimal;

/**
 * Padrão GoF: Singleton (Eager / Holder - Thread-Safe).
 *
 * Centraliza parâmetros globais de precificação do delivery em uma única instância
 * compartilhada na JVM. Em paralelo, o Spring também gerencia beans como Singleton
 * por padrão (@Service, @Component, @Repository).
 */
public final class DeliveryPricingConfig {

    private final BigDecimal standardDeliveryFee = new BigDecimal("7.50");
    private final BigDecimal freeDeliveryThreshold = new BigDecimal("60.00");
    private final BigDecimal pixDiscountRate = new BigDecimal("0.05");
    private final BigDecimal creditCardFeeRate = new BigDecimal("0.03");

    private DeliveryPricingConfig() {
    }

    private static class Holder {
        private static final DeliveryPricingConfig INSTANCE = new DeliveryPricingConfig();
    }

    public static DeliveryPricingConfig getInstance() {
        return Holder.INSTANCE;
    }

    public BigDecimal calculateDeliveryFee(BigDecimal subtotal) {
        if (subtotal.compareTo(freeDeliveryThreshold) >= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return standardDeliveryFee;
    }

    public BigDecimal getStandardDeliveryFee() {
        return standardDeliveryFee;
    }

    public BigDecimal getFreeDeliveryThreshold() {
        return freeDeliveryThreshold;
    }

    public BigDecimal getPixDiscountRate() {
        return pixDiscountRate;
    }

    public BigDecimal getCreditCardFeeRate() {
        return creditCardFeeRate;
    }
}
