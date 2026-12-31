package com.coxinha.app;

import com.coxinha.app.model.User;
import com.coxinha.app.model.UserRole;
import com.coxinha.app.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuthMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession loginAndGetSession(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session, "Sessão HTTP deve ser criada e persistida após login válido");
        return session;
    }

    @Test
    void shouldStoreSeededAndCreatedUserPasswordsAsBcryptHashes() throws Exception {
        List<String> seededEmails = List.of(
                "cliente@coxinha.com",
                "maria@coxinha.com",
                "admin@coxinha.com",
                "pdv@coxinha.com",
                "cozinha@coxinha.com"
        );

        for (String email : seededEmails) {
            User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
            assertNotNull(user.getRole());
            assertNotNull(user.getPassword());
            assertTrue(
                    user.getPassword().startsWith("$2a$")
                            || user.getPassword().startsWith("$2b$")
                            || user.getPassword().startsWith("$2y$"),
                    "Senha seedada deve estar em hash BCrypt para " + email
            );
            assertEquals(60, user.getPassword().length());
        }

        assertTrue(passwordEncoder.matches("admin123", userRepository.findByEmailIgnoreCase("admin@coxinha.com").orElseThrow().getPassword()));
        assertTrue(passwordEncoder.matches("pdv123", userRepository.findByEmailIgnoreCase("pdv@coxinha.com").orElseThrow().getPassword()));
        assertTrue(passwordEncoder.matches("cozinha123", userRepository.findByEmailIgnoreCase("cozinha@coxinha.com").orElseThrow().getPassword()));

        MockHttpSession adminSession = loginAndGetSession("admin@coxinha.com", "admin123");
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String email = "bcrypt-" + unique + "@coxinha.com";
        String rawPassword = "SenhaForte!2026";

        mockMvc.perform(post("/api/users")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Usuário BCrypt %s",
                                  "email": "%s",
                                  "password": "%s",
                                  "role": "PDV"
                                }
                                """.formatted(unique, email, rawPassword)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PDV"))
                .andExpect(jsonPath("$.password").doesNotExist());

        User saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertNotEquals(rawPassword, saved.getPassword());
        assertTrue(passwordEncoder.matches(rawPassword, saved.getPassword()));
        assertEquals(UserRole.PDV, saved.getRole());
    }

    @Test
    void shouldReturn401ForAnonymousOnProtectedRoutesAndAllowPublicCatalog() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/batches"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/units"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Invasor", "price": 10.00 }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void shouldLoginMaintainSessionOnMeLogoutAndRejectInvalidCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "admin@coxinha.com", "password": "senha-errada" }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message", containsString("inválidos")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "naoexiste@coxinha.com", "password": "123" }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MockHttpSession session = loginAndGetSession("admin@coxinha.com", "admin123");

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@coxinha.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldEnforceRbacMatrixForAdminPdvCozinhaAndCustomer() throws Exception {
        MockHttpSession pdvSession = loginAndGetSession("pdv@coxinha.com", "pdv123");
        MockHttpSession cozinhaSession = loginAndGetSession("cozinha@coxinha.com", "cozinha123");
        MockHttpSession customerSession = loginAndGetSession("cliente@coxinha.com", "123456");
        MockHttpSession adminSession = loginAndGetSession("admin@coxinha.com", "admin123");

        // 1. PDV cria pedido no balcão (201) e consulta clientes (200)
        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 1,
                                  "paymentMethod": "PIX",
                                  "items": [ { "productId": 1, "quantity": 2 } ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/users").session(pdvSession))
                .andExpect(status().isOk());

        // PDV é bloqueado em rotas exclusivas de ADMIN (403)
        mockMvc.perform(patch("/api/users/1/credit-limit")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "creditLimit": 500.00 }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/products")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Produto Não Autorizado", "price": 12.00 }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/batches/1/dispatch")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "quantity": 1, "destination": "Teste" }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/units")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "PDV-FORB", "name": "Teste", "city": "Brasília", "state": "DF" }
                                """))
                .andExpect(status().isForbidden());

        // PDV não pode escalar privilégio criando usuário ADMIN (403)
        String escUnique = UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/api/users")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Tentativa Escalação",
                                  "email": "esc-%s@coxinha.com",
                                  "password": "123",
                                  "role": "ADMIN"
                                }
                                """.formatted(escUnique)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 2. COZINHA lê fila (200), lê lotes (200) e avança preparo (200), mas recebe 403 em users/orders POST/credit-limit/batches POST
        mockMvc.perform(get("/api/orders").session(cozinhaSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/batches").session(cozinhaSession))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/orders/{id}/status", orderId)
                        .session(cozinhaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PREPARING" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREPARING"));

        mockMvc.perform(get("/api/users").session(cozinhaSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/orders")
                        .session(cozinhaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userId": 1, "paymentMethod": "CASH", "items": [ { "productId": 1, "quantity": 1 } ] }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/users/1/credit-limit")
                        .session(cozinhaSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "creditLimit": 999.00 }
                                """))
                .andExpect(status().isForbidden());

        // 3. CUSTOMER cria pedido para a própria conta (ID 1 -> 201), mas recebe 403 ao tentar criar para outro usuário (ID 2 — anti-IDOR)
        mockMvc.perform(post("/api/orders")
                        .session(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userId": 1, "paymentMethod": "CASH", "items": [ { "productId": 1, "quantity": 1 } ] }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/orders")
                        .session(customerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "userId": 2, "paymentMethod": "CASH", "items": [ { "productId": 1, "quantity": 1 } ] }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users").session(customerSession))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/orders").session(customerSession))
                .andExpect(status().isForbidden());

        // 4. ADMIN tem acesso pleno
        mockMvc.perform(get("/api/users").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/units").session(adminSession))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/users/2/credit-limit")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "creditLimit": 0.00 }
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void shouldAllowQuickCustomerRegistrationWithoutPasswordAndRejectLoginWith401() throws Exception {
        MockHttpSession pdvSession = loginAndGetSession("pdv@coxinha.com", "pdv123");
        String unique = UUID.randomUUID().toString().substring(0, 8);
        String email = "balcao-sem-senha-" + unique + "@coxinha.com";

        MvcResult created = mockMvc.perform(post("/api/users")
                        .session(pdvSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Cliente Balcão %s",
                                  "email": "%s",
                                  "phone": "(61) 98888-0000",
                                  "creditLimit": 50.00
                                }
                                """.formatted(unique, email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        JsonNode node = objectMapper.readTree(created.getResponse().getContentAsString());
        User saved = userRepository.findById(node.get("id").asLong()).orElseThrow();
        assertNull(saved.getPassword(), "Cliente cadastrado rapidamente no balcão sem senha deve persistir password null");
        assertEquals(UserRole.CUSTOMER, saved.getRole());

        // Tentativa de login nessa conta sem senha deve retornar 401 (nunca 500/NPE)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "qualquer-senha" }
                                """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
