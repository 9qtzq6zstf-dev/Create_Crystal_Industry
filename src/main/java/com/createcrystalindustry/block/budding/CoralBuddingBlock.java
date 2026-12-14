package com.createcrystalindustry.block.budding;

import java.util.function.Supplier;

import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingFamily.CoralGrowth;
import com.createcrystalindustry.budding.BuddingGrowthEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 珊瑚母岩：没有小/中/大芽与晶簇那套生长阶段，母岩直接长出成品——
 * 顶面长出珊瑚、四个侧面长出珊瑚扇，而且只有泡在水里才长（见
 * {@link BuddingFamily.GrowthRule#SUBMERGED}，与可燃冰母岩同一条规矩）。
 * <p>
 * 与 {@link GenericBuddingBlock} 的差别只有「生长那一步」：本类覆写 {@link #grow}，
 * 其余（方块实体、护目镜浮窗、比较器、随机刻的转化/传播、付费钩子）全部沿用父类。
 * <p>
 * 另加一条离水失活：判定与计时照抄原版 {@code CoralBlock}——六个邻格都没有水时，
 * {@link #updateShape} 与 {@link #getStateForPlacement} 排一次 60–100 tick 的延迟刻，
 * 到点仍没水就换成失活珊瑚母岩（{@link #deadBlock}，无功能、无方块实体）。
 * 失活母岩不会自己复活，只能靠别的珊瑚母岩的侵染转化（见 {@code BuddingFamilies#coral}）。
 */
public class CoralBuddingBlock extends GenericBuddingBlock {

    /** 这条家族的两种产物：顶面的珊瑚、四个侧面的珊瑚扇 */
    private final CoralGrowth coral;
    /** 离水失活后换成哪块方块 */
    private final Supplier<? extends Block> deadBlock;

    public CoralBuddingBlock(BuddingFamily family, Properties properties, CoralGrowth coral,
                             Supplier<? extends Block> deadBlock) {
        super(family, properties);
        this.coral = coral;
        this.deadBlock = deadBlock;
    }

    @Override
    protected void grow(ServerLevel level, BlockPos pos, RandomSource random) {
        BuddingGrowthEngine.tryGrowCoral(level, pos, random, growthDefinition(), this::payGrowthCost,
                coral.coral(), coral.fan());
    }

    // ==================== 离水失活（照抄原版 CoralBlock） ====================

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!scanForWater(level, pos)) {
            level.scheduleTick(pos, this, 60 + level.getRandom().nextInt(40));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!scanForWater(context.getLevel(), context.getClickedPos())) {
            context.getLevel().scheduleTick(context.getClickedPos(), this,
                    60 + context.getLevel().getRandom().nextInt(40));
        }
        return super.getStateForPlacement(context);
    }

    /**
     * 除了玩家放置，方块状态被直接写进区块时也会走到这里（{@code LevelChunk#setBlockState} 会调
     * {@code onPlace}）——珊瑚母岩的活化转化就是这么把它换成活母岩的。原版珊瑚块没有这条路径，
     * 所以也没有这个覆写；这里补上，免得转化出来的活母岩落在没水的地方却一直不死。
     */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                           boolean movedByPiston) {
        if (!scanForWater(level, pos)) {
            level.scheduleTick(pos, this, 60 + level.getRandom().nextInt(40));
        }
        super.onPlace(state, level, pos, oldState, movedByPiston);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!scanForWater(level, pos)) {
            // flags 2：只要把新方块同步给客户端，不额外触发邻块更新（与原版一致）
            level.setBlock(pos, deadBlock.get().defaultBlockState(), 2);
        }
    }

    /**
     * 六个邻格里有没有水。与原版 {@code CoralBlock#scanForWater} 完全一致：只看相邻格，
     * 不看自己这一格（所以整块埋在水里的母岩当然活着）。
     */
    private static boolean scanForWater(BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }
}
