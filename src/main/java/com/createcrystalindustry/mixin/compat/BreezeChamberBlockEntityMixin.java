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
 * 给机巧「风室」方块实体补「戴的是夜视仪护目镜」的标记，跟着它自己的 {@code write}/{@code read}
 * 存盘并同步到客户端。上游的 {@code goggles} 字段只记「有没有戴」，不区分谁家的护目镜，
 * 所以另开一个序列化键，互不影响。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezechamber.BreezeChamberBlockEntity", remap = false)
public abstract class BreezeChamberBlockEntityMixin implements NightVisionGogglesHolder {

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
