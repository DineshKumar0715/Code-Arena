package com.dinesh.codearena.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger UI specification for CodeArena REST endpoints.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "CodeArena API",
                version = "1.0.0",
                description = "Coding Contest & ICPC-Style Leaderboard Engine",
                contact = @Contact(name = "Dinesh Kumar")
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}

