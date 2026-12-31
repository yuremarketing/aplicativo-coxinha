package com.coxinha.app.pattern.strategy;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Padrão GoF: Strategy.
 *
 * Define o contrato para diferentes regras de cálculo de pagamento (PIX, Cartão, Dinheiro, Pendura),
 * eliminando cadeias de if/else e suportando taxas/descontos dinâmicos persistidos em banco.
 */
public interface PaymentStrategy {

    PaymentMethod getMethod();

    PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee);

    default PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee, PaymentMethodConfig config) {
        if (config == null) {
            return calculate(subtotal, deliveryFee);
        }
        BigDecimal hundred = new BigDecimal("100");
        BigDecimal scaledSubtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal scaledDelivery = deliveryFee.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountPct = config.getDiscountPercent() != null ? config.getDiscountPercent() : BigDecimal.ZERO;
        BigDecimal feePct = config.getFeePercent() != null ? config.getFeePercent() : BigDecimal.ZERO;

        BigDecimal discount = scaledSubtotal.multiply(discountPct)
                .divide(hundred, 2, RoundingMode.HALF_UP);
        BigDecimal fee = scaledSubtotal.add(scaledDelivery).multiply(feePct)
                .divide(hundred, 2, RoundingMode.HALF_UP);
        BigDecimal total = scaledSubtotal.add(scaledDelivery)
                .subtract(discount)
                .add(fee)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        String label = (config.getDisplayName() != null && !config.getDisplayName().isBlank())
                ? config.getDisplayName()
                : getMethod().name();

        String summary;
        if (discountPct.compareTo(BigDecimal.ZERO) > 0) {
            summary = String.format(
                    "Pagamento via %s com %s%% de desconto sobre os itens.",
                    label,
                    discountPct.stripTrailingZeros().toPlainString()
            );
        } else if (feePct.compareTo(BigDecimal.ZERO) > 0) {
            summary = String.format(
                    "Pagamento via %s com taxa operacional de %s%%.",
                    label,
                    feePct.stripTrailingZeros().toPlainString()
            );
        } else if (getMethod() == PaymentMethod.CADERNETA_PENDURA) {
            summary = label + " — valor lançado no saldo do cliente (sem taxas ou descontos adicionais).";
        } else {
            summary = String.format("Pagamento via %s (sem taxas ou descontos adicionais).", label);
        }

        return new PaymentResult(scaledSubtotal, scaledDelivery, discount, fee, total, summary);
    }
}
