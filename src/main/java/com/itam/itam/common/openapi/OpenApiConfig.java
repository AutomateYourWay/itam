package com.itam.itam.common.openapi;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

/** Configures generated OpenAPI metadata and JWT bearer authentication docs. */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";
    private static final String AUTH_CONTROLLER = "com.itam.itam.auth.AuthController";
    private static final String TENANT_CONTROLLER = "com.itam.itam.tenant.TenantController";
    private static final String SIGN_IN_METHOD = "signIn";
    private static final String SIGNUP_METHOD = "signup";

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
                                BEARER_AUTH,
                                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")
                                        .bearerFormat("JWT").description(
                                                "JWT access token returned by /api/v1/auth/sign-in."
                                        )
                        )
                );
    }

    /** Marks protected operations as requiring a JWT bearer token. */
    @Bean
    OperationCustomizer bearerAuthCustomizer() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            if (!isPublicOperation(handlerMethod)) {
                operation.addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
            }
            return operation;
        };
    }

    private boolean isPublicOperation(final HandlerMethod handlerMethod) {
        final String controllerName = handlerMethod.getBeanType().getName();
        final String methodName = handlerMethod.getMethod().getName();
        final boolean isPublicAuthOperation = AUTH_CONTROLLER.equals(controllerName)
                && SIGN_IN_METHOD.equals(methodName);
        final boolean isTenantSignup = TENANT_CONTROLLER.equals(controllerName)
                && SIGNUP_METHOD.equals(methodName);
        return isPublicAuthOperation || isTenantSignup;
    }
}
