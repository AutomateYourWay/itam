package com.itam.itam.agent.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Admin request to queue a command for an endpoint device. */
public record AdminCreateCommandRequest(@Valid @NotNull CommandPayloadDto command) {}
