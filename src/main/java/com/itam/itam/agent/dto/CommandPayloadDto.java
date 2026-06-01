package com.itam.itam.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Polymorphic command object understood by the Rust endpoint agent. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CommandPayloadDto(
        @NotBlank String type, String title, String body, String shell, String script
) {}
