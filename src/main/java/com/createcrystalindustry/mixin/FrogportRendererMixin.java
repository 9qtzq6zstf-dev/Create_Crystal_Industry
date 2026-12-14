package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensBuffers;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportRenderer;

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
 * 蛙港的 BER 路径（Flywheel 可视化不可用时才走这里，见 {@code FrogportRenderer#renderSafe} 开头那个
 * {@code supportsVisualization} 提前返回）：{@code blockEntity.goggles} 为真时 Create 取的是
 * {@code FROGPORT_HEAD_GOGGLES}，这里在同一个调用点换成我们的夜视仪头。
 * <p>
 * 该写法只换「戴护目镜的头」这一支：{@code CachedBuffers.partial} 在同一个方法里还会被 body/tongue 调用，
 * 用模型身份做判据，其余调用原样转发。Flywheel 那侧对应的是 {@link FrogportVisualMixin}。
 * <p>
 * 注意 {@code CachedBuffers.partial(PartialModel, BlockState)} 是<b>静态调用</b>，{@code @Redirect} 的
 * handler 参数必须是「被重定向调用自己的参数」（这里正好就是 partial、state），不能像实例方法那样多塞
 * 目标方法的参数——否则 Mixin 会在应用阶段直接判定签名非法。需要方块实体的信息就靠 {@link #yunxian$captureNightVision}
 * 在同一个方法入口记进静态位（BER 同一时刻只画一台蛙港）。
 */
@Mixin(FrogportRenderer.class)
public abstract class FrogportRendererMixin {

    @Unique
    private static boolean yunxian$nightVisionGoggles;

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/logistics/packagePort/frogport/FrogportBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD")
    )
    private void yunxian$captureNightVision(FrogportBlockEntity blockEntity, float partialTicks, PoseStack ms,
                                            MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVisionGoggles = blockEntity instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Redirect(
            method = "renderSafe(Lcom/simibubi/create/content/logistics/packagePort/frogport/FrogportBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/createmod/catnip/render/CachedBuffers;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
                            + "Lnet/minecraft/world/level/block/state/BlockState;)"
                            + "Lnet/createmod/catnip/render/SuperByteBuffer;"
            )
    )
    private SuperByteBuffer yunxian$nightVisionHead(PartialModel partial, BlockState state) {
        if (yunxian$nightVisionGoggles && partial == AllPartialModels.FROGPORT_HEAD_GOGGLES) {
            PartialModel model = NightVisionGogglePartials.FROGPORT_HEAD;
            return NightVisionLensBuffers.queue(CachedBuffers.partial(model, state), model, state);
        }
        return CachedBuffers.partial(partial, state);
    }

    @Inject(
            method = "renderSafe(Lcom/simibubi/create/content/logistics/packagePort/frogport/FrogportBlockEntity;"
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("RETURN")
    )
    private void yunxian$clearLens(FrogportBlockEntity blockEntity, float partialTicks, PoseStack ms,
                                   MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        NightVisionLensBuffers.clear();
    }
}
