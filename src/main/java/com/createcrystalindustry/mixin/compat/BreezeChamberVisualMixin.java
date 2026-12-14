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
 * 风室「护目镜」模型的 Flywheel 一路，做法与 {@link BreezeCoolerVisualMixin} 相同（含镜片同步）。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezechamber.BreezeChamberVisual", remap = false)
public abstract class BreezeChamberVisualMixin {

    @Shadow
    private TransformedInstance goggles;

    @Shadow
    private PartialModel gogglesModel;

    @Unique
    private NightVisionLensVisual yunxian$lensVisual;

    @Redirect(
            method = "animate",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/engine_room/flywheel/lib/model/Models;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;)"
                            + "Ldev/engine_room/flywheel/api/model/Model;"
            )
    )
    private Model yunxian$nightVisionGoggles(PartialModel partial) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (blockEntity instanceof NightVisionGogglesHolder holder && holder.yunxian$isNightVisionGoggles()) {
            PartialModel replacement = NightVisionGogglePartials.breezeChamberGoggles(partial.modelLocation());
            if (replacement != null)
                return Models.partial(replacement);
        }
        return Models.partial(partial);
    }

    @Inject(
            method = "beginFrame(Ldev/engine_room/flywheel/api/visual/DynamicVisual$Context;)V",
            at = @At("TAIL")
    )
    private void yunxian$syncLens(DynamicVisual.Context context, CallbackInfo ci) {
        PartialModel lens = null;
        PartialModel body = gogglesModel;
        if (body != null) {
            BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
            if (blockEntity instanceof NightVisionGogglesHolder holder && holder.yunxian$isNightVisionGoggles()) {
                PartialModel replacement = NightVisionGogglePartials.breezeChamberGoggles(body.modelLocation());
                if (replacement != null)
                    lens = NightVisionGogglePartials.lensFor(replacement);
            }
        }
        if (lens == null) {
            if (yunxian$lensVisual != null)
                yunxian$lensVisual.clear();
            return;
        }
        if (yunxian$lensVisual == null)
            yunxian$lensVisual = new NightVisionLensVisual();
        yunxian$lensVisual.sync(((VisualInstancerAccess) (Object) this).yunxian$instancerProvider(), lens, goggles);
    }

    @Inject(method = "_delete()V", at = @At("HEAD"))
    private void yunxian$clearLens(CallbackInfo ci) {
        if (yunxian$lensVisual != null) {
            yunxian$lensVisual.clear();
            yunxian$lensVisual = null;
        }
    }
}
