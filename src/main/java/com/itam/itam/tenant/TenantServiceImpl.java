package com.itam.itam.tenant;

import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default tenant service implementation backed by JPA repositories. */
@Service
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

  private final TenantRepository tenantRepository;

  public TenantServiceImpl(TenantRepository tenantRepository) {
    this.tenantRepository = tenantRepository;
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
    Tenant tenant =
        new Tenant(request.name(), request.subdomain(), request.subscriptionId(), request.status());
    apply(tenant, request);
    return TenantResponse.from(tenantRepository.save(tenant));
  }

  @Override
  @Transactional
  /** Updates tenant/company profile fields after validating subdomain uniqueness. */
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
    return tenantRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
  }

  /** Enforces case-insensitive subdomain uniqueness. */
  private void ensureSubdomainAvailable(String subdomain, UUID currentTenantId) {
    boolean taken =
        currentTenantId == null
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
        request.description());
  }
}
