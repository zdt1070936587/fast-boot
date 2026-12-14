package com.fastboot.starter.tenant;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.Ordered;
import org.springframework.core.task.TaskDecorator;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@AutoConfiguration(beforeName = "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@EnableConfigurationProperties({TenantProperties.class, DataSourceProperties.class})
public class TenantAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    public PlatformDataSource platformDataSource(DataSourceProperties properties) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(properties.getUrl());
        config.setUsername(properties.getUsername());
        config.setPassword(properties.getPassword());
        config.setDriverClassName("org.postgresql.Driver");
        config.setMaximumPoolSize(10);
        config.setPoolName("platform");
        return new PlatformDataSource(new HikariDataSource(config));
    }

    @Bean
    public TenantDataSourceRegistry tenantDataSourceRegistry(TenantDataSourceLocator locator) {
        return new TenantDataSourceRegistry(locator);
    }

    @Bean
    @Primary
    public DataSource dataSource(PlatformDataSource platform, TenantDataSourceRegistry registry) {
        return new HybridDataSource(platform.hikari(), registry);
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(TenantProperties properties) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new FastbootTenantLineInnerInterceptor(properties));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.POSTGRE_SQL));
        return interceptor;
    }

    @Bean
    public TaskDecorator tenantTaskDecorator() {
        return runnable -> {
            TenantRoute captured = TenantContext.route();
            return () -> {
                TenantRoute previous = TenantContext.route();
                try {
                    if (captured == null) {
                        TenantContext.clear();
                    } else {
                        TenantContext.set(captured);
                    }
                    runnable.run();
                } finally {
                    if (previous == null) {
                        TenantContext.clear();
                    } else {
                        TenantContext.set(previous);
                    }
                }
            };
        };
    }

    @Bean
    public WebMvcConfigurer tenantWebMvcConfigurer(TenantRouteLookup lookup) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new TenantWebInterceptor(lookup))
                        .addPathPatterns("/**")
                        .order(Ordered.HIGHEST_PRECEDENCE);
            }
        };
    }
}
