package com.coxinha.app.controller;

import com.coxinha.app.dto.CreateOrderRequest;
import com.coxinha.app.dto.OrderResponse;
import com.coxinha.app.pattern.facade.OrderCheckoutFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Pedidos (Checkout)", description = "Fluxo de pedidos orquestrado via Facade, Chain of Responsibility, Strategy e Singleton")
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
    @Operation(summary = "Listar todos os pedidos")
    public List<OrderResponse> findAll() {
        return checkoutFacade.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar pedido por ID")
    public OrderResponse findById(@PathVariable Long id) {
        return checkoutFacade.findById(id);
    }
}
