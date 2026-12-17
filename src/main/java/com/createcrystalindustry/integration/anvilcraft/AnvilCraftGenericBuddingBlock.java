package com.createcrystalindustry.integration.anvilcraft;

import com.createcrystalindustry.block.budding.GenericBuddingBlock;
import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingGrowthEngine;

import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 普通母岩的 AnvilCraft 兼容形态：所有行为及状态与 {@link GenericBuddingBlock} 完全一致，
 * 只是额外实现 {@link AnvilCraftBudding}，好在铁砧工艺撼地时被识别。
 */
public class AnvilCraftGenericBuddingBlock extends GenericBuddingBlock implements AnvilCraftBudding {

    public AnvilCraftGenericBuddingBlock(BuddingFamily family, BlockBehaviour.Properties properties,
                                         Block smallBud, Block mediumBud, Block largeBud, Block cluster) {
        super(family, properties, smallBud, mediumBud, largeBud, cluster);
    }

    @Override
    public BuddingGrowthEngine.GrowthGate growthGate() {
        return this::payGrowthCost;
    }

    @Override
    public Block clusterBlock() {
        return cluster;
    }

    // 必须显式重写：父类 BuddingAmethystBlock 被 AnvilCraft 的 mixin 注入了同名的「原版紫水晶」实现，
    // 父类具体方法优先于接口默认方法，不重写就会绕过 AnvilCraftBudding 的默认实现。
    @Override
    public void anvilcraft$tryGrowBuds(Level level, BlockPos pos, BlockState state) {
        AnvilCraftBudding.super.anvilcraft$tryGrowBuds(level, pos, state);
    }

    @Override
    public void anvilcraft$tryBreakClusters(Level level, BlockPos pos, BlockState state,
                                            BiConsumer<BlockPos, BlockState> breaker) {
        AnvilCraftBudding.super.anvilcraft$tryBreakClusters(level, pos, state, breaker);
    }
}
