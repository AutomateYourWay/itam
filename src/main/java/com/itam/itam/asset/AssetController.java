package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/assets")
public class AssetController {

  private final AssetService assetService;

  public AssetController(AssetService assetService) {
    this.assetService = assetService;
  }

  @GetMapping
  public List<AssetResponse> list() {
    return assetService.list();
  }

  @GetMapping("/{id}")
  public AssetResponse get(@PathVariable UUID id) {
    return assetService.get(id);
  }

  @PostMapping
  public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
    AssetResponse response = assetService.create(request);
    return ResponseEntity.created(URI.create("/api/assets/" + response.id())).body(response);
  }

  @PutMapping("/{id}")
  public AssetResponse update(@PathVariable UUID id, @Valid @RequestBody AssetRequest request) {
    return assetService.update(id, request);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    assetService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
