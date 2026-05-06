package com.itam.itam.asset;

import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import java.util.List;
import java.util.UUID;

public interface AssetService {

  List<AssetResponse> list();

  AssetResponse get(UUID id);

  AssetResponse create(AssetRequest request);

  AssetResponse update(UUID id, AssetRequest request);

  void delete(UUID id);
}
