package com.example.liveapi.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Top-level OpenAPI metadata. Endpoint-level documentation lives next to the
 * controllers as {@code @Operation} / {@code @ApiResponse} annotations.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI liveApiOpenApi(@Value("${app.version:dev}") String version) {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"))
                .info(new Info()
                .title("liveapi")
                .version(version)
                .description("User management REST API backed by PostgreSQL.")
                .contact(new Contact().name("liveapi team"))
                .license(new License().name("Proprietary")));
    }
}
