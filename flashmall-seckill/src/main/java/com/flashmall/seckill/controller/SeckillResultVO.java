package com.flashmall.seckill.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillResultVO {
    /** 订单ID（null 表示排队中/下单失败） */
    private String orderId;

    /** 状态: QUEUING-排队中, SUCCESS-成功, FAILED-失败 */
    private String status;

    /** 剩余库存（前端展示用） */
    private Long remainingStock;

    /** 提示信息 */
    private String message;
}
