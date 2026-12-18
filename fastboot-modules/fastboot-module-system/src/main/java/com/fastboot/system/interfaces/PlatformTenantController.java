package com.fastboot.system.interfaces;

import com.fastboot.common.api.R;
import com.fastboot.system.application.PlatformGuard;
import com.fastboot.system.application.TenantAdminService;
import com.fastboot.system.application.TenantProvisionService;
import com.fastboot.system.interfaces.dto.CreateTenantRequest;
import com.fastboot.system.interfaces.dto.TenantProfile;
import com.fastboot.system.interfaces.dto.TenantResponse;
import com.fastboot.system.interfaces.dto.UpdateTenantRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/platform/tenants")
public class PlatformTenantController {

    private final TenantProvisionService provisionService;
    private final TenantAdminService adminService;

    public PlatformTenantController(TenantProvisionService provisionService, TenantAdminService adminService) {
        this.provisionService = provisionService;
        this.adminService = adminService;
    }

    /**
     * 开通租户。隔离方式在这里确定，之后不能改。
     *
     * @param request 编码、名称、隔离方式和初始管理员
     * @return 新租户
     */
    @PostMapping
    public R<TenantResponse> create(@Valid @RequestBody CreateTenantRequest request) {
        PlatformGuard.require();
        return R.ok(provisionService.open(request));
    }

    /**
     * 列出全部租户，供平台端配置。
     *
     * @return 租户档案
     */
    @GetMapping
    public R<List<TenantProfile>> list() {
        PlatformGuard.require();
        return R.ok(adminService.list());
    }

    /**
     * 修改名称和启停状态。
     *
     * @param code 租户编码
     * @param request 新名称和状态
     * @return 更新后的档案
     */
    @PutMapping("/{code}")
    public R<TenantProfile> update(@PathVariable String code, @Valid @RequestBody UpdateTenantRequest request) {
        PlatformGuard.require();
        return R.ok(adminService.update(code, request));
    }
}
