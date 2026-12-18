package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.registry.ModBlocks;
import com.simibubi.create.content.logistics.packager.PackagerBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 机巧新生的气体打包机重写了 {@code useItemOn}，默认会把拿着共振链接站的右键吞掉。
 * 与 Create 打包机一致：机器还没被链接时放行，让原版放置流程接管。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.airtights.gaspackager.GasPackagerBlock", remap = false)
public abstract class GasPackagerBlockMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void yunxian$allowResonanceLinkPlacement(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                    Player player, InteractionHand hand, BlockHitResult hitResult,
                                                    CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (stack.getItem() != ModBlocks.RESONANCE_LINK.get()
                .asItem())
            return;
        if (state.hasProperty(PackagerBlock.LINKED) && state.getValue(PackagerBlock.LINKED))
            return;
        cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }
}
