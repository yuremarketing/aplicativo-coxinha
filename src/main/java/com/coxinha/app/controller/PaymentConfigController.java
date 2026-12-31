package com.coxinha.app.controller;

import com.coxinha.app.dto.PaymentConfigResponse;
import com.coxinha.app.dto.UpdatePaymentConfigRequest;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.service.PaymentConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payment-configs")
@Tag(name = "Formas de Pagamento & Bandeiras", description = "Configuração amigável de ativação, descontos, taxas e bandeiras aceitas")
public class PaymentConfigController {

    private final PaymentConfigService paymentConfigService;

    public PaymentConfigController(PaymentConfigService paymentConfigService) {
        this.paymentConfigService = paymentConfigService;
    }

    @GetMapping
    @Operation(summary = "Listar configurações das formas de pagamento (todas ou apenas ativas)")
    public List<PaymentConfigResponse> findAll(
            @RequestParam(required = false, defaultValue = "false") boolean onlyEnabled
    ) {
        return paymentConfigService.findAll(onlyEnabled);
    }

    @PutMapping("/{method}")
    @Operation(summary = "Atualizar status, desconto/taxa e bandeiras aceitas de uma forma de pagamento (ADMIN)")
    public PaymentConfigResponse update(
            @PathVariable PaymentMethod method,
            @Valid @RequestBody UpdatePaymentConfigRequest request
    ) {
        return paymentConfigService.update(method, request);
    }
}
