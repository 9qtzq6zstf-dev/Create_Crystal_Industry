package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensVisual;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import com.createcrystalindustry.duck.VisualInstancerAccess;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 铜蛙港戴夜视仪护目镜时的头部模型（Flywheel 一路）：重定向 {@code updateGoggles} 里的
 * {@code Models.partial}，把 {@code copper_frogport/head_goggles} 换成我们的占位模型。
 * <p>
 * 镜片自发光同普通蛙港：每帧在 {@code beginFrame} 末尾把镜片实例同步到头部实例上。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.copperFrogport.CopperFrogportVisual", remap = false)
public abstract class CopperFrogportVisualMixin {

    @Shadow
    private TransformedInstance head;

    @Unique
    private NightVisionLensVisual yunxian$lensVisual;

    @Redirect(
            method = "updateGoggles",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/engine_room/flywheel/lib/model/Models;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;)"
                            + "Ldev/engine_room/flywheel/api/model/Model;"
            )
    )
    private Model yunxian$nightVisionHead(PartialModel partial) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (blockEntity instanceof NightVisionGogglesHolder holder && holder.yunxian$isNightVisionGoggles()) {
            PartialModel replacement = NightVisionGogglePartials.fluidlogisticsFrogportHead(partial.modelLocation());
            if (replacement != null) {
                return Models.partial(replacement);
            }
        }
        return Models.partial(partial);
    }

    @Inject(
            method = "beginFrame(Ldev/engine_room/flywheel/api/visual/DynamicVisual$Context;)V",
            at = @At("TAIL")
    )
    private void yunxian$syncLens(DynamicVisual.Context context, CallbackInfo ci) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        boolean nightVision = blockEntity instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
        if (!nightVision) {
            if (yunxian$lensVisual != null)
                yunxian$lensVisual.clear();
            return;
        }
        if (yunxian$lensVisual == null)
            yunxian$lensVisual = new NightVisionLensVisual();
        yunxian$lensVisual.sync(((VisualInstancerAccess) (Object) this).yunxian$instancerProvider(),
                NightVisionGogglePartials.FROGPORT_HEAD_LENS, head);
    }

    @Inject(method = "_delete()V", at = @At("HEAD"))
    private void yunxian$clearLens(CallbackInfo ci) {
        if (yunxian$lensVisual != null) {
            yunxian$lensVisual.clear();
            yunxian$lensVisual = null;
        }
    }
}
