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
 * 风凉机「护目镜」模型的 BER 一路（Flywheel 没接管时走这里）。
 * <p>
 * 和 Create 烈焰人燃烧室同样的两步：{@code renderShared} 是 static 的，参数里拿不到方块实体，
 * 所以先在 {@code renderSafe} 的头尾把「戴的是夜视仪」抄进一个 {@code @Unique static} 位，
 * 再重定向 {@code renderShared} 里的 {@code CachedBuffers.partial}，只换它自己那两支护目镜模型
 * （{@code goggles} / {@code goggles_small}），其余模型原样放行。
 * <p>
 * 目标类不在编译期依赖里，所以整体用 {@code targets} 字符串 + {@code remap = false}；
 * 方块实体参数用 {@link Coerce} 收成 {@code Object}，再按 {@link NightVisionGogglesHolder} 判断。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerRenderer", remap = false)
public abstract class BreezeCoolerRendererMixin {

    private static final String RENDER_SAFE = "renderSafe";

    @Unique
    private static boolean yunxian$nightVision;

    @Inject(method = RENDER_SAFE, at = @At("HEAD"))
    private void yunxian$captureNightVision(@Coerce Object cooler, float partialTicks, PoseStack poseStack,
                                            MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        yunxian$nightVision = cooler instanceof NightVisionGogglesHolder holder
                && holder.yunxian$isNightVisionGoggles();
    }

    @Inject(method = RENDER_SAFE, at = @At("RETURN"))
    private void yunxian$clearNightVision(@Coerce Object cooler, float partialTicks, PoseStack poseStack,
                                          MultiBufferSource bufferSource, int light, int overlay, CallbackInfo ci) {
        // 静态位跨方块实体复用，画完立刻归零，避免泄到动态结构 / 界面预览那条路径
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
            PartialModel replacement = NightVisionGogglePartials.breezeCoolerGoggles(partial.modelLocation());
            if (replacement != null) {
                return NightVisionLensBuffers.queue(CachedBuffers.partial(replacement, blockState), replacement,
                        blockState);
            }
        }
        return CachedBuffers.partial(partial, blockState);
    }
}
