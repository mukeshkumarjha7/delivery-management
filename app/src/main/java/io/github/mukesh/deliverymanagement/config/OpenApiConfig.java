package io.github.mukesh.deliverymanagement.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI deliveryManagementApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Delivery Management API")
                        .description("""
                                Fleet-based fuel delivery management system.

                                Authentication: include `X-User-Id` header on every request to /api/*.
                                Sign in at POST /signin to obtain your user ID.
                                Admin-only routes live under /api/admin/**.
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("Fleet Panda")))
                .servers(List.of(new Server().url("http://localhost:8080").description("Local")));
    }
}
