package com.smartlocker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI smartLockerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Smart Locker Allocation Service API")
                        .description("""
                                REST API for managing smart locker units in a residential building.
                                Supports locker registration, slot management, package allocation
                                using best-fit algorithm, and resident pickup code validation.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Smart Locker Team")
                                .email("support@smartlocker.com"))
                        .license(new License()
                                .name("MIT")));
    }
}
