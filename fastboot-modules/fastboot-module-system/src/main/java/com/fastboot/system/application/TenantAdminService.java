package com.fastboot.system.application;

import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.PhysicalNames;
import com.fastboot.starter.tenant.TenantRouteLookup;
import com.fastboot.system.infrastructure.PlatformTenantRepository;
import com.fastboot.system.interfaces.dto.TenantProfile;
import com.fastboot.system.interfaces.dto.UpdateTenantRequest;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 平台侧的租户查询和配置。开通仍由 {@link TenantProvisionService} 负责，这里不改隔离方式。
 *
 * @author zhaodt
 * @date 2026-12-15
 */
@Service
public class TenantAdminService {

    private final PlatformTenantRepository repository;
    private final TenantRouteLookup routeLookup;

    /**
     * @param repository 控制面租户表
     * @param routeLookup 路由缓存，配置变更后要清掉
     */
    public TenantAdminService(PlatformTenantRepository repository, TenantRouteLookup routeLookup) {
        this.repository = repository;
        this.routeLookup = routeLookup;
    }

    /**
     * @return 全部租户，含已停用
     */
    public List<TenantProfile> list() {
        return repository.list();
    }

    /**
     * 修改名称和启停。默认租户不能停用。停用后该编码不能再登录。
     *
     * @param code 租户编码
     * @param request 新名称和状态
     * @return 更新后的档案
     */
    public TenantProfile update(String code, UpdateTenantRequest request) {
        if (code == null || !PhysicalNames.CODE.matcher(code).matches()) {
            throw new BizException(400, "租户编码不合法");
        }
        String status = request.status();
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BizException(400, "状态只能是启用或停用");
        }
        if ("default".equals(code) && "DISABLED".equals(status)) {
            throw new BizException(400, "默认租户不能停用");
        }
        TenantProfile current =
                repository.findByCode(code).orElseThrow(() -> new BizException(404, "租户不存在"));
        String name = request.name().trim();
        if (name.isEmpty()) {
            throw new BizException(400, "名称不能为空");
        }
        if (!repository.updateProfile(code, name, status)) {
            throw new BizException(404, "租户不存在");
        }
        routeLookup.evict(code);
        return new TenantProfile(
                current.id(),
                current.code(),
                name,
                current.mode(),
                current.schemaName(),
                current.datasourceKey(),
                status,
                current.createdAt());
    }
}
