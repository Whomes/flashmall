package com.flashmall.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flashmall.inventory.entity.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InventoryMapper extends BaseMapper<Inventory> {

    /**
     * 乐观锁扣减库存
     * 
     * SQL:
     * UPDATE t_inventory 
     * SET available_stock = available_stock - #{quantity},
     *     locked_stock = locked_stock + #{quantity},
     *     version = version + 1
     * WHERE sku_id = #{skuId} 
     *   AND available_stock >= #{quantity}
     *   AND version = #{version}
     */
    @Update("""
            UPDATE t_inventory 
            SET available_stock = available_stock - #{quantity},
                locked_stock = locked_stock + #{quantity},
                version = version + 1,
                update_time = NOW()
            WHERE sku_id = #{skuId} 
              AND available_stock >= #{quantity}
              AND version = #{version}
            """)
    int decreaseStockWithVersion(@Param("skuId") Long skuId,
                                  @Param("quantity") Integer quantity,
                                  @Param("version") Integer version);

    /**
     * 库存回滚（取消订单/超时释放）
     */
    @Update("""
            UPDATE t_inventory
            SET available_stock = available_stock + #{quantity},
                locked_stock = locked_stock - #{quantity},
                version = version + 1,
                update_time = NOW()
            WHERE sku_id = #{skuId} AND locked_stock >= #{quantity}
            """)
    int rollbackStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /**
     * 库存落库（支付完成后）
     */
    @Update("""
            UPDATE t_inventory
            SET locked_stock = locked_stock - #{quantity},
                sold_stock = sold_stock + #{quantity},
                version = version + 1,
                update_time = NOW()
            WHERE sku_id = #{skuId} AND locked_stock >= #{quantity}
            """)
    int confirmStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}
