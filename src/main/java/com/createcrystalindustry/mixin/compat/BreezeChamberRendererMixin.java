package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensBuffers;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 风室「护目镜」模型的 BER 一路，结构与 {@link BreezeCoolerRendererMixin} 相同：
 * {@code renderSafe} 头尾抄标记，{@code renderShared} 里重定向 {@code CachedBuffers.partial}
 * 只换它自己的 {@code goggles} / {@code goggles_small}。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezechamber.BreezeChamberRenderer", remap = false)
public abstract class BreezeChamberRendererMixin {

    private static final String RENDER_SAFE = "renderSafe";

    @Unique
    private static boolean yunxian$nightVision;

    @Inject(method = RENDER_SAFE, at = @At("HEAD"))
    private void yunxian$captureNightVision(@Coerce Object chamber, float partialTicks, PoseStack poseStack,
                                            MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVision = chamber instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Inject(method = RENDER_SAFE, at = @At("RETURN"))
    private void yunxian$clearNightVision(@Coerce Object chamber, float partialTicks, PoseStack poseStack,
                                          MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVision = false;
        NightVisionLensBuffers.clear();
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
            PartialModel replacement = NightVisionGogglePartials.breezeChamberGoggles(partial.modelLocation());
            if (replacement != null) {
                return NightVisionLensBuffers.queue(CachedBuffers.partial(replacement, blockState), replacement,
                        blockState);
            }
        }
        return CachedBuffers.partial(partial, blockState);
    }
}
