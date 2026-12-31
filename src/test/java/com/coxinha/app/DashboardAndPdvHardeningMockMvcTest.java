package com.coxinha.app;

import com.coxinha.app.model.*;
import com.coxinha.app.repository.OrderRepository;
import com.coxinha.app.repository.ProductRepository;
import com.coxinha.app.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DashboardAndPdvHardeningMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldEnforceRbacOnDashboardSummary() throws Exception {
        // 1. Anônimo -> 401
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. COZINHA -> 403
        MockHttpSession cozinhaSession = login("cozinha@coxinha.com", "cozinha123");
        mockMvc.perform(get("/api/dashboard/summary").session(cozinhaSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 3. CUSTOMER -> 403
        MockHttpSession customerSession = login("cliente@coxinha.com", "123456");
        mockMvc.perform(get("/api/dashboard/summary").session(customerSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 4. PDV -> 200 OK (necessário para o Fechamento de Caixa do Dia)
        MockHttpSession pdvSession = login("pdv@coxinha.com", "pdv123");
        mockMvc.perform(get("/api/dashboard/summary").session(pdvSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentBreakdown", hasSize(4)))
                .andExpect(jsonPath("$.todayPaymentBreakdown", hasSize(4)));

        // 5. ADMIN -> 200 OK
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");
        mockMvc.perform(get("/api/dashboard/summary").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiringBatchesCount", greaterThanOrEqualTo(0)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectNegativeExpiringDaysWith400() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary").param("expiringDays", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @Transactional
    @WithMockUser(roles = "ADMIN")
    void shouldCalculateKpisTodayBreakdownAndDeterministicAbcParetoExcludingCancelledOrders() throws Exception {
        // Isola o cenário limpando pedidos anteriores dentro da transação de rollback do teste
        orderRepository.deleteAll();

        User customer = userRepository.findById(1L).orElseThrow();

        // Cria 4 produtos dedicados para testar Pareto exato: 50% (A), 30% (A), 15% (B), 5% (C)
        Product prodA1 = saveTestProduct("Salgado Pareto A1", new BigDecimal("50.00"));
        Product prodA2 = saveTestProduct("Salgado Pareto A2", new BigDecimal("30.00"));
        Product prodB = saveTestProduct("Salgado Pareto B", new BigDecimal("15.00"));
        Product prodC = saveTestProduct("Salgado Pareto C", new BigDecimal("5.00"));

        // Pedido 1 (HOJE, PIX, CONFIRMED): A1 (50) + B (15) -> total 61.75
        Order todayPix = Order.builder()
                .user(customer)
                .paymentMethod(PaymentMethod.PIX)
                .status(OrderStatus.CONFIRMED)
                .subtotal(new BigDecimal("65.00"))
                .deliveryFee(BigDecimal.ZERO.setScale(2))
                .discount(new BigDecimal("3.25"))
                .fee(BigDecimal.ZERO.setScale(2))
                .total(new BigDecimal("61.75"))
                .createdAt(LocalDateTime.now())
                .build();
        todayPix.addItem(OrderItem.builder().product(prodA1).quantity(1).unitPrice(new BigDecimal("50.00")).build());
        todayPix.addItem(OrderItem.builder().product(prodB).quantity(1).unitPrice(new BigDecimal("15.00")).build());
        orderRepository.save(todayPix);

        // Pedido 2 (ONTEM, CASH, DELIVERED): A2 (30) + C (5) -> total 42.50 (não entra em todayRevenue, nem na fila ativa)
        Order yesterdayCash = Order.builder()
                .user(customer)
                .paymentMethod(PaymentMethod.CASH)
                .status(OrderStatus.DELIVERED)
                .subtotal(new BigDecimal("35.00"))
                .deliveryFee(new BigDecimal("7.50"))
                .discount(BigDecimal.ZERO.setScale(2))
                .fee(BigDecimal.ZERO.setScale(2))
                .total(new BigDecimal("42.50"))
                .createdAt(LocalDateTime.now().minusDays(1))
                .build();
        yesterdayCash.addItem(OrderItem.builder().product(prodA2).quantity(1).unitPrice(new BigDecimal("30.00")).build());
        yesterdayCash.addItem(OrderItem.builder().product(prodC).quantity(1).unitPrice(new BigDecimal("5.00")).build());
        orderRepository.save(yesterdayCash);

        // Pedido 3 (HOJE, CREDIT_CARD, CANCELLED): deve ser excluído do faturamento, ticket médio e Curva ABC
        Order cancelledOrder = Order.builder()
                .user(customer)
                .paymentMethod(PaymentMethod.CREDIT_CARD)
                .status(OrderStatus.CANCELLED)
                .subtotal(new BigDecimal("200.00"))
                .deliveryFee(BigDecimal.ZERO.setScale(2))
                .discount(BigDecimal.ZERO.setScale(2))
                .fee(new BigDecimal("6.00"))
                .total(new BigDecimal("206.00"))
                .createdAt(LocalDateTime.now())
                .build();
        cancelledOrder.addItem(OrderItem.builder().product(prodC).quantity(40).unitPrice(new BigDecimal("5.00")).build());
        orderRepository.save(cancelledOrder);

        MvcResult res = mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validOrdersCount").value(2))
                .andExpect(jsonPath("$.todayOrdersCount").value(1))
                .andExpect(jsonPath("$.cancelledOrdersCount").value(1))
                .andExpect(jsonPath("$.activeKitchenOrdersCount").value(1))
                .andExpect(jsonPath("$.totalRevenue").value(104.25))
                .andExpect(jsonPath("$.todayRevenue").value(61.75))
                .andExpect(jsonPath("$.averageTicket").value(52.13))
                .andExpect(jsonPath("$.abcCurve", hasSize(4)))
                .andReturn();

        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        JsonNode abc = root.get("abcCurve");

        assertEquals("Salgado Pareto A1", abc.get(0).get("productName").asText());
        assertEquals("A", abc.get(0).get("classification").asText());
        assertEquals(0, new BigDecimal("50.00").compareTo(new BigDecimal(abc.get(0).get("revenueSharePercent").asText())));

        assertEquals("Salgado Pareto A2", abc.get(1).get("productName").asText());
        assertEquals("A", abc.get(1).get("classification").asText());
        assertEquals(0, new BigDecimal("80.00").compareTo(new BigDecimal(abc.get(1).get("cumulativeSharePercent").asText())));

        assertEquals("Salgado Pareto B", abc.get(2).get("productName").asText());
        assertEquals("B", abc.get(2).get("classification").asText());
        assertEquals(0, new BigDecimal("95.00").compareTo(new BigDecimal(abc.get(2).get("cumulativeSharePercent").asText())));

        assertEquals("Salgado Pareto C", abc.get(3).get("productName").asText());
        assertEquals("C", abc.get(3).get("classification").asText());
        assertEquals(0, new BigDecimal("100.00").compareTo(new BigDecimal(abc.get(3).get("cumulativeSharePercent").asText())));

        // Valida todayPaymentBreakdown: apenas PIX hoje (61.75), CASH hoje = 0.00
        for (JsonNode item : root.get("todayPaymentBreakdown")) {
            String method = item.get("method").asText();
            BigDecimal amount = new BigDecimal(item.get("totalAmount").asText());
            if ("PIX".equals(method)) {
                assertEquals(0, new BigDecimal("61.75").compareTo(amount));
            } else {
                assertEquals(0, BigDecimal.ZERO.compareTo(amount));
            }
        }
    }

    @Test
    void shouldForbidPdvFromSettingPositiveInitialCreditLimitWhileAllowingAdmin() throws Exception {
        MockHttpSession pdvSession = login("pdv@coxinha.com", "pdv123");
        MockHttpSession adminSession = login("admin@coxinha.com", "admin123");
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // PDV tentando creditLimit > 0 -> 403 Forbidden
        mockMvc.perform(post("/api/users")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Tentativa Limite PDV",
                                  "email": "pdv-limit-%s@coxinha.com",
                                  "creditLimit": 300.00
                                }
                                """.formatted(suffix)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // ADMIN definindo creditLimit > 0 -> 201 Created
        mockMvc.perform(post("/api/users")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Cliente Vip Admin",
                                  "email": "admin-limit-%s@coxinha.com",
                                  "creditLimit": 300.00
                                }
                                """.formatted(suffix)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.creditLimit").value(300.0));
    }

    private Product saveTestProduct(String name, BigDecimal price) {
        return productRepository.save(Product.builder()
                .name(name)
                .description("Item de teste Curva ABC")
                .price(price)
                .category("Teste ABC")
                .modality(ProductModality.FRITO_NA_HORA)
                .active(true)
                .build());
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);
        return session;
    }
}
