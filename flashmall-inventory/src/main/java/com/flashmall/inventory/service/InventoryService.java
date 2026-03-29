package com.flashmall.inventory.service;

import com.flashmall.common.core.constant.RedisKeys;
import com.flashmall.common.redis.service.RedisService;
import com.flashmall.inventory.entity.Inventory;
import com.flashmall.inventory.mapper.InventoryMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * 库存服务
 * 
 * 核心设计：
 * 1. MySQL 库存作为真实库存，Redis 库存作为缓存层
 * 2. 秒杀前预热：将 MySQL 库存同步到 Redis
 * 3. 秒杀时：先扣 Redis，异步扣 MySQL
 * 4. 乐观锁兜底：即使 Redis 失效也能保证数据一致性
 */
@Slf4j
@Service
public class InventoryService {

    @Resource
    private InventoryMapper inventoryMapper;

    @Resource
    private RedisService redisService;

    /**
     * 初始化库存（后台管理系统调用）
     * 将 MySQL 库存同步到 Redis 缓存
     */
    public void initStock(Long skuId) {
        Inventory inventory = inventoryMapper.selectBySkuId(skuId);
        if (inventory == null) {
            log.error("[库存] SKU {} 不存在", skuId);
            return;
        }

        // 写入 Redis 缓存
        String redisKey = RedisKeys.inventoryStock(skuId);
        redisService.set(redisKey, inventory.getAvailableStock(), 24L, TimeUnit.HOURS);
        log.info("[库存] SKU {} 库存同步到Redis: {}", skuId, inventory.getAvailableStock());
    }

    /**
     * 预热所有秒杀商品库存
     */
    public void warmUpAllSeckillProducts() {
        // 实际场景：查询所有秒杀活动的商品，同步库存
        log.info("[库存] 开始预热秒杀商品库存...");
    }

    /**
     * Redis 原子扣库存（秒杀专用）
     * 返回值 > 0：扣减成功
     * 返回值 <= 0：库存不足
     */
    public Long decreaseRedisStock(Long skuId, int quantity) {
        String redisKey = RedisKeys.seckillStock(skuId);
        Long remaining = redisService.decrementStock(redisKey, quantity);
        log.info("[Redis库存] 扣减 skuId={}, quantity={}, 剩余={}", skuId, quantity, remaining);
        return remaining;
    }

    /**
     * Redis 库存回滚（MQ 消费失败时调用）
     */
    public void rollbackRedisStock(Long skuId, int quantity) {
        String redisKey = RedisKeys.seckillStock(skuId);
        Long newStock = redisService.incrementStock(redisKey, quantity);
        log.info("[Redis库存] 回滚 skuId={}, quantity={}, 回滚后={}", skuId, quantity, newStock);
    }

    /**
     * MySQL 乐观锁扣库存（MQ 消费者调用）
     * 保证最终一致性
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean decreaseMySQLStockWithOptimisticLock(Long skuId, int quantity) {
        Inventory inventory = inventoryMapper.selectBySkuId(skuId);
        if (inventory == null || inventory.getAvailableStock() < quantity) {
            log.warn("[MySQL库存] SKU {} 库存不足，available={}, required={}",
                    skuId, inventory == null ? 0 : inventory.getAvailableStock(), quantity);
            return false;
        }

        int affected = inventoryMapper.decreaseStockWithVersion(
                skuId, quantity, inventory.getVersion());

        if (affected > 0) {
            // 同步更新 Redis 缓存（最终一致）
            syncToRedis(skuId);
            log.info("[MySQL库存] 乐观锁扣减成功 skuId={}, quantity={}", skuId, quantity);
            return true;
        } else {
            log.warn("[MySQL库存] 乐观锁扣减失败 skuId={}，并发冲突", skuId);
            return false;
        }
    }

    /**
     * MySQL 库存回滚（订单取消时调用）
     */
    @Transactional(rollbackFor = Exception.class)
    public void rollbackMySQLStock(Long skuId, int quantity) {
        int affected = inventoryMapper.rollbackStock(skuId, quantity);
        if (affected > 0) {
            syncToRedis(skuId);
            log.info("[MySQL库存] 回滚成功 skuId={}, quantity={}", skuId, quantity);
        }
    }

    /**
     * 同步 MySQL 库存到 Redis（最终一致）
     */
    private void syncToRedis(Long skuId) {
        Inventory inventory = inventoryMapper.selectBySkuId(skuId);
        if (inventory != null) {
            String redisKey = RedisKeys.inventoryStock(skuId);
            redisService.set(redisKey, inventory.getAvailableStock(), 24L, TimeUnit.HOURS);
        }
    }
}
