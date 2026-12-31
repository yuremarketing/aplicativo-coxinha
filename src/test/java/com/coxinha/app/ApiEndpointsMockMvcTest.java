package com.coxinha.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class ApiEndpointsMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithAnonymousUser
    void shouldListAllAndOnlyActiveProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/api/products").param("onlyActive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].active", everyItem(is(true))));
    }

    @Test
    void shouldNotExposeUserPasswordInApiResponses() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("cliente@coxinha.com"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cliente Teste"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldValidateUserCreationAndHandleDuplicateEmailConflict() throws Exception {
        String invalidUserPayload = """
                {
                  "name": "",
                  "email": "email-invalido"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidUserPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        String duplicateEmailPayload = """
                {
                  "name": "Duplicado",
                  "email": "cliente@coxinha.com",
                  "password": "secret"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmailPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void shouldValidateProductCreationConstraints() throws Exception {
        String invalidProductPayload = """
                {
                  "name": "",
                  "price": -5.00
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidProductPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldCreatePixOrderWithDiscountAndFreeDelivery() throws Exception {
        String pixOrderPayload = """
                {
                  "userId": 1,
                  "paymentMethod": "PIX",
                  "items": [
                    { "productId": 4, "quantity": 2 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pixOrderPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.subtotal").value(70.00))
                .andExpect(jsonPath("$.deliveryFee").value(0.00))
                .andExpect(jsonPath("$.discount").value(3.50))
                .andExpect(jsonPath("$.fee").value(0.00))
                .andExpect(jsonPath("$.total").value(66.50));
    }

    @Test
    void shouldCreateCreditCardOrderWithDeliveryFeeAndCardFee() throws Exception {
        // Produto 2 (R$ 10.00) x 2 = R$ 20.00 + frete R$ 7.50 = R$ 27.50 -> 3% taxa = R$ 0.83 -> total R$ 28.33
        String creditCardPayload = """
                {
                  "userId": 1,
                  "paymentMethod": "CREDIT_CARD",
                  "items": [
                    { "productId": 2, "quantity": 2 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(creditCardPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.subtotal").value(20.00))
                .andExpect(jsonPath("$.deliveryFee").value(7.50))
                .andExpect(jsonPath("$.discount").value(0.00))
                .andExpect(jsonPath("$.fee").value(0.83))
                .andExpect(jsonPath("$.total").value(28.33));
    }

    @Test
    void shouldReturn400ForInactiveProductAndInvalidPaymentMethodEnum() throws Exception {
        String inactiveProductPayload = """
                {
                  "userId": 1,
                  "paymentMethod": "CASH",
                  "items": [
                    { "productId": 5, "quantity": 1 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactiveProductPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("indisponível")));

        String invalidEnumPayload = """
                {
                  "userId": 1,
                  "paymentMethod": "BOLETO",
                  "items": [
                    { "productId": 1, "quantity": 1 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidEnumPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("inválido")));
    }

    @Test
    void shouldReturn404ForUnknownUser() throws Exception {
        String unknownUserPayload = """
                {
                  "userId": 999,
                  "paymentMethod": "PIX",
                  "items": [
                    { "productId": 1, "quantity": 1 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownUserPayload))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
