package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.block.ResonanceLinkBlock;
import com.createcrystalindustry.registry.ModBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 机巧新生的气体解包机没有 linked 状态，也没有识别链接站；其 useItemOn 会把拿着共振链接站的
 * 右键吞掉。改为一台解包机还没挂共振链接站时放行，交给原版放置流程。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.airtights.gaspackager.gasunpackager.GasUnpackagerBlock", remap = false)
public abstract class GasUnpackagerBlockMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void yunxian$allowResonanceLinkPlacement(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hitResult,
                                                    CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (stack.getItem() != ModBlocks.RESONANCE_LINK.get()
                .asItem())
            return;
        if (ResonanceLinkBlock.findAttached(level, pos) != null)
            return;
        cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }
}
