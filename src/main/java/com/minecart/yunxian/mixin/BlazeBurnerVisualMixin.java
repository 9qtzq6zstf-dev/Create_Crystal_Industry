package com.minecart.yunxian.mixin;

import com.minecart.yunxian.client.nightvision.NightVisionGogglePartials;
import com.minecart.yunxian.duck.NightVisionGogglesHolder;
import com.minecart.yunxian.duck.VisualBlockEntityAccess;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerVisual;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 燃烧室「护目镜」模型的 Flywheel 一路（开着可视化时走这里，BER 那条不画护目镜）。
 * <p>
 * {@code BlazeBurnerVisual#animate} 在 {@code blockEntity.goggles && goggles == null} 时新建护目镜实例，
 * 模型按 {@code isInert} 二选一。这里重定向 {@code Models.partial}：只在「小号护目镜」这一支、
 * 且方块实体记着夜视仪、且<b>当前热量低于 {@code FADING}（也就是确实还没点着）</b>时换成我们的模型；
 * 大号那一支原样返回，保持「点着的烈焰人暂不换外观」。
 * <p>
 * 用当前热量而不是 {@code isInert} 字段，是因为后者只在构造时算一次，炉子重新点着后不会更新。
 */
@Mixin(BlazeBurnerVisual.class)
public abstract class BlazeBurnerVisualMixin {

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
        if (partial != AllPartialModels.BLAZE_GOGGLES_SMALL)
            return Models.partial(partial);
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (blockEntity instanceof BlazeBurnerBlockEntity burner
                && burner instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles()
                && !burner.getHeatLevelForRender().isAtLeast(BlazeBurnerBlock.HeatLevel.FADING))
            return Models.partial(NightVisionGogglePartials.BLAZE_GOGGLES_SMALL);
        return Models.partial(partial);
    }
}
