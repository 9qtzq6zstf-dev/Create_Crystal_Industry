package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.MechanicalArmGogglesAccess;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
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
 *   <li>{@code write} 是 public、没有提前返回，在 TAIL 旁边追加
 *       {@link NightVisionGogglesHolder#NBT_KEY}；</li>
 *   <li>{@code read} 同理是 protected，但它有一个<b>提前返回</b>：
 *       {@code ArmBlockEntity.java:555} 的 {@code if (!clientPacket) return;}。
 *       从磁盘加载（{@code loadAdditional} → {@code read(tag, registries, false)}）和客户端区块加载走的都是
 *       {@code clientPacket == false} 这条路，所以读取注入必须放在 HEAD——放在 TAIL 只会挂在方法最后一个
 *       RETURN 上，永远轮不到提前返回这一支，标记恒为 false，客户端就会把夜视仪护目镜当普通护目镜渲染。</li>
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

    /**
     * 必须是 HEAD：{@code ArmBlockEntity#read} 在 {@code !clientPacket} 时提前返回
     * （{@code ArmBlockEntity.java:555}），而磁盘加载与客户端区块加载都走那一条，
     * TAIL 只挂在方法末尾的 RETURN 上，永远取不到。
     */
    @Inject(
            method = "read(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;Z)V",
            at = @At("HEAD")
    )
    private void yunxian$readNightVisionGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                boolean clientPacket, CallbackInfo ci) {
        yunxian$nightVisionGoggles = tag.getBoolean(NBT_KEY);
    }
}
