package com.coxinha.app;

import com.coxinha.app.model.BatchStatus;
import com.coxinha.app.model.FranchiseUnit;
import com.coxinha.app.model.FrozenBatch;
import com.coxinha.app.model.Product;
import com.coxinha.app.model.ProductModality;
import com.coxinha.app.repository.FranchiseUnitRepository;
import com.coxinha.app.repository.FrozenBatchRepository;
import com.coxinha.app.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class ScaleM4B2BFranchiseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private FranchiseUnitRepository unitRepository;

    @Autowired
    private FrozenBatchRepository batchRepository;

    @Test
    void shouldListAndCreateFranchiseUnits() throws Exception {
        mockMvc.perform(get("/api/units"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$[0].code").value("MATRIZ-BSB"));

        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String payload = """
                {
                  "code": "FRANQ-%s",
                  "name": "Franquia Taguatinga %s",
                  "unitType": "FRANQUIA",
                  "city": "Taguatinga",
                  "state": "DF"
                }
                """.formatted(suffix, suffix);

        mockMvc.perform(post("/api/units")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("FRANQ-" + suffix))
                .andExpect(jsonPath("$.unitType").value("FRANQUIA"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @WithAnonymousUser
    void shouldReturnNutritionLabelForFrozenProductAndRejectMissingLabel() throws Exception {
        Product frozen = productRepository.searchCatalog(true, ProductModality.CONGELADO, null).get(0);

        mockMvc.perform(get("/api/products/{id}/nutrition-label", frozen.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(frozen.getId()))
                .andExpect(jsonPath("$.energyKcal").isNumber())
                .andExpect(jsonPath("$.storageInstructions", containsString("-18")));

        // Produto #1 (Frito na Hora) não tem tabela nutricional B2B cadastrada -> 400
        mockMvc.perform(get("/api/products/1/nutrition-label"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("não possui tabela nutricional")));
    }

    @Test
    void shouldCreateDispatchAndExhaustFrozenBatchAndBlockNonFrozenProduct() throws Exception {
        Product frozen = productRepository.searchCatalog(true, ProductModality.CONGELADO, null).get(0);
        String code = "LOTE-TST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        LocalDate prod = LocalDate.now();
        LocalDate exp = LocalDate.now().plusDays(20);

        // 1. Rejeitar produto não congelado (ID 1)
        mockMvc.perform(post("/api/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "batchCode": "LOTE-INVALIDO-1",
                                  "productId": 1,
                                  "originUnitId": 1,
                                  "productionDate": "%s",
                                  "expirationDate": "%s",
                                  "initialQuantity": 50
                                }
                                """.formatted(prod, exp)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("CONGELADO")));

        // 2. Criar lote congelado válido (50 pacotes)
        MvcResult created = mockMvc.perform(post("/api/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "batchCode": "%s",
                                  "productId": %d,
                                  "originUnitId": 1,
                                  "productionDate": "%s",
                                  "expirationDate": "%s",
                                  "initialQuantity": 50,
                                  "storageTempCelsius": -18.0
                                }
                                """.formatted(code, frozen.getId(), prod, exp)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.batchCode").value(code))
                .andExpect(jsonPath("$.availableQuantity").value(50))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"))
                .andReturn();

        JsonNode json = objectMapper.readTree(created.getResponse().getContentAsString());
        long batchId = json.get("id").asLong();

        // 3. Aparece em /api/batches/expiring?days=30
        mockMvc.perform(get("/api/batches/expiring").param("days", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].batchCode", hasItem(code)));

        // 4. Despacho parcial (30 pacotes -> restam 20)
        mockMvc.perform(post("/api/batches/{id}/dispatch", batchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": 30, "destination": "Supermercado Central" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(20))
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));

        // 5. Despacho acima do saldo (25 > 20) -> 400
        mockMvc.perform(post("/api/batches/{id}/dispatch", batchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": 25 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("excede o saldo disponível")));

        // 6. Despacho final (20 -> 0 -> ESGOTADO)
        mockMvc.perform(post("/api/batches/{id}/dispatch", batchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": 20 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(0))
                .andExpect(jsonPath("$.status").value("ESGOTADO"));
    }

    @Test
    void shouldPersistExpiredStatusInNewTransactionAndExcludeFromExpiringQuery() throws Exception {
        Product frozen = productRepository.searchCatalog(true, ProductModality.CONGELADO, null).get(0);
        FranchiseUnit unit = unitRepository.findById(1L).orElseThrow();
        String code = "LOTE-VENC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        // Simula lote cadastrado anteriormente como DISPONIVEL cuja validade já passou
        FrozenBatch expired = batchRepository.save(FrozenBatch.builder()
                .batchCode(code)
                .product(frozen)
                .originUnit(unit)
                .productionDate(LocalDate.now().minusDays(40))
                .expirationDate(LocalDate.now().minusDays(1))
                .initialQuantity(30)
                .availableQuantity(30)
                .storageTempCelsius(new BigDecimal("-18.0"))
                .status(BatchStatus.DISPONIVEL)
                .build());

        // Não deve aparecer em /api/batches/expiring (já vencido)
        mockMvc.perform(get("/api/batches/expiring").param("days", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].batchCode", not(hasItem(code))));

        // Tentativa de despacho deve retornar 400 E persistir VENCIDO apesar da BusinessException
        mockMvc.perform(post("/api/batches/{id}/dispatch", expired.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": 5, "destination": "Mercado Teste" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("vencido")));

        FrozenBatch reloaded = batchRepository.findById(expired.getId()).orElseThrow();
        assertEquals(BatchStatus.VENCIDO, reloaded.getStatus());
    }

    @Test
    void shouldValidateUnitStateSizeAndUnitStatusPatchPayload() throws Exception {
        // UF inválida (>2 chars) deve retornar 400 Bad Request
        mockMvc.perform(post("/api/units")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "FRANQ-ERR",
                                  "name": "Unidade UF Inválida",
                                  "city": "Brasília",
                                  "state": "DFX"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // PATCH /api/units/1/status sem campo active deve retornar 400 Bad Request
        mockMvc.perform(patch("/api/units/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
