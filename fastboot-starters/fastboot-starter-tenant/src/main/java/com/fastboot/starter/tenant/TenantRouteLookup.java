package com.fastboot.starter.tenant;

public interface TenantRouteLookup {

    TenantRoute requireByCode(String code);

    void evict(String code);
}
