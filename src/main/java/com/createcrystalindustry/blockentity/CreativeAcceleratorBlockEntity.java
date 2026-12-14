package com.createcrystalindustry.blockentity;

import com.createcrystalindustry.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 创造催生器的方块实体：没有能量需求，也不参与相邻催生器的共享电量网络。
 * <p>
 * 父类的催生、成就与护目镜逻辑保持不变，只把电量相关的入口全部返回 0 / false。
 */
public class CreativeAcceleratorBlockEntity extends AcceleratorBlockEntity {
    public CreativeAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CREATIVE_ACCELERATOR.get(), pos, state);
    }

    @Override
    protected boolean requiresEnergy() {
        return false;
    }

    @Override
    protected boolean joinsEnergyNetwork() {
        return false;
    }

    @Override
    public int getEnergyStored() {
        return 0;
    }

    @Override
    public int getMaxEnergyStored() {
        return 0;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return false;
    }
}
