package com.example.liveapi.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Payload accepted by create and update operations. */
@Schema(name = "UserRequest")
public record UserRequest(
        @Schema(example = "Jane Doe") String name,
        @Schema(example = "jane.doe@example.com") String email) {
}
