package com.createcrystalindustry.integration.anvilcraft;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

import com.createcrystalindustry.block.budding.CoralBuddingBlock;
import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingFamily.CoralGrowth;
import com.createcrystalindustry.budding.BuddingGrowthEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 珊瑚母岩的 AnvilCraft 兼容形态：保留离水失活等全部原有行为，额外实现
 * {@link AnvilCraftBudding}。
 */
public class AnvilCraftCoralBuddingBlock extends CoralBuddingBlock implements AnvilCraftBudding {

    private final CoralGrowth coral;

    public AnvilCraftCoralBuddingBlock(BuddingFamily family, BlockBehaviour.Properties properties,
                                       CoralGrowth coral, Supplier<? extends Block> deadBlock) {
        super(family, properties, coral, deadBlock);
        this.coral = coral;
    }

    @Override
    public BuddingGrowthEngine.GrowthGate growthGate() {
        return this::payGrowthCost;
    }

    @Override
    @Nullable
    public Block clusterBlock() {
        return null;
    }

    /**
     * 珊瑚母岩没有芽/簇阶段，产物是珊瑚与珊瑚扇：撼地催熟直接走珊瑚那套生长判定
     * （照常检查泡水、目标格是水、光照、环境与付费，只把概率按 1 处理）。
     */
    @Override
    public void anvilcraft$tryGrowBuds(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BuddingGrowthEngine.tryGrowCoral(serverLevel, pos, level.getRandom(),
                growthDefinition().withChance(1), growthGate(), coral.coral(), coral.fan());
    }

    // 必须显式重写：父类 BuddingAmethystBlock 被 AnvilCraft 的 mixin 注入了同名的「原版紫水晶」实现，
    // 父类具体方法优先于接口默认方法，不重写就会绕过 AnvilCraftBudding 的默认实现。
    @Override
    public void anvilcraft$tryBreakClusters(Level level, BlockPos pos, BlockState state,
                                            BiConsumer<BlockPos, BlockState> breaker) {
        AnvilCraftBudding.super.anvilcraft$tryBreakClusters(level, pos, state, breaker);
    }
}
