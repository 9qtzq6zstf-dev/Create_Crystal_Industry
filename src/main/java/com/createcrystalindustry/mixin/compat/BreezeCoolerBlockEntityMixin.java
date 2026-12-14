package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.duck.NightVisionGogglesHolder;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 给机巧的「风凉机」方块实体补一个「戴的是夜视仪护目镜」的标记，并且跟着它自己的
 * {@code write}/{@code read} 一起存盘、一起走方块实体的同步包。
 * <p>
 * 上游自己已经有一个 {@code goggles} 布尔（序列化键 {@code "Goggles"}），但它只记「有没有戴」，
 * 不区分戴的是谁家的；渲染要换模型就得知道这一点，所以另开一个键，互不干扰。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerBlockEntity", remap = false)
public abstract class BreezeCoolerBlockEntityMixin implements NightVisionGogglesHolder {

    private static final String WRITE = "write(Lnet/minecraft/nbt/CompoundTag;"
            + "Lnet/minecraft/core/HolderLookup$Provider;Z)V";
    private static final String READ = "read(Lnet/minecraft/nbt/CompoundTag;"
            + "Lnet/minecraft/core/HolderLookup$Provider;Z)V";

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

    @Inject(method = WRITE, at = @At("TAIL"))
    private void yunxian$writeNightVisionGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                 boolean clientPacket, CallbackInfo ci) {
        if (yunxian$nightVisionGoggles) {
            tag.putBoolean(NBT_KEY, true);
        }
    }

    @Inject(method = READ, at = @At("TAIL"))
    private void yunxian$readNightVisionGoggles(CompoundTag tag, HolderLookup.Provider registries,
                                                boolean clientPacket, CallbackInfo ci) {
        yunxian$nightVisionGoggles = tag.getBoolean(NBT_KEY);
    }
}
