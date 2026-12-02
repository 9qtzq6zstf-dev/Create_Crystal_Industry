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
 * 铜蛙港戴夜视仪护目镜时的头部模型（Flywheel 一路）：重定向 {@code updateGoggles} 里的
 * {@code Models.partial}，把 {@code copper_frogport/head_goggles} 换成我们的占位模型。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.copperFrogport.CopperFrogportVisual", remap = false)
public abstract class CopperFrogportVisualMixin {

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
}
