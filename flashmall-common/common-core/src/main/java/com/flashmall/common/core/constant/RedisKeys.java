package com.flashmall.common.core.constant;

public class RedisKeys {

    // ============ 秒杀相关 ============
    public static String seckillStock(Long skuId) {
        return "seckill:stock:" + skuId;
    }

    public static String seckillOrder(Long userId, Long skuId) {
        return "seckill:order:" + userId + ":" + skuId;
    }

    public static String seckillTokenBucket() {
        return "seckill:token:bucket";
    }

    // ============ 库存相关 ============
    public static String inventoryStock(Long skuId) {
        return "inventory:stock:" + skuId;
    }

    // ============ 分布式锁 ============
    public static String lock(String key) {
        return "lock:" + key;
    }

    public static String lockSeckill(Long skuId) {
        return "lock:seckill:" + skuId;
    }

    // ============ 缓存 ============
    public static String productCache(Long skuId) {
        return "product:cache:" + skuId;
    }

    public static String userSession(Long userId) {
        return "user:session:" + userId;
    }

    // ============ 订单 ============
    public static String orderToken(String token) {
        return "order:token:" + token;
    }
}
