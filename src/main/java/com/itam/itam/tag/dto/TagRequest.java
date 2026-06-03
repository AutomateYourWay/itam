package com.itam.itam.tag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request payload for creating or updating an asset tag. */
public record TagRequest(@NotBlank @Size(max = 100) String name, @Size(max = 20) String color) {}
