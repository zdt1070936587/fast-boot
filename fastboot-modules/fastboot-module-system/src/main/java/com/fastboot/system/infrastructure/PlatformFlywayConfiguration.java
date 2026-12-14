package com.fastboot.system.infrastructure;

import com.fastboot.starter.tenant.PlatformDataSource;
import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PlatformFlywayConfiguration {

    @Bean
    public Flyway flyway(PlatformDataSource platform) {
        Flyway flyway =
                Flyway.configure()
                        .dataSource(platform.hikari())
                        .locations("classpath:db/platform")
                        .load();
        flyway.migrate();
        return flyway;
    }
}
