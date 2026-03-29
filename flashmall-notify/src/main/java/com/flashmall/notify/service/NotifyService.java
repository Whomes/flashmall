package com.flashmall.notify.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 通知服务（短信/邮件）
 * 实际项目中集成阿里云短信、腾讯云短信或 SendGrid
 */
@Slf4j
@Service
public class NotifyService {

    /**
     * 发送订单通知短信
     */
    public void sendOrderNotify(Long userId, String phone, String orderId) {
        log.info("[通知] 发送订单通知: userId={}, phone={}, orderId={}", userId, phone, orderId);
        // 实际调用短信网关
        // smsClient.send(phone, "您的订单" + orderId + "已创建，请在30分钟内完成支付");
    }

    /**
     * 发送支付成功通知
     */
    public void sendPaySuccessNotify(Long userId, String phone, String orderId) {
        log.info("[通知] 支付成功通知: userId={}, phone={}, orderId={}", userId, phone, orderId);
        // smsClient.send(phone, "订单" + orderId + "支付成功，感谢您的购买！");
    }

    /**
     * 发送订单取消通知
     */
    public void sendOrderCancelNotify(Long userId, String phone, String orderId) {
        log.info("[通知] 订单取消通知: userId={}, phone={}, orderId={}", userId, phone, orderId);
        // smsClient.send(phone, "订单" + orderId + "已超时取消，库存已释放");
    }
}
