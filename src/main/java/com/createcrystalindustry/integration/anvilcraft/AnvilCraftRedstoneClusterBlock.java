package com.createcrystalindustry.integration.anvilcraft;

import com.createcrystalindustry.block.budding.RedstoneClusterBlock;
import com.createcrystalindustry.budding.BuddingFamily;
import dev.dubhe.anvilcraft.api.block.IBrokenCrystalsCluster;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 本模组红石晶簇的 AnvilCraft 兼容形态：额外实现 {@link IBrokenCrystalsCluster}，
 * 好让铁砧工艺的撼地「破坏模式」把它当作可破坏的晶簇处理（与紫水晶簇同等规则）。
 * <p>
 * 只用于 {@code Stage.CLUSTER}；{@link IBrokenCrystalsCluster#isFullyGrown} 沿用默认的恒为 true。
 */
public class AnvilCraftRedstoneClusterBlock extends RedstoneClusterBlock implements IBrokenCrystalsCluster {

    public AnvilCraftRedstoneClusterBlock(float height, float aabbOffset, BlockBehaviour.Properties properties,
                                          String stageKey, int signalStrength, BuddingFamily.Particles particles) {
        super(height, aabbOffset, properties, stageKey, signalStrength, particles);
    }
}
