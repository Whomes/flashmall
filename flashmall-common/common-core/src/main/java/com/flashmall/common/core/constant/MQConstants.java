package com.flashmall.common.core.constant;

/**
 * 消息队列 Topic 常量
 */
public class MQConstants {

    // ============ Topic ============
    public static final String TOPIC_SECKILL_ORDER = "seckill_order_topic";
    public static final String TOPIC_ORDER_PAYMENT = "order_payment_topic";
    public static final String TOPIC_ORDER_CANCEL = "order_cancel_topic";
    public static final String TOPIC_NOTIFY = "notify_topic";

    // ============ Tag ============
    public static final String TAG_SECKILL_CREATE = "seckill_create";
    public static final String TAG_SECKILL_PAY_TIMEOUT = "seckill_pay_timeout";
    public static final String TAG_ORDER_PAID = "order_paid";
    public static final String TAG_ORDER_CANCEL = "order_cancel";
    public static final String TAG_NOTIFY_SMS = "notify_sms";
    public static final String TAG_NOTIFY_EMAIL = "notify_email";

    // ============ Consumer Group ============
    public static final String GROUP_ORDER = "order-consumer-group";
    public static final String GROUP_INVENTORY = "inventory-consumer-group";
    public static final String GROUP_NOTIFY = "notify-consumer-group";
    public static final String GROUP_DELAY = "delay-consumer-group";
}
