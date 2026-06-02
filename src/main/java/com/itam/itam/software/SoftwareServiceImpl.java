package com.itam.itam.software;

import com.itam.itam.agent.SoftwareInstallationRepository;
import com.itam.itam.agent.SoftwareInstallationRepository.SoftwareInstallationSummary;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.common.error.BadRequestException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.common.tenant.TenantContext;
import com.itam.itam.software.SoftwareLicenseEntitlementRepository.SoftwareEntitlementQuantity;
import com.itam.itam.software.dto.SoftwareCatalogItemResponse;
import com.itam.itam.software.dto.SoftwareComplianceSummaryResponse;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementRequest;
import com.itam.itam.software.dto.SoftwareLicenseEntitlementResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default tenant-scoped software asset management service. */
@Service
@Transactional(readOnly = true)
public class SoftwareServiceImpl implements SoftwareService {

    private static final int EXPIRING_SOON_DAYS = 30;

    private final SoftwareProductRepository productRepository;
    private final SoftwareLicenseEntitlementRepository entitlementRepository;
    private final SoftwareInstallationRepository installationRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public SoftwareServiceImpl(
            final SoftwareProductRepository productRepository,
            final SoftwareLicenseEntitlementRepository entitlementRepository,
            final SoftwareInstallationRepository installationRepository,
            final AuditLogService auditLogService,
            final Clock clock
    ) {
        this.productRepository = productRepository;
        this.entitlementRepository = entitlementRepository;
        this.installationRepository = installationRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public List<SoftwareCatalogItemResponse> catalog() {
        return catalogItems(TenantContext.requireTenantId());
    }

    @Override
    @Transactional
    public SoftwareComplianceSummaryResponse complianceSummary() {
        final List<SoftwareCatalogItemResponse> products = catalogItems(
                TenantContext.requireTenantId()
        );
        final long compliantCount = countStatus(products, SoftwareComplianceStatus.COMPLIANT);
        final long underLicensedCount = countStatus(
                products,
                SoftwareComplianceStatus.UNDER_LICENSED
        );
        final long overLicensedCount = countStatus(
                products,
                SoftwareComplianceStatus.OVER_LICENSED
        );
        final long unlicensedCount = countStatus(products, SoftwareComplianceStatus.UNLICENSED);
        final long expiringSoonCount = products.stream()
                .filter(SoftwareCatalogItemResponse::expiringSoon).count();
        return new SoftwareComplianceSummaryResponse(
                products.size(),
                compliantCount,
                underLicensedCount,
                overLicensedCount,
                unlicensedCount,
                expiringSoonCount,
                products
        );
    }

    @Override
    public List<SoftwareLicenseEntitlementResponse> listEntitlements() {
        final UUID tenantId = TenantContext.requireTenantId();
        final Map<UUID, SoftwareProduct> productsById = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId).stream()
                .collect(Collectors.toMap(SoftwareProduct::getId, Function.identity()));
        return entitlementRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId).stream().map(
                entitlement -> SoftwareLicenseEntitlementResponse
                        .from(entitlement, requireProduct(productsById, entitlement.getProductId()))
        ).toList();
    }

    @Override
    public SoftwareLicenseEntitlementResponse getEntitlement(final UUID id) {
        final UUID tenantId = TenantContext.requireTenantId();
        final SoftwareLicenseEntitlement entitlement = requireEntitlement(tenantId, id);
        final SoftwareProduct product = requireProduct(tenantId, entitlement.getProductId());
        return SoftwareLicenseEntitlementResponse.from(entitlement, product);
    }

    @Override
    @Transactional
    public SoftwareLicenseEntitlementResponse createEntitlement(
            final SoftwareLicenseEntitlementRequest request
    ) {
        validateEntitlementWindow(request);
        final UUID tenantId = TenantContext.requireTenantId();
        final SoftwareProduct product = resolveProduct(tenantId, request);
        final SoftwareLicenseEntitlement entitlement = new SoftwareLicenseEntitlement(
                product.getId(),
                request.licenseMetric(),
                request.quantity()
        );
        apply(entitlement, product.getId(), request);
        final SoftwareLicenseEntitlementResponse response = SoftwareLicenseEntitlementResponse
                .from(entitlementRepository.save(entitlement), product);
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.LICENSE,
                response.id(),
                response.productName(),
                null,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public SoftwareLicenseEntitlementResponse updateEntitlement(
            final UUID id,
            final SoftwareLicenseEntitlementRequest request
    ) {
        validateEntitlementWindow(request);
        final UUID tenantId = TenantContext.requireTenantId();
        final SoftwareLicenseEntitlement entitlement = requireEntitlement(tenantId, id);
        final SoftwareProduct oldProduct = requireProduct(tenantId, entitlement.getProductId());
        final SoftwareLicenseEntitlementResponse oldValues = SoftwareLicenseEntitlementResponse
                .from(entitlement, oldProduct);
        final SoftwareProduct product = resolveProduct(tenantId, request);
        apply(entitlement, product.getId(), request);
        final SoftwareLicenseEntitlementResponse response = SoftwareLicenseEntitlementResponse
                .from(entitlement, product);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.LICENSE,
                response.id(),
                response.productName(),
                oldValues,
                response
        );
        return response;
    }

    @Override
    @Transactional
    public void deleteEntitlement(final UUID id) {
        final UUID tenantId = TenantContext.requireTenantId();
        final SoftwareLicenseEntitlement entitlement = requireEntitlement(tenantId, id);
        final SoftwareProduct product = requireProduct(tenantId, entitlement.getProductId());
        final SoftwareLicenseEntitlementResponse oldValues = SoftwareLicenseEntitlementResponse
                .from(entitlement, product);
        entitlementRepository.delete(entitlement);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.LICENSE,
                oldValues.id(),
                oldValues.productName(),
                oldValues,
                null
        );
    }

    private List<SoftwareCatalogItemResponse> catalogItems(final UUID tenantId) {
        final List<SoftwareInstallationSummary> discoveries = installationRepository
                .summarizeByTenantId(tenantId);
        reconcileDiscoveredCatalog(tenantId, discoveries);

        final List<SoftwareProduct> products = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId);
        final Map<String, SoftwareInstallationSummary> discoveriesByKey = discoveries.stream()
                .collect(
                        Collectors.toMap(
                                discovery -> SoftwareProductNormalizer
                                        .discoveredKey(discovery.getName()),
                                Function.identity(),
                                (left, right) -> left
                        )
                );
        final List<SoftwareLicenseEntitlement> entitlements = entitlementRepository
                .findAllByTenantIdOrderByCreatedAtDesc(tenantId);
        final Map<UUID, List<SoftwareLicenseEntitlement>> entitlementsByProductId = entitlements
                .stream().collect(Collectors.groupingBy(SoftwareLicenseEntitlement::getProductId));
        final LocalDate today = LocalDate.now(clock);
        final Map<UUID, Long> activeQuantityByProductId = entitlementRepository
                .summarizeActiveQuantityByTenantId(tenantId, today).stream().collect(
                        Collectors.toMap(
                                SoftwareEntitlementQuantity::getProductId,
                                SoftwareEntitlementQuantity::getQuantity
                        )
                );

        return products.stream()
                .map(
                        product -> catalogItem(
                                product,
                                discoveriesByKey.get(product.getNormalizedKey()),
                                entitlementsByProductId.getOrDefault(product.getId(), List.of()),
                                activeQuantityByProductId.getOrDefault(product.getId(), 0L),
                                today
                        )
                ).sorted(Comparator.comparing(SoftwareCatalogItemResponse::productName)).toList();
    }

    private void reconcileDiscoveredCatalog(
            final UUID tenantId,
            final List<SoftwareInstallationSummary> discoveries
    ) {
        final Map<String, SoftwareProduct> existingByKey = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId).stream()
                .collect(Collectors.toMap(SoftwareProduct::getNormalizedKey, Function.identity()));
        discoveries.stream().filter(
                discovery -> !existingByKey
                        .containsKey(SoftwareProductNormalizer.discoveredKey(discovery.getName()))
        ).map(
                discovery -> new SoftwareProduct(
                        null,
                        discovery.getName(),
                        null,
                        SoftwareProductNormalizer.discoveredKey(discovery.getName())
                )
        ).forEach(productRepository::save);
    }

    private SoftwareCatalogItemResponse catalogItem(
            final SoftwareProduct product,
            final SoftwareInstallationSummary discovery,
            final List<SoftwareLicenseEntitlement> entitlements,
            final long entitledQuantity,
            final LocalDate today
    ) {
        final long discoveredInstalls = discovery == null ? 0L : discovery.getInstallCount();
        final long installedDevices = discovery == null ? 0L : discovery.getDeviceCount();
        final LocalDate nextExpiryOn = entitlements.stream()
                .map(SoftwareLicenseEntitlement::getExpiresOn)
                .filter(expiresOn -> expiresOn != null && !expiresOn.isBefore(today))
                .min(LocalDate::compareTo).orElse(null);
        final boolean expiringSoon = expiresSoon(nextExpiryOn, today) || entitlements.stream()
                .anyMatch(entitlement -> renewalNoticeReached(entitlement, today));
        return new SoftwareCatalogItemResponse(
                product.getId(),
                product.getPublisher(),
                product.getName(),
                product.getEdition(),
                discoveredInstalls,
                installedDevices,
                entitledQuantity,
                entitlements.size(),
                status(discoveredInstalls, entitledQuantity),
                expiringSoon,
                nextExpiryOn,
                discovery == null ? null : discovery.getLastDiscoveredAt()
        );
    }

    private SoftwareComplianceStatus status(
            final long discoveredInstalls,
            final long entitledQuantity
    ) {
        if (discoveredInstalls > 0 && entitledQuantity == 0) {
            return SoftwareComplianceStatus.UNLICENSED;
        }
        if (discoveredInstalls > entitledQuantity) {
            return SoftwareComplianceStatus.UNDER_LICENSED;
        }
        if (discoveredInstalls < entitledQuantity) {
            return SoftwareComplianceStatus.OVER_LICENSED;
        }
        return SoftwareComplianceStatus.COMPLIANT;
    }

    private boolean expiresSoon(final LocalDate nextExpiryOn, final LocalDate today) {
        return nextExpiryOn != null && !nextExpiryOn.isAfter(today.plusDays(EXPIRING_SOON_DAYS));
    }

    private boolean renewalNoticeReached(
            final SoftwareLicenseEntitlement entitlement,
            final LocalDate today
    ) {
        return entitlement.getRenewalNoticeOn() != null
                && !entitlement.getRenewalNoticeOn().isAfter(today)
                && entitlement.getExpiresOn() != null
                && !entitlement.getExpiresOn().isBefore(today);
    }

    private long countStatus(
            final List<SoftwareCatalogItemResponse> products,
            final SoftwareComplianceStatus status
    ) {
        return products.stream().filter(product -> product.status() == status).count();
    }

    private SoftwareProduct resolveProduct(
            final UUID tenantId,
            final SoftwareLicenseEntitlementRequest request
    ) {
        if (request.productId() != null) {
            final SoftwareProduct product = requireProduct(tenantId, request.productId());
            product.update(request.publisher(), request.productName(), request.edition());
            return product;
        }
        final String normalizedKey = SoftwareProductNormalizer
                .normalizedKey(request.publisher(), request.productName(), request.edition());
        return productRepository.findByTenantIdAndNormalizedKey(tenantId, normalizedKey)
                .map(product -> {
                    product.update(request.publisher(), request.productName(), request.edition());
                    return product;
                }).orElseGet(
                        () -> productRepository.save(
                                new SoftwareProduct(
                                        request.publisher(),
                                        request.productName(),
                                        request.edition(),
                                        normalizedKey
                                )
                        )
                );
    }

    private void apply(
            final SoftwareLicenseEntitlement entitlement,
            final UUID productId,
            final SoftwareLicenseEntitlementRequest request
    ) {
        entitlement.update(
                productId,
                request.licenseMetric(),
                request.quantity(),
                request.contractNumber(),
                request.startsOn(),
                request.expiresOn(),
                request.renewalNoticeOn(),
                request.costAmount(),
                request.costCurrency() == null ? null : request.costCurrency().toUpperCase(),
                request.owner(),
                request.notes()
        );
    }

    private void validateEntitlementWindow(final SoftwareLicenseEntitlementRequest request) {
        if (request.startsOn() != null && request.expiresOn() != null
                && request.expiresOn().isBefore(request.startsOn())) {
            throw new BadRequestException("expires_on must be on or after starts_on");
        }
        if (request.renewalNoticeOn() != null && request.expiresOn() != null
                && request.renewalNoticeOn().isAfter(request.expiresOn())) {
            throw new BadRequestException("renewal_notice_on must be on or before expires_on");
        }
    }

    private SoftwareLicenseEntitlement requireEntitlement(final UUID tenantId, final UUID id) {
        return entitlementRepository.findByTenantIdAndId(tenantId, id).orElseThrow(
                () -> new ResourceNotFoundException("Software entitlement not found: " + id)
        );
    }

    private SoftwareProduct requireProduct(final UUID tenantId, final UUID id) {
        return productRepository.findByTenantIdAndId(tenantId, id).orElseThrow(
                () -> new ResourceNotFoundException("Software product not found: " + id)
        );
    }

    private SoftwareProduct requireProduct(
            final Map<UUID, SoftwareProduct> productsById,
            final UUID productId
    ) {
        final SoftwareProduct product = productsById.get(productId);
        if (product == null) {
            throw new ResourceNotFoundException("Software product not found: " + productId);
        }
        return product;
    }
}
