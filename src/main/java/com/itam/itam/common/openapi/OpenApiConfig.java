package com.itam.itam.common.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

/** Configures generated OpenAPI metadata and tenant header documentation. */
@Configuration
public class OpenApiConfig {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    /**
     * Defines API-level metadata shown in Swagger UI and exported OpenAPI specs.
     */
    @Bean
    OpenAPI itamOpenApi() {
        return new OpenAPI()
                .info(
                        new Info().title("ITAM SaaS API")
                                .description(
                                        "API-only backend for multi-tenant IT asset management."
                                ).version("0.0.1").contact(new Contact().name("ITAM API Team"))
                                .license(new License().name("Proprietary"))
                )
                .components(
                        new Components().addSecuritySchemes(
                                TENANT_HEADER,
                                new SecurityScheme().type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER).name(TENANT_HEADER)
                                        .description("Tenant UUID for tenant-scoped endpoints.")
                        )
                );
    }

    /** Adds the tenant header parameter to tenant-scoped controller operations. */
    @Bean
    OperationCustomizer tenantHeaderCustomizer() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            String packageName = handlerMethod.getBeanType().getPackageName();
            if (packageName.endsWith(".asset") || packageName.endsWith(".location")
                    || packageName.endsWith(".reservation") || packageName.endsWith(".user")) {
                operation.addParametersItem(
                        new Parameter().in("header").name(TENANT_HEADER).required(true)
                                .description("Tenant UUID returned by signup or the Tenants API.")
                                .schema(new StringSchema().format("uuid"))
                );
            }
            return operation;
        };
    }
}
