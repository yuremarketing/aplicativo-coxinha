package com.coxinha.app.controller;

import com.coxinha.app.dto.CreateFrozenBatchRequest;
import com.coxinha.app.dto.DispatchBatchRequest;
import com.coxinha.app.dto.FrozenBatchResponse;
import com.coxinha.app.model.BatchStatus;
import com.coxinha.app.service.FrozenBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
@Tag(name = "Lotes Congelados (B2B)", description = "Rastreabilidade de lotes congelados, validade e despacho para supermercados e franquias")
public class FrozenBatchController {

    private final FrozenBatchService batchService;

    public FrozenBatchController(FrozenBatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    @Operation(summary = "Listar lotes congelados ordenados por validade")
    public List<FrozenBatchResponse> findAll(@RequestParam(required = false) BatchStatus status) {
        return batchService.findAll(status);
    }

    @GetMapping("/expiring")
    @Operation(summary = "Listar lotes disponíveis próximos do vencimento")
    public List<FrozenBatchResponse> findExpiring(@RequestParam(required = false, defaultValue = "30") int days) {
        return batchService.findExpiring(days);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar novo lote de produção congelada")
    public FrozenBatchResponse create(@Valid @RequestBody CreateFrozenBatchRequest request) {
        return batchService.createBatch(request);
    }

    @PostMapping("/{id}/dispatch")
    @Operation(summary = "Registrar despacho B2B/franquia abatendo o saldo do lote")
    public FrozenBatchResponse dispatch(
            @PathVariable Long id,
            @Valid @RequestBody DispatchBatchRequest request
    ) {
        return batchService.dispatch(id, request);
    }
}
