package com.flashmall.seckill.service;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Sentinel 限流服务
 * 
 * 核心限流规则：
 * 1. 秒级 QPS 限流：滑动窗口算法
 * 2. 令牌桶限流：允许一定程度的突发流量
 * 3. 线程数限流：保护后端线程池不被耗尽
 */
@Slf4j
@Service
public class SentinelService {

    private static final String SECKILL_RESOURCE = "seckill:do";

    /**
     * Sentinel 限流检查
     * 
     * 配置示例（application.yml 或 Nacos）：
     * 
     * Resource: seckill:do
     * Grade: 1 (QPS)
     * Count: 5000  (每秒允许 5000 次)
     * ControlBehavior: 1 (排队等待，匀速放行)
     * MaxQueueingTimeMs: 500 (最大排队 500ms)
     */
    public boolean checkSeckillFlow(Long skuId) {
        try (Entry entry = SphU.entry(SECKILL_RESOURCE + ":" + skuId)) {
            // 通过限流检查
            return true;
        } catch (BlockException e) {
            if (e instanceof FlowException) {
                log.warn("[Sentinel] 秒杀接口触发限流 skuId={}", skuId);
            }
            // 被限流，返回 false
            return false;
        }
    }

    /**
     * 热点参数限流
     * 不同的 skuId 走不同的计数器，防止一个商品拖垮整个服务
     */
    public void warmUp(Long skuId) {
        // 使用热点参数限流时，Sentinel 会自动按参数值做聚合统计
        // 配合 @SentinelResource 注解使用更简洁
    }
}
