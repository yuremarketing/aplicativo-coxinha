package com.coxinha.app.pattern.strategy;

import com.coxinha.app.model.PaymentMethod;

import java.math.BigDecimal;

/**
 * Padrão GoF: Strategy.
 *
 * Define o contrato para diferentes regras de cálculo de pagamento (PIX, Cartão, Dinheiro),
 * eliminando cadeias de if/else e facilitando a adição de novos métodos sem alterar o fluxo principal.
 */
public interface PaymentStrategy {

    PaymentMethod getMethod();

    PaymentResult calculate(BigDecimal subtotal, BigDecimal deliveryFee);
}
