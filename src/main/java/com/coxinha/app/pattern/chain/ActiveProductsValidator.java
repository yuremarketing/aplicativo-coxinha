package com.coxinha.app.pattern.chain;

import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.Product;
import com.coxinha.app.repository.ProductRepository;

public class ActiveProductsValidator extends OrderValidator {

    private final ProductRepository productRepository;

    public ActiveProductsValidator(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    protected void doValidate(OrderValidationContext context) {
        for (OrderItemRequest item : context.getRequest().items()) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + item.productId()));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException("O produto '" + product.getName() + "' está indisponível no momento.");
            }
            context.getResolvedProducts().put(product.getId(), product);
        }
    }
}
