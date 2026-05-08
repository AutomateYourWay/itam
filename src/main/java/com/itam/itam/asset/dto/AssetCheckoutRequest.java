package com.itam.itam.asset.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

/** Request payload for checking an asset out to a user for a time window. */
public record AssetCheckoutRequest(
    @NotNull UUID checkedOutToId, Instant checkoutFrom, Instant checkoutUntil) {}
