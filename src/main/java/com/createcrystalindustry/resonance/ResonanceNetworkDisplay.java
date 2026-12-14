package com.createcrystalindustry.resonance;

import java.util.UUID;

import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * 网络一变（成员被拆、白名单被包裹更新、成员被过滤器绑进别的网络）时，
 * 把贴在成员方块旁边的显示链接器立刻重算一次文本。
 * <p>
 * 为什么不让 Create 自己刷：显示链接器默认每 {@code 100} tick 才被动刷一次，
 * 而且被红石充能时<b>完全不刷</b>（{@code DisplayLinkBlockEntity#tick} 里的 POWERED 早退），
 * 于是拆掉一台共振链接站后，显示板上的那一行会一直挂着，看起来像“白名单没被去掉”。
 * 这里主动调 {@link DisplayLinkBlockEntity#updateGatheredData()}，与充能状态无关。
 * <p>
 * 只认「源方块就是成员本身」的显示链接器：它们贴在台子六面，一找一个准。
 */
public final class ResonanceNetworkDisplay {

    private ResonanceNetworkDisplay() {
    }

    public static void refresh(Level level, UUID network) {
        if (level == null || level.isClientSide || network == null)
            return;

        for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network, false)) {
            if (!link.freqId.equals(network) || !(link.blockEntity instanceof ResonanceNetworkMember))
                continue;

            BlockPos source = link.blockEntity.getBlockPos();
            for (Direction direction : Direction.values()) {
                if (level.getBlockEntity(source.relative(direction)) instanceof DisplayLinkBlockEntity displayLink
                        && displayLink.getSourcePosition()
                                .equals(source))
                    displayLink.updateGatheredData();
            }
        }
    }
}
