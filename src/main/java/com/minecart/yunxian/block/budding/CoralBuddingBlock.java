package com.minecart.yunxian.block.budding;

import com.minecart.yunxian.budding.BuddingFamily;
import com.minecart.yunxian.budding.BuddingFamily.CoralGrowth;
import com.minecart.yunxian.budding.BuddingGrowthEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * 珊瑚母岩：没有小/中/大芽与晶簇那套生长阶段，母岩直接长出成品——
 * 顶面长出珊瑚、四个侧面长出珊瑚扇，而且只有泡在水里才长（见
 * {@link BuddingFamily.GrowthRule#SUBMERGED}，与可燃冰母岩同一条规矩）。
 * <p>
 * 与 {@link GenericBuddingBlock} 的差别只有「生长那一步」：本类覆写 {@link #grow}，
 * 其余（方块实体、护目镜浮窗、比较器、随机刻的转化/传播、付费钩子）全部沿用父类。
 */
public class CoralBuddingBlock extends GenericBuddingBlock {

    /** 这条家族的两种产物：顶面的珊瑚、四个侧面的珊瑚扇 */
    private final CoralGrowth coral;

    public CoralBuddingBlock(BuddingFamily family, Properties properties, CoralGrowth coral) {
        super(family, properties);
        this.coral = coral;
    }

    @Override
    protected void grow(ServerLevel level, BlockPos pos, RandomSource random) {
        BuddingGrowthEngine.tryGrowCoral(level, pos, random, growthDefinition(), this::payGrowthCost,
                coral.coral(), coral.fan());
    }
}
