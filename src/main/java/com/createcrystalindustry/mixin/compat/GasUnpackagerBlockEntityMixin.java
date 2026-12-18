package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createcrystalindustry.resonance.CompatReflection;
import com.createcrystalindustry.resonance.ResonanceLinkNotifications;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

/**
 * 机巧新生的气体拆包器在 tick 里动画结束时才把 pending 投递进目标容器；
 * tick 开始时记下「这一 tick 会投递」，结束时通知共振链接站。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.airtights.gaspackager.gasunpackager.GasUnpackagerBlockEntity", remap = false)
public abstract class GasUnpackagerBlockEntityMixin {

    @Unique
    private boolean yunxian$deliveryReady;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void yunxian$captureDelivery(CallbackInfo ci) {
        PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
        if (!self.animationInward || self.animationTicks != 1) {
            this.yunxian$deliveryReady = false;
            return;
        }
        Object pending = CompatReflection.readField(this, "pending");
        Object isEmpty = CompatReflection.invokeNoArg(pending, "isEmpty");
        this.yunxian$deliveryReady = !Boolean.TRUE.equals(isEmpty);
    }

    @Inject(method = "tick()V", at = @At("RETURN"))
    private void yunxian$notifyResonanceLink(CallbackInfo ci) {
        if (!this.yunxian$deliveryReady)
            return;
        this.yunxian$deliveryReady = false;
        PackagerBlockEntity self = (PackagerBlockEntity) (Object) this;
        ResonanceLinkNotifications.notify(self.getLevel(), self.getBlockPos(), self.previouslyUnwrapped);
    }
}
