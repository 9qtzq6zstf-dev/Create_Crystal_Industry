package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.item.NightVisionGogglesItem;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让蛙港也能戴上我们的夜视仪护目镜，和原版「手持护目镜右键蛙港」的彩蛋共用同一套行为。
 * <p>
 * Create 的触发点在 {@code FrogportBlockEntity#use(Player)}：{@code !goggles && AllItems.GOGGLES.isIn(主手)}
 * 时才戴，且 {@code RegisterItemEntry#isIn} 是<b>物品身份精确比较</b>（{@code asItem() == item}），
 * tag / 数据包都塞不进去。所以这里只把那一句 {@code isIn} 拓宽成「原版护目镜 或 我们的夜视仪」，
 * 音效、{@code notifyUpdate}、{@code SUCCESS} 全走上游原逻辑；另外在 {@code goggles} 旁边多记一份
 * 「戴的是哪种」，渲染时据此换模型（{@link NightVisionGogglesHolder}）。
 * <p>
 * 同理反向不成立：蛙港的护目镜装上后没法取下（Create 没有取下分支），所以这里只需要记「是不是夜视仪」。
 */
@Mixin(FrogportBlockEntity.class)
public abstract class FrogportBlockEntityMixin implements NightVisionGogglesHolder {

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

    @Redirect(
            method = "use(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/ItemEntry;"
                            + "isIn(Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    private boolean yunxian$acceptNightVisionGoggles(ItemEntry<?> entry, ItemStack stack) {
        if (entry.isIn(stack))
            return true;
        if (!(stack.getItem() instanceof NightVisionGogglesItem))
            return false;
        // 走到这里说明蛙港身上还没有护目镜（上游把 !goggles 写在 isIn 之前），直接记成夜视仪。
        yunxian$nightVisionGoggles = true;
        return true;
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
