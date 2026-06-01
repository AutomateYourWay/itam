package com.itam.itam.software.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.itam.itam.software.SoftwareProduct;
import java.time.Instant;
import java.util.UUID;

/** Tenant software catalog product. */
public record SoftwareProductResponse(
        UUID id, String publisher, String name, String edition,
        @JsonProperty("created_at") Instant createdAt, @JsonProperty("updated_at") Instant updatedAt
) {

    public static SoftwareProductResponse from(final SoftwareProduct product) {
        return new SoftwareProductResponse(
                product.getId(),
                product.getPublisher(),
                product.getName(),
                product.getEdition(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
