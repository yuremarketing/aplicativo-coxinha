package com.coxinha.app;

import com.coxinha.app.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductCatalogMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldFilterProductsByModality() throws Exception {
        mockMvc.perform(get("/api/products").param("modality", "CONGELADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[*].modality", everyItem(is("CONGELADO"))))
                .andExpect(jsonPath("$[*].unitQuantity", hasItems(25, 50)))
                .andExpect(jsonPath("$[*].allergens", everyItem(not(emptyOrNullString()))));

        mockMvc.perform(get("/api/products").param("modality", "COMBO_FESTA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$[*].modality", everyItem(is("COMBO_FESTA"))))
                .andExpect(jsonPath("$[*].unitQuantity", hasItems(12, 50, 100)));

        mockMvc.perform(get("/api/products").param("modality", "COMPLEMENTO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$[*].modality", everyItem(is("COMPLEMENTO"))));
    }

    @Test
    void shouldFilterProductsByCategoryCaseInsensitiveAndCombinedParams() throws Exception {
        mockMvc.perform(get("/api/products")
                        .param("onlyActive", "true")
                        .param("modality", "FRITO_NA_HORA")
                        .param("category", "  sabores do oriente  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$[*].active", everyItem(is(true))))
                .andExpect(jsonPath("$[*].modality", everyItem(is("FRITO_NA_HORA"))))
                .andExpect(jsonPath("$[*].category", everyItem(equalToIgnoringCase("Sabores do Oriente"))))
                .andExpect(jsonPath("$[*].name", hasItem(containsString("Korokke"))))
                .andExpect(jsonPath("$[*].name", hasItem(containsString("Falafel"))));

        // Categoria em branco deve ser ignorada (retornando todos os ativos da modalidade)
        mockMvc.perform(get("/api/products")
                        .param("onlyActive", "true")
                        .param("modality", "CONGELADO")
                        .param("category", "   "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$[*].modality", everyItem(is("CONGELADO"))));
    }

    @Test
    void shouldReturn400ForInvalidModalityQueryParam() throws Exception {
        mockMvc.perform(get("/api/products").param("modality", "ASSADO_INEXISTENTE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("modality")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldCreateProductWithHybridMetadataAndSupportLegacyPayloadDefaults() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        Long createdHybridId = null;
        Long createdLegacyId = null;

        try {
            String hybridPayload = """
                    {
                      "name": "Guotie Congelado %s",
                      "description": "Pacote com 25 unidades de guotie artesanal congelado",
                      "price": 39.90,
                      "category": "Sabores do Oriente",
                      "modality": "CONGELADO",
                      "unitQuantity": 25,
                      "unitWeightGrams": 30,
                      "allergens": "Glúten, Soja, Gergelim"
                    }
                    """.formatted(unique);

            MvcResult hybridResult = mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(hybridPayload))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.modality").value("CONGELADO"))
                    .andExpect(jsonPath("$.unitQuantity").value(25))
                    .andExpect(jsonPath("$.unitWeightGrams").value(30))
                    .andExpect(jsonPath("$.allergens").value("Glúten, Soja, Gergelim"))
                    .andExpect(jsonPath("$.active").value(true))
                    .andReturn();

            JsonNode hybridNode = objectMapper.readTree(hybridResult.getResponse().getContentAsString());
            createdHybridId = hybridNode.get("id").asLong();

            // Payload legado omitindo modality, unitQuantity e active
            String legacyPayload = """
                    {
                      "name": "Coxinha Legado %s",
                      "price": 9.00,
                      "category": "Tradicionais"
                    }
                    """.formatted(unique);

            MvcResult legacyResult = mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(legacyPayload))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.modality").value("FRITO_NA_HORA"))
                    .andExpect(jsonPath("$.unitQuantity").value(1))
                    .andExpect(jsonPath("$.active").value(true))
                    .andReturn();

            JsonNode legacyNode = objectMapper.readTree(legacyResult.getResponse().getContentAsString());
            createdLegacyId = legacyNode.get("id").asLong();
        } finally {
            if (createdHybridId != null) {
                productRepository.deleteById(createdHybridId);
            }
            if (createdLegacyId != null) {
                productRepository.deleteById(createdLegacyId);
            }
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectNonPositiveUnitQuantityOrWeight() throws Exception {
        String invalidQuantityPayload = """
                {
                  "name": "Pacote Inválido",
                  "price": 25.00,
                  "modality": "CONGELADO",
                  "unitQuantity": 0
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidQuantityPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        String invalidWeightPayload = """
                {
                  "name": "Salgado Peso Inválido",
                  "price": 10.00,
                  "unitWeightGrams": -10
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidWeightPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
