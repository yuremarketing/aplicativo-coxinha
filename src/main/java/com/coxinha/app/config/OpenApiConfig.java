package com.coxinha.app.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI coxinhaDeliveryOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Coxinha Delivery API — Design Patterns com Java & Spring")
                        .description("API REST de delivery de coxinhas construída para o desafio DIO de Design Patterns (GoF + Spring Framework): Singleton, Strategy, Chain of Responsibility e Facade.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Yure Mark")
                                .url("https://github.com/yuremarketing/aplicativo-coxinha")));
    }
}
