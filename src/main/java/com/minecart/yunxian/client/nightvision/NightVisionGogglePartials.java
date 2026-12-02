package com.minecart.yunxian.client.nightvision;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/**
 * 给 Create 的护目镜彩蛋用的「夜视仪护目镜」模型。
 * <p>
 * 模型文件放在 {@code assets/create/models/block/...} 下、与 Create 自己的护目镜模型并列
 * （同名 + {@code _night_vision_goggles} 后缀），贴图则在本模组命名空间里，形状与 UV 都照原版模型摆好。
 * <p>
 * <b>必须在模型烘焙之前创建</b>：{@link PartialModel} 只有在烘焙窗口内才会去 {@code ModelManager}
 * 取 baked model，晚一步就是 {@code get() == null}。所以这两个字段由
 * {@code ModRenderers#onRegisterAdditional} 在 {@code ModelEvent.RegisterAdditional} 阶段主动引用并登记
 * （与仓库里 {@code SmartDrillRenderer.HEAD} 那批写法一致）。
 * <p>
 * 烈焰人燃烧室那支只对应 Create 的小号护目镜（{@code blaze_burner/goggles_small}，炉子没点着时才用）；
 * 大号那一支按用户要求保持 Create 原样，所以这里没有大号版本。
 */
public final class NightVisionGogglePartials {

    /** 蛙港的头：对应 {@code package_frogport/head_goggles} 那一支。 */
    public static final PartialModel FROGPORT_HEAD = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create", "block/package_frogport/head_night_vision_goggles"));

    /** 动力臂的夹爪：对应 {@code mechanical_arm/claw_base_goggles} 那一支。 */
    public static final PartialModel ARM_CLAW_BASE = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create", "block/mechanical_arm/claw_base_night_vision_goggles"));

    /**
     * 烈焰人燃烧室的小号护目镜：对应 {@code blaze_burner/goggles_small} 那一支。
     * <p>
     * 只有炉子没点着（{@code BLAZE_INERT}，热量低于 {@code FADING}）时才走这个模型；点着时 Create 用的是
     * 大号 {@code blaze_burner/goggles}，我们按既定方案不替换。
     */
    public static final PartialModel BLAZE_GOGGLES_SMALL = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create", "block/blaze_burner/night_vision_goggles_small"));

    private NightVisionGogglePartials() {
    }
}
