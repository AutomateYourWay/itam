package com.itam.itam.tenant;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
import com.itam.itam.tenant.dto.TenantSignupRequest;
import com.itam.itam.tenant.dto.TenantSignupResponse;
import com.itam.itam.user.User;
import com.itam.itam.user.UserRepository;
import com.itam.itam.user.UserRole;
import com.itam.itam.user.UserStatus;
import com.itam.itam.user.dto.UserResponse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default tenant service implementation backed by JPA repositories. */
@Service
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TenantServiceImpl(
            TenantRepository tenantRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    /** Lists all tenants. */
    public List<TenantResponse> list() {
        return tenantRepository.findAll().stream().map(TenantResponse::from).toList();
    }

    @Override
    /** Returns a tenant by UUID or fails when it does not exist. */
    public TenantResponse get(UUID id) {
        return TenantResponse.from(findTenant(id));
    }

    @Override
    @Transactional
    /** Creates a tenant after validating subdomain uniqueness. */
    public TenantResponse create(TenantRequest request) {
        ensureSubdomainAvailable(request.subdomain(), null);
        Tenant tenant = new Tenant(
                request.name(),
                request.subdomain(),
                request.subscriptionId(),
                request.status()
        );
        apply(tenant, request);
        return TenantResponse.from(tenantRepository.save(tenant));
    }

    @Override
    @Transactional
    /** Creates a tenant and its first active admin user. */
    public TenantSignupResponse signup(TenantSignupRequest request) {
        ensureSubdomainAvailable(request.subdomain(), null);
        Tenant tenant = tenantRepository.saveAndFlush(
                new Tenant(request.companyName(), request.subdomain(), null, TenantStatus.ACTIVE)
        );

        Optional<Tenant> previousTenant = TenantContext.getTenant();
        try {
            TenantContext.setTenant(tenant);
            String passwordHash = passwordEncoder.encode(request.password());
            User user = new User(
                    request.firstName(),
                    request.lastName(),
                    request.email(),
                    UserRole.OWNER,
                    passwordHash,
                    UserStatus.ACTIVE
            );
            user.update(
                    request.firstName(),
                    request.lastName(),
                    null,
                    request.email(),
                    UserRole.OWNER,
                    null,
                    request.phone(),
                    passwordHash,
                    null,
                    null,
                    null,
                    null,
                    UserStatus.ACTIVE,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
            return new TenantSignupResponse(
                    TenantResponse.from(tenant),
                    UserResponse.from(userRepository.save(user))
            );
        } finally {
            previousTenant.ifPresentOrElse(TenantContext::setTenant, TenantContext::clear);
        }
    }

    @Override
    @Transactional
    /**
     * Updates tenant/company profile fields after validating subdomain uniqueness.
     */
    public TenantResponse update(UUID id, TenantRequest request) {
        Tenant tenant = findTenant(id);
        ensureSubdomainAvailable(request.subdomain(), id);
        apply(tenant, request);
        return TenantResponse.from(tenant);
    }

    @Override
    @Transactional
    /** Deletes an existing tenant. */
    public void delete(UUID id) {
        tenantRepository.delete(findTenant(id));
    }

    /** Loads a tenant or throws a consistent not-found exception. */
    private Tenant findTenant(UUID id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
    }

    /** Enforces case-insensitive subdomain uniqueness. */
    private void ensureSubdomainAvailable(String subdomain, UUID currentTenantId) {
        boolean taken = currentTenantId == null
                ? tenantRepository.existsBySubdomainIgnoreCase(subdomain)
                : tenantRepository.existsBySubdomainIgnoreCaseAndIdNot(subdomain, currentTenantId);
        if (taken) {
            throw new ConflictException("Tenant subdomain is already in use");
        }
    }

    /** Copies request fields into the tenant aggregate. */
    private void apply(Tenant tenant, TenantRequest request) {
        tenant.update(
                request.name(),
                request.subdomain(),
                request.overdueEscalationDays(),
                request.subscriptionId(),
                request.legalName(),
                request.registrationNumber(),
                request.email(),
                request.phoneNumber(),
                request.website(),
                request.city(),
                request.state(),
                request.zipcode(),
                request.country(),
                request.status(),
                request.description()
        );
    }
}
