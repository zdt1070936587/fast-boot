package com.fastboot.system.infrastructure;

import com.fastboot.common.error.BizException;
import com.fastboot.starter.tenant.TenantDataSourceLocator;
import com.fastboot.starter.tenant.TenantDataSourceSpec;
import com.fastboot.starter.tenant.TenantRoute;
import com.fastboot.starter.tenant.TenantRouteCodec;
import com.fastboot.starter.tenant.TenantRouteLookup;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.stereotype.Component;

@Component
public class CachingTenantDirectory implements TenantRouteLookup, TenantDataSourceLocator {

    private final PlatformTenantRepository repository;
    private final RedissonClient redisson;

    public CachingTenantDirectory(PlatformTenantRepository repository, RedissonClient redisson) {
        this.repository = repository;
        this.redisson = redisson;
    }

    @Override
    public TenantRoute requireByCode(String code) {
        RBucket<String> bucket = redisson.getBucket(key(code), StringCodec.INSTANCE);
        String cached = bucket.get();
        if (cached != null && !cached.isBlank()) {
            return TenantRouteCodec.decode(cached);
        }
        TenantRoute route =
                repository
                        .findEnabledByCode(code)
                        .orElseThrow(() -> new BizException(404, "租户不存在或已停用"));
        bucket.set(TenantRouteCodec.encode(route), 10, TimeUnit.MINUTES);
        return route;
    }

    @Override
    public void evict(String code) {
        redisson.getBucket(key(code), StringCodec.INSTANCE).delete();
    }

    @Override
    public TenantDataSourceSpec find(String datasourceKey) {
        try {
            return repository.findDataSource(datasourceKey);
        } catch (RuntimeException ex) {
            if (causedBy(ex, SQLException.class)) {
                throw new BizException(500, "独立数据源不存在");
            }
            throw ex;
        }
    }

    private static String key(String code) {
        return "fb:tenant:route:" + code;
    }

    private static boolean causedBy(Throwable ex, Class<? extends Throwable> type) {
        Throwable current = ex;
        while (current != null) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
