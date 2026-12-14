package com.createcrystalindustry.block;

import com.createcrystalindustry.effect.ExperienceParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 经验矿石与深层经验矿石共用的方块：普通矿石加一层末地烛粒子。
 * <p>
 * 粒子复用 {@link ExperienceParticles}——位置、概率与速度都和 Create 的经验块一致，
 * 经验母岩与经验晶簇用的也是它，所以这里只调用、不重写数值。
 * <p>
 * 走原版的 {@code animateTick}：只在客户端、只对玩家附近的方块随机调用，
 * 所以不需要判断距离，服务端一次都不会执行。
 */
public class ExperienceOreBlock extends Block {

    public ExperienceOreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        ExperienceParticles.maybeBurst(level, pos, random);
    }
}
