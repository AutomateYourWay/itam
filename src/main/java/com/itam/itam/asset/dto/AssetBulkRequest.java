package com.itam.itam.asset.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Request payload for mass asset operations. */
public record AssetBulkRequest(
        List<UUID> assetIds, String operation, Map<String, Object> payload
) {}
