package com.example.liveapi.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** Representation of a user returned by the API. */
@Schema(name = "UserResponse")
public record UserResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Jane Doe") String name,
        @Schema(example = "jane.doe@example.com") String email,
        @Schema(example = "2026-11-19T17:50:29.889Z") Instant createdAt,
        @Schema(example = "2026-11-19T17:50:29.889Z") Instant updatedAt) {
}
