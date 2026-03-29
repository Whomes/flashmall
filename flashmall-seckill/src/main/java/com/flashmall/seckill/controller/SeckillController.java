package com.flashmall.seckill.controller;

import com.flashmall.common.core.result.Result;
import com.flashmall.seckill.service.SeckillService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 秒杀接口
 * 三级防护架构：
 * 1. Gateway 限流（令牌桶）
 * 2. Sentinel 熔断降级
 * 3. Redis Lua 原子扣库存
 */
@Slf4j
@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    @Resource
    private SeckillService seckillService;

    /**
     * 秒杀接口
     *
     * 流程：
     * 1. 参数校验（用户ID、商品ID、秒杀令牌）
     * 2. 一人一单校验（Redis SetNX 防重复购买）
     * 3. Redis Lua 原子扣库存
     * 4. 发送 MQ 异步创建订单
     * 5. 返回下单结果
     */
    @PostMapping("/do")
    public Result<SeckillResultVO> doSeckill(@RequestBody SeckillRequest request) {
        try {
            SeckillResultVO result = seckillService.doSeckill(request);
            return Result.ok("下单成功", result);
        } catch (SeckillService.StockNotEnoughException e) {
            return Result.fail(1001, "库存不足");
        } catch (SeckillService.AlreadyPurchasedException e) {
            return Result.fail(1002, "您已购买过该商品");
        } catch (SeckillService.SeckillClosedException e) {
            return Result.fail(1003, "秒杀未开始或已结束");
        } catch (SeckillService.SystemBusyException e) {
            return Result.fail(1004, "系统繁忙，请稍后再试");
        }
    }

    /**
     * 秒杀结果查询
     */
    @GetMapping("/result/{orderId}")
    public Result<SeckillResultVO> getResult(@PathVariable("orderId") String orderId) {
        return Result.ok(seckillService.getSeckillResult(orderId));
    }

    /**
     * 压测用：初始化秒杀库存（实际场景由后台管理系统设置）
     */
    @PostMapping("/init")
    public Result<Void> initSeckill(@RequestParam Long skuId, @RequestParam Integer stock) {
        seckillService.initStock(skuId, stock);
        return Result.ok("库存初始化成功");
    }
}
