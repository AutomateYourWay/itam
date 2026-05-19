package com.itam.itam.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class TenantSignupIntegrationTest {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void signupCreatesTenantAndFirstAdminUser() {
        String subdomain = "signup-" + UUID.randomUUID();
        TenantSignupResponse response = tenantService.signup(
                new TenantSignupRequest(
                        "Signup Company",
                        subdomain,
                        "owner@example.test",
                        "Ada",
                        "Admin",
                        "correct-horse-battery-staple",
                        "+491234567"
                )
        );

        Tenant tenant = tenantRepository.findById(response.tenant().id()).orElseThrow();
        TenantContext.setTenant(tenant);
        User user = userRepository.findById(response.user().id()).orElseThrow();

        assertThat(response.tenant().name()).isEqualTo("Signup Company");
        assertThat(response.tenant().subdomain()).isEqualTo(subdomain);
        assertThat(user.getTenantId()).isEqualTo(tenant.getId());
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getEmail()).isEqualTo("owner@example.test");
        assertThat(user.getPhoneNumber()).isEqualTo("+491234567");
        assertThat(passwordEncoder.matches("correct-horse-battery-staple", user.getPasswordHash()))
                .isTrue();
    }
}
