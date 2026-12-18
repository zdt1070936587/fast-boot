package com.fastboot.starter.tenant;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fastboot.tenant")
public class TenantProperties {

    private int dedicatedPoolSize = 5;
    private List<String> ignoreTables =
            new ArrayList<>(
                    List.of(
                            "sys_tenant",
                            "sys_tenant_datasource",
                            "sys_account",
                            "sys_account_tenant",
                            "flyway_schema_history"));

    public int getDedicatedPoolSize() {
        return dedicatedPoolSize;
    }

    public void setDedicatedPoolSize(int dedicatedPoolSize) {
        this.dedicatedPoolSize = dedicatedPoolSize;
    }

    public List<String> getIgnoreTables() {
        return ignoreTables;
    }

    public void setIgnoreTables(List<String> ignoreTables) {
        this.ignoreTables = ignoreTables;
    }
}
