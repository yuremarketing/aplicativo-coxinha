package com.coxinha.app.service;

import com.coxinha.app.dto.PaymentConfigResponse;
import com.coxinha.app.dto.UpdatePaymentConfigRequest;
import com.coxinha.app.exception.BusinessException;
import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.PaymentMethodConfig;
import com.coxinha.app.repository.PaymentMethodConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Serviço de gestão amigável de formas de pagamento, taxas/descontos dinâmicos e bandeiras aceitas.
 */
@Service
public class PaymentConfigService {

    private static final Logger log = LoggerFactory.getLogger(PaymentConfigService.class);
    private static final int MAX_BRAND_LENGTH = 40;
    private static final int MAX_BRANDS_COLUMN_LENGTH = 500;

    private final PaymentMethodConfigRepository repository;

    public PaymentConfigService(PaymentMethodConfigRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void ensureDefaultsSeeded() {
        for (PaymentMethod method : PaymentMethod.values()) {
            if (!repository.existsById(method)) {
                repository.save(defaultConfigFor(method));
            }
        }
    }

    @Transactional
    public void resetDefaults() {
        for (PaymentMethod method : PaymentMethod.values()) {
            repository.save(defaultConfigFor(method));
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentConfigResponse> findAll(boolean onlyEnabled) {
        Map<PaymentMethod, PaymentMethodConfig> byMethod = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethodConfig config : repository.findAll()) {
            byMethod.put(config.getMethod(), config);
        }

        List<PaymentConfigResponse> result = new ArrayList<>();
        for (PaymentMethod method : PaymentMethod.values()) {
            PaymentMethodConfig config = byMethod.getOrDefault(method, defaultConfigFor(method));
            if (!onlyEnabled || config.isEnabled()) {
                result.add(PaymentConfigResponse.from(config));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public PaymentMethodConfig findEntityOrDefault(PaymentMethod method) {
        if (method == null) {
            throw new BusinessException("Forma de pagamento não informada.");
        }
        return repository.findById(method).orElseGet(() -> defaultConfigFor(method));
    }

    @Transactional
    public PaymentConfigResponse update(PaymentMethod method, UpdatePaymentConfigRequest request) {
        ensureDefaultsSeeded();

        BigDecimal discount = request.discountPercent().setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = request.feePercent().setScale(2, RoundingMode.HALF_UP);

        if (discount.compareTo(BigDecimal.ZERO) > 0 && fee.compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(
                    "Não é permitido configurar desconto e taxa simultaneamente na mesma forma de pagamento."
            );
        }

        PaymentMethodConfig current = repository.findById(method)
                .orElseGet(() -> defaultConfigFor(method));

        boolean nextEnabled = Boolean.TRUE.equals(request.enabled());
        if (!nextEnabled && current.isEnabled() && repository.countByEnabledTrue() <= 1) {
            throw new BusinessException(
                    "Ao menos uma forma de pagamento deve permanecer ativa para operação do caixa."
            );
        }

        if (request.displayName() != null && !request.displayName().isBlank()) {
            current.setDisplayName(request.displayName().trim());
        }
        current.setEnabled(nextEnabled);
        current.setDiscountPercent(discount);
        current.setFeePercent(fee);
        current.setAcceptedBrands(normalizeBrandsCsv(request.acceptedBrands()));
        current.setUpdatedAt(LocalDateTime.now());

        PaymentMethodConfig saved = repository.save(current);
        log.info(
                "[PAGAMENTO-CONFIG] Metodo={} | Ativo={} | Desconto={}% | Taxa={}% | Bandeiras={}",
                saved.getMethod(),
                saved.isEnabled(),
                saved.getDiscountPercent(),
                saved.getFeePercent(),
                saved.getAcceptedBrandsList()
        );
        return PaymentConfigResponse.from(saved);
    }

    public static PaymentMethodConfig defaultConfigFor(PaymentMethod method) {
        return switch (method) {
            case PIX -> PaymentMethodConfig.builder()
                    .method(PaymentMethod.PIX)
                    .displayName("PIX")
                    .enabled(true)
                    .discountPercent(new BigDecimal("5.00"))
                    .feePercent(new BigDecimal("0.00"))
                    .acceptedBrands("")
                    .updatedAt(LocalDateTime.now())
                    .build();
            case CREDIT_CARD -> PaymentMethodConfig.builder()
                    .method(PaymentMethod.CREDIT_CARD)
                    .displayName("Cartão de Crédito")
                    .enabled(true)
                    .discountPercent(new BigDecimal("0.00"))
                    .feePercent(new BigDecimal("3.00"))
                    .acceptedBrands("Visa,Mastercard,Elo,Amex,VR")
                    .updatedAt(LocalDateTime.now())
                    .build();
            case CASH -> PaymentMethodConfig.builder()
                    .method(PaymentMethod.CASH)
                    .displayName("Dinheiro")
                    .enabled(true)
                    .discountPercent(new BigDecimal("0.00"))
                    .feePercent(new BigDecimal("0.00"))
                    .acceptedBrands("")
                    .updatedAt(LocalDateTime.now())
                    .build();
            case CADERNETA_PENDURA -> PaymentMethodConfig.builder()
                    .method(PaymentMethod.CADERNETA_PENDURA)
                    .displayName("Caderneta de Pendura")
                    .enabled(true)
                    .discountPercent(new BigDecimal("0.00"))
                    .feePercent(new BigDecimal("0.00"))
                    .acceptedBrands("")
                    .updatedAt(LocalDateTime.now())
                    .build();
        };
    }

    private String normalizeBrandsCsv(List<String> rawBrands) {
        if (rawBrands == null || rawBrands.isEmpty()) {
            return "";
        }
        Map<String, String> deduplicated = new LinkedHashMap<>();
        for (String entry : rawBrands) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            for (String token : entry.split(",")) {
                String cleaned = token.trim();
                if (cleaned.isBlank()) {
                    continue;
                }
                if (cleaned.length() > MAX_BRAND_LENGTH) {
                    throw new BusinessException(
                            "Cada bandeira deve ter no máximo " + MAX_BRAND_LENGTH + " caracteres: '" + cleaned + "'."
                    );
                }
                deduplicated.putIfAbsent(cleaned.toLowerCase(Locale.ROOT), cleaned);
            }
        }
        if (deduplicated.isEmpty()) {
            return "";
        }
        String joined = String.join(",", deduplicated.values());
        if (joined.length() > MAX_BRANDS_COLUMN_LENGTH) {
            throw new BusinessException(
                    "Lista de bandeiras excede o limite máximo permitido (" + MAX_BRANDS_COLUMN_LENGTH + " caracteres)."
            );
        }
        return joined;
    }
}
