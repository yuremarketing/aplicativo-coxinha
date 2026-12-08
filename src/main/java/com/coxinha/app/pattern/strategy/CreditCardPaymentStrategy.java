package com.coxinha.app.pattern.strategy;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class CreditCardPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.CREDIT_CARD;
    }

    @Override
    public PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee) {
        BigDecimal feeRate = DeliveryPricingConfig.getInstance().getCreditCardFeeRate();
        BigDecimal baseAmount = subtotal.add(deliveryFee);
        BigDecimal discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = baseAmount.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = baseAmount.add(fee).setScale(2, RoundingMode.HALF_UP);

        return new PaymentResult(
                subtotal.setScale(2, RoundingMode.HALF_UP),
                deliveryFee.setScale(2, RoundingMode.HALF_UP),
                discount,
                fee,
                total,
                "Pagamento via Cartão de Crédito com taxa operacional de 3%."
        );
    }
}
