package com.createcrystalindustry.datagen;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.block.budding.FluidTankBudding;
import com.createcrystalindustry.budding.BuddingFamilies;
import com.createcrystalindustry.budding.BuddingFamilies.RegisteredFamily;
import com.createcrystalindustry.budding.BuddingFamilies.Stage;
import com.createcrystalindustry.budding.BuddingFamily;

import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.CompositeModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import org.jetbrains.annotations.Nullable;

/**
 * 生成全部母岩家族的 blockstate、方块模型与物品模型。
 * <p>
 * 资源路径规则（NeoForge 的 {@code ModelProvider.getBuilder}）：路径里带 "/" 时按原样使用，
 * 否则自动补 {@code block/} 或 {@code item/} 前缀。模型要落在
 * {@code models/block/<家族>/<名字>.json}，所以方块模型必须传 {@code block/<家族>/<名字>}，
 * 物品模型传裸名字即可。
 * <p>
 * 模型形态与贴图全部来自 {@link BuddingFamily}：柱状家族（玫瑰石英、石英）用
 * {@code cube_column} + 侧面/顶面贴图，其余用 {@code cube_all}；芽与晶簇一律用
 * {@code cross} + cutout。
 * <p>
 * 母岩家族的贴图统一收在 {@code textures/block/budding/<家族>/}（见 {@link #TEXTURE_DIR}）；
 * 珊瑚母岩是例外：底基直接引用原版珊瑚块贴图，叠加层用
 * {@code textures/block/common/} 下的两张通用图（见 {@link #coralBuddingModel}）。
 * 模型仍旧落在 {@code models/block/<家族>/}——两者路径不同，改贴图位置时别把模型路径一起动了。
 * <p>
 * <b>母岩、晶簇与芽的模型可以被手写模型接管</b>：只要
 * {@code models/block/budding/<家族>/<文件名>.json} 存在（见 {@link #HAND_MODEL_DIR}），生成的模型
 * 就只写一行 {@code parent} 指过去，真正的模型由手写文件提供；不存在时照旧内联生成。手写文件在
 * {@code src/main/resources} 里，{@code runData} 不会覆盖它，改模型不必再重新生成。
 * <p>
 * <b>贴图必须留在 {@code textures/block/} 之下，不能另起 {@code textures/<别的名字>/}</b>：
 * 方块与物品共用的 {@code minecraft:blocks} 图集，贴图清单只来自
 * {@code assets/minecraft/atlases/blocks.json} 里列出的源（原版就两个目录源：
 * {@code block/} 与 {@code item/}，目录源是递归的），模型里引用的贴图<b>不会</b>被自动补进图集。
 * 一旦挪出这两个目录，图集里就没有对应 sprite，所有引用它的模型都会渲染成紫黑块
 * （{@code SpriteLoader#loadAndStitch} → {@code SpriteSourceList#load} 就是全部来源，
 * {@code ModelBakery} 里没有任何 stitch 步骤）。
 */
public class ModBlockStateProvider extends BlockStateProvider {

    /** 母岩家族贴图根目录，不含末尾斜杠；{@code textures/} 之后的相对路径 */
    private static final String TEXTURE_DIR = "block/budding/";

    /**
     * 手写模型根目录（{@code models/} 之后的相对路径），与 {@link #TEXTURE_DIR} 一一对应。
     * <p>
     * 这里放了同名文件就由它接管生成物：生成器只写一行 {@code parent} 指过去。手写文件在
     * {@code src/main/resources} 里，{@code runData} 不会覆盖它；想恢复自动生成，删掉手写文件
     * 再跑一次 {@code runData} 即可。新家族不写手写模型也不会出问题。
     */
    private static final String HAND_MODEL_DIR = "block/budding/";

    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Yunxian.MODID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        for (RegisteredFamily family : BuddingFamilies.ALL) {
            if (!family.isRegistered()) {
                continue; // AE2 缺席时福鲁伊克斯家族不存在
            }
            buddingBlock(family);
            // 珊瑚母岩另有一块失活形态：模型同一套，只把底基换成原版失活珊瑚块
            if (family.deadBudding() != null) {
                deadBuddingBlock(family);
            }
            // 珊瑚母岩没有阶段：只注册母岩自己，没有芽与晶簇的模型
            if (!family.hasStages()) {
                continue;
            }
            for (Stage stage : Stage.values()) {
                stageBlock(family, stage);
            }
        }
    }

    /**
     * 母岩本体：方块模型与物品模型。
     * <p>
     * 烧流体的家族（{@link BuddingFamily.Growth#fluid()} 非空，对应 {@code FueledBuddingBlock}）
     * 多一套"燃料不足"外观，挂在 {@code FUELED=false} 上：贴图按
     * {@code <名字>_side_unpowered} / {@code <名字>_top_unpowered}（柱体）或 {@code <名字>_unpowered}
     * （六面体）取名，与"有燃料"那套（带动画）并列。
     * <p>
     * 贴图不做存在性检查——声明了流体需求却没画这套贴图的家族会让 {@code runData} 当场失败，
     * 比默默渲染成缺失模型好。
     */
    private void buddingBlock(RegisteredFamily family) {
        BuddingFamily spec = family.spec();
        String id = spec.id();
        String name = spec.buddingId();
        String modelPath = "block/" + id + "/" + name;
        boolean column = spec.buddingModel() == BuddingFamily.BuddingModel.CUBE_COLUMN;

        String textureDir = TEXTURE_DIR + id + "/";
        // 有手写模型就只写一行 parent 指过去，否则照旧内联生成
        ModelFile model = handModel(modelPath, id, name);
        if (model == null) {
            if (!family.hasStages()) {
                model = coralBuddingModel(modelPath, mcLoc("block/" + id + "_block"));
            } else if (column) {
                model = models().cubeColumn(modelPath,
                        modLoc(textureDir + name + "_side"),
                        modLoc(textureDir + name + "_top"));
            } else {
                model = models().cubeAll(modelPath, modLoc(textureDir + name));
            }
        }

        Block block = family.budding().get();
        if (spec.growth().fluid() == null) {
            // simpleBlockWithItem 会顺带生成 parent 指向方块模型的物品模型
            simpleBlockWithItem(block, model);
            return;
        }

        String unpoweredPath = modelPath + "_unpowered";
        ModelFile unpowered = handModel(unpoweredPath, id, name + "_unpowered");
        if (unpowered == null) {
            unpowered = column
                    ? models().cubeColumn(unpoweredPath,
                            modLoc(textureDir + name + "_side_unpowered"),
                            modLoc(textureDir + name + "_top_unpowered"))
                    : models().cubeAll(unpoweredPath, modLoc(textureDir + name + "_unpowered"));
        }

        // 必须显式写两条带属性的变体：simpleBlock 那套写出来的空键 "" 会匹配所有状态，
        // 把 fueled=false 一并吞掉，而且 VariantBlockStateBuilder 只在漏状态时才拦，不会报错
        getVariantBuilder(block)
                .partialState().with(FluidTankBudding.FUELED, true).modelForState().modelFile(model).addModel()
                .partialState().with(FluidTankBudding.FUELED, false).modelForState().modelFile(unpowered).addModel();
        // 物品模型仍旧指"有燃料"那套（与 simpleBlockWithItem 内部做的是同一件事）
        simpleBlockItem(block, model);
    }

    /**
     * 失活珊瑚母岩：与活母岩同一套 {@code neoforge:composite} 模型，只把底基那层换成原版
     * 失活珊瑚块（{@code minecraft:block/dead_<id>_block}），叠加层与染色方式完全不变。
     * <p>
     * 它没有方块实体，也没有任何生长/转化功能，所以只有方块模型与物品模型两件事。
     */
    private void deadBuddingBlock(RegisteredFamily family) {
        String id = family.spec().id();
        String name = "dead_" + family.spec().buddingId();
        String modelPath = "block/" + id + "/" + name;
        ModelFile model = handModel(modelPath, id, name);
        if (model == null) {
            model = coralBuddingModel(modelPath, mcLoc("block/dead_" + id + "_block"));
        }
        simpleBlockWithItem(family.deadBudding().get(), model);
    }

    /**
     * 珊瑚母岩：底基是原版珊瑚块（也就是它的掉落物），顶面与四个侧面再叠一层通用晶纹。
     * <p>
     * 原版模型里一个面只能挂一张贴图，所以这里用 {@code neoforge:composite} 叠两个子模型：
     * {@code base} 在 {@code minecraft:solid} 层铺整块珊瑚块，{@code overlay} 在
     * {@code minecraft:translucent} 层只铺朝上的五个面、贴 {@code textures/block/common/} 下的
     * 两张通用灰度晶纹。两个子模型都正好占满 0~16，<b>不</b>往外扩：谁先谁后由渲染层保证
     * （不透明先写深度、半透明再做混合），不需要靠几何外扩去抢顺序。一旦外扩，相邻方块的两个
     * 半透明壳会互相扎进对方、顶面还会重叠一层，交界处就会露出一条极细的透明缝。
     * <p>
     * 叠加层五个面都带 {@code tintindex: 0}：颜色不写死，由客户端 {@code CoralOverlayTint}
     * 从底基那张原版贴图里取最暗像素现算（活母岩跟珊瑚块走、失活母岩跟失活珊瑚块走），
     * 所以资源包替换底图时花纹颜色会一起变。
     * <p>
     * 底基引用原版贴图而不是我们自己的图，材质包替换珊瑚块贴图时这里会一起变。
     * <p>
     * 父模型必须继承 {@code minecraft:block/block}：物品栏与手持的显示变换（{@code display}）
     * 都在这个父模型里，缺了它方块物品会按未变换的立方体渲染——物品栏里像一张平铺贴图、
     * 拿在手上大得离谱。
     *
     * @param modelPath    模型输出路径（{@code block/<家族>/<名字>}）
     * @param coralTexture 底基那一层用的方块贴图：活母岩是 {@code minecraft:block/<id>_block}，
     *                     失活母岩是 {@code minecraft:block/dead_<id>_block}
     */
    private BlockModelBuilder coralBuddingModel(String modelPath, ResourceLocation coralTexture) {
        BlockModelBuilder model = models().getBuilder(modelPath)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", coralTexture);

        // 子模型不进 generatedModels，只内联进父模型的 children
        model.customLoader((parent, existingFileHelper) -> {
            // 底基：整块珊瑚块，六个面照常按朝向剔除，放在不透明渲染层
            BlockModelBuilder base = new BlockModelBuilder(modLoc(modelPath + "_base"), existingFileHelper)
                    .renderType("minecraft:solid")
                    .texture("coral", coralTexture);
            base.element()
                    .from(0.0F, 0.0F, 0.0F)
                    .to(16.0F, 16.0F, 16.0F)
                    .allFaces((direction, face) -> face.texture("#coral").cullface(direction))
                    .end();

            // 叠加层：与底基完全重合，只铺朝上的五个面（底面露珊瑚块）。
            // 透明度交给贴图 alpha（资源包换图即可改），这里保持默认的面颜色
            BlockModelBuilder overlay = new BlockModelBuilder(modLoc(modelPath + "_overlay"), existingFileHelper)
                    .renderType("minecraft:translucent")
                    .texture("overlay_top", modLoc("block/common/general"))
                    .texture("overlay_side", modLoc("block/common/general_side"));
            overlay.element()
                    .from(0.0F, 0.0F, 0.0F)
                    .to(16.0F, 16.0F, 16.0F)
                    // tintindex(0)：颜色由客户端的 BlockColor 按底图平均色现算（见 CoralOverlayTint）
                    // cullface 与底基一致：相邻面是实心时整片剔除，省掉这一层透明面
                    .face(Direction.UP).texture("#overlay_top").tintindex(0).cullface(Direction.UP).end()
                    .face(Direction.NORTH).texture("#overlay_side").tintindex(0).cullface(Direction.NORTH).end()
                    .face(Direction.SOUTH).texture("#overlay_side").tintindex(0).cullface(Direction.SOUTH).end()
                    .face(Direction.EAST).texture("#overlay_side").tintindex(0).cullface(Direction.EAST).end()
                    .face(Direction.WEST).texture("#overlay_side").tintindex(0).cullface(Direction.WEST).end()
                    .end();

            return CompositeModelBuilder.begin(parent, existingFileHelper)
                    .child("base", base)
                    .child("overlay", overlay);
        });

        return model;
    }

    /**
     * 手写模型接管：{@code models/block/budding/<家族>/<文件名>.json} 存在时，返回一个只写
     * {@code parent} 指过去的模型，真正的模型由手写文件提供；不存在时返回 {@code null}，
     * 调用方照旧内联生成。
     * <p>
     * 手写文件在 {@code src/main/resources} 里，{@code runData} 不会覆盖它；缺了它也不会失败，
     * 新家族不写手写模型照样能生成。生成器只校验手写文件存在，不校验里面的贴图与父模型链——
     * 那两样写错只会在运行时变成紫黑块或丢掉物品栏的 {@code display} 变换。
     */
    @Nullable
    private ModelFile handModel(String modelPath, String familyId, String fileName) {
        ResourceLocation hand = modLoc(HAND_MODEL_DIR + familyId + "/" + fileName);
        if (!models().existingFileHelper.exists(hand, PackType.CLIENT_RESOURCES, ".json", "models")) {
            return null;
        }
        return models().getBuilder(modelPath).parent(models().getExistingFile(hand));
    }

    /** 芽与晶簇：六向变体（不含 waterlogged）+ cross 模型 + 物品模型 */
    private void stageBlock(RegisteredFamily family, Stage stage) {
        String id = family.spec().id();
        String name = family.spec().stageId(stage.key);
        String texture = TEXTURE_DIR + id + "/" + name;
        String modelPath = "block/" + id + "/" + name;

        // 有手写模型就只写一行 parent 指过去，否则照旧内联生成
        ModelFile hand = handModel(modelPath, id, name);
        ModelFile model = hand != null
                ? hand
                : models().cross(modelPath, modLoc(texture)).renderType("cutout");

        Block block = family.stage(stage).get();
        getVariantBuilder(block).forAllStatesExcept(state -> {
            Direction facing = state.getValue(AmethystClusterBlock.FACING);
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationX(facing == Direction.DOWN ? 180 : facing.getAxis().isHorizontal() ? 90 : 0)
                    // 模型默认朝北：北 0、东 90、南 180、西 270
                    .rotationY(facing.getAxis().isVertical() ? 0 : ((int) facing.toYRot() + 180) % 360)
                    .build();
        }, AmethystClusterBlock.WATERLOGGED);

        // 芽/簇的物品模型用方块贴图，而不是同名物品贴图
        itemModels().withExistingParent(name, mcLoc("item/generated"))
                .texture("layer0", modLoc(texture));
    }
}
