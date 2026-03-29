package com.flashmall.order.service;

import com.flashmall.common.core.constant.MQConstants;
import com.flashmall.common.mq.producer.MQProducer;
import com.flashmall.order.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.Resource;
import java.math.BigDecimal;

/**
 * 订单超时取消服务
 * 
 * 使用 RocketMQ 延迟消息实现订单超时自动取消
 * 延迟消息在创建订单时发送，30分钟后触发取消逻辑
 */
@Slf4j
@Service
public class OrderTimeoutService {

    @Resource
    private OrderService orderService;

    @Resource
    private MQProducer mqProducer;

    /**
     * 创建订单时调用：发送延迟取消消息
     */
    public void scheduleOrderCancel(String orderId) {
        // 延迟消息在 MQProducer.sendOrderTimeoutDelay() 中已发送
        log.info("[超时] 订单{}已加入超时队列，将在30分钟后检查", orderId);
    }

    /**
     * MQ 消费者触发：检查订单是否已支付
     * - 未支付 → 取消订单，回滚库存
     * - 已支付 → 忽略
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleOrderTimeout(String orderId) {
        log.info("[超时] 检查订单{}状态", orderId);

        Order order = orderService.getOrderById(orderId);
        if (order == null) {
            log.warn("[超时] 订单{}不存在，跳过", orderId);
            return;
        }

        if (order.getStatus() == 0) {
            // 未支付，执行取消
            orderService.cancelOrder(orderId, "超时自动取消");
            log.info("[超时] 订单{}已超时取消", orderId);
        } else {
            log.info("[超时] 订单{}已支付/取消，状态={}，跳过", orderId, order.getStatus());
        }
    }
}
