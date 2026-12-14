package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensVisual;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import com.createcrystalindustry.duck.VisualInstancerAccess;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportVisual;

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
 * 蛙港的 Flywheel 路径：{@code FrogportVisual#updateGoggles} 在 goggles 翻成 true 的那一帧删掉旧头、
 * 用 {@code FROGPORT_HEAD_GOGGLES} 重建，这里把那次取模型换成我们的夜视仪头。
 * <p>
 * 同一段代码里「取下护目镜」的分支取的是 {@code FROGPORT_HEAD}，用模型身份判断，原样放过。
 * <p>
 * 另外每帧在 {@code beginFrame} 末尾把「镜片」这个独立实例同步到头部实例上（见 {@link NightVisionLensVisual}）：
 * Flywheel 的实例只有一份统一光照，镜片要满亮就得单独一个实例跟着头的 pose 走。
 */
@Mixin(FrogportVisual.class)
public abstract class FrogportVisualMixin {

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
        if (partial != AllPartialModels.FROGPORT_HEAD_GOGGLES)
            return Models.partial(partial);
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (blockEntity instanceof NightVisionGogglesHolder holder && holder.yunxian$isNightVisionGoggles())
            return Models.partial(NightVisionGogglePartials.FROGPORT_HEAD);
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
