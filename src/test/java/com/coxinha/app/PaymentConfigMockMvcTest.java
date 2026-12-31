package com.coxinha.app;

import com.coxinha.app.model.PaymentMethod;
import com.coxinha.app.model.User;
import com.coxinha.app.repository.PaymentMethodConfigRepository;
import com.coxinha.app.repository.UserRepository;
import com.coxinha.app.service.PaymentConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentConfigMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentConfigService paymentConfigService;

    @Autowired
    private PaymentMethodConfigRepository paymentMethodConfigRepository;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void restoreDefaultPaymentConfigs() {
        paymentConfigService.resetDefaults();
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }

    @Test
    void shouldListSeededPaymentConfigsPubliclyAndFilterByOnlyEnabled() throws Exception {
        // GET público retorna os 4 métodos na ordem determinística do enum com defaults
        mockMvc.perform(get("/api/payment-configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].method").value("PIX"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].discountPercent").value(5.0))
                .andExpect(jsonPath("$[0].feePercent").value(0.0))
                .andExpect(jsonPath("$[0].acceptedBrands", empty()))
                .andExpect(jsonPath("$[1].method").value("CREDIT_CARD"))
                .andExpect(jsonPath("$[1].feePercent").value(3.0))
                .andExpect(jsonPath("$[1].acceptedBrands", hasItems("Visa", "Mastercard", "Elo", "Amex", "VR")))
                .andExpect(jsonPath("$[2].method").value("CASH"))
                .andExpect(jsonPath("$[2].acceptedBrands", empty()))
                .andExpect(jsonPath("$[3].method").value("CADERNETA_PENDURA"));

        // Desativa CASH como ADMIN e verifica filtro ?onlyEnabled=true
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");
        mockMvc.perform(put("/api/payment-configs/CASH")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Dinheiro",
                                  "enabled": false,
                                  "discountPercent": 0.00,
                                  "feePercent": 0.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/payment-configs").param("onlyEnabled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].method", not(hasItem("CASH"))));
    }

    @Test
    void shouldEnforceRbacOnPutPaymentConfigs() throws Exception {
        String payload = """
                {
                  "displayName": "PIX Promo",
                  "enabled": true,
                  "discountPercent": 7.50,
                  "feePercent": 0.00,
                  "acceptedBrands": []
                }
                """;

        // Anônimo -> 401
        mockMvc.perform(put("/api/payment-configs/PIX")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // PDV, COZINHA e CUSTOMER -> 403
        for (String[] creds : new String[][]{
                {"pdv@coxinha.com", "pdv123"},
                {"cozinha@coxinha.com", "cozinha123"},
                {"cliente@coxinha.com", "123456"}
        }) {
            MockHttpSession session = login(creds[0], creds[1]);
            mockMvc.perform(put("/api/payment-configs/PIX")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }

        // ADMIN -> 200
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");
        mockMvc.perform(put("/api/payment-configs/PIX")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("PIX Promo"))
                .andExpect(jsonPath("$.discountPercent").value(7.5));
    }

    @Test
    void shouldApplyDynamicRatesBrandsAndCadernetaLimitValidationInRealCheckout() throws Exception {
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");

        // 1. Altera PIX para 10% de desconto
        mockMvc.perform(put("/api/payment-configs/PIX")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "PIX Turbo",
                                  "enabled": true,
                                  "discountPercent": 10.00,
                                  "feePercent": 0.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isOk());

        // Produto 4 (35.00) x 2 = 70.00 (frete grátis) -> 10% desconto = 7.00 -> total 63.00
        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 1,
                                  "paymentMethod": "PIX",
                                  "items": [ { "productId": 4, "quantity": 2 } ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discount").value(7.00))
                .andExpect(jsonPath("$.fee").value(0.00))
                .andExpect(jsonPath("$.total").value(63.00))
                .andExpect(jsonPath("$.paymentSummary", containsString("10%")));

        // 2. Altera CREDIT_CARD para 2.5% taxa e testa higiene de CSV/deduplicação em acceptedBrands
        mockMvc.perform(put("/api/payment-configs/CREDIT_CARD")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Cartão Maquininha",
                                  "enabled": true,
                                  "discountPercent": 0.00,
                                  "feePercent": 2.50,
                                  "acceptedBrands": [" Visa ", "visa, Elo", "   ", "VR ", "elo"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedBrands", contains("Visa", "Elo", "VR")));

        // Produto 4 (35.00) x 2 = 70.00 -> 2.5% taxa = 1.75 -> total 71.75
        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 1,
                                  "paymentMethod": "CREDIT_CARD",
                                  "items": [ { "productId": 4, "quantity": 2 } ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fee").value(1.75))
                .andExpect(jsonPath("$.total").value(71.75));

        // 3. Altera CADERNETA_PENDURA para 10% taxa e confirma que CreditLimitValidator usa o total dinâmico
        mockMvc.perform(put("/api/payment-configs/CADERNETA_PENDURA")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Caderneta de Pendura",
                                  "enabled": true,
                                  "discountPercent": 0.00,
                                  "feePercent": 10.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isOk());

        String unique = UUID.randomUUID().toString().substring(0, 8);
        User tightLimitUser = userRepository.save(User.builder()
                .name("Cliente Limite Dinamico " + unique)
                .email("din-" + unique + "@coxinha.com")
                .creditLimit(new BigDecimal("72.00"))
                .pendingBalance(BigDecimal.ZERO)
                .build());

        // 70.00 + 10% taxa = 77.00 > 72.00 -> deve bloquear na Chain (400)
        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": %d,
                                  "paymentMethod": "CADERNETA_PENDURA",
                                  "items": [ { "productId": 4, "quantity": 2 } ]
                                }
                                """.formatted(tightLimitUser.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Limite insuficiente")));
    }

    @Test
    void shouldBlockCheckoutWhenPaymentMethodIsDisabledBeforeCreditLimitCheck() throws Exception {
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");

        // Desativa CASH -> checkout com CASH retorna 400
        mockMvc.perform(put("/api/payment-configs/CASH")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Dinheiro",
                                  "enabled": false,
                                  "discountPercent": 0.00,
                                  "feePercent": 0.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 1,
                                  "paymentMethod": "CASH",
                                  "items": [ { "productId": 1, "quantity": 1 } ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("desativada")));

        // Desativa CADERNETA_PENDURA -> para Maria Silva (limite 0.00), erro deve ser "desativada" (antes do CreditLimitValidator!)
        mockMvc.perform(put("/api/payment-configs/CADERNETA_PENDURA")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Caderneta de Pendura",
                                  "enabled": false,
                                  "discountPercent": 0.00,
                                  "feePercent": 0.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 2,
                                  "paymentMethod": "CADERNETA_PENDURA",
                                  "items": [ { "productId": 1, "quantity": 1 } ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("desativada")));
    }

    @Test
    void shouldPreventLockoutSimultaneousDiscountFeeAndInvalidInputs() throws Exception {
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");

        // Desativar 3 formas funciona; tentar desativar a 4ª (última ativa) -> 400
        String disableBody = """
                {
                  "enabled": false,
                  "discountPercent": 0.00,
                  "feePercent": 0.00,
                  "acceptedBrands": []
                }
                """;
        mockMvc.perform(put("/api/payment-configs/CASH").session(adminSession).contentType(MediaType.APPLICATION_JSON).content(disableBody))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/payment-configs/CADERNETA_PENDURA").session(adminSession).contentType(MediaType.APPLICATION_JSON).content(disableBody))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/payment-configs/CREDIT_CARD").session(adminSession).contentType(MediaType.APPLICATION_JSON).content(disableBody))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/payment-configs/PIX").session(adminSession).contentType(MediaType.APPLICATION_JSON).content(disableBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Ao menos uma forma de pagamento")));

        // Desconto e taxa simultâneos -> 400
        mockMvc.perform(put("/api/payment-configs/PIX")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enabled": true,
                                  "discountPercent": 5.00,
                                  "feePercent": 2.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("simultaneamente")));

        // Percentuais fora da faixa 0..100 -> 400
        mockMvc.perform(put("/api/payment-configs/PIX")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enabled": true,
                                  "discountPercent": -1.00,
                                  "feePercent": 0.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/payment-configs/PIX")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enabled": true,
                                  "discountPercent": 0.00,
                                  "feePercent": 105.00,
                                  "acceptedBrands": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Bandeira > 40 caracteres -> 400
        mockMvc.perform(put("/api/payment-configs/CREDIT_CARD")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enabled": true,
                                  "discountPercent": 0.00,
                                  "feePercent": 3.00,
                                  "acceptedBrands": ["BandeiraComNomeExcessivamenteLongoQueUltrapassa40Chars"]
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldFallbackResilientlyToDefaultsWhenConfigRowIsMissing() throws Exception {
        paymentMethodConfigRepository.deleteById(PaymentMethod.CASH);

        mockMvc.perform(get("/api/payment-configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[2].method").value("CASH"))
                .andExpect(jsonPath("$[2].enabled").value(true));

        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");
        mockMvc.perform(post("/api/orders")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 1,
                                  "paymentMethod": "CASH",
                                  "items": [ { "productId": 1, "quantity": 1 } ]
                                }
                                """))
                .andExpect(status().isCreated());
    }
}
