package com.fastboot.auth.interfaces;

import com.fastboot.auth.application.AuthService;
import com.fastboot.auth.interfaces.dto.LoginRequest;
import com.fastboot.auth.interfaces.dto.LoginResponse;
import com.fastboot.auth.interfaces.dto.MeResponse;
import com.fastboot.common.api.R;
import com.fastboot.starter.tenant.TenantHeaders;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(value = TenantHeaders.CODE, required = false) String tenantCode) {
        return R.ok(authService.login(request, tenantCode));
    }

    @GetMapping("/me")
    public R<MeResponse> me() {
        return R.ok(authService.me());
    }
}
