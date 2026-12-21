package com.createcrystalindustry.client.tooltip;

import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.resonance.FilterText;
import com.createcrystalindustry.resonance.PackageProducts;
import com.createcrystalindustry.resonance.RoseQuartzGradient;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * 给带订单数据的包裹加一行玫瑰石英色的「目标产物」，让人不用拆包就能看出这单要做成什么。
 *
 * <p>产物从包裹的 {@link PackageOrderWithCrafts} 里解析（与非合成配方的产物提示、
 * 合成网格反推共用 {@link PackageProducts} 这一份逻辑），所以普通手搓包裹、没有配方信息的
 * 包裹不会多出这一行。</p>
 *
 * <p>这一行不是单色：每个字符取色在三种玫瑰石英色之间沿文字方向渐变，并随时间整体缓慢
 * 流动（周期 {@link #FLOW_PERIOD_MS} 毫秒），所以看起来像一条会呼吸的色带。</p>
 */
@EventBusSubscriber(modid = Yunxian.MODID, value = Dist.CLIENT)
public final class PackageTargetTooltip {

    private PackageTargetTooltip() {}

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof PackageItem))
            return;
        if (!stack.has(AllDataComponents.PACKAGE_ORDER_DATA))
            return;

        List<ItemStack> products;
        try {
            products = PackageProducts.resolve(Minecraft.getInstance().level, PackageItem.getOrderContext(stack));
        } catch (RuntimeException e) {
            // 悬浮提示里宁可少一行，也不能因为解析异常让客户端崩在物品栏上
            return;
        }
        if (products.isEmpty())
            return;

        // 主产物与副产物不再分两行：统一按「目标产物：a, b, c」列出来。
        // 产物本身是过滤器时，与网络文字同一套逻辑展开成「名字（内容）」，而不是只给一个名字。
        MutableComponent names = Component.empty();
        for (int i = 0; i < products.size(); i++) {
            if (i > 0)
                names.append(Component.literal(", "));
            names.append(FilterText.describe(products.get(i), true));
        }

        String text = Component.translatable("create_crystal_industry.package.target_products", names)
                .getString();
        event.getToolTip()
                .add(RoseQuartzGradient.gradient(text, System.currentTimeMillis()));
    }

    /**
     * 第 {@code index} 个字符（共 {@code length} 个）在给定时刻的玫瑰石英渐变色。
     * 供 Ponder 里展示「目标产物」的渐变文字复用，保证与包裹悬浮提示同款。
     */
    public static int quartzColorAt(int index, int length, long millis) {
        return RoseQuartzGradient.colorAt(index, length, millis);
    }
}
