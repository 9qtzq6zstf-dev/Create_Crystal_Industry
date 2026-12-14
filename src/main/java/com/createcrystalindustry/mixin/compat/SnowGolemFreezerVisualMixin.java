package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import com.simibubi.create.AllPartialModels;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 流体包裹的「雪傀儡冷却室」戴夜视仪护目镜时的头部模型（Flywheel 一路）。
 * <p>
 * 与 BER 那一路（{@link SnowGolemFreezerRendererMixin}）同样的范围：小号与大号都换
 * （雪傀儡没升温时用 {@code BLAZE_GOGGLES_SMALL}，升温变大后用 {@code BLAZE_GOGGLES}）。
 * <p>
 * 冷却室的 {@code animate} 每帧调 {@code updateInstance(instance, previousModel, nextModel)}，
 * 头、护目镜、帽子都走这一条；所以在这里重定向 {@code Models.partial}，按模型身份只挑护目镜换。
 * 方块实体由 {@link VisualBlockEntityAccess} 取——{@code AbstractBlockEntityVisual} 上的那个 mixin
 * 是主配置里常驻的，不依赖流体包裹在不在。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.processing.snowGolemFreezer.SnowGolemFreezerVisual", remap = false)
public abstract class SnowGolemFreezerVisualMixin {

    private static final String UPDATE_INSTANCE = "updateInstance("
            + "Ldev/engine_room/flywheel/lib/instance/TransformedInstance;"
            + "Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
            + "Ldev/engine_room/flywheel/lib/model/baked/PartialModel;)"
            + "Ldev/engine_room/flywheel/lib/instance/TransformedInstance;";

    @Redirect(
            method = UPDATE_INSTANCE,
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
            if (partial == AllPartialModels.BLAZE_GOGGLES_SMALL) {
                return Models.partial(NightVisionGogglePartials.BLAZE_GOGGLES_SMALL);
            }
            if (partial == AllPartialModels.BLAZE_GOGGLES) {
                return Models.partial(NightVisionGogglePartials.FLUIDLOGISTICS_FREEZER_GOGGLES);
            }
        }
        return Models.partial(partial);
    }
}
