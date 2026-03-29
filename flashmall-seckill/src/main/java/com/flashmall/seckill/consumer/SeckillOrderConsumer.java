package com.flashmall.seckill.consumer;

import com.flashmall.common.core.constant.MQConstants;
import com.flashmall.common.mq.consumer.MQConsumer;
import com.flashmall.seckill.service.SeckillOrderConsumerService;
import com.flashmall.seckill.service.SeckillService.SeckillOrderMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀订单 MQ 消费者
 * 
 * 消费流程：
 * 1. 扣减 MySQL 真实库存
 * 2. 创建订单记录
 * 3. 扣减用户积分（可选）
 * 4. 更新订单状态为待支付
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = MQConstants.TOPIC_SECKILL_ORDER,
        selectorExpression = MQConstants.TAG_SECKILL_CREATE,
        consumerGroup = "seckill-order-consumer-group"
)
public class SeckillOrderConsumer extends MQConsumer<SeckillOrderMessage> {

    private final SeckillOrderConsumerService orderConsumerService;

    public SeckillOrderConsumer(SeckillOrderConsumerService orderConsumerService) {
        this.orderConsumerService = orderConsumerService;
    }

    @Override
    protected void doConsume(SeckillOrderMessage message) {
        log.info("[秒杀订单消费者] 收到下单消息: orderToken={}, userId={}, skuId={}",
                message.getOrderToken(), message.getUserId(), message.getSkuId());

        orderConsumerService.createSeckillOrder(message);
    }
}
