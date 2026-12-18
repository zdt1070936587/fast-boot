package com.fastboot.auth.interfaces;

import com.fastboot.auth.application.AuthService;
import com.fastboot.auth.interfaces.dto.EnterTenantRequest;
import com.fastboot.auth.interfaces.dto.LoginRequest;
import com.fastboot.auth.interfaces.dto.LoginResponse;
import com.fastboot.auth.interfaces.dto.MeResponse;
import com.fastboot.common.api.R;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    /**
     * 登录后如果绑定了多家租户，用这个接口选定要进入的一家。
     */
    @PostMapping("/enter")
    public R<LoginResponse> enter(@Valid @RequestBody EnterTenantRequest request) {
        return R.ok(authService.enter(request));
    }

    @GetMapping("/me")
    public R<MeResponse> me() {
        return R.ok(authService.me());
    }

    /**
     * 注销当前登录。
     */
    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout();
        return R.ok(null);
    }
}
