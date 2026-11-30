package com.minecart.yunxian.block;

import com.minecart.yunxian.blockentity.CreativeAcceleratorBlockEntity;
import com.minecart.yunxian.registry.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 创造催生器：不耗电、不加入相邻催生器的共享电量网络的电力催生器变体。
 * <p>
 * 外观直接复用电力催生器的模型与贴图（模型子文件只换贴图路径），
 * 因此没有连接材质；行为上只跳过电量结算，催生与成就逻辑仍走父类。
 */
public class CreativeAcceleratorBlock extends AcceleratorBlock {
    public static final MapCodec<CreativeAcceleratorBlock> CODEC =
            simpleCodec(CreativeAcceleratorBlock::new);

    public CreativeAcceleratorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeAcceleratorBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<?> tickerType() {
        return ModBlockEntities.CREATIVE_ACCELERATOR.get();
    }
}
