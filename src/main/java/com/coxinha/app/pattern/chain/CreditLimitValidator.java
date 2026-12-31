package com.coxinha.app.pattern.chain;

import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.User;
import com.coxinha.app.pattern.singleton.DeliveryPricingConfig;
import com.coxinha.app.pattern.strategy.PaymentStrategyFactory;
import com.coxinha.app.service.PaymentConfigService;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Padrão GoF: Chain of Responsibility.
 *
 * Quinto elo da cadeia: quando a forma de pagamento for {@code CADERNETA_PENDURA},
 * valida se o cliente possui limite habilitado e saldo disponível para cobrir o total do pedido.
 */
public class CreditLimitValidator extends OrderValidator {

    private final PaymentConfigService paymentConfigService;
    private final PaymentStrategyFactory paymentStrategyFactory;

    public CreditLimitValidator() {
        this(null, null);
    }

    public CreditLimitValidator(
            PaymentConfigService paymentConfigService,
            PaymentStrategyFactory paymentStrategyFactory
    ) {
        this.paymentConfigService = paymentConfigService;
        this.paymentStrategyFactory = paymentStrategyFactory;
    }

    @Override
    protected void doValidate(OrderValidationContext context) {
        if (context.getRequest().paymentMethod() != PaymentMethod.CADERNETA_PENDURA) {
            return;
        }

        User user = context.getUser();
        BigDecimal creditLimit = user.getCreditLimit() != null
                ? user.getCreditLimit().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal pendingBalance = user.getPendingBalance() != null
                ? user.getPendingBalance().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        if (creditLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Cliente '" + user.getName() + "' não possui limite habilitado na Caderneta de Pendura."
            );
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItemRequest item : context.getRequest().items()) {
            Product product = context.getResolvedProducts().get(item.productId());
            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        BigDecimal deliveryFee = DeliveryPricingConfig.getInstance().calculateDeliveryFee(subtotal);
        BigDecimal estimatedTotal;
        if (paymentConfigService != null && paymentStrategyFactory != null) {
            PaymentMethodConfig config = paymentConfigService.findEntityOrDefault(PaymentMethod.CADERNETA_PENDURA);
            estimatedTotal = paymentStrategyFactory
                    .getStrategy(PaymentMethod.CADERNETA_PENDURA)
                    .calculate(subtotal, deliveryFee, config)
                    .total();
        } else {
            estimatedTotal = subtotal.add(deliveryFee).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal projectedBalance = pendingBalance.add(estimatedTotal).setScale(2, RoundingMode.HALF_UP);

        if (projectedBalance.compareTo(creditLimit) > 0) {
            BigDecimal available = creditLimit.subtract(pendingBalance).max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            throw new BusinessException(String.format(
                    "Limite insuficiente na Caderneta de Pendura. Total do pedido: R$ %s | Disponível: R$ %s (Limite: R$ %s, Saldo atual: R$ %s).",
                    estimatedTotal, available, creditLimit, pendingBalance
            ));
        }
    }
}
