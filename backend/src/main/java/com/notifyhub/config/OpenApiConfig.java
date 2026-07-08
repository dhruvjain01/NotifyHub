package com.notifyhub.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("NotifyHub API")
                        .version("1.0")
                        .description("Multi-tenant email notification platform API. "
                                + "Platform APIs use API Key authentication (X-API-Key header). "
                                + "Admin APIs use JWT Bearer token authentication.")
                        .contact(new Contact()
                                .name("NotifyHub Team")))
                .components(new Components()
                        .addSecuritySchemes("ApiKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-API-Key")
                                .description("API Key for Platform APIs (/api/v1/**). "
                                        + "Passed via X-API-Key header."))
                        .addSecuritySchemes("BearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT Bearer token for Admin APIs (/api/admin/**). "
                                        + "Obtained via /api/admin/auth/login.")));
    }
}
