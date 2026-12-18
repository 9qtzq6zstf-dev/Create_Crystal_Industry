package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createcrystalindustry.resonance.CompatReflection;
import com.createcrystalindustry.resonance.ResonanceLinkNotifications;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 机巧新生的气体打包机把气体包的拆包推迟到动画结束（{@code performPendingGasInsertion}），
 * 名字类自己覆写了 unwrapBox，Create unwrapBox 的返回点收不到。插入完成时用当时挂在
 * {@code previouslyUnwrapped} 上的包裹通知共振链接站。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.airtights.gaspackager.GasPackagerController", remap = false)
public abstract class GasPackagerControllerMixin {

    @Inject(method = "performPendingGasInsertion()V", at = @At("RETURN"))
    private void yunxian$notifyResonanceLink(CallbackInfo ci) {
        Object blockEntity = CompatReflection.readField(this, "blockEntity");
        if (!(blockEntity instanceof BlockEntity be))
            return;
        if (!(CompatReflection.invokeNoArg(blockEntity, "pendingUnwrappedPackage") instanceof ItemStack pkg))
            return;
        ResonanceLinkNotifications.notify(be.getLevel(), be.getBlockPos(), pkg);
    }
}
