package com.createcrystalindustry.client.nightvision;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/**
 * 给 Create 的护目镜彩蛋用的「夜视仪护目镜」模型。
 * <p>
 * 模型文件按「戴护目镜的那个方块属于谁」放：Create 的方块（蛙港、动力臂、烈焰人燃烧室）放
 * {@code assets/create/models/block/...} 下、与 Create 自己的护目镜模型并列（同名 + {@code _night_vision_goggles}
 * 后缀）；流体包裹的雪傀儡冷却室放 {@code assets/fluidlogistics/models/block/snow_golem_freezer/...} 下。
 * 贴图则统一在本模组命名空间里，形状与 UV 都照原版模型摆好。
 * <p>
 * <b>必须在模型烘焙之前创建</b>：{@link PartialModel} 只有在烘焙窗口内才会去 {@code ModelManager}
 * 取 baked model，晚一步就是 {@code get() == null}。所以这两个字段由
 * {@code ModRenderers#onRegisterAdditional} 在 {@code ModelEvent.RegisterAdditional} 阶段主动引用并登记
 * （与仓库里 {@code SmartDrillRenderer.HEAD} 那批写法一致）。
 * <p>
 * 烈焰人燃烧室那支只对应 Create 的小号护目镜（{@code blaze_burner/goggles_small}，炉子没点着时才用），
 * 大号那一支按用户要求保持 Create 原样；大号模型只给流体包裹的雪傀儡冷却室用（它升温后走
 * {@code blaze_burner/goggles}）。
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

    /**
     * 大号护目镜：渲染器换出来的是 Create 的 {@code blaze_burner/goggles} 那一支。
     * <p>
     * 这是所有大号夜视仪护目镜的<b>唯一实体模型</b>：
     * {@code assets/create/models/block/blaze_burner/night_vision_goggles.json}，自带完整几何、贴图全用
     * {@code create_crystal_industry:.../night_vision_goggles/*}。流体包裹、机巧新生那边的同名文件都只是
     * {@code parent} 指向它的薄壳（见 {@link #FLUIDLOGISTICS_FREEZER_GOGGLES} 等）。
     * <p>
     * 烈焰人燃烧室点着（{@code BLAZE_ACTIVE} 以上）时走的就是它；雪傀儡冷却室升温后同样走它。
     */
    public static final PartialModel BLAZE_GOGGLES = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create", "block/blaze_burner/night_vision_goggles"));

    // ---- 可选模组兼容：机巧的冷却器 / 风室、流体包裹的雪傀儡冷却室 / 铜蛙港 ----
    // 大号模型一律是 parent 指向 create:block/blaze_burner/night_vision_goggles 的薄壳，几何只有一份。

    /** 冷却器的护目镜：对应它的 {@code breeze_cooler/breeze/goggles}。 */
    public static final PartialModel CCB_BREEZE_COOLER_GOGGLES = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",
                    "block/breeze_cooler/breeze/night_vision_goggles"));

    /** 冷却器工作时的护目镜：对应它的 {@code breeze_cooler/breeze/goggles_small}。 */
    public static final PartialModel CCB_BREEZE_COOLER_GOGGLES_SMALL = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",
                    "block/breeze_cooler/breeze/night_vision_goggles_small"));

    /** 风室的护目镜：对应它的 {@code breeze_chamber/breeze/goggles}。 */
    public static final PartialModel CCB_BREEZE_CHAMBER_GOGGLES = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",
                    "block/breeze_chamber/breeze/night_vision_goggles"));

    /** 风室工作时的护目镜：对应它的 {@code breeze_chamber/breeze/goggles_small}。 */
    public static final PartialModel CCB_BREEZE_CHAMBER_GOGGLES_SMALL = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("createcraftedbeginning",
                    "block/breeze_chamber/breeze/night_vision_goggles_small"));

    /**
     * 雪傀儡冷却室升温后的护目镜：它自己的模型是
     * {@code assets/fluidlogistics/models/block/snow_golem_freezer/snow_golem/night_vision_goggles.json}，
     * 只有 {@code parent} 一行指向 Create 命名空间里的大号模型。
     */
    public static final PartialModel FLUIDLOGISTICS_FREEZER_GOGGLES = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("fluidlogistics",
                    "block/snow_golem_freezer/snow_golem/night_vision_goggles"));

    /** 铜蛙港戴护目镜时的头：对应它的 {@code copper_frogport/head_goggles}。 */
    public static final PartialModel FLUIDLOGISTICS_COPPER_FROGPORT_HEAD = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("fluidlogistics",
                    "block/copper_frogport/head_night_vision_goggles"));

    // ---- 镜片（自发光用）：只含镜片元素的同款小模型 ----
    // 本体模型受世界光照，镜片再单独用 FULL_BRIGHT 画一遍（对应玩家护目镜的 tintindex=1 那一批）。
    // 由 NightVisionLensBuffers / NightVisionLensVisual 按「本体模型 → 镜片模型」的对应关系取用。

    /** 蛙港头部的镜片：{@code head_night_vision_goggles} 里 froggles 那 4 个立方体。 */
    public static final PartialModel FROGPORT_HEAD_LENS = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create",
                    "block/package_frogport/head_night_vision_goggles_lens"));

    /** 动力臂夹爪的镜片：{@code claw_base_night_vision_goggles} 里 4 个面贴 face 贴图的立方体。 */
    public static final PartialModel ARM_CLAW_BASE_LENS = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create",
                    "block/mechanical_arm/claw_base_night_vision_goggles_lens"));

    /** 小号护目镜的镜片：{@code night_vision_goggles_small} 里 4 个镜片立方体。 */
    public static final PartialModel BLAZE_GOGGLES_SMALL_LENS = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create",
                    "block/blaze_burner/night_vision_goggles_small_lens"));

    /** 大号护目镜的镜片：{@code night_vision_goggles} 里 4 个镜片立方体。 */
    public static final PartialModel BLAZE_GOGGLES_LENS = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create",
                    "block/blaze_burner/night_vision_goggles_lens"));

    private static final ResourceLocation CCB_BREEZE_COOLER_GOGGLES_LOCATION = ResourceLocation
            .fromNamespaceAndPath("createcraftedbeginning", "block/breeze_cooler/breeze/goggles");
    private static final ResourceLocation CCB_BREEZE_COOLER_GOGGLES_SMALL_LOCATION = ResourceLocation
            .fromNamespaceAndPath("createcraftedbeginning", "block/breeze_cooler/breeze/goggles_small");
    private static final ResourceLocation CCB_BREEZE_CHAMBER_GOGGLES_LOCATION = ResourceLocation
            .fromNamespaceAndPath("createcraftedbeginning", "block/breeze_chamber/breeze/goggles");
    private static final ResourceLocation CCB_BREEZE_CHAMBER_GOGGLES_SMALL_LOCATION = ResourceLocation
            .fromNamespaceAndPath("createcraftedbeginning", "block/breeze_chamber/breeze/goggles_small");
    private static final ResourceLocation FLUIDLOGISTICS_FROGPORT_HEAD_LOCATION = ResourceLocation
            .fromNamespaceAndPath("fluidlogistics", "block/copper_frogport/head_goggles");

    /**
     * 冷却器的原版护目镜模型位置 → 我们的占位模型；传进来的不是它那两支护目镜时返回 {@code null}。
     */
    public static PartialModel breezeCoolerGoggles(ResourceLocation location) {
        if (CCB_BREEZE_COOLER_GOGGLES_LOCATION.equals(location)) {
            return CCB_BREEZE_COOLER_GOGGLES;
        }
        if (CCB_BREEZE_COOLER_GOGGLES_SMALL_LOCATION.equals(location)) {
            return CCB_BREEZE_COOLER_GOGGLES_SMALL;
        }
        return null;
    }

    /**
     * 风室的原版护目镜模型位置 → 我们的占位模型；不是它那两支护目镜时返回 {@code null}。
     */
    public static PartialModel breezeChamberGoggles(ResourceLocation location) {
        if (CCB_BREEZE_CHAMBER_GOGGLES_LOCATION.equals(location)) {
            return CCB_BREEZE_CHAMBER_GOGGLES;
        }
        if (CCB_BREEZE_CHAMBER_GOGGLES_SMALL_LOCATION.equals(location)) {
            return CCB_BREEZE_CHAMBER_GOGGLES_SMALL;
        }
        return null;
    }

    /**
     * 铜蛙港戴护目镜时的头模型位置 → 我们的占位模型；不是它时返回 {@code null}。
     */
    public static PartialModel fluidlogisticsFrogportHead(ResourceLocation location) {
        if (FLUIDLOGISTICS_FROGPORT_HEAD_LOCATION.equals(location)) {
            return FLUIDLOGISTICS_COPPER_FROGPORT_HEAD;
        }
        return null;
    }

    /**
     * 「戴在方块上的护目镜本体 → 它的镜片模型」。给 {@code NightVisionLensBuffers} /
     * {@code NightVisionLensVisual} 用来补画那遍满亮的镜片；没有对应镜片（不是我们的夜视仪模型）时返回
     * {@code null}，调用方就什么都不做。
     * <p>
     * 大号/小号是两套几何：大号（含冷却室、冷却器、风室的大号薄壳）共用
     * {@link #BLAZE_GOGGLES_LENS}，小号共用 {@link #BLAZE_GOGGLES_SMALL_LENS}；铜蛙港与普通蛙港只差
     * 头部外壳贴图，镜片元素完全一样，也共用 {@link #FROGPORT_HEAD_LENS}。
     */
    public static PartialModel lensFor(PartialModel bodyModel) {
        if (bodyModel == null) {
            return null;
        }
        if (bodyModel == FROGPORT_HEAD || bodyModel == FLUIDLOGISTICS_COPPER_FROGPORT_HEAD) {
            return FROGPORT_HEAD_LENS;
        }
        if (bodyModel == ARM_CLAW_BASE) {
            return ARM_CLAW_BASE_LENS;
        }
        if (bodyModel == BLAZE_GOGGLES_SMALL
                || bodyModel == CCB_BREEZE_COOLER_GOGGLES_SMALL
                || bodyModel == CCB_BREEZE_CHAMBER_GOGGLES_SMALL) {
            return BLAZE_GOGGLES_SMALL_LENS;
        }
        if (bodyModel == BLAZE_GOGGLES
                || bodyModel == CCB_BREEZE_COOLER_GOGGLES
                || bodyModel == CCB_BREEZE_CHAMBER_GOGGLES
                || bodyModel == FLUIDLOGISTICS_FREEZER_GOGGLES) {
            return BLAZE_GOGGLES_LENS;
        }
        return null;
    }

    private NightVisionGogglePartials() {
    }
}
