package com.createcrystalindustry.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * 机械动力经验块那种末地烛粒子，挂在经验母岩与经验芽/晶簇的 {@code animateTick} 上。
 * <p>
 * 位置、概率与速度都照抄机械动力的 {@code ExperienceBlock#animateTick}（Create 6.0.10）：
 * 每 tick 1/5 概率，在方块中心 ±0.55 的立方体内撒一颗 {@code END_ROD}，速度是高斯 ×0.005。
 * 没有直接调用它，是因为那几个工具方法在 {@code net.createmod.catnip.math.VecHelper} 里，
 * 而 catnip 并不在本项目的编译类路径上（Create 的 jar 里也没有这个包），
 * 所以这里按同样的数值复刻了一遍。改数值前请注意：这套数值决定的就是「和机械动力一样」。
 * <p>
 * 走原版 {@code Block#animateTick}：只在客户端、只对玩家附近的方块调用，
 * 不需要自己扫区块，也不需要方块实体或渲染器。
 */
public final class ExperienceParticles {

    /** 每次 {@code animateTick} 撒粒子的概率（1/N），照抄 Create */
    private static final int BURST_CHANCE = 5;

    /** 撒点范围的半宽（方块中心起算），照抄 Create 的 {@code offsetRandomly(ZERO, rand, .75)} */
    private static final double OFFSET = 0.75D;

    /** 逐分量夹取的上限，照抄 Create 的 {@code clampComponentWise(vec, .55)} */
    private static final double LIMIT = 0.55D;

    /** 初速倍率，照抄 Create 的 {@code nextGaussian() * 0.005} */
    private static final double SPEED = 0.005D;

    private ExperienceParticles() {
    }

    /**
     * 按概率在方块中心附近撒一颗末地烛粒子。调用点只应是各经验方块的 {@code animateTick}（客户端）。
     * <p>
     * 夹取后粒子分布在「中心 ±0.55」的立方体里，所以满方块（母岩）会有一部分粒子从顶面与侧面露出来，
     * 交叉面形状的芽/晶簇则基本整颗都在外面——与机械动力经验块的观感一致。
     */
    public static void maybeBurst(Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(BURST_CHANCE) != 0) {
            return;
        }
        double x = pos.getX() + 0.5D + clamp(offset(random));
        double y = pos.getY() + 0.5D + clamp(offset(random));
        double z = pos.getZ() + 0.5D + clamp(offset(random));
        level.addParticle(ParticleTypes.END_ROD, x, y, z,
                random.nextGaussian() * SPEED,
                random.nextGaussian() * SPEED,
                random.nextGaussian() * SPEED);
    }

    /** 均匀落在 [-OFFSET, OFFSET] 里的偏移，对应 Create 的 {@code offsetRandomly} */
    private static double offset(RandomSource random) {
        return (random.nextFloat() - 0.5F) * 2.0F * OFFSET;
    }

    /** 逐分量夹到 ±LIMIT，对应 Create 的 {@code clampComponentWise} */
    private static double clamp(double value) {
        return Math.max(-LIMIT, Math.min(LIMIT, value));
    }
}
