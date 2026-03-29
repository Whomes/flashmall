package com.flashmall.common.mq.producer;

import com.flashmall.common.core.constant.MQConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MQProducer {

    private final RocketMQTemplate rocketMQTemplate;

    // ==================== 普通消息 ====================

    public void send(String topic, String body) {
        rocketMQTemplate.convertAndSend(topic, body);
        log.info("[MQ] 发送消息成功 topic={}, body={}", topic, body);
    }

    public void send(String topic, String tag, Object message) {
        String destination = topic + ":" + tag;
        rocketMQTemplate.convertAndSend(destination, message);
        log.info("[MQ] 发送消息成功 destination={}, message={}", destination, message);
    }

    // ==================== 事务消息 ====================

    /**
     * 发送事务消息（用于分布式事务）
     * transactionId 用于回调时识别本地事务状态
     */
    public void sendTransaction(String topic, String tag, Object message, String transactionId) {
        String destination = topic + ":" + tag;
        rocketMQTemplate.asyncSend(destination, message, new MQSendCallback(), 3000, 0);
        log.info("[MQ] 发送事务消息 destination={}, transactionId={}", destination, transactionId);
    }

    // ==================== 延迟消息 ====================

    /**
     * 发送延迟消息（用于订单超时取消）
     * delayLevel: 1s, 5s, 10s, 30s, 1m, 2m, 3m, 4m, 5m, 6m, 7m, 8m, 9m, 10m, 20m, 30m, 1h, 2h
     */
    public void sendDelay(String topic, String tag, Object message, int delayLevel) {
        String destination = topic + ":" + tag;
        rocketMQTemplate.asyncSend(destination, message,
            new org.apache.rocketmq.spring.core.SendCallback() {
                @Override
                public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                    log.info("[MQ] 延迟消息发送成功 destination={}, delayLevel={}, msgId={}",
                            destination, delayLevel, sendResult.getMsgId());
                }
                @Override
                public void onException(Throwable e) {
                    log.error("[MQ] 延迟消息发送失败 destination={}", destination, e);
                }
            });
    }

    /**
     * 发送订单超时取消延迟消息（30分钟后触发）
     */
    public void sendOrderTimeoutDelay(String orderId) {
        OrderDelayMessage msg = new OrderDelayMessage(orderId, System.currentTimeMillis());
        sendDelay(MQConstants.TOPIC_ORDER_CANCEL, MQConstants.TAG_SECKILL_PAY_TIMEOUT, msg, 18); // 30m
    }

    // ==================== 顺序消息 ====================

    /**
     * 发送顺序消息（按同一 ShardingKey 发送到同一队列，保证顺序）
     */
    public void sendOrderly(String topic, String shardingKey, Object message) {
        rocketMQTemplate.asyncSendOrderly(topic, message, shardingKey, new MQSendCallback());
        log.info("[MQ] 发送顺序消息 topic={}, shardingKey={}", topic, shardingKey);
    }

    // ==================== 回调 ====================

    private static class MQSendCallback implements org.apache.rocketmq.spring.core.SendCallback {
        @Override
        public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
            log.debug("[MQ] 消息发送成功 msgId={}", sendResult.getMsgId());
        }
        @Override
        public void onException(Throwable e) {
            log.error("[MQ] 消息发送异常", e);
        }
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class OrderDelayMessage {
        private String orderId;
        private long createTime;
    }
}
