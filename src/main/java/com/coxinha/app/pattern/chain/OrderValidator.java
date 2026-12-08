package com.coxinha.app.pattern.chain;

/**
 * Padrão GoF: Chain of Responsibility.
 *
 * Cada validador executa uma regra isolada e delega ao próximo elo da cadeia.
 */
public abstract class OrderValidator {

    private OrderValidator next;

    public OrderValidator linkWith(OrderValidator next) {
        this.next = next;
        return next;
    }

    public final void validate(OrderValidationContext context) {
        doValidate(context);
        if (next != null) {
            next.validate(context);
        }
    }

    protected abstract void doValidate(OrderValidationContext context);
}
