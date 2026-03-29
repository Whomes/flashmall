package com.flashmall.seckill.service;

import com.flashmall.common.core.constant.MQConstants;
import com.flashmall.common.core.constant.RedisKeys;
import com.flashmall.common.core.result.BusinessException;
import com.flashmall.common.mq.producer.MQProducer;
import com.flashmall.common.redis.service.RedisService;
import com.flashmall.seckill.controller.SeckillRequest;
import com.flashmall.seckill.controller.SeckillResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀服务核心实现
 *
 * 架构设计：
 * ┌─────────────────────────────────────────────────────┐
 * │  1. 限流防护     → Sentinel 令牌桶 / Nginx 限流      │
 * │  2. 幂等校验     → Redis SetNX 一人一单               │
 * │  3. 库存扣减     → Redis Lua 原子操作                  │
 * │  4. 订单异步创建 → RocketMQ 削峰                      │
 * │  5. 最终一致性   → RocketMQ 事务消息                  │
 * └─────────────────────────────────────────────────────┘
 */
@Slf4j
@Service
public class SeckillService {

    @Resource
    private RedisService redisService;

    @Resource
    private MQProducer mqProducer;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    // ==================== 秒杀主流程 ====================

    /**
     * 秒杀核心方法
     * 
     * 关键设计点：
     * 1. 用户幂等：一人一单，同一用户同一商品只能购买一次
     * 2. 原子扣减：Lua 脚本保证库存扣减原子性，防止超卖
     * 3. 异步解耦：MQ 削峰，避免直接打满数据库
     */
    public SeckillResultVO doSeckill(SeckillRequest request) {
        Long userId = request.getUserId();
        Long skuId = request.getSkuId();

        long startTime = System.currentTimeMillis();
        log.info("[秒杀] 用户{}开始秒杀商品{}", userId, skuId);

        // ========== 第1步：一人一单校验 ==========
        // 用 Redis SETNX 实现分布式锁，同一用户同一商品只能购买一次
        String purchasedKey = RedisKeys.seckillOrder(userId, skuId);
        Boolean notPurchased = redisService.setIfAbsent(purchasedKey, "1", 24, TimeUnit.HOURS);
        if (notPurchased == null || !notPurchased) {
            log.warn("[秒杀] 用户{}已购买过商品{}", userId, skuId);
            throw new AlreadyPurchasedException();
        }

        try {
            // ========== 第2步：查询秒杀活动状态 ==========
            // 实际场景：应查 MySQL 或 Redis 缓存，判断秒杀是否在有效期内
            String seckillStatusKey = "seckill:status:" + skuId;
            Object statusObj = redisService.get(seckillStatusKey);
            // 省略活动状态校验...

            // ========== 第3步：Redis Lua 原子扣库存 ==========
            // 这是防超卖的核心！整个扣减过程在 Redis 单线程中完成，保证原子性
            String stockKey = RedisKeys.seckillStock(skuId);
            Long remainingStock = redisService.decrementStock(stockKey, 1);

            if (remainingStock == null || remainingStock < 0) {
                // 库存不足，回滚一人一单标记（允许用户下次购买其他商品）
                redisService.delete(purchasedKey);
                log.warn("[秒杀] 商品{}库存不足，剩余{}", skuId, remainingStock);
                throw new StockNotEnoughException();
            }

            log.info("[秒杀] 用户{}扣减库存成功，商品{}剩余{}", userId, skuId, remainingStock);

            // ========== 第4步：发送 MQ 异步创建订单 ==========
            // 生成下单令牌，防止重复提交
            String orderToken = UUID.randomUUID().toString().replace("-", "");
            SeckillOrderMessage orderMessage = new SeckillOrderMessage(
                    orderToken,
                    userId,
                    skuId,
                    1, // 固定购买数量
                    System.currentTimeMillis()
            );

            // 发送事务消息，确保库存扣减和订单创建一致性
            mqProducer.sendTransaction(
                    MQConstants.TOPIC_SECKILL_ORDER,
                    MQConstants.TAG_SECKILL_CREATE,
                    orderMessage,
                    orderToken  // transactionId 用于本地事务回查
            );

            // ========== 第5步：发送延迟消息，实现订单超时取消 ==========
            mqProducer.sendOrderTimeoutDelay(orderToken);

            long cost = System.currentTimeMillis() - startTime;
            log.info("[秒杀] 用户{}秒杀商品{}成功，耗时{}ms，剩余库存{}", userId, skuId, cost, remainingStock);

            return SeckillResultVO.builder()
                    .orderId(orderToken)
                    .status("QUEUING")
                    .remainingStock(remainingStock)
                    .message("下单成功，请尽快支付")
                    .build();

        } catch (StockNotEnoughException | AlreadyPurchasedException e) {
            throw e;
        } catch (Exception e) {
            // 异常时回滚：删除一人一单标记，让用户可以重试
            redisService.delete(purchasedKey);
            log.error("[秒杀] 用户{}秒杀商品{}异常", userId, skuId, e);
            throw new SystemBusyException();
        }
    }

    /**
     * 查询秒杀结果
     */
    public SeckillResultVO getSeckillResult(String orderId) {
        // 实际场景：查询订单表返回真实状态
        // 这里简化：查询 Redis 中是否存在订单
        String orderKey = "seckill:order:detail:" + orderId;
        Object detail = redisService.get(orderKey);
        
        return SeckillResultVO.builder()
                .orderId(orderId)
                .status(detail != null ? "SUCCESS" : "QUEUING")
                .message(detail != null ? "支付成功" : "订单处理中，请稍候")
                .build();
    }

    /**
     * 初始化秒杀库存（压测/运营用）
     */
    public void initStock(Long skuId, Integer stock) {
        String stockKey = RedisKeys.seckillStock(skuId);
        redisService.set(stockKey, stock, 24, TimeUnit.HOURS);
        log.info("[秒杀] 商品{}库存初始化为{}", skuId, stock);
    }

    // ==================== 内部异常类 ====================

    public static class StockNotEnoughException extends BusinessException {
        public StockNotEnoughException() {
            super(1001, "库存不足");
        }
    }

    public static class AlreadyPurchasedException extends BusinessException {
        public AlreadyPurchasedException() {
            super(1002, "您已购买过该商品");
        }
    }

    public static class SeckillClosedException extends BusinessException {
        public SeckillClosedException() {
            super(1003, "秒杀未开始或已结束");
        }
    }

    public static class SystemBusyException extends BusinessException {
        public SystemBusyException() {
            super(1004, "系统繁忙，请稍后再试");
        }
    }

    // ==================== MQ 消息体 ====================

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class SeckillOrderMessage {
        private String orderToken;
        private Long userId;
        private Long skuId;
        private Integer quantity;
        private Long timestamp;
    }
}
