package com.fastboot.auth.application;

import cn.dev33.satoken.stp.StpUtil;
import com.fastboot.auth.application.AccountRegistry.Account;
import com.fastboot.auth.application.AccountRegistry.BoundTenant;
import com.fastboot.auth.infrastructure.SysUserEntity;
import com.fastboot.auth.infrastructure.SysUserMapper;
import com.fastboot.auth.interfaces.dto.EnterTenantRequest;
import com.fastboot.auth.interfaces.dto.LoginRequest;
import com.fastboot.auth.interfaces.dto.LoginResponse;
import com.fastboot.auth.interfaces.dto.MeResponse;
import com.fastboot.auth.interfaces.dto.TenantChoice;
import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.TenantContext;
import com.fastboot.starter.tenant.TenantRoute;
import com.fastboot.starter.tenant.TenantRouteLookup;
import com.fastboot.starter.tenant.TenantSession;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final String CHOOSE_PREFIX = "fb:auth:choose:";

    private final TenantRouteLookup lookup;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AccountRegistry accounts;
    private final RedissonClient redisson;

    public AuthService(
            TenantRouteLookup lookup,
            SysUserMapper userMapper,
            PasswordEncoder passwordEncoder,
            AccountRegistry accounts,
            RedissonClient redisson) {
        this.lookup = lookup;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.accounts = accounts;
        this.redisson = redisson;
    }

    /**
     * 先验证这个人，再看他绑定了几家可用租户。只有一家时直接进入，多家时返回选择列表。
     *
     * @param request 邮箱、手机号或账号，以及密码
     * @return 已进入的会话，或待选择的租户
     */
    public LoginResponse login(LoginRequest request) {
        Account account =
                accounts
                        .findByLogin(request.account())
                        .orElseThrow(() -> new BizException(401, "账号或密码错误"));
        if (!passwordEncoder.matches(request.password(), account.passwordHash())) {
            throw new BizException(401, "账号或密码错误");
        }
        if (!"ENABLED".equals(account.status())) {
            throw new BizException(403, "账号已停用");
        }
        List<BoundTenant> tenants = accounts.listEnabled(account.id());
        if (tenants.isEmpty()) {
            throw new BizException(403, "没有可进入的租户");
        }
        if (tenants.size() == 1) {
            return enter(tenants.getFirst());
        }
        String chooseToken = UUID.randomUUID().toString();
        redisson
                .getBucket(CHOOSE_PREFIX + chooseToken, StringCodec.INSTANCE)
                .set(Long.toString(account.id()), 5, TimeUnit.MINUTES);
        return new LoginResponse(
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                chooseToken,
                tenants.stream().map(tenant -> new TenantChoice(tenant.code(), tenant.name(), tenant.mode())).toList());
    }

    /**
     * 用选择凭证进入其中一家租户。凭证在进入成功后失效。
     *
     * @param request 选择凭证和租户编码
     * @return 已进入的会话
     */
    public LoginResponse enter(EnterTenantRequest request) {
        RBucket<String> bucket = redisson.getBucket(CHOOSE_PREFIX + request.chooseToken(), StringCodec.INSTANCE);
        String accountId = bucket.get();
        if (accountId == null || accountId.isBlank()) {
            throw new BizException(401, "请重新登录");
        }
        BoundTenant tenant =
                accounts.listEnabled(Long.parseLong(accountId)).stream()
                        .filter(item -> item.code().equals(request.tenantCode()))
                        .findFirst()
                        .orElseThrow(() -> new BizException(403, "没有绑定这个租户"));
        LoginResponse response = enter(tenant);
        bucket.delete();
        return response;
    }

    /**
     * 注销当前令牌。
     */
    public void logout() {
        StpUtil.logout();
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

    private LoginResponse enter(BoundTenant tenant) {
        TenantRoute route = lookup.requireByCode(tenant.code());
        TenantContext.set(route);
        SysUserEntity user = userMapper.selectById(tenant.userId());
        if (user == null || !user.getId().equals(tenant.userId())) {
            throw new BizException(403, "没有绑定这个租户");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BizException(403, "账号已停用");
        }
        StpUtil.login(LoginIds.format(route.tenantId(), user.getId()));
        StpUtil.getSession().set(TenantSession.TENANT_CODE, route.code());
        StpUtil.getSession().set(TenantSession.PLATFORM_ADMIN, user.isPlatformAdmin());
        return new LoginResponse(
                true,
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                route.tenantId(),
                route.code(),
                route.mode().name(),
                user.isPlatformAdmin(),
                null,
                List.of());
    }
}
