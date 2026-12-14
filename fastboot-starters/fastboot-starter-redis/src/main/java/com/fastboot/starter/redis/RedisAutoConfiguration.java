package com.fastboot.starter.redis;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(FastbootRedisProperties.class)
public class RedisAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean(RedissonClient.class)
    public RedissonClient redissonClient(FastbootRedisProperties properties) {
        Config config = new Config();
        var server =
                config.useSingleServer()
                        .setAddress("redis://" + properties.getHost() + ":" + properties.getPort())
                        .setDatabase(properties.getDatabase())
                        .setConnectTimeout(10_000)
                        .setTimeout(3_000);
        if (properties.getPassword() != null && !properties.getPassword().isBlank()) {
            server.setPassword(properties.getPassword());
        }
        return Redisson.create(config);
    }
}
