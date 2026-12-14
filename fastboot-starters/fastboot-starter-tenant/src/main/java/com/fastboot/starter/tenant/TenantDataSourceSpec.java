package com.fastboot.starter.tenant;

public record TenantDataSourceSpec(String jdbcUrl, String username, String password, int poolMax) {}
