package com.createcrystalindustry.integration.anvilcraft;

import com.createcrystalindustry.blockentity.AcceleratorBlockEntity;
import dev.dubhe.anvilcraft.api.power.IPowerConsumer;
import dev.dubhe.anvilcraft.api.power.PowerGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * 电力催生器的 AnvilCraft 电网版本：作为 1 kW 的消费者接入电网，
 * 把电网电按 1 kW = 100 FE/t 注入相邻催生器共享的电量池。
 * <p>
 * 电网只在 {@code gridTick()} 里推进；是否真的有电由 {@link #isGridWorking()} 判断
 * （AnvilCraft 的 {@code PowerGrid} 在电网不工作时也会调用这个方法）。
 * 电量仍是催生器原有的 FE 缓冲，接入电网只是多了一个免费充电口，
 * 没有电网时原版 FE 行为完全不变。
 */
public class AnvilAcceleratorBlockEntity extends AcceleratorBlockEntity implements IPowerConsumer {
    /** 手册等价：1 kW = 100 FE/t，正好等于催生器一次操作的耗电。 */
    private static final int FE_PER_KILOWATT_TICK = 100;

    @Nullable
    private PowerGrid grid;

    public AnvilAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /**
     * 电网需求：电量池没满就要 1 kW；满了就不要再占发电量。
     * 电网不工作时也必须如实报需求，否则会被当成“不需要电”而白送电。
     */
    @Override
    public int getInputPower() {
        return getEnergyStored() < getMaxEnergyStored() ? 1 : 0;
    }

    @Override
    public void gridTick() {
        if (level == null || level.isClientSide || isRemoved() || !isGridWorking()) {
            return;
        }

        // PowerGrid 每 gridInterval() tick 才跑一次；一次补足这段时间的 100 FE/t。
        // receiveEnergy 每次最多收 100（单格 maxReceive），所以按操作次数循环。
        int interval = PowerGrid.gridInterval();
        for (int i = 0; i < interval; i++) {
            if (receiveEnergy(FE_PER_KILOWATT_TICK, false) <= 0) {
                break;
            }
        }
    }

    @Override
    public @Nullable Level getCurrentLevel() {
        return level;
    }

    @Override
    public BlockPos getPos() {
        return worldPosition;
    }

    @Override
    public void setGrid(@Nullable PowerGrid grid) {
        this.grid = grid;
    }

    @Override
    public @Nullable PowerGrid getGrid() {
        return grid;
    }
}
