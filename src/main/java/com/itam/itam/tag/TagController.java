package com.itam.itam.tag;

import com.itam.itam.asset.dto.AssetResponse;
import com.itam.itam.common.response.ApiResponse;
import com.itam.itam.tag.dto.AssetTagsRequest;
import com.itam.itam.tag.dto.TagRequest;
import com.itam.itam.tag.dto.TagResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for tenant-scoped asset tags. */
@RestController
@RequestMapping("/v1")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping("/tags")
    public ApiResponse<List<TagResponse>> list() {
        return ApiResponse.success(tagService.list());
    }

    @PostMapping("/tags")
    public ResponseEntity<ApiResponse<TagResponse>> create(@Valid @RequestBody TagRequest request) {
        TagResponse response = tagService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/tags/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @PatchMapping("/tags/{id}")
    public ApiResponse<TagResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody TagRequest request
    ) {
        return ApiResponse.success(tagService.update(id, request));
    }

    @DeleteMapping("/tags/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        tagService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/assets/{assetId}/tags")
    public ApiResponse<AssetResponse> addAssetTags(
            @PathVariable UUID assetId,
            @RequestBody AssetTagsRequest request
    ) {
        return ApiResponse.success(tagService.addAssetTags(assetId, request.tagIds()));
    }

    @DeleteMapping("/assets/{assetId}/tags/{tagId}")
    public ApiResponse<AssetResponse> removeAssetTag(
            @PathVariable UUID assetId,
            @PathVariable UUID tagId
    ) {
        return ApiResponse.success(tagService.removeAssetTag(assetId, tagId));
    }
}
