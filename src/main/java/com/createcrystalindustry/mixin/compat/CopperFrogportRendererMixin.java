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
 * 流体包裹的「铜蛙港」戴夜视仪护目镜时的头部模型（BER 一路）。
 * <p>
 * 交互与 NBT 完全不用管：{@code CopperFrogportBlockEntity} 继承 Create 的 {@code FrogportBlockEntity}
 * 且没有重写 {@code use}/{@code write}/{@code read}，既有的 {@code FrogportBlockEntityMixin} 已经
 * 把它一起覆盖了（包括「戴的是夜视仪」这个标记）。这里只负责把渲染时的
 * {@code copper_frogport/head_goggles} 换成我们的占位模型 {@code head_night_vision_goggles}。
 * <p>
 * {@code renderSafe} 里直接能拿到方块实体，所以在头尾抄标记即可，不需要再拆 static 方法。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.copperFrogport.CopperFrogportRenderer", remap = false)
public abstract class CopperFrogportRendererMixin {

    private static final String RENDER_SAFE = "renderSafe";

    @Unique
    private static boolean yunxian$nightVision;

    @Inject(method = RENDER_SAFE, at = @At("HEAD"))
    private void yunxian$captureNightVision(@Coerce Object frogport, float partialTicks, PoseStack poseStack,
                                            MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVision = frogport instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Inject(method = RENDER_SAFE, at = @At("RETURN"))
    private void yunxian$clearNightVision(@Coerce Object frogport, float partialTicks, PoseStack poseStack,
                                          MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVision = false;
        NightVisionLensBuffers.clear();
    }

    @Redirect(
            method = RENDER_SAFE,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/CachedBuffers;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
                            + "Lnet/minecraft/world/level/block/state/BlockState;)"
                            + "Lnet/createmod/catnip/render/SuperByteBuffer;"
            )
    )
    private static SuperByteBuffer yunxian$nightVisionHead(PartialModel partial, BlockState blockState) {
        if (yunxian$nightVision) {
            PartialModel replacement = NightVisionGogglePartials.fluidlogisticsFrogportHead(partial.modelLocation());
            if (replacement != null) {
                return NightVisionLensBuffers.queue(CachedBuffers.partial(replacement, blockState), replacement,
                        blockState);
            }
        }
        return CachedBuffers.partial(partial, blockState);
    }
}
