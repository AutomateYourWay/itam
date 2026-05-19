package com.itam.itam.common.tenant;

import java.util.Map;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Configuration;

/** Registers Hibernate tenant guardrails for every session factory. */
@Configuration
public class HibernateTenantConfig implements HibernatePropertiesCustomizer {

    private final TenantScopedHibernateInterceptor tenantScopedHibernateInterceptor;

    public HibernateTenantConfig(
            TenantScopedHibernateInterceptor tenantScopedHibernateInterceptor
    ) {
        this.tenantScopedHibernateInterceptor = tenantScopedHibernateInterceptor;
    }

    @Override
    public void customize(Map<String, Object> hibernateProperties) {
        hibernateProperties
                .put("hibernate.session_factory.interceptor", tenantScopedHibernateInterceptor);
    }
}
