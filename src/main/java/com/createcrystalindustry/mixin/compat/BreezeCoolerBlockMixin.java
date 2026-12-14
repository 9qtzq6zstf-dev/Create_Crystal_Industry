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
 * 机巧的「风凉机」也能戴我们的夜视仪护目镜，和 Create 的烈焰人燃烧室同一套思路：
 * 上游的判定是 {@code AllItems.GOGGLES.isIn(主手)}，这里把那一句放宽成「Create 的护目镜 或 我们的夜视仪」，
 * 之后的音效、{@code notifyUpdate}、{@code SUCCESS} 全走上游原逻辑，我们只在旁边多记一份
 * 「戴的是夜视仪」的标记，渲染时据此换模型（见 {@link BreezeCoolerRendererMixin}）。
 * <p>
 * 三个注入点各管一件事：
 * <ul>
 *   <li>HEAD：主手是我们的夜视仪时先记标记（此时上游还没调 {@code setGoggles}），保证紧随其后的
 *       {@code notifyUpdate} 把标记一起同步给客户端；</li>
 *   <li>{@code ItemEntry#isIn} 的重定向：让上游把我们认成护目镜；</li>
 *   <li>RETURN：空手（上游摘下护目镜的唯一入口）或者用 Create 护目镜覆盖时，把标记清掉。</li>
 * </ul>
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerBlock", remap = false)
public abstract class BreezeCoolerBlockMixin {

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
        // 上游没有「只摘某一种」的概念：空手会把护目镜整个摘掉，换回 Create 护目镜则覆盖掉我们的标记
        if ((stack.isEmpty() || AllItems.GOGGLES.isIn(stack))
                && level.getBlockEntity(pos) instanceof NightVisionGogglesHolder holder) {
            holder.yunxian$setNightVisionGoggles(false);
        }
    }
}
