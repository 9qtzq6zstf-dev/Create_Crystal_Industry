package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;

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
 * 流体包裹的「雪傀儡冷却室」戴夜视仪护目镜时的头部模型（BER 一路）。
 * <p>
 * 交互与 NBT 完全不用管：{@code SnowGolemFreezerBlock extends BlazeBurnerBlock}、
 * {@code SnowGolemFreezerBlockEntity extends BlazeBurnerBlockEntity}，方块那侧的
 * {@code useItemOn} 最后会调 {@code super.useItemOn}（既有的 {@code BlazeBurnerBlockMixin} 在那里接管），
 * 方块实体那侧的 {@code write}/{@code read} 也会调 {@code super.write}/{@code super.read}
 * （既有的 {@code BlazeBurnerBlockEntityMixin} 在那里读写标记）。这里只负责渲染。
 * <p>
 * 冷却室自己就有一支护目镜彩蛋（{@code AllPartialModels.BLAZE_GOGGLES_SMALL}/{@code BLAZE_GOGGLES}），
 * 小号与大号都换成我们的模型：小号用 {@code create:block/blaze_burner/night_vision_goggles_small}；
 * 大号（冷却室升温、雪傀儡头部变大时）用
 * {@code fluidlogistics:block/snow_golem_freezer/snow_golem/night_vision_goggles}——那是冷却室自己命名空间下的
 * 薄壳，{@code parent} 指向全模组唯一的大号实体模型 {@code create:block/blaze_burner/night_vision_goggles}。
 * <p>
 * 渲染入口是 {@code renderShared}（static，拿不到方块实体），所以标记按
 * {@code renderSafe} 头尾抄进 {@code @Unique static} 字段。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.processing.snowGolemFreezer.SnowGolemFreezerRenderer", remap = false)
public abstract class SnowGolemFreezerRendererMixin {

    private static final String RENDER_SAFE = "renderSafe";

    /**
     * 私有重载：{@code renderShared(PoseStack, PoseStack, MultiBufferSource, Level, BlockState, HeatLevel,
     * float, float, boolean, boolean, PartialModel, int, boolean)}。公开的两个重载只是转调，里面没有
     * {@code CachedBuffers.partial}，所以必须带上描述符，否则 Redirect 会落到没有目标指令的重载上。
     */
    private static final String RENDER_SHARED = "renderShared(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lcom/simibubi/create/content/processing/burner/BlazeBurnerBlock$HeatLevel;"
            + "FFZZ"
            + "Ldev/engine_room/flywheel/lib/model/baked/PartialModel;"
            + "IZ)V";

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
        yunxian$nightVision = false;
    }

    @Redirect(
            method = RENDER_SHARED,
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
            if (partial == AllPartialModels.BLAZE_GOGGLES_SMALL) {
                return CachedBuffers.partial(NightVisionGogglePartials.BLAZE_GOGGLES_SMALL, blockState);
            }
            if (partial == AllPartialModels.BLAZE_GOGGLES) {
                return CachedBuffers.partial(NightVisionGogglePartials.FLUIDLOGISTICS_FREEZER_GOGGLES, blockState);
            }
        }
        return CachedBuffers.partial(partial, blockState);
    }
}
