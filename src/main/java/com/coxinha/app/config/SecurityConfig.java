package com.coxinha.app.config;

import com.coxinha.app.security.JsonAccessDeniedHandler;
import com.coxinha.app.security.JsonAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            JsonAccessDeniedHandler accessDeniedHandler
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        // Assets estáticos do painel web e documentação OpenAPI / H2 dev
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/css/**",
                                "/js/**",
                                "/favicon.ico",
                                "/error",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/h2-console/**"
                        ).permitAll()

                        // Autenticação
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()

                        // Cardápio público e gestão administrativa de produtos
                        .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/products").hasRole("ADMIN")

                        // Pedidos e fila da cozinha
                        .requestMatchers(HttpMethod.GET, "/api/orders", "/api/orders/**").hasAnyRole("ADMIN", "PDV", "COZINHA")
                        .requestMatchers(HttpMethod.POST, "/api/orders").hasAnyRole("ADMIN", "PDV", "CUSTOMER")
                        .requestMatchers(HttpMethod.PATCH, "/api/orders/*/status").hasAnyRole("ADMIN", "PDV", "COZINHA")

                        // Clientes e Caderneta de Pendura
                        .requestMatchers(HttpMethod.GET, "/api/users", "/api/users/**").hasAnyRole("ADMIN", "PDV")
                        .requestMatchers(HttpMethod.POST, "/api/users").hasAnyRole("ADMIN", "PDV")
                        .requestMatchers(HttpMethod.PATCH, "/api/users/*/credit-limit").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/users/*/pendura/settle").hasAnyRole("ADMIN", "PDV")

                        // Lotes Congelados (B2B)
                        .requestMatchers(HttpMethod.GET, "/api/batches", "/api/batches/**").hasAnyRole("ADMIN", "PDV", "COZINHA")
                        .requestMatchers(HttpMethod.POST, "/api/batches", "/api/batches/*/dispatch").hasRole("ADMIN")

                        // Unidades & Franquias
                        .requestMatchers(HttpMethod.GET, "/api/units", "/api/units/**").hasAnyRole("ADMIN", "PDV")
                        .requestMatchers(HttpMethod.POST, "/api/units").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/units/*/status").hasRole("ADMIN")

                        // Dashboard Gerencial & Fechamento de Caixa do PDV
                        .requestMatchers(HttpMethod.GET, "/api/dashboard", "/api/dashboard/**").hasAnyRole("ADMIN", "PDV")

                        // Formas de Pagamento, Taxas/Descontos e Bandeiras
                        .requestMatchers(HttpMethod.GET, "/api/payment-configs", "/api/payment-configs/**").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/payment-configs/*").hasRole("ADMIN")

                        // Fail-closed por padrão
                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
