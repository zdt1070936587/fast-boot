package com.fastboot.auth.interfaces.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String tenantCode, @NotBlank String username, @NotBlank String password) {}
