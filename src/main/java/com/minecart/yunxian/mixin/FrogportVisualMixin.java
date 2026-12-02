package com.minecart.yunxian.mixin;

import com.minecart.yunxian.client.nightvision.NightVisionGogglePartials;
import com.minecart.yunxian.duck.NightVisionGogglesHolder;
import com.minecart.yunxian.duck.VisualBlockEntityAccess;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportVisual;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 蛙港的 Flywheel 路径：{@code FrogportVisual#updateGoggles} 在 goggles 翻成 true 的那一帧删掉旧头、
 * 用 {@code FROGPORT_HEAD_GOGGLES} 重建，这里把那次取模型换成我们的夜视仪头。
 * <p>
 * 同一段代码里「取下护目镜」的分支取的是 {@code FROGPORT_HEAD}，用模型身份判断，原样放过。
 */
@Mixin(FrogportVisual.class)
public abstract class FrogportVisualMixin {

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
}
