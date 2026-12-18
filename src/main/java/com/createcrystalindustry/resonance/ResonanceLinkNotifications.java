package com.createcrystalindustry.resonance;

import com.createcrystalindustry.block.ResonanceLinkBlock;
import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 拆包成功时把包裹递给打包机所贴的共振链接站（闪烁 + 更新产物白名单本体在
 * {@link ResonanceLinkBlockEntity#onPackageContents(ItemStack)} 里）。
 */
public final class ResonanceLinkNotifications {

    private ResonanceLinkNotifications() {
    }

    public static void notify(Level level, BlockPos packagerPos, ItemStack packageStack) {
        if (level == null || level.isClientSide || packageStack == null || packageStack.isEmpty())
            return;
        BlockPos linkPos = ResonanceLinkBlock.findAttached(level, packagerPos);
        if (linkPos == null)
            return;
        if (level.getBlockEntity(linkPos) instanceof ResonanceLinkBlockEntity link)
            link.onPackageContents(packageStack);
    }
}
