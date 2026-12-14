package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.item.NightVisionGogglesItem;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 机巧「风室」的夜视仪护目镜支持，做法与 {@link BreezeCoolerBlockMixin} 完全一致：
 * 放宽上游的 {@code AllItems.GOGGLES.isIn(主手)}，原逻辑（音效、{@code notifyUpdate}、{@code SUCCESS}）不动，
 * 只额外记一份「戴的是夜视仪」的标记供渲染换模型。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezechamber.BreezeChamberBlock", remap = false)
public abstract class BreezeChamberBlockMixin {

    private static final String USE_ITEM_ON = "useItemOn(Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;";

    @Inject(method = USE_ITEM_ON, at = @At("HEAD"))
    private void yunxian$wearNightVisionGoggles(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                Player player, InteractionHand hand, BlockHitResult hitResult,
                                                CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (stack.getItem() instanceof NightVisionGogglesItem
                && level.getBlockEntity(pos) instanceof NightVisionGogglesHolder holder) {
            holder.yunxian$setNightVisionGoggles(true);
        }
    }

    @Redirect(
            method = USE_ITEM_ON,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/ItemEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    private boolean yunxian$acceptNightVisionGoggles(ItemEntry<?> entry, ItemStack stack) {
        return entry.isIn(stack) || stack.getItem() instanceof NightVisionGogglesItem;
    }

    @Inject(method = USE_ITEM_ON, at = @At("RETURN"))
    private void yunxian$takeOffNightVisionGoggles(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                   Player player, InteractionHand hand, BlockHitResult hitResult,
                                                   CallbackInfoReturnable<ItemInteractionResult> cir) {
        if ((stack.isEmpty() || AllItems.GOGGLES.isIn(stack))
                && level.getBlockEntity(pos) instanceof NightVisionGogglesHolder holder) {
            holder.yunxian$setNightVisionGoggles(false);
        }
    }
}
