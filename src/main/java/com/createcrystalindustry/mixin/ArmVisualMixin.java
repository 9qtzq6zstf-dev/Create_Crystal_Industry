package com.createcrystalindustry.mixin;

import com.createcrystalindustry.client.nightvision.NightVisionGogglePartials;
import com.createcrystalindustry.client.nightvision.NightVisionLensVisual;
import com.createcrystalindustry.duck.MechanicalArmGogglesAccess;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import com.createcrystalindustry.duck.VisualInstancerAccess;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmVisual;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 动力臂的 Flywheel 路径。爪子模型在 {@code ArmVisual} 里只有两处会重建：
 * <ul>
 *   <li>构造器：按 {@code blockEntity.goggles} 选 {@code ARM_CLAW_BASE_GOGGLES}（这处不注入——构造器里
 *       {@code Models.partial} 还出现在 {@code super(...)} 的实参里，那一刻字段尚未赋值，非静态 handler
 *       在 super 调用之前也不安全）；</li>
 *   <li>{@code update(float)}：按 {@code blockEntity.goggles} {@code stealInstance} 换掉旧实例。</li>
 * </ul>
 * 这里对 {@code update} 做重定向，保证 Create 自己刷新时不会把夜视仪又换回原版护目镜；
 * 另外在 {@code beginFrame} 里按「goggles / 夜视仪」两个状态的变化补一次换模型——客户端刚右键装上的那一刻
 * 是直接改本地方块实体，并不保证 Flywheel 会调 {@code update}，不能只靠它。
 */
@Mixin(ArmVisual.class)
public abstract class ArmVisualMixin {

    @Shadow
    @Final
    TransformedInstance claw;

    @Unique
    private boolean yunxian$appliedGoggles;

    @Unique
    private boolean yunxian$appliedNightVision;

    @Unique
    private NightVisionLensVisual yunxian$lensVisual;

    @Redirect(
            method = "update(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/engine_room/flywheel/lib/model/Models;"
                            + "partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;)"
                            + "Ldev/engine_room/flywheel/api/model/Model;"
            )
    )
    private Model yunxian$nightVisionClaw(PartialModel partial) {
        if (partial != AllPartialModels.ARM_CLAW_BASE_GOGGLES)
            return Models.partial(partial);
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (isNightVision(blockEntity))
            return Models.partial(NightVisionGogglePartials.ARM_CLAW_BASE);
        return Models.partial(partial);
    }

    @Inject(
            method = "beginFrame(Ldev/engine_room/flywheel/api/visual/DynamicVisual$Context;)V",
            at = @At("HEAD")
    )
    private void yunxian$refreshClawModel(DynamicVisual.Context context, CallbackInfo ci) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        boolean goggles = blockEntity instanceof MechanicalArmGogglesAccess access
                && access.yunxian$hasCreateGoggles();
        boolean nightVision = isNightVision(blockEntity);
        if (goggles == yunxian$appliedGoggles && nightVision == yunxian$appliedNightVision)
            return;
        yunxian$appliedGoggles = goggles;
        yunxian$appliedNightVision = nightVision;
        PartialModel model = nightVision ? NightVisionGogglePartials.ARM_CLAW_BASE
                : goggles ? AllPartialModels.ARM_CLAW_BASE_GOGGLES
                : AllPartialModels.ARM_CLAW_BASE;
        ((VisualInstancerAccess) (Object) this).yunxian$instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED, Models.partial(model))
                .stealInstance(claw);
    }

    private static boolean isNightVision(BlockEntity blockEntity) {
        return blockEntity instanceof NightVisionGogglesHolder holder && holder.yunxian$isNightVisionGoggles();
    }

    @Inject(
            method = "beginFrame(Ldev/engine_room/flywheel/api/visual/DynamicVisual$Context;)V",
            at = @At("TAIL")
    )
    private void yunxian$syncLens(DynamicVisual.Context context, CallbackInfo ci) {
        BlockEntity blockEntity = ((VisualBlockEntityAccess) (Object) this).yunxian$visualBlockEntity();
        if (!isNightVision(blockEntity)) {
            if (yunxian$lensVisual != null)
                yunxian$lensVisual.clear();
            return;
        }
        if (yunxian$lensVisual == null)
            yunxian$lensVisual = new NightVisionLensVisual();
        yunxian$lensVisual.sync(((VisualInstancerAccess) (Object) this).yunxian$instancerProvider(),
                NightVisionGogglePartials.ARM_CLAW_BASE_LENS, claw);
    }

    @Inject(method = "_delete()V", at = @At("HEAD"))
    private void yunxian$clearLens(CallbackInfo ci) {
        if (yunxian$lensVisual != null) {
            yunxian$lensVisual.clear();
            yunxian$lensVisual = null;
        }
    }
}
