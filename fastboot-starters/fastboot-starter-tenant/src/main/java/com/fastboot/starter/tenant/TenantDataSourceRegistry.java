package com.fastboot.starter.tenant;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.sql.DataSource;

/** 超级 VIP 的连接池按需创建，进程内复用。 */
public final class TenantDataSourceRegistry {

    private final TenantDataSourceLocator locator;
    private final ConcurrentMap<String, HikariDataSource> pools = new ConcurrentHashMap<>();

    public TenantDataSourceRegistry(TenantDataSourceLocator locator) {
        this.locator = locator;
    }

    public DataSource get(String datasourceKey) {
        return pools.computeIfAbsent(datasourceKey, this::create);
    }

    private HikariDataSource create(String datasourceKey) {
        TenantDataSourceSpec spec = locator.find(datasourceKey);
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(spec.jdbcUrl());
        config.setUsername(spec.username());
        config.setPassword(spec.password());
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(Math.max(1, spec.poolMax()));
        config.setPoolName("tenant-" + datasourceKey);
        config.setConnectionTimeout(3_000);
        return new HikariDataSource(config);
    }

    @PreDestroy
    public void close() {
        pools.values().forEach(HikariDataSource::close);
    }
}
