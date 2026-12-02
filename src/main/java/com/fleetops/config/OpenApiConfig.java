package com.fleetops.config;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.eclipse.microprofile.openapi.annotations.security.SecuritySchemeType;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.info.Info;

/**
 * Supplies the OpenAPI document's info block (title/version/description).
 * Security scheme is declared once here and referenced implicitly by every
 * resource that requires a bearer JWT (enforced at runtime by the HTTP auth
 * policy in application.properties, not per-endpoint annotations).
 */
@SecurityScheme(securitySchemeName = "BearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@ApplicationScoped
public class OpenApiConfig {

    public static OpenAPI customize() {
        return OASFactory.createOpenAPI().info(
                OASFactory.createInfo()
                        .title("FleetOps API")
                        .version("1.0.0")
                        .description("Fleet operations management API: vehicles, drivers, trips, maintenance, fuel and analytics.")
        );
    }
}
