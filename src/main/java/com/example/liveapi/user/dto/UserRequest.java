package com.example.liveapi.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Payload accepted by create and update operations. */
@Schema(name = "UserRequest")
public record UserRequest(
        @NotBlank @Size(max = 100)
        @Schema(example = "Jane Doe", maxLength = 100)
        String name,

        @NotBlank @Email @Size(max = 255)
        @Schema(example = "jane.doe@example.com", maxLength = 255)
        String email) {
}
