package com.createcrystalindustry.ponder.scenes;

import com.google.common.collect.ImmutableList;
import com.createcrystalindustry.blockentity.ResonanceTableBlockEntity;
import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;
import com.createcrystalindustry.client.ponder.PackagerOverlaySceneElement;
import com.createcrystalindustry.client.ponder.RoseGradientTextElement;
import com.createcrystalindustry.registry.ModBlocks;
import com.createcrystalindustry.registry.ModItems;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.Mode;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.infrastructure.ponder.scenes.highLogistics.PonderHilo;

import net.createmod.catnip.data.IntAttached;
import net.createmod.catnip.math.Pointing;
import net.createmod.catnip.nbt.NBTHelper;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 共振链接站的四条分镜：体系与入网、读取包裹的目标产物、工厂仪表产物配置与过滤器嵌套、
 * 共振链接站的应用（读取目标产物并由冲压机工作盆压制）。
 * <p>
 * <b>蓝图一 {@code resonance_link/network.nbt}（7×4×7）</b>：共振台 (2,1,3)、打包机 (4,1,3)+箱子 (4,1,4)+
 * 链接站 (4,2,3)，第二组打包机 (2,1,5)+箱子 (2,1,6)+链接站 (2,2,5)，都在同一网络。
 * <br><b>蓝图二 {@code resonance_link/reading.nbt}（8×4×8，取自 Create 的 stock_ticker 蓝图）</b>：
 * 发报机 (3,1,1) 与仓储管理员烈焰人燃烧室 (4,1,1)；发送用的打包机 (5,2,5) 贴 Create 仓储链接站 (5,3,5)、
 * 传送带漏斗 (5,2,4)（shape=pushing）；接收用的打包机 (3,2,5) 贴共振链接站 (3,3,5)、
 * 传送带漏斗 (3,2,4)（shape=pulling）；红石块不在蓝图里，由场景在红石步骤放到箱子 (3,2,6) 上方的 (3,3,6)；
 * 共振台 (6,1,2)、显示链接器 (5,1,2)、翻牌显示器 (3..5,1,0)（控制器 (5,1,0)）；
 * 动力链：小齿轮 (6,1,0) → 小齿轮 (6,2,0) → 大齿轮 (7,1,0)（与 (6,2,0) 对角啮合）→ 创造马达 (7,1,1)。
 * <br><b>蓝图三 {@code resonance_link/gauge.nbt}（7×4×8，取自 Create 的 factory_gauge_restocker 蓝图）</b>：
 * 工厂仪表 (1,2,0)；发送用的打包机 (4,2,5) 贴 Create 仓储链接站 (4,3,5)；
 * 仪表侧接收打包机 (1,2,1) 贴共振链接站 (1,3,1)；共振台 (6,1,2)。
 * <br><b>蓝图四 {@code resonance_link/application.nbt}（9×5×9）</b>：仓库管理员烈焰人燃烧室 (5,1,2)、
 * 发报机 (4,1,2)；发送打包机 (6,2,6) 贴 Create 仓储链接站 (6,3,6)、漏斗 (6,2,5)；
 * 接收打包机 (3,2,5) 贴共振链接站 (3,3,5)、传送带漏斗 (4,2,5)；工作盆 (2,2,5) 与冲压机 (2,4,5)；
 * 共振台 (7,1,3)、显示链接器 (6,1,3)、翻牌显示器 (5..7,1,1)（控制器 (7,1,1)）。
 * <p>
 * 演出说明：发货用的打包机取 (5,2,5)，它经漏斗把包裹送上 z=4 的传送带（朝西走），
 * 再由 (3,2,5) 的打包机经接收漏斗拆开；链接站的闪烁与白名单更新用粒子与显示器文字表示。
 */
public class ResonanceLinkScenes {

    // ==================== 1) 体系与入网 ====================

    public static void resonanceLinkNetwork(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resonance_link_network", "The Resonance Link Station");
        PackagerOverlaySceneElement overlay = addPackagerOverlay(scene);
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos table = util.grid().at(2, 1, 3);
        BlockPos packager = util.grid().at(4, 1, 3);
        BlockPos chest = util.grid().at(4, 1, 4);
        BlockPos link = util.grid().at(4, 2, 3);
        BlockPos packager2 = util.grid().at(2, 1, 5);
        BlockPos chest2 = util.grid().at(2, 1, 6);
        BlockPos link2 = util.grid().at(2, 2, 5);

        ItemStack linkItem = new ItemStack(ModBlocks.RESONANCE_LINK.get());
        ItemStack ironIngot = new ItemStack(Items.IRON_INGOT);

        scene.world().showSection(util.select().position(table), Direction.DOWN);
        scene.idle(4);
        scene.world().showSection(util.select().position(packager)
                .add(util.select().position(chest))
                .add(util.select().position(link)), Direction.DOWN);
        registerPackager(scene, overlay, packager);
        scene.idle(10);

        scene.overlay().showText(90)
                .attachKeyFrame()
                .text("The Resonance Link Station belongs to the Resonance Network, just like the Resonance Table and the Resonance Filter")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(link));
        scene.idle(110);

        scene.overlay().showText(100)
                .attachKeyFrame()
                .text("Sneak-right-click a Resonance Table or a Resonance Link Station of the network to add the station in your hand to it")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(table));
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 40)
                .rightClick()
                .whileSneaking()
                .withItem(linkItem);
        scene.idle(20);
        scene.world().showSection(util.select().position(packager2)
                .add(util.select().position(chest2))
                .add(util.select().position(link2)), Direction.DOWN);
        registerPackager(scene, overlay, packager2);
        scene.effects().indicateSuccess(link2);
        scene.idle(10);
        scene.overlay().showBigLine(PonderPalette.GREEN,
                util.vector().centerOf(table), util.vector().centerOf(link2), 70);
        scene.idle(85);

        scene.overlay().showText(90)
                .attachKeyFrame()
                .text("A Resonance Table adds a filter rule to its network from the item placed on it")
                .placeNearTarget()
                .pointAt(util.vector().topOf(table));
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 40)
                .rightClick()
                .withItem(ironIngot);
        scene.world().modifyBlockEntity(table, ResonanceTableBlockEntity.class,
                be -> be.depotBehaviour.setCenteredHeldItem(new TransportedItemStack(ironIngot)));
        scene.effects().indicateSuccess(table);
        scene.idle(90);

        scene.overlay().showText(90)
                .attachKeyFrame()
                .text("A Resonance Link Station adds a filter rule to its network by reading the target product of a package")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(link));
        scene.idle(15);
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.IRON_INGOT)));
        PonderHilo.packagerUnpack(scene, packager, box);
        scene.idle(25);
        PonderHilo.linkEffect(scene, link);
        scene.effects().indicateSuccess(link);
        scene.idle(65);
    }

    // ==================== 2) 读取包裹的目标产物 ====================

    public static void resonanceLinkReading(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resonance_link_reading", "Reading Target Products from Packages");
        PackagerOverlaySceneElement overlay = addPackagerOverlay(scene);
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.925f);
        scene.setSceneOffsetY(-0.5f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos keeper = util.grid().at(4, 1, 1);
        BlockPos senderPack = util.grid().at(5, 2, 5);
        BlockPos receiverPack = util.grid().at(3, 2, 5);
        BlockPos receiverLink = util.grid().at(3, 3, 5);
        BlockPos table = util.grid().at(6, 1, 2);
        BlockPos displayLink = util.grid().at(5, 1, 2);
        BlockPos board = util.grid().at(5, 1, 0);
        BlockPos power = util.grid().at(3, 3, 6);
        BlockPos beltDrop = util.grid().at(5, 1, 4);
        BlockPos beltPick = util.grid().at(3, 1, 4);

        Selection displayStuff = util.select().fromTo(3, 1, 0, 5, 1, 0)
                .add(util.select().position(6, 1, 0))
                .add(util.select().position(7, 2, 0))
                .add(util.select().position(7, 2, 1))
                .add(util.select().position(displayLink))
                .add(util.select().position(table));
        Selection machine = util.select().fromTo(1, 1, 1, 7, 3, 6)
                .substract(util.select().position(power))
                .substract(displayStuff);

        scene.world().showSection(machine, Direction.DOWN);
        registerPackager(scene, overlay, receiverPack);
        scene.world().modifyBlockEntity(keeper, BlazeBurnerBlockEntity.class, be -> be.stockKeeper = true);
        scene.idle(15);
        ItemStack ironIngot = new ItemStack(Items.IRON_INGOT);
        ItemStack copperIngot = new ItemStack(Items.COPPER_INGOT);

        // 1) 在仓库管理员（烈焰人燃烧室）处下单
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Players can order packages with target product information from the Stock Keeper")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(keeper));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(keeper), Pointing.DOWN, 40)
                .rightClick();
        scene.idle(80);

        // 2) 贴有仓储链接站的打包机发货，慢放显示包裹上的目标产物
        ItemStack ironBox = PackageItem.containing(List.of(new ItemStack(Items.IRON_INGOT)));
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1f / 32f);
        scene.idle(10);
        RoseGradientTextElement.show(scene, 80)
                .attachKeyFrame()
                .text("Target Product: Iron Ingot")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(beltDrop));
        PonderHilo.packagerCreate(scene, senderPack, ironBox);
        scene.idle(20);
        scene.world().createItemOnBelt(beltDrop, Direction.SOUTH, ironBox);
        PonderHilo.packagerClear(scene, senderPack);
        scene.idle(60);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 32f);
        scene.idle(30);
        scene.world().removeItemsFromBelt(beltPick);
        PonderHilo.packagerUnpack(scene, receiverPack, ironBox);
        scene.idle(10);

        // 3) 接收打包机拆包，共振链接站闪烁并把目标产物写入网络白名单
        PonderHilo.linkEffect(scene, receiverLink);
        scene.effects().indicateSuccess(receiverLink);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("When the package is unpacked, the Resonance Link Station flashes and adds its target product to the network whitelist")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(receiverLink));
        scene.idle(100);

        // 4) 显示链接器读取整个共振网络的过滤内容
        scene.world().showSection(displayStuff, Direction.DOWN);
        scene.world().modifyBlockEntity(table, ResonanceTableBlockEntity.class,
                be -> be.depotBehaviour.setCenteredHeldItem(new TransportedItemStack(copperIngot)));
        scene.world().setDisplayBoardText(board, 0, ironIngot.getHoverName());
        scene.world().setDisplayBoardText(board, 1, copperIngot.getHoverName());
        scene.world().flashDisplayLink(displayLink);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("The Display Link shows the filter contents of the whole Resonance Network")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(displayLink));
        scene.idle(100);

        // 5) 红石信号停用共振链接站
        scene.world().showSection(util.select().position(power), Direction.DOWN);
        scene.world().setBlock(power, Blocks.REDSTONE_BLOCK.defaultBlockState(), false);
        scene.world().modifyBlockEntity(receiverLink, ResonanceLinkBlockEntity.class,
                link -> link.behaviour.redstonePowerChanged(15));
        scene.world().toggleRedstonePower(util.select().position(receiverLink));
        scene.effects().indicateRedstone(receiverLink);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("A redstone signal can disable the Resonance Link Station")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(receiverLink));
        scene.idle(100);

        // 6) 又一次下单：目标产物为金锭的包裹经过被停用的链接站，不再闪烁也不刷新显示
        ItemStack goldBox = PackageItem.containing(List.of(new ItemStack(Items.GOLD_INGOT)));
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1f / 32f);
        scene.idle(10);
        RoseGradientTextElement.show(scene, 80)
                .attachKeyFrame()
                .text("Target Product: Gold Ingot")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(beltDrop));
        PonderHilo.packagerCreate(scene, senderPack, goldBox);
        scene.idle(20);
        scene.world().createItemOnBelt(beltDrop, Direction.SOUTH, goldBox);
        PonderHilo.packagerClear(scene, senderPack);
        scene.idle(60);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 32f);
        scene.idle(30);
        scene.world().removeItemsFromBelt(beltPick);
        PonderHilo.packagerUnpack(scene, receiverPack, goldBox);
        scene.idle(10);
        scene.effects().indicateRedstone(receiverLink);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("A disabled Resonance Link Station no longer reads packages, and the display is not refreshed")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(receiverLink));
        scene.idle(100);
    }

    // ==================== 3) 应用：读取产物 → 工作盆压制 ====================

    public static void resonanceLinkApplication(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resonance_link_application", "Applications of the Resonance Link Station");
        PackagerOverlaySceneElement overlay = addPackagerOverlay(scene);
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.925f);
        scene.setSceneOffsetY(-0.5f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos keeper = util.grid().at(5, 1, 2);
        BlockPos senderPack = util.grid().at(6, 2, 6);
        BlockPos receiverPack = util.grid().at(3, 2, 5);
        BlockPos receiverLink = util.grid().at(3, 3, 5);
        BlockPos basin = util.grid().at(2, 2, 5);
        BlockPos press = util.grid().at(2, 4, 5);
        BlockPos beltDrop = util.grid().at(6, 1, 5);
        BlockPos beltPick = util.grid().at(4, 1, 5);
        BlockPos outputBelt = util.grid().at(2, 1, 4);
        BlockPos table = util.grid().at(7, 1, 3);
        BlockPos displayLink = util.grid().at(6, 1, 3);
        BlockPos board = util.grid().at(7, 1, 1);

        Selection displayStuff = util.select().fromTo(5, 1, 1, 7, 1, 1)
                .add(util.select().position(displayLink))
                .add(util.select().position(table));
        Selection machine = util.select().fromTo(2, 1, 1, 7, 4, 7)
                .substract(displayStuff);

        scene.world().showSection(machine, Direction.DOWN);
        registerPackager(scene, overlay, receiverPack);
        scene.world().modifyBlockEntity(keeper, BlazeBurnerBlockEntity.class, be -> be.stockKeeper = true);
        scene.idle(15);

        // 1) 在仓库管理员（烈焰人燃烧室）处下单
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Players can order packages with target product information from the Stock Keeper")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(keeper));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(keeper), Pointing.DOWN, 40)
                .rightClick();
        scene.idle(80);

        // 2) 第一包：目标产物铁活板门（2×2 合成，36 铁锭 → 9 个铁活板门）
        ItemStack ironIngots36 = new ItemStack(Items.IRON_INGOT, 36);
        ItemStack trapdoor = new ItemStack(Items.IRON_TRAPDOOR);
        ItemStack trapdoorBox = PackageItem.containing(List.of(ironIngots36.copy()));
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1f / 32f);
        scene.idle(10);
        RoseGradientTextElement.show(scene, 80)
                .attachKeyFrame()
                .text("Target Product: Iron Trapdoor")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(beltDrop));
        PonderHilo.packagerCreate(scene, senderPack, trapdoorBox);
        scene.idle(20);
        scene.world().createItemOnBelt(beltDrop, Direction.SOUTH, trapdoorBox);
        PonderHilo.packagerClear(scene, senderPack);
        scene.idle(60);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 32f);
        scene.idle(30);
        scene.world().removeItemsFromBelt(beltPick);
        PonderHilo.packagerUnpack(scene, receiverPack, trapdoorBox);
        scene.idle(10);

        // 3) 包裹解包进工作盆，链接站闪烁并刷新显示
        PonderHilo.linkEffect(scene, receiverLink);
        scene.effects().indicateSuccess(receiverLink);
        scene.world().createItemOnBeltLike(basin, Direction.UP, ironIngots36.copy());
        scene.idle(10);
        scene.world().showSection(displayStuff, Direction.DOWN);
        scene.world().setDisplayBoardText(board, 0, trapdoor.getHoverName());
        scene.world().flashDisplayLink(displayLink);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("The Display Link shows the products added to the Resonance Network")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(displayLink));
        scene.idle(90);

        // 4) 冲压机工作盆压实铁活板门
        scene.idle(10);
        compactInBasin(scene, util, press, basin, outputBelt,
                new ItemStack(Items.IRON_INGOT, 4), trapdoor, 9);
        scene.idle(20);

        // 5) 第二包：目标产物铁块（3×3 合成，36 铁锭 → 4 个铁块）
        scene.overlay().showControls(util.vector().topOf(keeper), Pointing.DOWN, 30)
                .rightClick();
        scene.idle(40);
        ItemStack ironBlock = new ItemStack(Items.IRON_BLOCK);
        ItemStack ironBlockBox = PackageItem.containing(List.of(ironIngots36.copy()));
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 1f / 32f);
        scene.idle(10);
        RoseGradientTextElement.show(scene, 80)
                .attachKeyFrame()
                .text("Target Product: Iron Block")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(beltDrop));
        PonderHilo.packagerCreate(scene, senderPack, ironBlockBox);
        scene.idle(20);
        scene.world().createItemOnBelt(beltDrop, Direction.SOUTH, ironBlockBox);
        PonderHilo.packagerClear(scene, senderPack);
        scene.idle(60);
        scene.world().multiplyKineticSpeed(util.select().everywhere(), 32f);
        scene.idle(30);
        scene.world().removeItemsFromBelt(beltPick);
        PonderHilo.packagerUnpack(scene, receiverPack, ironBlockBox);
        scene.idle(10);
        PonderHilo.linkEffect(scene, receiverLink);
        scene.effects().indicateSuccess(receiverLink);
        scene.world().createItemOnBeltLike(basin, Direction.UP, ironIngots36.copy());
        scene.idle(10);
        scene.world().setDisplayBoardText(board, 0, ironBlock.getHoverName());
        scene.world().flashDisplayLink(displayLink);
        scene.idle(20);
        compactInBasin(scene, util, press, basin, outputBelt,
                new ItemStack(Items.IRON_INGOT, 9), ironBlock, 4);
        scene.idle(30);
    }

    /**
     * 冲压机在工作盆中压制：每次消耗 {@code input.getCount()} 个原料并产出一个 {@code output}，
     * 重复 {@code count} 次。这是为了表现同样的 36 个铁锭因目标产物不同而得到不同产物。
     */
    private static void compactInBasin(CreateSceneBuilder scene, SceneBuildingUtil util,
            BlockPos press, BlockPos basin, BlockPos outputBelt, ItemStack input, ItemStack output, int count) {
        Class<MechanicalPressBlockEntity> type = MechanicalPressBlockEntity.class;
        int perCraft = input.getCount();
        for (int i = 0; i < count; i++) {
            scene.world().modifyBlockEntity(press, type, pte -> pte.getPressingBehaviour().start(Mode.BASIN));
            scene.idle(5);
            scene.world().modifyBlockEntity(press, type, pte -> pte.getPressingBehaviour()
                    .makeCompactingParticleEffect(util.vector().centerOf(basin), input));
            scene.world().modifyBlockEntity(basin, BasinBlockEntity.class,
                    be -> {
                        int remaining = perCraft;
                        for (int slot = 0; slot < be.inputInventory.getSlots() && remaining > 0; slot++) {
                            ItemStack taken = be.inputInventory.extractItem(slot, remaining, false);
                            remaining -= taken.getCount();
                        }
                    });
            scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class, nbt -> {
                nbt.put("VisualizedItems",
                        NBTHelper.writeCompoundList(ImmutableList.of(IntAttached.with(1, output)),
                                ia -> (CompoundTag) ia.getValue().saveOptional(scene.world().getHolderLookupProvider())));
            });
            scene.idle(2);
            scene.world().createItemOnBelt(outputBelt, Direction.UP, output.copy());
            scene.idle(1);
            scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class,
                    nbt -> {
                        nbt.remove("VisualizedItems");
                    });
            scene.idle(2);
        }
    }

    // ==================== 4) 工厂仪表产物配置与过滤器嵌套 ====================

    public static void resonanceLinkGauge(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resonance_link_gauge", "Factory Gauge Target Products");
        PackagerOverlaySceneElement overlay = addPackagerOverlay(scene);
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.925f);
        scene.setSceneOffsetY(-0.5f);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        // 仪表放在保险库北面（(5,2,3) 贴着 (5,2,4) 的保险库），不要贴在打包机上，
        // 免得误以为工厂仪表只有在打包机上才能用。
        BlockPos gauge = util.grid().at(5, 2, 3);
        BlockPos receiverPack = util.grid().at(1, 2, 1);
        BlockPos receiverLink = util.grid().at(1, 3, 1);
        BlockPos pack = util.grid().at(4, 2, 5);
        BlockPos link = util.grid().at(4, 3, 5);
        BlockPos table = util.grid().at(6, 1, 2);
        Vec3 gaugeMiddle = util.vector().of(5.25, 2.75, 4);

        scene.world().showSection(util.select().fromTo(1, 1, 0, 6, 3, 6)
                .substract(util.select().position(gauge)), Direction.DOWN);
        registerPackager(scene, overlay, receiverPack);
        scene.idle(15);
        scene.world().showSection(util.select().position(gauge), Direction.SOUTH);
        scene.idle(25);

        // 1) 在工厂仪表的产物配置里设置自定义目标产物（文本与点击图标分开出现，不叠在仪表上）
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("In the Factory Gauge product configuration, you can set a custom target product")
                .placeNearTarget()
                .pointAt(gaugeMiddle);
        scene.idle(90);
        scene.overlay().showControls(gaugeMiddle, Pointing.DOWN, 30)
                .rightClick();
        scene.idle(40);

        // 2) 工厂仪表的打包机经仓储链接站发货，包裹带有目标产物
        ItemStack stairs = new ItemStack(Items.WAXED_OXIDIZED_CUT_COPPER_STAIRS);
        ItemStack box = PackageItem.containing(List.of(stairs));
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Packages sent by the gauge carry that target product")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(pack));
        PonderHilo.linkEffect(scene, link);
        PonderHilo.packagerCreate(scene, pack, box);
        scene.idle(30);
        scene.world().createItemOnBelt(util.grid().at(3, 1, 5), Direction.EAST, box);
        PonderHilo.packagerClear(scene, pack);
        scene.idle(70);
        scene.world().removeItemsFromBelt(util.grid().at(1, 1, 2));
        PonderHilo.packagerUnpack(scene, receiverPack, box);
        scene.idle(10);
        PonderHilo.linkEffect(scene, receiverLink);
        scene.effects().indicateSuccess(receiverLink);

        // 3) 拆分出的包裹目标产物被共振链接站读取
        RoseGradientTextElement.show(scene, 80)
                .attachKeyFrame()
                .text("Target Product: Waxed Oxidized Cut Copper Stairs")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(receiverLink));
        scene.idle(90);

        // 4) 共振过滤器可以无限嵌套
        ItemStack filterStack = new ItemStack(ModItems.RESONANCE_FILTER.get());
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Resonance Filters can be nested endlessly")
                .placeNearTarget()
                .pointAt(util.vector().topOf(table));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 40)
                .rightClick()
                .withItem(filterStack);
        scene.world().modifyBlockEntity(table, ResonanceTableBlockEntity.class,
                be -> be.depotBehaviour.setCenteredHeldItem(new TransportedItemStack(filterStack)));
        scene.effects().indicateSuccess(table);
        scene.idle(90);

        Vec3 filterPoint = util.vector().topOf(table);
        RoseGradientTextElement.show(scene, 120)
                .attachKeyFrame()
                .text("Target Product: Resonance Filter (Resonance Filter (Resonance Filter (Resonance Filter (Waxed Oxidized Cut Copper Stairs))))")
                .placeNearTarget()
                .pointAt(filterPoint);
        scene.idle(130);
    }

    /**
     * 往思索场景里加一个 {@link PackagerOverlaySceneElement}，在方块模型层之后补画打包机的共振覆盖层。
     * Ponder 每次播放前都会清空场景元素，所以元素本身必须在指令里于运行时重新加入。
     */
    private static PackagerOverlaySceneElement addPackagerOverlay(SceneBuilder scene) {
        PackagerOverlaySceneElement overlay = new PackagerOverlaySceneElement();
        scene.addInstruction(s -> {
            overlay.clear();
            overlay.setVisible(true);
            s.addElement(overlay);
        });
        return overlay;
    }

    /** 登记要在 {@link PackagerOverlaySceneElement} 里绘制覆盖层的打包机。 */
    private static void registerPackager(SceneBuilder scene, PackagerOverlaySceneElement overlay,
            BlockPos... packagers) {
        scene.addInstruction(s -> {
            for (BlockPos pos : packagers)
                overlay.add(pos);
        });
    }
}
