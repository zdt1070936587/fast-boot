package com.fastboot.starter.tenant;

public interface TenantDataSourceLocator {

    TenantDataSourceSpec find(String datasourceKey);
}
