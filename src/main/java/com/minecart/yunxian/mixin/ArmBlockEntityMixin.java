package com.minecart.yunxian.mixin;

import com.minecart.yunxian.duck.MechanicalArmGogglesAccess;
import com.minecart.yunxian.duck.NightVisionGogglesHolder;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 动力臂上「戴的是哪种护目镜」的额外状态，做法与蛙港那份一致（见
 * {@link FrogportBlockEntityMixin}），只是 Create 这边的写法略有差别：
 * <ul>
 *   <li>{@code goggles} 是包可见字段（{@code ArmBlockEntity.java:66}），这里 @Shadow 出来给
 *       {@link MechanicalArmGogglesAccess} 用；</li>
 *   <li>{@code write/read} 是 public / protected，NBT 键 {@code "Goggles"} 由上游照写，我们在 TAIL 旁边
 *       追加 {@link NightVisionGogglesHolder#NBT_KEY}。</li>
 * </ul>
 */
@Mixin(ArmBlockEntity.class)
public abstract class ArmBlockEntityMixin implements NightVisionGogglesHolder, MechanicalArmGogglesAccess {

    @Shadow
    boolean goggles;

    @Unique
    private boolean yunxian$nightVisionGoggles;

    @Override
    public boolean yunxian$isNightVisionGoggles() {
        return yunxian$nightVisionGoggles;
    }

    @Override
    public void yunxian$setNightVisionGoggles(boolean value) {
        yunxian$nightVisionGoggles = value;
    }

    @Override
    public boolean yunxian$hasCreateGoggles() {
        return goggles;
    }

    @Inject(
            method = "write(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            at = @At("TAIL")
    )
    private void yunxian$writeNightVisionGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                 boolean clientPacket, CallbackInfo ci) {
        if (yunxian$nightVisionGoggles)
            tag.putBoolean(NBT_KEY, true);
    }

    @Inject(
            method = "read(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            at = @At("TAIL")
    )
    private void yunxian$readNightVisionGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                boolean clientPacket, CallbackInfo ci) {
        yunxian$nightVisionGoggles = tag.getBoolean(NBT_KEY);
    }
}
