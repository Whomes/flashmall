package com.flashmall.order.service;

import com.flashmall.order.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 订单服务（简化版）
 * 
 * 完整版应包含：
 * - MyBatis Mapper（insert/getById/updateStatus）
 * - 分布式事务保障
 * - 订单状态机
 */
@Slf4j
@Service
public class OrderService {

    // 模拟数据库存储（实际使用 MyBatis Mapper）
    private final ConcurrentHashMap<String, Order> orderDB = new ConcurrentHashMap<>();

    /**
     * 创建秒杀订单
     */
    @Transactional(rollbackFor = Exception.class)
    public Order createSeckillOrder(String orderId, Long userId, Long skuId, Integer quantity) {
        Order order = new Order();
        order.setOrderId(orderId);
        order.setUserId(userId);
        order.setSkuId(skuId);
        order.setQuantity(quantity);
        order.setPrice(BigDecimal.valueOf(99.00)); // 固定价格
        order.setPayAmount(BigDecimal.valueOf(99.00));
        order.setStatus(0); // 待支付
        order.setCreateTime(System.currentTimeMillis());
        order.setExpireTime(System.currentTimeMillis() + 30 * 60 * 1000); // 30分钟后过期
        orderDB.put(orderId, order);
        log.info("[订单] 创建成功 orderId={}, userId={}, skuId={}", orderId, userId, skuId);
        return order;
    }

    /**
     * 查询订单
     */
    public Order getOrderById(String orderId) {
        return orderDB.get(orderId);
    }

    /**
     * 取消订单
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(String orderId, String reason) {
        Order order = orderDB.get(orderId);
        if (order != null && order.getStatus() == 0) {
            order.setStatus(2); // 已取消
            order.setUpdateAt(java.time.LocalDateTime.now());
            log.info("[订单] 取消成功 orderId={}, reason={}", orderId, reason);
        }
    }

    /**
     * 支付完成
     */
    @Transactional(rollbackFor = Exception.class)
    public void payOrder(String orderId) {
        Order order = orderDB.get(orderId);
        if (order != null && order.getStatus() == 0) {
            order.setStatus(1); // 已支付
            order.setPayTime(System.currentTimeMillis());
            order.setUpdateAt(java.time.LocalDateTime.now());
            log.info("[订单] 支付成功 orderId={}", orderId);
        }
    }
}
