package com.flashmall.seckill.service;

import com.flashmall.common.core.constant.RedisKeys;
import com.flashmall.common.core.util.SnowflakeUtil;
import com.flashmall.common.redis.service.RedisService;
import com.flashmall.seckill.service.SeckillService.SeckillOrderMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;

/**
 * 秒杀订单消费逻辑
 * 
 * 注意：这里模拟 MySQL 操作，实际项目中替换为真实的 Mapper 调用
 */
@Slf4j
@Service
public class SeckillOrderConsumerService {

    @Resource
    private RedisService redisService;

    /**
     * 创建秒杀订单
     * 
     * 真实场景：
     * 1. 查询 MySQL 库存（乐观锁版本号）
     * 2. 扣减 MySQL 库存 UPDATE SET stock = stock - 1 WHERE id = ? AND stock > 0
     * 3. 创建订单记录
     * 4. 记录订单缓存用于查询
     */
    @Transactional(rollbackFor = Exception.class)
    public void createSeckillOrder(SeckillOrderMessage message) {
        log.info("[创建订单] 开始创建秒杀订单: {}", message);

        try {
            // ===== 模拟 MySQL 操作 =====
            
            // 1. 生成订单ID（雪花算法）
            String orderId = String.valueOf(SnowflakeUtil.nextId());

            // 2. 模拟订单落库（实际项目中调用 OrderMapper.insert(order)）
            // Order order = new Order();
            // order.setId(orderId);
            // order.setUserId(message.getUserId());
            // order.setSkuId(message.getSkuId());
            // order.setQuantity(message.getQuantity());
            // order.setStatus(OrderStatus.WAITING_PAY);
            // orderMapper.insert(order);

            // 3. 缓存订单详情到 Redis（用于快速查询）
            String orderDetailKey = "seckill:order:detail:" + message.getOrderToken();
            redisService.set(orderDetailKey, orderId, 24L, java.util.concurrent.TimeUnit.HOURS);

            log.info("[创建订单] 订单创建成功: orderId={}, userId={}, skuId={}",
                    orderId, message.getUserId(), message.getSkuId());

        } catch (Exception e) {
            log.error("[创建订单] 订单创建失败: {}", message, e);
            // 回滚 Redis 库存（一人一单标记由上游处理）
            String stockKey = RedisKeys.seckillStock(message.getSkuId());
            redisService.incrementStock(stockKey, message.getQuantity());
            throw e;
        }
    }
}
