package com.createcrystalindustry.compat;

import com.createcrystalindustry.block.SmartTemperatureChamberBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 智能温控室对“机巧新生”气密反应釜的“无视温度”兼容。
 * <p>
 * 机巧新生在 {@code ReactorKettleCraftPlanner#planInputs()} 用
 * {@code TemperatureRecipeData#test} 卡温度；这里的旁路只在配方计划器、
 * 温度数据两处 mixin 之间传递，不改变温度本身，也不影响工作盆。
 * <p>
 * 采样范围按机巧新生的结构判定来：反应釜核心下方偏移 (-1, -2, -1) 起的 3×3。
 * 温控室沿用工作盆那套只读方块状态的做法，不额外查询方块实体。
 */
public final class HeatlessReactorKettleCompat {

    /**
     * 温控室供热时置位；温度数据在紧接着的 test 调用中消费并清除。
     * 用 ThreadLocal 隔离服务端线程与可能的并行配方匹配。
     */
    private static final ThreadLocal<Boolean> BYPASS_TEMPERATURE =
            ThreadLocal.withInitial(() -> Boolean.FALSE);

    private HeatlessReactorKettleCompat() {
    }

    /**
     * 反应釜是否处在供热中的智能温控室的采样范围内。
     *
     * @param kettle 气密反应釜的方块实体
     * @return 3×3 采样范围内至少有一台正在供热的智能温控室
     */
    public static boolean isHeatedByChamber(BlockEntity kettle) {
        Level level = kettle.getLevel();
        if (level == null) {
            return false;
        }
        BlockPos minimum = kettle.getBlockPos().offset(-1, -2, -1);
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                BlockPos sample = minimum.offset(x, 0, z);
                if (!level.isLoaded(sample)) {
                    return false;
                }
                BlockState state = level.getBlockState(sample);
                if (state.getBlock() instanceof SmartTemperatureChamberBlock
                        && state.getValue(SmartTemperatureChamberBlock.HEAT_LEVEL) != HeatLevel.NONE) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 在配方计划器即将检查温度的调用前，标记这一次检查放行。 */
    public static void armTemperatureBypass() {
        BYPASS_TEMPERATURE.set(Boolean.TRUE);
    }

    /**
     * 温度数据检查是否放行，并清除本次标记。
     * 清除是为了避免计划器未走到 test 时标记残留到后续无关的温度检查。
     */
    public static boolean consumeTemperatureBypass() {
        if (!BYPASS_TEMPERATURE.get()) {
            return false;
        }
        BYPASS_TEMPERATURE.remove();
        return true;
    }
}
