package com.coxinha.app;

import com.coxinha.app.model.User;
import com.coxinha.app.repository.OrderRepository;
import com.coxinha.app.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class CadernetaPenduraTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    private User createFreshUser(BigDecimal creditLimit, BigDecimal pendingBalance) {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(User.builder()
                .name("Cliente Pendura " + unique)
                .email("pendura-" + unique + "@coxinha.com")
                .password("secret")
                .userType("CUSTOMER")
                .phone("(61) 90000-0000")
                .creditLimit(creditLimit)
                .pendingBalance(pendingBalance)
                .build());
    }

    @Test
    void shouldApproveOrderOnCadernetaPenduraAndIncrementPendingBalance() throws Exception {
        User user = createFreshUser(new BigDecimal("100.00"), new BigDecimal("0.00"));

        // Produto 4 = Combo Festa (35.00) x 2 = 70.00 -> frete grátis -> total 70.00
        String payload = """
                {
                  "userId": %d,
                  "paymentMethod": "CADERNETA_PENDURA",
                  "items": [
                    { "productId": 4, "quantity": 2 }
                  ]
                }
                """.formatted(user.getId());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentMethod").value("CADERNETA_PENDURA"))
                .andExpect(jsonPath("$.subtotal").value(70.00))
                .andExpect(jsonPath("$.deliveryFee").value(0.00))
                .andExpect(jsonPath("$.total").value(70.00));

        mockMvc.perform(get("/api/users/{id}", user.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditLimit").value(100.00))
                .andExpect(jsonPath("$.pendingBalance").value(70.00))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldRejectOrderWhenCreditLimitIsInsufficientWithoutPersistingOrder() throws Exception {
        User user = createFreshUser(new BigDecimal("50.00"), new BigDecimal("30.00"));
        long ordersBefore = orderRepository.count();

        // Produto 2 = 10.00 x 2 = 20.00 + 7.50 frete = 27.50 -> 30.00 + 27.50 = 57.50 > 50.00
        String payload = """
                {
                  "userId": %d,
                  "paymentMethod": "CADERNETA_PENDURA",
                  "items": [
                    { "productId": 2, "quantity": 2 }
                  ]
                }
                """.formatted(user.getId());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Limite insuficiente")));

        assertEquals(ordersBefore, orderRepository.count());
        User reloaded = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(new BigDecimal("30.00"), reloaded.getPendingBalance());
    }

    @Test
    void shouldRejectOrderWhenUserHasNoCreditLimitEnabled() throws Exception {
        User user = createFreshUser(new BigDecimal("0.00"), new BigDecimal("0.00"));

        String payload = """
                {
                  "userId": %d,
                  "paymentMethod": "CADERNETA_PENDURA",
                  "items": [
                    { "productId": 1, "quantity": 1 }
                  ]
                }
                """.formatted(user.getId());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("não possui limite habilitado")));
    }

    @Test
    void shouldUpdateCreditLimitAndSettlePenduraPartiallyAndTotally() throws Exception {
        User user = createFreshUser(new BigDecimal("50.00"), new BigDecimal("40.00"));

        // 1. Aumentar limite via PATCH
        mockMvc.perform(patch("/api/users/{id}/credit-limit", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "creditLimit": 200.00 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditLimit").value(200.00))
                .andExpect(jsonPath("$.pendingBalance").value(40.00));

        // 2. Quitação parcial de R$ 15.00 -> saldo cai para R$ 25.00
        mockMvc.perform(post("/api/users/{id}/pendura/settle", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount": 15.00 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingBalance").value(25.00));

        // 3. Tentar quitar acima do saldo atual (R$ 30.00 > R$ 25.00) -> 400
        mockMvc.perform(post("/api/users/{id}/pendura/settle", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount": 30.00 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("excede o saldo devedor atual")));

        // 4. Quitação total do saldo restante (R$ 25.00) -> saldo zera
        mockMvc.perform(post("/api/users/{id}/pendura/settle", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount": 25.00 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingBalance").value(0.00));

        // 5. Tentar quitar quando saldo já está zerado -> 400
        mockMvc.perform(post("/api/users/{id}/pendura/settle", user.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "amount": 5.00 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("não possui saldo pendente")));
    }

    @Test
    void shouldIgnoreInjectedPendingBalanceAndNormalizeNullCreditLimitOnCreateUser() throws Exception {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String payload = """
                {
                  "name": "Novo Cliente %s",
                  "email": "novo-%s@coxinha.com",
                  "password": "123",
                  "pendingBalance": 999.99
                }
                """.formatted(unique, unique);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.creditLimit").value(0.00))
                .andExpect(jsonPath("$.pendingBalance").value(0.00))
                .andExpect(jsonPath("$.password").doesNotExist());
    }
}
