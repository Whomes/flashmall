package com.flashmall.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_order")
public class Order {
    @TableId(type = IdType.INPUT)
    private String orderId;       // 订单ID（使用秒杀Token作为主键）
    private Long userId;
    private Long skuId;
    private Integer quantity;
    private BigDecimal price;     // 下单价格
    private BigDecimal payAmount; // 实付金额
    private Integer status;       // 0=待支付, 1=已支付, 2=已取消, 3=已超时
    private Long createTime;
    private Long payTime;         // 支付时间
    private Long expireTime;      // 过期时间（创建时间+30分钟）
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateAt;
    @TableLogic
    private Integer deleted;
}
