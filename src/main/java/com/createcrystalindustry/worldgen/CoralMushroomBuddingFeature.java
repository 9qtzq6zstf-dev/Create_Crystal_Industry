package com.createcrystalindustry.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.CoralMushroomFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 原版珊瑚菇 + 珊瑚母岩替换：行为完全交给 {@link CoralMushroomFeature}，只在它长完之后补一步
 * （见 {@link CoralBuddingReplacer}）。
 */
public class CoralMushroomBuddingFeature extends CoralMushroomFeature {

    public CoralMushroomBuddingFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    protected boolean placeFeature(LevelAccessor level, RandomSource random, BlockPos origin, BlockState coral) {
        boolean placed = super.placeFeature(level, random, origin, coral);
        if (placed) {
            CoralBuddingReplacer.tryReplace(level, random, origin, coral);
        }
        return placed;
    }
}
