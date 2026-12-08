package com.coxinha.app.pattern.chain;

import com.coxinha.app.dto.OrderItemRequest;
import com.coxinha.app.exception.BusinessException;

import java.util.List;

public class ItemsNotEmptyValidator extends OrderValidator {

    @Override
    protected void doValidate(OrderValidationContext context) {
        List<OrderItemRequest> items = context.getRequest().items();
        if (items == null || items.isEmpty()) {
            throw new BusinessException("O pedido deve conter pelo menos um item.");
        }
        for (OrderItemRequest item : items) {
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new BusinessException("A quantidade de cada item deve ser maior que zero.");
            }
        }
    }
}
