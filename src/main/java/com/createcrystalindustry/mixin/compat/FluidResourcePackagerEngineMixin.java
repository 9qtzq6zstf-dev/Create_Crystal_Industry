package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.resonance.CompatReflection;
import com.createcrystalindustry.resonance.ResonanceLinkNotifications;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import net.minecraft.world.item.ItemStack;

/**
 * 流体包裹：Create 打包机拆流体包时，流体包裹的 mixin 会取消 Create 的 unwrapBox 并转给
 * {@code ResourcePackagerEngine.unpack(ResourcePackager, box, simulate)}；Create 的
 * unwrapBox 返回点因此收不到通知。在真正替换（simulate=false 且返回 true）后通知共振链接站。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.packageResource.ResourcePackagerEngine", remap = false)
public abstract class FluidResourcePackagerEngineMixin {

    @Inject(method = "unpack", at = @At("RETURN"))
    private static void yunxian$notifyResonanceLink(@Coerce Object packager, ItemStack packageStack, boolean simulate,
            CallbackInfoReturnable<Boolean> cir) {
        if (simulate || !cir.getReturnValueZ())
            return;
        if (!(CompatReflection.invokeNoArg(packager, "owner") instanceof PackagerBlockEntity owner))
            return;
        ResonanceLinkNotifications.notify(owner.getLevel(), owner.getBlockPos(), packageStack);
    }
}
