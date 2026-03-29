package com.flashmall.common.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RedissonClient redissonClient;

    // ==================== String ====================

    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redisTemplate.opsForValue().set(key, value, timeout, unit);
    }

    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(key);
    }

    public Long decrement(String key) {
        return redisTemplate.opsForValue().decrement(key);
    }

    public Boolean setIfAbsent(String key, Object value, long timeout, TimeUnit unit) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, timeout, unit);
    }

    // ==================== Lua Script ====================

    /**
     * Lua 原子扣减库存（防超卖核心）
     * 返回值: >= 0 表示剩余库存，下单成功
     *         < 0 表示库存不足
     */
    public Long decrementStock(String key, long amount) {
        String lua = """
                local stock = redis.call('GET', KEYS[1])
                if stock == false then
                    return -1
                end
                if tonumber(stock) < tonumber(ARGV[1]) then
                    return -2
                end
                return redis.call('DECRBY', KEYS[1], ARGV[1])
                """;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(lua, Long.class);
        return redisTemplate.execute(script, Collections.singletonList(key), amount);
    }

    /**
     * Lua 原子加库存（回滚用）
     */
    public Long incrementStock(String key, long amount) {
        return redisTemplate.opsForValue().increment(key, amount);
    }

    /**
     * Lua 批量扣库存（单用户多商品场景）
     */
    public List<Long> decrementStockBatch(List<String> keys, List<Long> amounts) {
        StringBuilder lua = new StringBuilder();
        lua.append("for i, key in ipairs(KEYS) do\n");
        lua.append("  local stock = redis.call('GET', key)\n");
        lua.append("  if stock == false or tonumber(stock) < tonumber(ARGV[i]) then\n");
        lua.append("    return 0\n");
        lua.append("  end\n");
        lua.append("end\n");
        lua.append("for i, key in ipairs(KEYS) do\n");
        lua.append("  redis.call('DECRBY', key, ARGV[i])\n");
        lua.append("end\n");
        lua.append("return 1\n");

        DefaultRedisScript<Long> script = new DefaultRedisScript<>(lua, Long.class);
        return Collections.singletonList(
                redisTemplate.execute(script, keys, amounts.toArray())
        );
    }

    // ==================== Distributed Lock ====================

    /**
     * 获取分布式锁
     */
    public RLock getLock(String key) {
        return redissonClient.getLock(key);
    }

    /**
     * 尝试获取锁，获取不到立即返回
     */
    public boolean tryLock(String key, long waitTime, TimeUnit unit) {
        RLock lock = getLock(key);
        try {
            return lock.tryLock(waitTime, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 尝试获取锁，带自动释放时间
     */
    public boolean tryLock(String key, long waitTime, long leaseTime, TimeUnit unit) {
        RLock lock = getLock(key);
        try {
            return lock.tryLock(waitTime, leaseTime, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 释放锁
     */
    public void unlock(String key) {
        RLock lock = getLock(key);
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    /**
     * 使用 Redisson 执行分布式任务（自动加锁/释放）
     */
    public <T> T executeWithLock(String key, long waitTime, long leaseTime, TimeUnit unit, java.util.concurrent.Callable<T> task) {
        RLock lock = getLock(key);
        try {
            if (lock.tryLock(waitTime, leaseTime, unit)) {
                try {
                    return task.call();
                } finally {
                    if (lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                }
            } else {
                throw new RuntimeException("获取分布式锁失败: " + key);
            }
        } catch (Exception e) {
            throw new RuntimeException("分布式锁执行异常: " + e.getMessage(), e);
        }
    }

    // ==================== Hash ====================

    public void hSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    public Object hGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    public Long hIncrement(String key, String field, long delta) {
        return redisTemplate.opsForHash().increment(key, field, delta);
    }

    // ==================== TTL ====================

    public Boolean expire(String key, long timeout, TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }

    public Long getExpire(String key) {
        return redisTemplate.getExpire(key);
    }

    // ==================== Delete ====================

    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }
}
