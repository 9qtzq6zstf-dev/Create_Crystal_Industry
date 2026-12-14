package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerRenderer;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 燃烧室「护目镜」模型的 BER 一路（Flywheel 没接管时走这里）。
 * <p>
 * {@code BlazeBurnerRenderer#renderShared} 是 <b>static</b> 的，参数里只有 {@code drawGoggles} 这个布尔、
 * 拿不到方块实体，也就读不到「戴的是夜视仪」这个标记。所以分两步：
 * <ol>
 *   <li>{@code renderSafe} 的 HEAD 里按方块实体把标记抄进一个 {@code @Unique static} 位，
 *       RETURN 时清掉；{@code renderShared} 的另外两个调用方
 *       （动态结构渲染、物流请求界面预览）因此在默认的 {@code false} 上跑，不受影响——何况动态结构那边
 *       的热量被上游强行抬到 {@code FADING} 以上，本来就不会选小号护目镜；</li>
 *   <li>重定向 {@code renderShared} 里的 {@code CachedBuffers.partial}：小号（{@code BLAZE_INERT} 那一支）与大号
 *       （点着后 {@code FADING} 以上）都换成我们的模型。上游在 Flywheel 路径上因为 {@code isInert} 恒真只会选小号，
 *       那条 bug 由 {@link BlazeBurnerVisualMixin} 负责按热量重建；这条 BER 路径本来就是每帧按热量选的。</li>
 * </ol>
 */
@Mixin(BlazeBurnerRenderer.class)
public abstract class BlazeBurnerRendererMixin {

    @Unique
    private static boolean yunxian$nightVision;

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD")
    )
    private void yunxian$captureNightVision(BlazeBurnerBlockEntity be, float partialTicks, PoseStack ms,
                                            MultiBufferSource bufferSource, int light, int overlay,
                                            CallbackInfo ci) {
        yunxian$nightVision = be instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN")
    )
    private void yunxian$clearNightVision(BlazeBurnerBlockEntity be, float partialTicks, PoseStack ms,
                                          MultiBufferSource bufferSource, int light, int overlay,
                                          CallbackInfo ci) {
        // 静态位跨方块实体复用，渲完立刻归零，避免泄漏到别的调用方（动态结构 / 界面预览）
        yunxian$nightVision = false;
    }

    @Redirect(
            method = "renderShared",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/CachedBuffers;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
                            + "Lnet/minecraft/world/level/block/state/BlockState;)"
                            + "Lnet/createmod/catnip/render/SuperByteBuffer;"
            )
    )
    private static SuperByteBuffer yunxian$nightVisionGoggles(PartialModel partial, BlockState blockState) {
        if (yunxian$nightVision) {
            if (partial == AllPartialModels.BLAZE_GOGGLES_SMALL)
                return CachedBuffers.partial(NightVisionGogglePartials.BLAZE_GOGGLES_SMALL, blockState);
            if (partial == AllPartialModels.BLAZE_GOGGLES)
                return CachedBuffers.partial(NightVisionGogglePartials.BLAZE_GOGGLES, blockState);
        }
        return CachedBuffers.partial(partial, blockState);
    }
}
