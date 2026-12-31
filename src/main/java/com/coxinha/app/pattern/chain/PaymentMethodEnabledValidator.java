package com.coxinha.app.pattern.chain;

import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;
import com.coxinha.app.service.PaymentConfigService;

/**
 * Padrão GoF: Chain of Responsibility.
 *
 * Valida se a forma de pagamento selecionada está ativa na configuração comercial da loja.
 */
public class PaymentMethodEnabledValidator extends OrderValidator {

    private final PaymentConfigService paymentConfigService;

    public PaymentMethodEnabledValidator(PaymentConfigService paymentConfigService) {
        this.paymentConfigService = paymentConfigService;
    }

    @Override
    protected void doValidate(OrderValidationContext context) {
        PaymentMethod method = context.getRequest().paymentMethod();
        PaymentMethodConfig config = paymentConfigService.findEntityOrDefault(method);
        if (!config.isEnabled()) {
            throw new BusinessException(
                    "A forma de pagamento '" + config.getDisplayName() + "' está temporariamente desativada pela loja."
            );
        }
    }
}
