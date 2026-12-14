package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerVisual;

import dev.engine_room.flywheel.api.model.Model;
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
 * 燃烧室「护目镜」模型的 Flywheel 一路（开着可视化时走这里，BER 那条不画护目镜）。
 * <p>
 * 上游这里有个 bug：{@code animate} 只在 {@code blockEntity.goggles && goggles == null} 时新建护目镜实例，
 * 模型按 {@code isInert} 二选一；而 {@code isInert} 在构造时按 {@code SMOULDERING} 算出来、之后再也不更新，
 * 所以可视化这条路永远只建小号护目镜，点着后大号一次都不会出现（BER 路径则是每帧按热量选的，所以开光影反而能看见）。
 * <p>
 * 我们做两件事：
 * <ol>
 *   <li>按<b>当前热量</b>决定该用哪一支：{@code FADING} 以上用大号、否则小号（不再信上游那个陈旧的 {@code isInert}）；</li>
 *   <li>在 {@code animate} 开头比对目标模型与已建实例所用的模型，不一致就先 {@code delete()} 掉，让上游随后那段
 *       {@code goggles == null} 的创建逻辑用我们的模型重建——这样未点着 ↔ 点着来回切换时，大小号也能跟着换。</li>
 * </ol>
 * 模型替换仍然走 {@code Models.partial} 的重定向，只认 Create 那两支护目镜 partial，别的 partial 原样放行。
 */
@Mixin(BlazeBurnerVisual.class)
public abstract class BlazeBurnerVisualMixin {

    /** 上游建好的护目镜实例；这里要能主动删掉它，让上游用正确的模型重建。 */
    @Shadow
    private TransformedInstance goggles;

    /** 当前实例是按哪支模型建的（上游没有记录，只能自己记）。 */
    @Unique
    private PartialModel yunxian$appliedGoggles;

    @Inject(method = "animate(F)V", at = @At("HEAD"))
    private void yunxian$rebuildNightVisionGoggles(float partialTicks, CallbackInfo ci) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (!(blockEntity instanceof NightVisionGogglesHolder holder) || !holder.yunxian$isNightVisionGoggles()) {
            yunxian$appliedGoggles = null;
            return;
        }
        PartialModel desired = yunxian$nightVisionModel((BlazeBurnerBlockEntity) blockEntity);
        if (goggles != null && desired != yunxian$appliedGoggles) {
            goggles.delete();
            goggles = null;
        }
        yunxian$appliedGoggles = desired;
    }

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
        if (blockEntity instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles()
                && (partial == AllPartialModels.BLAZE_GOGGLES_SMALL || partial == AllPartialModels.BLAZE_GOGGLES)) {
            return Models.partial(yunxian$nightVisionModel((BlazeBurnerBlockEntity) blockEntity));
        }
        return Models.partial(partial);
    }

    /**
     * 戴夜视仪时当前热量该用哪支模型：{@code FADING} 以上（头变大）用大号，否则小号。
     * <p>
     * 按 {@code getHeatLevelForRender()} 现算，而不是用上游那个只在构造时赋值一次的 {@code isInert}。
     */
    @Unique
    private static PartialModel yunxian$nightVisionModel(BlazeBurnerBlockEntity burner) {
        return burner.getHeatLevelForRender().isAtLeast(BlazeBurnerBlock.HeatLevel.FADING)
                ? NightVisionGogglePartials.BLAZE_GOGGLES
                : NightVisionGogglePartials.BLAZE_GOGGLES_SMALL;
    }
}
