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
import com.itam.itam.software.dto.SoftwareSavingsProductResponse;
import com.itam.itam.software.dto.SoftwareSavingsSummaryResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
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

    private record DiscoveryRollup(
            String name, long installCount, long deviceCount, java.time.Instant lastDiscoveredAt,
            java.time.Instant lastUsedAt
    ) {

        DiscoveryRollup merge(final SoftwareInstallationSummary discovery) {
            return new DiscoveryRollup(
                    name,
                    installCount + nullSafe(discovery.getInstallCount()),
                    deviceCount + nullSafe(discovery.getDeviceCount()),
                    latest(lastDiscoveredAt, discovery.getLastDiscoveredAt()),
                    latest(lastUsedAt, discovery.getLastUsedAt())
            );
        }
    }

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
    @Transactional
    public SoftwareSavingsSummaryResponse savingsSummary() {
        final List<SoftwareCatalogItemResponse> products = catalogItems(
                TenantContext.requireTenantId()
        );
        final BigDecimal potentialSavings = products.stream()
                .map(SoftwareCatalogItemResponse::potentialSavingsAmount)
                .filter(value -> value != null).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        final long overLicensedProducts = products.stream()
                .filter(product -> product.overLicensedQuantity() > 0L).count();
        return new SoftwareSavingsSummaryResponse(
                potentialSavings,
                0L,
                overLicensedProducts,
                0L,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                savingsCurrency(products)
        );
    }

    @Override
    @Transactional
    public List<SoftwareSavingsProductResponse> savingsProducts() {
        return catalogItems(TenantContext.requireTenantId()).stream()
                .filter(
                        product -> product.overLicensedQuantity() > 0L
                                || product.potentialSavingsAmount().signum() > 0
                )
                .sorted(
                        Comparator.comparing(SoftwareCatalogItemResponse::potentialSavingsAmount)
                                .reversed()
                ).map(SoftwareSavingsProductResponse::from).toList();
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
        final Map<String, DiscoveryRollup> discoveriesByKey = rollupDiscoveries(discoveries);
        mergeDuplicateProducts(tenantId);
        reconcileDiscoveredCatalog(tenantId, discoveriesByKey);

        final List<SoftwareProduct> products = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId);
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
                                discoveriesByKey.get(canonicalKey(product)),
                                entitlementsByProductId.getOrDefault(product.getId(), List.of()),
                                activeQuantityByProductId.getOrDefault(product.getId(), 0L),
                                today
                        )
                ).sorted(Comparator.comparing(SoftwareCatalogItemResponse::productName)).toList();
    }

    private void reconcileDiscoveredCatalog(
            final UUID tenantId,
            final Map<String, DiscoveryRollup> discoveriesByKey
    ) {
        final Map<String, SoftwareProduct> existingByKey = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId).stream()
                .collect(Collectors.toMap(this::canonicalKey, Function.identity()));
        discoveriesByKey.entrySet().stream().filter(
                entry -> !existingByKey.containsKey(entry.getKey())
        ).map(entry -> new SoftwareProduct(null, entry.getValue().name(), null, entry.getKey()))
                .forEach(productRepository::save);
    }

    private SoftwareCatalogItemResponse catalogItem(
            final SoftwareProduct product,
            final DiscoveryRollup discovery,
            final List<SoftwareLicenseEntitlement> entitlements,
            final long entitledQuantity,
            final LocalDate today
    ) {
        final long discoveredInstalls = discovery == null ? 0L : discovery.installCount();
        final long installedDevices = discovery == null ? 0L : discovery.deviceCount();
        final LocalDate nextExpiryOn = entitlements.stream()
                .map(SoftwareLicenseEntitlement::getExpiresOn)
                .filter(expiresOn -> expiresOn != null && !expiresOn.isBefore(today))
                .min(LocalDate::compareTo).orElse(null);
        final boolean expiringSoon = expiresSoon(nextExpiryOn, today) || entitlements.stream()
                .anyMatch(entitlement -> renewalNoticeReached(entitlement, today));
        final List<SoftwareLicenseEntitlement> activeEntitlements = entitlements.stream()
                .filter(entitlement -> entitlementActive(entitlement, today)).toList();
        final BigDecimal unitCost = averageUnitCost(activeEntitlements);
        final String costCurrency = costCurrency(activeEntitlements);
        final long overLicensedQuantity = Math.max(entitledQuantity - installedDevices, 0L);
        final BigDecimal potentialSavings = unitCost
                .multiply(BigDecimal.valueOf(overLicensedQuantity))
                .setScale(2, RoundingMode.HALF_UP);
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
                unitCost,
                costCurrency,
                overLicensedQuantity,
                potentialSavings,
                recommendedAction(overLicensedQuantity, unitCost, expiringSoon),
                discovery == null ? null : discovery.lastDiscoveredAt(),
                discovery == null ? null : discovery.lastUsedAt()
        );
    }

    private boolean entitlementActive(
            final SoftwareLicenseEntitlement entitlement,
            final LocalDate today
    ) {
        return (entitlement.getStartsOn() == null || !entitlement.getStartsOn().isAfter(today))
                && (entitlement.getExpiresOn() == null
                        || !entitlement.getExpiresOn().isBefore(today));
    }

    private BigDecimal averageUnitCost(final List<SoftwareLicenseEntitlement> entitlements) {
        final BigDecimal totalCost = entitlements.stream()
                .map(SoftwareLicenseEntitlement::getCostAmount).filter(cost -> cost != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        final long totalQuantity = entitlements.stream()
                .filter(entitlement -> entitlement.getCostAmount() != null)
                .map(SoftwareLicenseEntitlement::getQuantity).filter(quantity -> quantity != null)
                .mapToLong(Integer::longValue).sum();
        if (totalCost.signum() == 0 || totalQuantity == 0L) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return totalCost.divide(BigDecimal.valueOf(totalQuantity), 2, RoundingMode.HALF_UP);
    }

    private String costCurrency(final List<SoftwareLicenseEntitlement> entitlements) {
        final List<String> currencies = entitlements.stream()
                .map(SoftwareLicenseEntitlement::getCostCurrency)
                .filter(currency -> currency != null && !currency.isBlank()).distinct().toList();
        if (currencies.isEmpty()) {
            return null;
        }
        return currencies.size() == 1 ? currencies.getFirst() : "MIXED";
    }

    private String savingsCurrency(final List<SoftwareCatalogItemResponse> products) {
        final List<String> currencies = products.stream()
                .map(SoftwareCatalogItemResponse::costCurrency)
                .filter(currency -> currency != null && !currency.isBlank()).distinct().toList();
        if (currencies.isEmpty()) {
            return null;
        }
        return currencies.size() == 1 ? currencies.getFirst() : "MIXED";
    }

    private String recommendedAction(
            final long overLicensedQuantity,
            final BigDecimal unitCost,
            final boolean expiringSoon
    ) {
        if (overLicensedQuantity > 0L && unitCost.signum() > 0 && expiringSoon) {
            return "Reduce renewal quantity";
        }
        if (overLicensedQuantity > 0L && unitCost.signum() > 0) {
            return "Review excess licenses";
        }
        if (overLicensedQuantity > 0L) {
            return "Add pricing to estimate savings";
        }
        return "Monitor usage";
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
        mergeDuplicateProducts(tenantId);
        if (request.productId() != null) {
            final SoftwareProduct product = requireProduct(tenantId, request.productId());
            product.update(request.publisher(), request.productName(), request.edition());
            return product;
        }
        final String normalizedKey = SoftwareProductNormalizer
                .normalizedKey(request.publisher(), request.productName(), request.edition());
        return productRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
                .filter(product -> canonicalKey(product).equals(normalizedKey)).findFirst()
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

    private void mergeDuplicateProducts(final UUID tenantId) {
        final Map<String, List<SoftwareProduct>> productsByCanonicalKey = productRepository
                .findAllByTenantIdOrderByNameAsc(tenantId).stream().collect(
                        Collectors.groupingBy(
                                this::canonicalKey,
                                LinkedHashMap::new,
                                Collectors.toList()
                        )
                );
        final List<SoftwareLicenseEntitlement> entitlements = entitlementRepository
                .findAllByTenantIdOrderByCreatedAtDesc(tenantId);
        for (final Map.Entry<String, List<SoftwareProduct>> entry : productsByCanonicalKey
                .entrySet()) {
            final List<SoftwareProduct> products = entry.getValue();
            if (products.isEmpty()) {
                continue;
            }
            final SoftwareProduct survivor = products.stream()
                    .filter(product -> product.getNormalizedKey().equals(entry.getKey()))
                    .findFirst().orElse(products.getFirst());
            products.stream().filter(product -> !product.getId().equals(survivor.getId()))
                    .forEach(duplicate -> {
                        entitlements.stream().filter(
                                entitlement -> entitlement.getProductId().equals(duplicate.getId())
                        ).forEach(entitlement -> moveEntitlement(entitlement, survivor.getId()));
                        productRepository.delete(duplicate);
                    });
            if (!survivor.getNormalizedKey().equals(entry.getKey())) {
                survivor.update(survivor.getPublisher(), survivor.getName(), survivor.getEdition());
            }
        }
    }

    private void moveEntitlement(
            final SoftwareLicenseEntitlement entitlement,
            final UUID productId
    ) {
        entitlement.update(
                productId,
                entitlement.getLicenseMetric(),
                entitlement.getQuantity(),
                entitlement.getContractNumber(),
                entitlement.getStartsOn(),
                entitlement.getExpiresOn(),
                entitlement.getRenewalNoticeOn(),
                entitlement.getCostAmount(),
                entitlement.getCostCurrency(),
                entitlement.getOwner(),
                entitlement.getNotes()
        );
    }

    private Map<String, DiscoveryRollup> rollupDiscoveries(
            final List<SoftwareInstallationSummary> discoveries
    ) {
        final Map<String, DiscoveryRollup> discoveriesByKey = new LinkedHashMap<>();
        discoveries.forEach(discovery -> {
            final String key = SoftwareProductNormalizer.discoveredKey(discovery.getName());
            discoveriesByKey.compute(
                    key,
                    (ignored, existing) -> existing == null
                            ? new DiscoveryRollup(
                                    discovery.getName(),
                                    nullSafe(discovery.getInstallCount()),
                                    nullSafe(discovery.getDeviceCount()),
                                    discovery.getLastDiscoveredAt(),
                                    discovery.getLastUsedAt()
                            )
                            : existing.merge(discovery)
            );
        });
        return discoveriesByKey;
    }

    private String canonicalKey(final SoftwareProduct product) {
        return SoftwareProductNormalizer
                .normalizedKey(product.getPublisher(), product.getName(), product.getEdition());
    }

    private static long nullSafe(final Long value) {
        return value == null ? 0L : value;
    }

    private static java.time.Instant latest(
            final java.time.Instant left,
            final java.time.Instant right
    ) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return left.isAfter(right) ? left : right;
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
