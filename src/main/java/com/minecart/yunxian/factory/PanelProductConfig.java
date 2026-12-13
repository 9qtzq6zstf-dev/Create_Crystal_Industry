package com.minecart.yunxian.factory;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * 工厂仪表面板上的「产物配置」：一个主产物 + 最多 12 个副产物。
 *
 * <p>由 {@code com.minecart.yunxian.mixin.FactoryPanelBehaviourMixin} 挂到 Create 的
 * {@code FactoryPanelBehaviour} 上，随面板的 NBT 一起存盘与同步。配了产物之后仪表请求
 * 发出的包裹就带这些产物（见 {@code GaugeProductHints}）；没配就不带。</p>
 */
public interface PanelProductConfig {

    /** 主产物；没配时为 {@link ItemStack#EMPTY}。 */
    ItemStack yunxian$getMainProduct();

    /** 副产物列表（最多 12 个，按槽位顺序，可能为空）。 */
    List<ItemStack> yunxian$getProducts();

    void yunxian$setMainProduct(ItemStack stack);

    void yunxian$setProducts(List<ItemStack> stacks);
}
