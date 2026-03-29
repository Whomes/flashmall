package com.flashmall.common.mq.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * MQ 消费者基类，统一封装异常处理和日志
 */
@Slf4j
@Component
public abstract class MQConsumer<T> implements RocketMQListener<T> {

    @Override
    public void onMessage(T message) {
        try {
            log.info("[MQ Consumer] 收到消息: {}", message);
            doConsume(message);
            log.info("[MQ Consumer] 消息处理成功: {}", message);
        } catch (Exception e) {
            log.error("[MQ Consumer] 消息处理异常: {}", message, e);
            // 这里可以决定是重试、降级还是死信
            handleException(message, e);
        }
    }

    /**
     * 具体消费逻辑，子类实现
     */
    protected abstract void doConsume(T message);

    /**
     * 异常处理策略，子类可覆盖
     */
    protected void handleException(T message, Exception e) {
        // 默认：打印错误日志，不抛出（避免消息重试死循环）
        // 生产环境可接入告警、写入死信队列等
    }
}
