package com.createcrystalindustry.compat.jei;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.createcrystalindustry.block.budding.FluidTankBudding;
import com.createcrystalindustry.block.budding.GenericBuddingBlock;
import com.createcrystalindustry.block.budding.ScriptedBuddingBlock;
import com.createcrystalindustry.budding.BuddingFamilies;
import com.createcrystalindustry.budding.BuddingFamilies.RegisteredFamily;
import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingFamily.EnergyRequirement;
import com.createcrystalindustry.budding.BuddingFamily.Growth;
import com.createcrystalindustry.budding.BuddingFamily.GrowthSpeed;
import com.createcrystalindustry.budding.BuddingRegistration;
import com.createcrystalindustry.budding.FluidRequirement;
import com.createcrystalindustry.budding.GrowthDefinition;
import com.createcrystalindustry.budding.GrowthEnvironment;
import com.createcrystalindustry.client.budding.EnvironmentDisplay;
import com.createcrystalindustry.compat.jei.BuddingInfo.Row;
import com.createcrystalindustry.registry.ModTags;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 把"场上有哪些母岩、各自什么脾气"收成 JEI 的信息页，一块母岩一页。
 * <p>
 * 收录范围与分派顺序：
 * <ol>
 *   <li>自带家族（{@code BuddingFamilies.ALL} 的顺序，也就是创造栏的顺序）；</li>
 *   <li>原版紫水晶母岩——本模组已经在给它显示护目镜信息（{@code client.budding.VanillaBuddingGoggles}），
 *       信息页同样收它；</li>
 *   <li>其余一切母岩方块：KubeJS 脚本注册的、附属模组用 {@link GenericBuddingBlock} 建的、
 *       以及别的模组登记进 {@code #c:budding_blocks} 的，按 id 排序追加。</li>
 * </ol>
 * <p>
 * 三类方块的参数来源各不一样，但走的是同一张模板（生长条件 / 生长速度 / 生成条件；
 * 「母岩会侵染周围方块」是另一页，数据来自配方，见 {@code BuddingConversionCategory}）：
 * 前两类带着自己的定义（{@code BuddingFamily} 或 {@code GrowthDefinition}），
 * 第三类读不出规则就如实写"未知"，绝不猜。
 */
public final class BuddingInfoCollector {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String LANG = BuddingInfoText.LANG;

    /** 原版紫水晶母岩的随机刻概率：与本模组「正常」档同为 1/5（{@code GrowthSpeed.NORMAL}） */
    private static final int VANILLA_CHANCE = 5;

    private BuddingInfoCollector() {
    }

    /** 全部要展示的母岩（构建期调用一次，之后由 JEI 缓存） */
    public static List<BuddingInfo> collect() {
        List<BuddingInfo> infos = new ArrayList<>();
        for (Block block : allBuddingBlocks()) {
            infos.add(describe(block));
        }
        return List.copyOf(infos);
    }

    /**
     * 要展示的母岩方块，按信息页的顺序：自带家族（{@code BuddingFamilies.ALL}，也就是创造栏的顺序）
     * → 原版紫水晶母岩 → 其余一切母岩（KubeJS 脚本注册的、附属模组用 {@link GenericBuddingBlock} 建的、
     * 别的模组登记进 {@code #c:budding_blocks} 的），最后这一批按 id 排序。
     * <p>
     * 侵染页与信息页共用这一份顺序：「场上有哪些母岩」只该有一个答案，两个页面才不会一个多一块、
     * 一个少一块。注册表扫描本身很便宜，两页各扫一次比缓存一份有失效风险更划算。
     */
    private static List<Block> allBuddingBlocks() {
        List<Block> blocks = new ArrayList<>();
        Set<Block> seen = new HashSet<>();

        for (RegisteredFamily family : BuddingFamilies.ALL) {
            if (!family.isRegistered()) {
                continue;   // AE2 缺席时福鲁伊克斯整条家族都不存在
            }
            Block block = family.budding().get();
            // 半成品家族（见 BuddingFamilies.isHidden）先占位、不上页面：占位是为了让下面的
            // 注册表扫描别再把它当「别的模组的母岩」收回来
            seen.add(block);
            if (!BuddingFamilies.isHidden(family)) {
                blocks.add(block);
            }
        }

        if (seen.add(Blocks.BUDDING_AMETHYST)) {
            blocks.add(Blocks.BUDDING_AMETHYST);
        }

        // 别的方块：先扫全注册表（instanceof 与标签两个来源都要，别只认标签），再按 id 排序
        List<Block> others = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!seen.contains(block) && isBuddingBlock(block)) {
                others.add(block);
            }
        }
        others.sort(Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()));
        blocks.addAll(others);

        return List.copyOf(blocks);
    }

    /**
     * 是不是我们要展示的母岩方块。
     * <p>
     * 不只看 {@code #c:budding_blocks} 标签：标签万一没加载出来（或某个包忘了登记），
     * 自带与脚本母岩也得照样出现在页面里，所以方块类型本身也算一条判据。
     */
    private static boolean isBuddingBlock(Block block) {
        if (block instanceof GenericBuddingBlock || block instanceof ScriptedBuddingBlock) {
            return true;
        }
        if (block.defaultBlockState().is(ModTags.BUDDING_BLOCKS)) {
            return true;
        }
        return declaredDefinition(block) != null;
    }

    // ==================== 三类来源 ====================

    /**
     * 解析单个方块。
     * <p>
     * 整批配方是一次性交给 JEI 的，所以<b>一块坏方块不能让整页全灭</b>：脚本母岩的定义要按 id
     * 解析四个阶段方块，id 写错就直接抛异常（见 {@code GrowthDefinition#of}），
     * 附属模组声明的定义也可能在解析时出错——这里兜住，退化成"规则未知"那一页。
     */
    private static BuddingInfo describe(Block block) {
        try {
            return describeUnchecked(block);
        } catch (RuntimeException e) {
            LOGGER.warn("[JEI] 读取母岩 {} 的生长信息失败，这一页按「规则未知」处理",
                    BuiltInRegistries.BLOCK.getKey(block), e);
            return foreign(block);
        }
    }

    private static BuddingInfo describeUnchecked(Block block) {
        if (block instanceof GenericBuddingBlock generic) {
            return fromFamily(generic, generic.family(), generic.stages());
        }
        if (block instanceof ScriptedBuddingBlock scripted) {
            return fromDefinition(block, scripted.growthDefinition());
        }

        GrowthDefinition declared = declaredDefinition(block);
        if (declared != null) {
            return fromDefinition(block, declared);
        }

        if (block == Blocks.BUDDING_AMETHYST) {
            return vanilla();
        }
        return foreign(block);
    }

    /** 带家族特点的母岩：本模组的 13 个家族与附属模组用 {@link GenericBuddingBlock} 建的方块共用这一条路径 */
    private static BuddingInfo fromFamily(GenericBuddingBlock block, BuddingFamily spec, List<Block> stages) {
        // 概率、光照、含水、生长环境、转化规则一律从**解析后的定义**读（脚本的 modify 能改它们），
        // 家族表里那几项只是出厂值；能量脚本改不了，仍从家族表读
        GrowthDefinition definition = block.growthDefinition();

        List<Row> rows = new ArrayList<>();
        addGrowthSections(rows, definition, familyConditions(spec.growth()));

        rows.add(Row.header(section("speed")));
        // 概率被脚本改过就不再挂家族声明的档位名——否则页面会写着"正常档"而实际是 1/20
        GrowthSpeed tier = definition.chance() == spec.growth().speed().chance()
                ? spec.growth().speed()
                : null;
        rows.addAll(speedRows(definition.chance(), tier));

        rows.add(Row.header(section("generation")));
        rows.addAll(GenerationInfoReader.rows(spec));

        if (stages.isEmpty() && spec.coral() != null) {
            return coralInfo(block, spec.coral(), rows);
        }
        return info(block, stages, rows);
    }

    /**
     * 无阶段家族（珊瑚母岩）：页面上没有晶簇可画，就把母岩顶面会长出来的珊瑚摆上去，
     * 产物栏位放珊瑚物品。
     * <p>
     * 珊瑚类方块默认 {@code WATERLOGGED=true}，模型不看这个属性；{@link BuddingInfoCategory}
     * 会把它摆到母岩顶面那一格，于是看起来就是长在母岩上的样子。侧面长出来的是墙扇，
     * 原版墙扇没有对应物品，进不了产物栏位，只登记进检索列表。
     */
    private static BuddingInfo coralInfo(Block budding, BuddingFamily.CoralGrowth coral, List<Row> rows) {
        Block plant = coral.coral();
        // 珊瑚本身走产物栏位（可见栏位天然参与检索），这里只补母岩与没有物品的墙扇
        List<ItemStack> lookup = new ArrayList<>(2);
        addItem(lookup, budding);
        addItem(lookup, coral.fan());
        return new BuddingInfo(displayState(budding), plant.defaultBlockState(), itemOf(plant),
                List.copyOf(lookup), List.copyOf(rows));
    }

    /**
     * 带生长定义的母岩：KubeJS 的 {@code CustomBudding} 与声明过定义的低阶方块。
     * <p>
     * 只说「不能自然生成」，不写"谁注册的"——脚本还是附属模组注册，是开发者关心的事。
     */
    private static BuddingInfo fromDefinition(Block block, GrowthDefinition definition) {
        List<Row> rows = new ArrayList<>();
        addGrowthSections(rows, definition, List.of());

        rows.add(Row.header(section("speed")));
        // 脚本/外部定义的概率不由配置文件四档决定，所以没有档位可写，只给一个最接近的定性词
        rows.addAll(speedRows(definition.chance(), null));

        rows.add(Row.header(section("generation")));
        rows.add(Row.note(Component.translatable(LANG + "generation.none")));

        return info(block, definition.stages(), rows);
    }

    /** 原版紫水晶母岩：规则写死在这里（它没有家族定义，也不受本模组的配置影响） */
    private static BuddingInfo vanilla() {
        List<Row> rows = new ArrayList<>();
        rows.add(Row.header(section("growth")));
        rows.add(Row.line(Component.translatable(LANG + "growth.none")));

        rows.add(Row.header(section("speed")));
        rows.addAll(speedRows(VANILLA_CHANCE, null));

        rows.add(Row.header(section("generation")));
        rows.add(Row.note(Component.translatable(LANG + "origin.amethyst_geode")));

        List<Block> stages = List.of(Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD,
                Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER);
        return info(Blocks.BUDDING_AMETHYST, stages, rows);
    }

    /** 读不出规则的母岩：只说明它是什么——这一页本来就没有别的内容可写 */
    private static BuddingInfo foreign(Block block) {
        List<Row> rows = new ArrayList<>(1);
        rows.add(Row.note(Component.translatable(LANG + "unknown.foreign")));
        return new BuddingInfo(displayState(block), null, ItemStack.EMPTY, lookupItems(block, List.of()), rows);
    }

    // ==================== 生长条件 ====================

    /**
     * 页面的第一小节：生长条件。
     * <p>
     * 由 {@link #definitionConditions} 与调用方给的家族独有行（{@link #familyConditions}，
     * 脚本/外部定义的母岩没有）拼成；两条路共用同一套判定与文案。
     * <p>
     * 「母岩会转化周围方块」不在这里——它讲的是母岩<b>会做什么</b>，而生长条件读起来是母岩<b>要什么</b>，
     * 混在一起会让人以为转化也是一条前置要求；那部分已经单开一页（{@link #collectConversions()}）。
     */
    private static void addGrowthSections(List<Row> rows, GrowthDefinition definition,
                                          List<Row> extraConditions) {
        List<Row> conditions = new ArrayList<>(definitionConditions(definition));
        conditions.addAll(extraConditions);
        if (conditions.isEmpty()) {
            conditions.add(Row.line(Component.translatable(LANG + "growth.none")));
        }
        rows.add(Row.header(section("growth")));
        rows.addAll(conditions);
    }

    /**
     * 家族独有的生长条件行：能量。
     * <p>
     * 光照、含水、生长环境这三样<b>不在这里</b>——它们在 {@link GrowthDefinition} 里，
     * 脚本能改，所以由 {@link #definitionConditions} 出（两条路共用同一套判定与文案）。
     */
    private static List<Row> familyConditions(Growth growth) {
        List<Row> rows = new ArrayList<>(4);

        if (growth.energy() == EnergyRequirement.AE2_GRID) {
            rows.add(Row.line(Component.translatable(LANG + "growth.energy")));
        }
        if (growth.energy() == EnergyRequirement.FE) {
            rows.add(Row.line(Component.translatable(LANG + "growth.fe")));
        }
        // 流体消耗（远古残骸的熔岩、可燃冰的水罐、脚本加的）不在这里：它是定义里的字段，
        // 由 definitionConditions(...) 出一行「生长需要消耗X」

        return rows;
    }

    /**
     * 生长定义（家族方块解析后的定义、脚本/外部声明的定义）里的生长条件，与家族定义共用同一套文案键。
     * <p>
     * 不写「无额外要求」的兜底行：调用方可能还要在后面接家族独有的行（能量），
     * 由 {@link #addGrowthSections} 一起判断"到底有没有条件"。
     */
    private static List<Row> definitionConditions(GrowthDefinition definition) {
        List<Row> rows = new ArrayList<>(5);
        if (definition.minLight().isPresent()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.light.min")));
        }
        if (definition.maxLight().isPresent()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.light")));
        }
        if (definition.requiresWater()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.water")));
        }
        // 流体消耗：与家族母岩的「熔岩 / FE」同一层意思。只写要什么流体，不写消耗量、容量与
        // 通入方式——那几项是声明方定的数字（家族表里也是），进页面只是一行数字噪音；
        // 罐里还有多少、够不够一次生长，方块本身的护目镜浮窗与容器界面都会实时报
        // （见 FluidTankBuddingBlockEntity）
        FluidRequirement fluid = definition.fluid();
        if (fluid != null) {
            rows.add(Row.line(Component.translatable(LANG + "growth.fluid", fluid.displayName())));
        }
        if (definition.growthEnvironment().restricts()) {
            rows.addAll(environmentRows(definition.growthEnvironment()));
        }
        return rows;
    }

    /**
     * 「只在这些地方生长得最快」那两条：生长维度一行、生长群系一行，写了几个就并列几个。
     * 名字与护目镜浮窗共用 {@link EnvironmentDisplay}；地盘外还剩多少概率生长<b>不写进页面</b>
     * （只说「会受抑制」）。
     */
    private static List<Row> environmentRows(GrowthEnvironment environment) {
        List<Row> rows = new ArrayList<>(3);
        if (environment.hasDimensions()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.dimensions",
                    EnvironmentDisplay.dimensions(environment))));
        }
        if (environment.hasIncludedBiomes()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.biomes",
                    EnvironmentDisplay.biomes(environment))));
        }
        // 否定条件（! 前缀）单独一行：只写否定时没有「只在…」那一行，这一行自己也要读得通
        if (environment.hasExcludedBiomes()) {
            rows.add(Row.line(Component.translatable(LANG + "growth.biomes.excluded",
                    EnvironmentDisplay.excludedBiomes(environment))));
        }
        return rows;
    }

    // ==================== 生长速度 ====================

    /**
     * 「生长速度」小节——只讲<b>自然</b>生长，而且只给定性说法：档位名（配置文件里的那一档）
     * 或最接近档位的定性词。催生器带来的倍率不在这里（那是玩家自己摆出来的环境，不是方块固有的脾气）。
     * <p>
     * 具体概率（每随机刻 1/n）与「平均多少秒一级」<b>故意不写</b>：数值交给玩家自己在游戏里体会，
     * 信息页只说「快 / 慢」。
     *
     * @param tier 配置文件里的档位；null = 该母岩的概率不由四档决定（脚本/外部定义/原版），
     *             那时按 {@link GrowthSpeed#nearest(int)} 归一个定性词
     */
    private static List<Row> speedRows(int chance, @Nullable GrowthSpeed tier) {
        return List.of(Row.line(Component.translatable(LANG + "speed.rate",
                Component.translatable(tier == null ? wordKey(GrowthSpeed.nearest(chance)) : tierKey(tier)))));
    }

    /** 档位名（配置文件里的那一档）：极慢档 / 慢档 / 正常档 / 快档 */
    private static String tierKey(GrowthSpeed tier) {
        return LANG + "speed.tier." + tier.langSuffix();
    }

    /** 定性词（不进配置文件的母岩用它）：极其缓慢 / 缓慢 / 普通 / 很快 */
    private static String wordKey(GrowthSpeed tier) {
        return LANG + "speed.word." + tier.langSuffix();
    }

    // ==================== 组装 ====================

    private static BuddingInfo info(Block budding, List<Block> stages, List<Row> rows) {
        Block cluster = stages.isEmpty() ? null : stages.get(stages.size() - 1);
        return new BuddingInfo(displayState(budding), stateOf(cluster),
                ClusterProductReader.productOf(cluster), lookupItems(budding, stages), List.copyOf(rows));
    }

    /**
     * 展示用的方块状态：在默认状态之外补上"罐里有燃料"那一档。
     * <p>
     * 烧流体的母岩（远古残骸的 {@code FueledBuddingBlock}）把点亮外观挂在 {@code fueled=true} 上
     * （带动画的贴图），而默认状态是 {@code fueled=false} 的"燃料不足"静态贴图——照默认状态渲染，
     * 页面上那块母岩会显得没在干活。罐里实际有多少是运行时状态（在方块实体里），页面统一按"在干活"
     * 那一档显示，与物品模型保持一致（物品模型本来就指向 fueled 那一档）。
     */
    private static BlockState displayState(Block block) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(FluidTankBudding.FUELED)
                ? state.setValue(FluidTankBudding.FUELED, true)
                : state;
    }

    @Nullable
    private static BlockState stateOf(@Nullable Block block) {
        return block == null ? null : block.defaultBlockState();
    }

    /**
     * 参与 JEI 检索的物品：母岩 + 各级芽/晶簇。它们不显示，只保证玩家对着母岩按 R/U、
     * 或把物品拖进收藏书签时能翻到这一页。
     * <p>
     * 没有物品的方块（{@code asItem()} 是空气）不塞：空的 ItemStack 会让 JEI 直接报错。
     */
    private static List<ItemStack> lookupItems(Block budding, List<Block> stages) {
        List<ItemStack> items = new ArrayList<>(stages.size() + 1);
        addItem(items, budding);
        for (Block stage : stages) {
            addItem(items, stage);
        }
        return List.copyOf(items);
    }

    /** 方块对应的物品；本来就没有物品的方块（墙扇一类）返回空栈 */
    private static ItemStack itemOf(Block block) {
        Item item = block.asItem();
        return item == Items.AIR ? ItemStack.EMPTY : item.getDefaultInstance();
    }

    private static void addItem(List<ItemStack> items, Block block) {
        Item item = block.asItem();
        if (item != Items.AIR) {
            items.add(item.getDefaultInstance());
        }
    }

    private static Component section(String key) {
        return Component.translatable(LANG + "section." + key);
    }

    @Nullable
    private static GrowthDefinition declaredDefinition(Block block) {
        try {
            return BuddingRegistration.declaredDefinition(block);
        } catch (RuntimeException e) {
            // 声明方（附属模组/脚本）给的定义解析失败：这一块退回"规则未知"，绝不让它拖垮整个收集
            return null;
        }
    }
}
