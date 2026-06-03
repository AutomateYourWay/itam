package com.itam.itam.tag.dto;

import com.itam.itam.tag.Tag;
import java.time.Instant;
import java.util.UUID;

/** Response payload for an asset tag. */
public record TagResponse(
        UUID id, UUID tenantId, String name, String color, Instant createdAt, Instant updatedAt
) {

    public static TagResponse from(Tag tag) {
        return new TagResponse(
                tag.getId(),
                tag.getTenantId(),
                tag.getName(),
                tag.getColor(),
                tag.getCreatedAt(),
                tag.getUpdatedAt()
        );
    }
}
