package com.createcrystalindustry.block.budding;

import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.effect.ArclightSource;
import com.createcrystalindustry.effect.ExperienceParticles;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;

public class YunxianClusterBlock extends AmethystClusterBlock {

    @SuppressWarnings("unused")
    private final String stageKey;

    /** 粒子外观由家族声明：弧光石是电火花，经验家族是末地烛粒子，其余不冒 */
    private final BuddingFamily.Particles particles;

    /**
     * 参数即原版 {@code AmethystClusterBlock} 的那两个：碰撞箱由它们算出，
     * 取值见 {@code BuddingFamilies.Stage}（照抄原版，别自己改比例）。
     */
    public YunxianClusterBlock(float height, float aabbOffset, Properties properties, String stageKey,
                               BuddingFamily.Particles particles) {
        super(height, aabbOffset, properties);
        this.stageKey = stageKey;
        this.particles = particles;
    }

    /**
     * 芽/簇周围的粒子。走原版 {@link net.minecraft.world.level.block.Block#animateTick}：
     * 只在客户端、只对玩家附近的方块随机调用，所以这里不需要任何"离玩家多远"的判断。
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        switch (particles) {
            case ARCLIGHT_SPARKS -> ArclightSource.maybeSpark(level, pos, random);
            case EXPERIENCE -> ExperienceParticles.maybeBurst(level, pos, random);
            case NONE -> {
            }
        }
    }
}
