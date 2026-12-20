package com.createcrystalindustry.mixin.client;

import com.createcrystalindustry.client.mechanical.PackagerResonanceOverlay;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.mixinlite.injector.InjectLite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 打包类方块的共振配色覆盖层统一注入点。
 *
 * <p>Create 的 {@link SafeBlockEntityRenderer#render} 是 Create 打包机、「流体包裹」的流体打包机、
 * 「机巧新生」的气体打包机/解包机等渲染器最终都会经过的基类入口（{@code final}，调用 {@code renderSafe}）。
 * 在这里补画覆盖层，就不必逐个兼容各模组自己的渲染器子类——它们的 {@code renderSafe} 泛型与重载布局
 * 各不相同，逐个注入容易漏掉。</p>
 *
 * <p>渲染每帧都会跑到，用 MixinLite 的 {@code @InjectLite} 省掉每次调用分配 {@code CallbackInfo}。</p>
 */
@Mixin(SafeBlockEntityRenderer.class)
public abstract class SafeBlockEntityRendererMixin {

    @InjectLite(method = "render", at = @At("HEAD"))
    private void yunxian$renderResonancePanel(BlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource buffer, int light, int overlay) {
        // 思索中由场景里的 PackagerOverlaySceneElement 在方块模型之后补画，这里跳过以避免被模型盖住或重复绘制。
        if (be instanceof PackagerBlockEntity packager && !(be.getLevel() instanceof PonderLevel))
            PackagerResonanceOverlay.renderIfAttached(packager, ms, buffer, light);
    }
}
