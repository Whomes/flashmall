package com.flashmall.order.consumer;

import com.flashmall.common.core.constant.MQConstants;
import com.flashmall.common.core.constant.RedisKeys;
import com.flashmall.common.redis.service.RedisService;
import com.flashmall.order.service.OrderTimeoutService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Map;

/**
 * 订单超时取消消费者
 * 
 * 消费延迟消息，检查订单状态并执行取消/回滚
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_ORDER_CANCEL,
        selectorExpression = MQConstants.TAG_SECKILL_PAY_TIMEOUT,
        consumerGroup = MQConstants.GROUP_DELAY
)
public class OrderTimeoutConsumer extends com.flashmall.common.mq.consumer.MQConsumer<Map<String, Object>> {

    @Resource
    private OrderTimeoutService orderTimeoutService;

    @Override
    protected void doConsume(Map<String, Object> message) {
        String orderId = String.valueOf(message.get("orderId"));
        log.info("[超时消费者] 收到延迟消息: orderId={}", orderId);
        orderTimeoutService.handleOrderTimeout(orderId);
    }
}
