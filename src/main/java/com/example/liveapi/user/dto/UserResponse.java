package com.example.liveapi.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Representation of a user returned by the API. */
@Schema(name = "UserResponse")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Jane Doe") String name,
        @Schema(example = "jane.doe@example.com") String email) {
}
