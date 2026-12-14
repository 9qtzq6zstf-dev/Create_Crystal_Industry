package com.createcrystalindustry.mixin.client;

import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;
import com.createcrystalindustry.client.mechanical.PackagerResonanceOverlay;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerRenderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让打包机自己画共振配色面板（覆盖 Create 的绿色 {@code linked} 指示灯）。
 *
 * <p>见 {@link PackagerResonanceOverlay}：覆盖层若挂在链接站的渲染器上，会随链接站的视锥剔除一起
 * 消失，露出底下的绿色面板；挂在打包机上就不会。</p>
 */
@Mixin(PackagerRenderer.class)
public abstract class PackagerRendererMixin {

    @Inject(method = "renderSafe", at = @At("TAIL"))
    private void yunxian$renderResonancePanel(PackagerBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (be.getLevel() == null)
            return;
        for (Direction direction : Direction.values()) {
            BlockPos pos = be.getBlockPos().relative(direction);
            if (!(be.getLevel().getBlockEntity(pos) instanceof ResonanceLinkBlockEntity link))
                continue;
            // 只认真的贴在这台打包机上的链接站（redstone 关闭时 getPackager() 为 null，此时不画）
            if (link.getPackager() != be)
                continue;
            PackagerResonanceOverlay.render(be.getBlockState(), ms, buffer, light);
            return;
        }
    }
}
