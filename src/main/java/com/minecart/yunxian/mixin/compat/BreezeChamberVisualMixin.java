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
 * 风室「护目镜」模型的 Flywheel 一路，做法与 {@link BreezeCoolerVisualMixin} 相同。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezechamber.BreezeChamberVisual", remap = false)
public abstract class BreezeChamberVisualMixin {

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
            if (replacement != null) {
                return Models.partial(replacement);
            }
        }
        return Models.partial(partial);
    }
}
