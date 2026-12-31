package com.coxinha.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WebUiStaticAssetsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldServeOperationalWebUiAndStaticAssets() throws Exception {
        MvcResult indexResult = mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andReturn();
        String html = indexResult.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains("Coxinha Delivery — Painel Operacional"));
        assertTrue(html.contains("Caderneta de Pendura"));
        assertTrue(html.contains("id=\"form-login\""));
        assertTrue(html.contains("autocomplete=\"current-password\""));
        assertTrue(html.contains("id=\"tab-dashboard\""));
        assertTrue(html.contains("id=\"tab-payments\""));
        assertTrue(html.contains("id=\"panel-payments\""));
        assertTrue(html.contains("id=\"catalog-search\""));
        assertTrue(html.contains("id=\"print-receipt-area\""));
        assertTrue(html.contains("id=\"dialog-receipt\""));

        mockMvc.perform(get("/css/styles.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--accent")))
                .andExpect(content().string(containsString("@media print")));

        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/products")))
                .andExpect(content().string(containsString("/api/auth/login")))
                .andExpect(content().string(containsString("/api/dashboard/summary")))
                .andExpect(content().string(containsString("/api/payment-configs")));
    }
}
