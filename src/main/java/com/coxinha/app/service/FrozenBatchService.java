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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Serviço de gestão de lotes congelados para distribuição B2B (supermercados) e franquias.
 */
@Service
public class FrozenBatchService {

    private static final Logger log = LoggerFactory.getLogger(FrozenBatchService.class);

    private final FrozenBatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final FranchiseUnitRepository unitRepository;
    private final TransactionTemplate requiresNewTx;

    public FrozenBatchService(
            FrozenBatchRepository batchRepository,
            ProductRepository productRepository,
            FranchiseUnitRepository unitRepository,
            PlatformTransactionManager transactionManager
    ) {
        this.batchRepository = batchRepository;
        this.productRepository = productRepository;
        this.unitRepository = unitRepository;
        this.requiresNewTx = new TransactionTemplate(transactionManager);
        this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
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
        LocalDate today = LocalDate.now();
        LocalDate limitDate = today.plusDays(days);
        return batchRepository.findExpiringUntil(today, limitDate).stream()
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
            if (batch.getStatus() != BatchStatus.VENCIDO) {
                markExpiredInNewTransaction(batch.getId());
            }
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

        FrozenBatch saved = batchRepository.save(batch);
        String destination = (request.destination() == null || request.destination().isBlank())
                ? "Não informado"
                : request.destination().trim();
        log.info(
                "[B2B-DESPACHO] Lote={} | Quantidade={} | Destino={} | SaldoRestante={} | Status={}",
                saved.getBatchCode(),
                request.quantity(),
                destination,
                saved.getAvailableQuantity(),
                saved.getStatus()
        );
        return FrozenBatchResponse.from(saved);
    }

    private void markExpiredInNewTransaction(Long batchId) {
        requiresNewTx.executeWithoutResult(status -> batchRepository.findById(batchId).ifPresent(b -> {
            b.setStatus(BatchStatus.VENCIDO);
            batchRepository.save(b);
            log.warn("[B2B-VALIDADE] Lote={} marcado como VENCIDO e bloqueado para despacho.", b.getBatchCode());
        }));
    }
}
