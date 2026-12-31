package com.coxinha.app.service;

import com.coxinha.app.dto.CreateFrozenBatchRequest;
import com.coxinha.app.dto.DispatchBatchRequest;
import com.coxinha.app.dto.FrozenBatchResponse;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.exception.ResourceNotFoundException;
import com.coxinha.app.model.*;
import com.coxinha.app.repository.FranchiseUnitRepository;
import com.coxinha.app.repository.FrozenBatchRepository;
import com.coxinha.app.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Serviço de gestão de lotes congelados para distribuição B2B (supermercados) e franquias.
 */
@Service
public class FrozenBatchService {

    private final FrozenBatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final FranchiseUnitRepository unitRepository;

    public FrozenBatchService(
            FrozenBatchRepository batchRepository,
            ProductRepository productRepository,
            FranchiseUnitRepository unitRepository
    ) {
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.unitRepository = unitRepository;
    }

    @Transactional(readOnly = true)
    public List<FrozenBatchResponse> findAll(BatchStatus status) {
        List<FrozenBatch> batches = status != null
                ? batchRepository.findByStatusOrderByExpirationDateAsc(status)
                : batchRepository.findAllByOrderByExpirationDateAsc();
        return batches.stream().map(FrozenBatchResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<FrozenBatchResponse> findExpiring(int days) {
        if (days < 0) {
            throw new BusinessException("O parâmetro 'days' não pode ser negativo.");
        }
        LocalDate limitDate = LocalDate.now().plusDays(days);
        return batchRepository.findExpiringUntil(limitDate).stream()
                .map(FrozenBatchResponse::from)
                .toList();
    }

    @Transactional
    public FrozenBatchResponse createBatch(CreateFrozenBatchRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + request.productId()));

        if (product.getModality() != ProductModality.CONGELADO) {
            throw new BusinessException(
                    "Apenas produtos da modalidade CONGELADO podem gerar lotes congelados. Produto '"
                            + product.getName() + "' é " + product.getModality() + "."
            );
        }

        FranchiseUnit unit = unitRepository.findById(request.originUnitId())
                .orElseThrow(() -> new ResourceNotFoundException("Unidade não encontrada com id: " + request.originUnitId()));

        if (!Boolean.TRUE.equals(unit.getActive())) {
            throw new BusinessException("A unidade '" + unit.getName() + "' está inativa e não pode registrar lotes.");
        }

        if (!request.expirationDate().isAfter(request.productionDate())) {
            throw new BusinessException("A data de validade deve ser posterior à data de fabricação.");
        }

        BigDecimal storageTemp = request.storageTempCelsius() != null
                ? request.storageTempCelsius().setScale(1, RoundingMode.HALF_UP)
                : new BigDecimal("-18.0");

        BatchStatus initialStatus = request.expirationDate().isBefore(LocalDate.now())
                ? BatchStatus.VENCIDO
                : BatchStatus.DISPONIVEL;

        FrozenBatch batch = FrozenBatch.builder()
                .batchCode(request.batchCode().trim().toUpperCase())
                .product(product)
                .originUnit(unit)
                .productionDate(request.productionDate())
                .expirationDate(request.expirationDate())
                .initialQuantity(request.initialQuantity())
                .availableQuantity(request.initialQuantity())
                .storageTempCelsius(storageTemp)
                .status(initialStatus)
                .build();

        return FrozenBatchResponse.from(batchRepository.save(batch));
    }

    @Transactional
    public FrozenBatchResponse dispatch(Long batchId, DispatchBatchRequest request) {
        FrozenBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Lote não encontrado com id: " + batchId));

        if (batch.getExpirationDate().isBefore(LocalDate.now()) || batch.getStatus() == BatchStatus.VENCIDO) {
            batch.setStatus(BatchStatus.VENCIDO);
            batchRepository.save(batch);
            throw new BusinessException("O lote '" + batch.getBatchCode() + "' está vencido e bloqueado para despacho B2B.");
        }

        if (batch.getStatus() == BatchStatus.ESGOTADO || batch.getAvailableQuantity() <= 0) {
            throw new BusinessException("O lote '" + batch.getBatchCode() + "' está esgotado.");
        }

        if (request.quantity() > batch.getAvailableQuantity()) {
            throw new BusinessException(String.format(
                    "Quantidade solicitada (%d) excede o saldo disponível (%d) no lote '%s'.",
                    request.quantity(), batch.getAvailableQuantity(), batch.getBatchCode()
            ));
        }

        int remaining = batch.getAvailableQuantity() - request.quantity();
        batch.setAvailableQuantity(remaining);
        if (remaining == 0) {
            batch.setStatus(BatchStatus.ESGOTADO);
        }

        return FrozenBatchResponse.from(batchRepository.save(batch));
    }
}
