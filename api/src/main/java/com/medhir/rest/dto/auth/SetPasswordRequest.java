package com.medhir.rest.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SetPasswordRequest {
    @NotBlank(message = "New password must not be blank")
    private String newPassword;
}
