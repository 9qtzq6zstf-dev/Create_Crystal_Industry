package com.minecart.yunxian.mixin.compat;

import com.minecart.yunxian.client.nightvision.NightVisionGogglePartials;
import com.minecart.yunxian.duck.NightVisionGogglesHolder;
import com.minecart.yunxian.duck.VisualBlockEntityAccess;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 风凉机「护目镜」模型的 Flywheel 一路：重定向 {@code animate} 里的 {@code Models.partial}，
 * 把它的 {@code goggles} / {@code goggles_small} 换成夜视仪占位模型，其余模型原样放行。
 * <p>
 * 方块实体从 {@link VisualBlockEntityAccess} 拿（由 {@code AbstractBlockEntityVisualMixin} 提供）。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerVisual", remap = false)
public abstract class BreezeCoolerVisualMixin {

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
            if (replacement != null) {
                return Models.partial(replacement);
            }
        }
        return Models.partial(partial);
    }
}
