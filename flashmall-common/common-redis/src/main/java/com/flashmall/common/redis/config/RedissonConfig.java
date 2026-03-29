package com.flashmall.common.redis.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnClass(RedissonClient.class)
@ConditionalOnProperty(name = "spring.data.redis.host")
public class RedissonConfig {

    @Bean(destroyMethod = "shutdown")
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress("redis://${spring.data.redis.host}:${spring.data.redis.port:6379}")
                .setPassword("${spring.data.redis.password:}")
                .setConnectionMinimumIdleSize(10)
                .setConnectionPoolSize(20)
                .setRetryAttempts(3)
                .setRetryInterval(1500)
                .setTimeout(3000);
        return Redisson.create(config);
    }
}
