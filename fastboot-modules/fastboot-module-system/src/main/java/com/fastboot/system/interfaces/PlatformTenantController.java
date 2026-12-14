package com.fastboot.system.interfaces;

import com.fastboot.common.api.R;
import com.fastboot.system.application.PlatformGuard;
import com.fastboot.system.application.TenantProvisionService;
import com.fastboot.system.interfaces.dto.CreateTenantRequest;
import com.fastboot.system.interfaces.dto.TenantResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/platform/tenants")
public class PlatformTenantController {

    private final TenantProvisionService provisionService;

    public PlatformTenantController(TenantProvisionService provisionService) {
        this.provisionService = provisionService;
    }

    @PostMapping
    public R<TenantResponse> create(@Valid @RequestBody CreateTenantRequest request) {
        PlatformGuard.require();
        return R.ok(provisionService.open(request));
    }
}
