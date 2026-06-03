package com.itam.itam.tag;

import com.itam.itam.asset.Asset;
import com.itam.itam.asset.AssetRepository;
import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.audit.AuditAction;
import com.itam.itam.audit.AuditLogService;
import com.itam.itam.audit.AuditResourceType;
import com.itam.itam.common.error.ConflictException;
import com.itam.itam.common.error.ResourceNotFoundException;
import com.itam.itam.tag.dto.TagRequest;
import com.itam.itam.tag.dto.TagResponse;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Application service for tenant-scoped asset tags. */
@Service
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final AssetRepository assetRepository;
    private final AuditLogService auditLogService;

    public TagService(
            TagRepository tagRepository,
            AssetRepository assetRepository,
            AuditLogService auditLogService
    ) {
        this.tagRepository = tagRepository;
        this.assetRepository = assetRepository;
        this.auditLogService = auditLogService;
    }

    public List<TagResponse> list() {
        return tagRepository.findAllByOrderByNameAsc().stream().map(TagResponse::from).toList();
    }

    @Transactional
    public TagResponse create(TagRequest request) {
        ensureNameAvailable(request.name(), null);
        TagResponse response = TagResponse
                .from(tagRepository.save(new Tag(request.name().trim(), request.color())));
        auditLogService.log(
                AuditAction.CREATE,
                AuditResourceType.TAG,
                response.id(),
                response.name(),
                null,
                response
        );
        return response;
    }

    @Transactional
    public TagResponse update(UUID id, TagRequest request) {
        Tag tag = requireTag(id);
        TagResponse oldValues = TagResponse.from(tag);
        ensureNameAvailable(request.name(), id);
        tag.update(request.name().trim(), request.color());
        TagResponse response = TagResponse.from(tag);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.TAG,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    @Transactional
    public void delete(UUID id) {
        Tag tag = requireTag(id);
        TagResponse oldValues = TagResponse.from(tag);
        tagRepository.delete(tag);
        auditLogService.log(
                AuditAction.DELETE,
                AuditResourceType.TAG,
                oldValues.id(),
                oldValues.name(),
                oldValues,
                null
        );
    }

    @Transactional
    public AssetResponse addAssetTags(UUID assetId, List<UUID> tagIds) {
        Asset asset = requireAsset(assetId);
        AssetResponse oldValues = AssetResponse.from(asset);
        asset.addTags(resolveTags(tagIds));
        AssetResponse response = AssetResponse.from(asset);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    @Transactional
    public AssetResponse removeAssetTag(UUID assetId, UUID tagId) {
        Asset asset = requireAsset(assetId);
        AssetResponse oldValues = AssetResponse.from(asset);
        asset.removeTags(Set.of(requireTag(tagId)));
        AssetResponse response = AssetResponse.from(asset);
        auditLogService.log(
                AuditAction.UPDATE,
                AuditResourceType.ASSET,
                response.id(),
                response.name(),
                oldValues,
                response
        );
        return response;
    }

    private void ensureNameAvailable(String name, UUID currentTagId) {
        boolean taken = currentTagId == null
                ? tagRepository.existsByNameIgnoreCase(name)
                : tagRepository.existsByNameIgnoreCaseAndIdNot(name, currentTagId);
        if (taken) {
            throw new ConflictException("Tag name is already in use for this tenant");
        }
    }

    private Tag requireTag(UUID id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found: " + id));
    }

    private Asset requireAsset(UUID id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found: " + id));
    }

    private Set<Tag> resolveTags(List<UUID> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return Set.of();
        }
        List<Tag> tags = tagRepository.findAllByIdIn(tagIds);
        if (tags.size() != new java.util.HashSet<>(tagIds).size()) {
            throw new ResourceNotFoundException("One or more tags were not found");
        }
        return new LinkedHashSet<>(tags);
    }
}
