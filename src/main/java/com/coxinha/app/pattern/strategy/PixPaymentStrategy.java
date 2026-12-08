package com.coxinha.app.pattern.strategy;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class PixPaymentStrategy implements PaymentStrategy {

    @Override
    public PaymentMethod getMethod() {
        return PaymentMethod.PIX;
    }

    @Override
    public PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee) {
        BigDecimal discountRate = DeliveryPricingConfig.getInstance().getPixDiscountRate();
        BigDecimal discount = subtotal.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(deliveryFee).subtract(discount).setScale(2, RoundingMode.HALF_UP);

        return new PaymentResult(
                subtotal.setScale(2, RoundingMode.HALF_UP),
                deliveryFee.setScale(2, RoundingMode.HALF_UP),
                discount,
                fee,
                total,
                "Pagamento via PIX com 5% de desconto sobre os itens."
        );
    }
}
