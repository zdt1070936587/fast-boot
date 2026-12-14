package com.fastboot.system.bootstrap;

import com.fastboot.starter.tenant.PlatformDataSource;
import com.fastboot.starter.tenant.SearchPath;
import com.fastboot.system.infrastructure.TenantBaseline;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.DependsOn;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(0)
@DependsOn("flyway")
public class PublicBaselineRunner implements ApplicationRunner {

    private final PlatformDataSource platform;
    private final TenantBaseline baseline;

    public PublicBaselineRunner(PlatformDataSource platform, TenantBaseline baseline) {
        this.platform = platform;
        this.baseline = baseline;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (var connection = platform.hikari().getConnection()) {
            SearchPath.reset(connection);
            baseline.apply(connection);
        }
    }
}
