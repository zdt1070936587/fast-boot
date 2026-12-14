package com.fastboot.starter.tenant;

import com.zaxxer.hikari.HikariDataSource;

/** 平台连接池。它不是 Spring 的 DataSource Bean，避免和混合数据源抢主键。 */
public final class PlatformDataSource {

    private final HikariDataSource hikari;

    public PlatformDataSource(HikariDataSource hikari) {
        this.hikari = hikari;
    }

    public HikariDataSource hikari() {
        return hikari;
    }

    public void shutdown() {
        hikari.close();
    }
}
