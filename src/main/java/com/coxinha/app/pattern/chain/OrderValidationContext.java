package com.coxinha.app.pattern.chain;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.User;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * Contexto compartilhado entre os elos da Chain of Responsibility durante a validação do pedido.
 */
@Data
public class OrderValidationContext {
    private final CreateOrderRequest request;
    private User user;
    private final Map<Long, Product> resolvedProducts = new HashMap<>();
}
