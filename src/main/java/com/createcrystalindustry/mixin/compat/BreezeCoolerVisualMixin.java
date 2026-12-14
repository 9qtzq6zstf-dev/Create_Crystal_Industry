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
 * 风凉机「护目镜」模型的 Flywheel 一路：重定向 {@code animate} 里的 {@code Models.partial}，
 * 把它的 {@code goggles} / {@code goggles_small} 换成夜视仪占位模型，其余模型原样放行。
 * <p>
 * 方块实体从 {@link VisualBlockEntityAccess} 拿（由 {@code AbstractBlockEntityVisualMixin} 提供）。
 * <p>
 * 镜片自发光：{@code animate} 只在「创建实例 / 大小号换型」那几帧才会调 {@code Models.partial}，
 * 不能指望它每帧告诉我们当前戴的是哪个模型，所以 {@code beginFrame} 末尾直接读
 * {@link #gogglesModel}（CCB 自己记录的当前护目镜模型）推导镜片，再交给
 * {@link NightVisionLensVisual} 同步（满亮、bias 排在本体之后）。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerVisual", remap = false)
public abstract class BreezeCoolerVisualMixin {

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
            PartialModel replacement = NightVisionGogglePartials.breezeCoolerGoggles(partial.modelLocation());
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
                PartialModel replacement = NightVisionGogglePartials.breezeCoolerGoggles(body.modelLocation());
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
