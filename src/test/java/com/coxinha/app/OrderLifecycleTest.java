package com.coxinha.app;

import com.coxinha.app.model.OrderStatus;
import com.coxinha.app.model.User;
import com.coxinha.app.pattern.observer.KitchenNotificationListener;
import com.coxinha.app.pattern.observer.OrderAuditLogListener;
import com.coxinha.app.repository.UserRepository;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
class OrderLifecycleTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private KitchenNotificationListener kitchenNotificationListener;

    @Autowired
    private OrderAuditLogListener orderAuditLogListener;

    private User createFreshUser(BigDecimal creditLimit) {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(User.builder()
                .name("Cliente Ciclo " + unique)
                .email("ciclo-" + unique + "@coxinha.com")
                .password("secret")
                .userType("CUSTOMER")
                .phone("(61) 90000-1111")
                .creditLimit(creditLimit)
                .pendingBalance(BigDecimal.ZERO)
                .build());
    }

    private long createOrderAndReturnId(Long userId, String paymentMethod, long productId, int quantity) throws Exception {
        String payload = """
                {
                  "userId": %d,
                  "paymentMethod": "%s",
                  "items": [
                    { "productId": %d, "quantity": %d }
                  ]
                }
                """.formatted(userId, paymentMethod, productId, quantity);

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    @Test
    void shouldAdvanceOrderThroughFullLifecycleAndPublishStatusEvents() throws Exception {
        User user = createFreshUser(new BigDecimal("0.00"));
        long orderId = createOrderAndReturnId(user.getId(), "PIX", 1L, 2);

        int kitchenBefore = kitchenNotificationListener.getStatusNotifications().size();
        int auditBefore = orderAuditLogListener.getAuditTrail().size();

        // CONFIRMED -> PREPARING
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PREPARING" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREPARING"));

        // PREPARING -> OUT_FOR_DELIVERY
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "OUT_FOR_DELIVERY" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUT_FOR_DELIVERY"));

        // OUT_FOR_DELIVERY -> DELIVERED
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DELIVERED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        assertEquals(kitchenBefore + 3, kitchenNotificationListener.getStatusNotifications().size());
        assertEquals(auditBefore + 3, orderAuditLogListener.getAuditTrail().size());
        assertTrue(kitchenNotificationListener.getStatusNotifications().stream()
                .anyMatch(ev -> ev.orderId().equals(orderId)
                        && ev.previousStatus() == OrderStatus.OUT_FOR_DELIVERY
                        && ev.newStatus() == OrderStatus.DELIVERED));

        // Filtro GET /api/orders?status=DELIVERED deve incluir o pedido concluído
        mockMvc.perform(get("/api/orders").param("status", "DELIVERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status", everyItem(is("DELIVERED"))))
                .andExpect(jsonPath("$[*].id", hasItem((int) orderId)));

        // Estado terminal DELIVERED não pode ser cancelado
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CANCELLED" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Transição de status inválida")));
    }

    @Test
    void shouldRejectInvalidStatusTransitionAndInvalidQueryStatus() throws Exception {
        User user = createFreshUser(new BigDecimal("0.00"));
        long orderId = createOrderAndReturnId(user.getId(), "CASH", 2L, 1);

        // Pular direto CONFIRMED -> DELIVERED deve retornar 400
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DELIVERED" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("CONFIRMED -> DELIVERED")));

        // Status inválido na query string deve retornar 400 padronizado
        mockMvc.perform(get("/api/orders").param("status", "INEXISTENTE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldRefundPendingBalanceWhenCancellingCadernetaPenduraOrder() throws Exception {
        User user = createFreshUser(new BigDecimal("120.00"));
        // Produto 4 = 35.00 x 2 = 70.00 (frete grátis)
        long orderId = createOrderAndReturnId(user.getId(), "CADERNETA_PENDURA", 4L, 2);

        User afterCheckout = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(new BigDecimal("70.00"), afterCheckout.getPendingBalance());

        // Cancela o pedido enquanto ainda CONFIRMED -> saldo devedor estornado para 0.00
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "CANCELLED" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        User afterCancel = userRepository.findById(user.getId()).orElseThrow();
        assertEquals(new BigDecimal("0.00"), afterCancel.getPendingBalance());
    }
}
