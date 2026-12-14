package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensBuffers;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;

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
 * 动力臂的 BER 路径（Flywheel 可视化不可用、或臂上夹着物品时才走到 {@code renderArm}）：
 * {@code goggles} 为真时 Create 取 {@code ARM_CLAW_BASE_GOGGLES}，这里换成我们的夜视仪夹爪。
 * <p>
 * {@code renderArm} 是 private、且只拿到一个 {@code boolean goggles}，看不到方块实体，所以在
 * {@code renderSafe} 开头先把「这台臂戴的是不是夜视仪」记进一个静态位（BER 同一时刻只画一台臂）。
 */
@Mixin(ArmRenderer.class)
public abstract class ArmRendererMixin {

    @Unique
    private static boolean yunxian$nightVisionGoggles;

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/kinetics/mechanicalArm/ArmBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD")
    )
    private void yunxian$captureNightVision(ArmBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer,
                                            int light, int overlay, CallbackInfo ci) {
        yunxian$nightVisionGoggles = be instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Redirect(
            method = "renderArm",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/CachedBuffers;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
                            + "Lnet/minecraft/world/level/block/state/BlockState;)"
                            + "Lnet/createmod/catnip/render/SuperByteBuffer;"
            )
    )
    private SuperByteBuffer yunxian$nightVisionClaw(PartialModel partial, BlockState blockState) {
        if (yunxian$nightVisionGoggles && partial == AllPartialModels.ARM_CLAW_BASE_GOGGLES) {
            PartialModel model = NightVisionGogglePartials.ARM_CLAW_BASE;
            return NightVisionLensBuffers.queue(CachedBuffers.partial(model, blockState), model, blockState);
        }
        return CachedBuffers.partial(partial, blockState);
    }

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/kinetics/mechanicalArm/ArmBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN")
    )
    private void yunxian$clearLens(ArmBlockEntity be, float pt, PoseStack ms, MultiBufferSource buffer,
                                   int light, int overlay, CallbackInfo ci) {
        NightVisionLensBuffers.clear();
    }
}
