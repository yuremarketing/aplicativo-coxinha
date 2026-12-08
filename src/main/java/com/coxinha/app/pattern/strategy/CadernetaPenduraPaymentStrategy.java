package com.coxinha.app.pattern.strategy;

import com.coxinha.app.model.PaymentMethod;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Padrão GoF: Strategy (descoberta automaticamente pelo Spring no {@code PaymentStrategyFactory}).
 *
 * Implementa a modalidade real da empresa de coxinha: Caderneta de Pendura (crédito local
 * controlado por limite individual do cliente, validado previamente pelo {@code CreditLimitValidator}).
 */
@Component
public class CadernetaPenduraPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.CADERNETA_PENDURA;
    }

    @Override
    public PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee) {
        BigDecimal scaledSubtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal scaledDelivery = deliveryFee.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = scaledSubtotal.add(scaledDelivery).setScale(2, RoundingMode.HALF_UP);

        return new PaymentResult(
                scaledSubtotal,
                scaledDelivery,
                discount,
                fee,
                total,
                "Caderneta de Pendura — valor lançado no saldo do cliente (sem taxas ou descontos adicionais)."
        );
    }
}
