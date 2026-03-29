package com.flashmall.seckill.controller;

import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Data
public class SeckillRequest {
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "商品ID不能为空")
    @Positive(message = "商品ID必须为正数")
    private Long skuId;

    /** 秒杀令牌（防脚本恶意请求，由前端从后端接口申请） */
    private String seckillToken;
}
