package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionLensBuffers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.createmod.catnip.render.ShadeSeparatingSuperByteBuffer;
import net.createmod.catnip.render.SuperByteBuffer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「镜片自发光」的 BER 落点：{@code CachedBuffers.partial(...)} 返回的就是
 * {@link ShadeSeparatingSuperByteBuffer}（见 {@code SuperBufferFactory#createForBlock}），
 * 所以在它的 {@code renderInto} 上做一次性挂钩，四条渲染路径（蛙港 / 动力臂 / 冷却器 / 风室）都不用各自再注入。
 * <p>
 * {@code renderInto} 结束时会 {@code reset()} 掉自己的变换栈，所以镜片要用的矩阵只能在 HEAD 抄；
 * 再在 TAIL 用同一套矩阵把镜片模型以 {@code FULL_BRIGHT} 补画一遍。是否要补画由
 * {@link NightVisionLensBuffers#capture} 里对「排队的那块 buffer」的身份判断决定，非护目镜的
 * buffer 原样放行。
 */
@Mixin(ShadeSeparatingSuperByteBuffer.class)
public abstract class ShadeSeparatingSuperByteBufferMixin {

    private static final String RENDER_INTO =
            "renderInto(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V";

    @Unique
    private static boolean yunxian$lensPending;

    @Inject(method = RENDER_INTO, at = @At("HEAD"))
    private void yunxian$captureLensTransform(PoseStack ms, VertexConsumer consumer, CallbackInfo ci) {
        yunxian$lensPending = NightVisionLensBuffers.capture((SuperByteBuffer) (Object) this);
    }

    @Inject(method = RENDER_INTO, at = @At("TAIL"))
    private void yunxian$renderLens(PoseStack ms, VertexConsumer consumer, CallbackInfo ci) {
        if (!yunxian$lensPending)
            return;
        yunxian$lensPending = false;
        NightVisionLensBuffers.renderCaptured(ms, consumer);
    }
}
