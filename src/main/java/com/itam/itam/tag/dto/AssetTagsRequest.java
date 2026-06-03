package com.itam.itam.tag.dto;

import java.util.List;
import java.util.UUID;

/** Request payload for assigning tags to an asset. */
public record AssetTagsRequest(List<UUID> tagIds) {}
