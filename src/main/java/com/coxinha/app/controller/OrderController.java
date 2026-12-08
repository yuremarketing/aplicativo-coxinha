package com.coxinha.app.controller;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.dto.OrderResponse;
import com.coxinha.app.dto.UpdateOrderStatusRequest;
import com.coxinha.app.model.OrderStatus;
import com.coxinha.app.pattern.facade.OrderCheckoutFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Pedidos (Checkout)", description = "Fluxo de pedidos e ciclo operacional orquestrado via Facade, Chain of Responsibility, Strategy, Singleton e Observer")
public class OrderController {

    private final OrderCheckoutFacade checkoutFacade;

    public OrderController(OrderCheckoutFacade checkoutFacade) {
        this.checkoutFacade = checkoutFacade;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar pedido (checkout completo com Design Patterns)")
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return checkoutFacade.checkout(request);
    }

    @GetMapping
    @Operation(summary = "Listar pedidos com filtro opcional por status operacional")
    public List<OrderResponse> findAll(@RequestParam(required = false) OrderStatus status) {
        return checkoutFacade.findAll(status);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar pedido por ID")
    public OrderResponse findById(@PathVariable Long id) {
        return checkoutFacade.findById(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Avançar ou cancelar o status operacional de um pedido")
    public OrderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return checkoutFacade.updateStatus(id, request.status());
    }
}
