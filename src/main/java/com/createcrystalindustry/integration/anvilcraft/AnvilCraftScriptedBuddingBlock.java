package com.createcrystalindustry.integration.anvilcraft;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

import com.createcrystalindustry.block.budding.ScriptedBuddingBlock;
import com.createcrystalindustry.blockentity.budding.FluidTankBuddingBlockEntity;
import com.createcrystalindustry.budding.BuddingGrowthEngine;
import com.createcrystalindustry.budding.GrowthDefinition;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 脚本母岩（KubeJS）的 AnvilCraft 兼容形态：保留脚本可改的定义与全部原有随机刻行为，
 * 额外实现 {@link AnvilCraftBudding}。
 */
public class AnvilCraftScriptedBuddingBlock extends ScriptedBuddingBlock implements AnvilCraftBudding {

    public AnvilCraftScriptedBuddingBlock(ResourceLocation id, Supplier<GrowthDefinition> definition,
                                          BlockBehaviour.Properties properties) {
        super(id, definition, properties);
    }

    @Override
    public BuddingGrowthEngine.GrowthGate growthGate() {
        // 与随机刻那条路径同一规则：只有配了流体需求的脚本母岩才在生长前扣罐里的流体
        return growthDefinition().fluid() == null ? null : FluidTankBuddingBlockEntity::consumeGrowthCost;
    }

    @Override
    @Nullable
    public Block clusterBlock() {
        return growthDefinition().cluster();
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
