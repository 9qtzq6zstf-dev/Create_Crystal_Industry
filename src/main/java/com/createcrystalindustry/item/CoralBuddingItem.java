package com.createcrystalindustry.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * 珊瑚母岩的物品形态。
 *
 * <p>珊瑚母岩只能在水中生长（生长定义里的 {@code requiresWater}），这条要求从方块外观上看不出来，
 * 所以物品提示里补一句「含水要求: 生长格必须是水源」。护目镜浮窗那行由
 * {@code BuddingGrowthHelper.appendWaterRequirement} 负责，两边共用同一个翻译键，
 * 与可燃冰母岩在水中才生长是同一套说法。</p>
 */
public class CoralBuddingItem extends BlockItem {

    /** 与护目镜浮窗共用，见 {@code BuddingGrowthHelper#appendWaterRequirement} */
    private static final String WATER_REQUIREMENT_KEY = "create_crystal_industry.goggles.requires_water";

    public CoralBuddingItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(WATER_REQUIREMENT_KEY).withStyle(ChatFormatting.GRAY));
    }
}
