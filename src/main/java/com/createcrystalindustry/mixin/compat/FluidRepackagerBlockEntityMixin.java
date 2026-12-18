package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.resonance.ResonanceLinkNotifications;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 流体包裹的重打包机在混合目标容器上会真正拆包（{@code deliverSinglePackage}）；
 * 拆成功时同样通知贴着它的共振链接站。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.fluidPackager.repackager.FluidRepackagerBlockEntity", remap = false)
public abstract class FluidRepackagerBlockEntityMixin {

    @Inject(method = "deliverSinglePackage(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/Direction;)Z",
            at = @At("RETURN"))
    private void yunxian$notifyResonanceLink(ItemStack pkg, BlockPos targetPos, BlockState targetState,
            BlockEntity targetBE, Direction facing, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ())
            return;
        PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
        ResonanceLinkNotifications.notify(self.getLevel(), self.getBlockPos(), pkg);
    }
}
