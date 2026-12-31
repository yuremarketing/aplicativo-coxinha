package com.coxinha.app.pattern.chain;

import com.coxinha.app.pattern.strategy.PaymentStrategyFactory;
import com.coxinha.app.repository.ProductRepository;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.PaymentConfigService;
import org.springframework.stereotype.Component;

/**
 * Monta e executa a cadeia completa de validações de um pedido.
 */
@Component
public class OrderValidationChain {

    private final OrderValidator firstValidator;

    public OrderValidationChain(
            UserRepository userRepository,
            ProductRepository productRepository,
            PaymentConfigService paymentConfigService,
            PaymentStrategyFactory paymentStrategyFactory
    ) {
        OrderValidator userValidator = new UserExistsValidator(userRepository);
        OrderValidator itemsValidator = new ItemsNotEmptyValidator();
        OrderValidator activeProductsValidator = new ActiveProductsValidator(productRepository);
        OrderValidator paymentMethodEnabledValidator = new PaymentMethodEnabledValidator(paymentConfigService);
        OrderValidator creditLimitValidator = new CreditLimitValidator(paymentConfigService, paymentStrategyFactory);

        userValidator
                .linkWith(itemsValidator)
                .linkWith(activeProductsValidator)
                .linkWith(paymentMethodEnabledValidator)
                .linkWith(creditLimitValidator);

        this.firstValidator = userValidator;
    }

    public void validate(OrderValidationContext context) {
        firstValidator.validate(context);
    }
}
