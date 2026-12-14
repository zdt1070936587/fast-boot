package com.fastboot.auth.application;

import cn.dev33.satoken.stp.StpUtil;
import com.fastboot.auth.infrastructure.SysUserEntity;
import com.fastboot.auth.infrastructure.SysUserMapper;
import com.fastboot.auth.interfaces.dto.LoginRequest;
import com.fastboot.auth.interfaces.dto.LoginResponse;
import com.fastboot.auth.interfaces.dto.MeResponse;
import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.TenantContext;
import com.fastboot.starter.tenant.TenantRoute;
import com.fastboot.starter.tenant.TenantRouteLookup;
import com.fastboot.starter.tenant.TenantSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final TenantRouteLookup lookup;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(TenantRouteLookup lookup, SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.lookup = lookup;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse login(LoginRequest request, String headerTenant) {
        if (headerTenant != null && !headerTenant.isBlank() && !headerTenant.equals(request.tenantCode())) {
            throw new BizException(400, "请求头租户与登录租户不一致");
        }
        TenantRoute route = lookup.requireByCode(request.tenantCode());
        TenantContext.set(route);
        SysUserEntity user = userMapper.findByUsername(request.username());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException(401, "账号或密码错误");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BizException(403, "账号已停用");
        }
        StpUtil.login(LoginIds.format(route.tenantId(), user.getId()));
        StpUtil.getSession().set(TenantSession.TENANT_CODE, route.code());
        StpUtil.getSession().set(TenantSession.PLATFORM_ADMIN, user.isPlatformAdmin());
        return new LoginResponse(
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                route.tenantId(),
                route.code(),
                route.mode().name());
    }

    public MeResponse me() {
        TenantRoute route = TenantContext.route();
        if (route == null) {
            throw new BizException(400, "缺少租户上下文");
        }
        long userId = LoginIds.userId(StpUtil.getLoginIdAsString());
        SysUserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        return new MeResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.isPlatformAdmin(),
                route.tenantId(),
                route.code(),
                route.mode().name(),
                route.schemaName());
    }
}
