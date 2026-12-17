package com.createcrystalindustry.block.budding;

import java.util.function.Supplier;

import com.createcrystalindustry.budding.BuddingFamilies.Stage;
import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingFamily.BlockEntityKind;
import com.createcrystalindustry.budding.BuddingFamily.CoralGrowth;
import com.createcrystalindustry.budding.BuddingFamily.Particles;
import com.createcrystalindustry.budding.GrowthDefinition;
import com.createcrystalindustry.integration.anvilcraft.AnvilCraftCompat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.ModList;

/**
 * 母岩/芽簇方块的构造入口：AnvilCraft 在场时改为构造实现了其接口的兼容子类，
 * 缺席时仍构造原类。行为差异（可被撼地推进/拆簇）全部在兼容子类与
 * {@code AnvilCraftBudding} 里，这里只做这一处「装没装」的分流。
 * <p>
 * 分流必须放在构造期做——方块类一旦选定不能中途换，所以判断放在构造时而不是运行期
 * 每次生长时。
 */
public final class BuddingBlocks {
    private BuddingBlocks() {
    }

    private static boolean anvilCraftLoaded() {
        return ModList.get().isLoaded("anvilcraft");
    }

    public static GenericBuddingBlock createBudding(BuddingFamily family, BlockBehaviour.Properties properties,
                                                    Block smallBud, Block mediumBud, Block largeBud, Block cluster) {
        if (anvilCraftLoaded()) {
            return AnvilCraftCompat.newBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
        }
        // 回响母岩需要 CAN_SUMMON 状态，只能由子类注册（见 EchoConvertingBuddingBlock 的类注释）
        if (family.appearance().blockEntity() == BlockEntityKind.ECHO_DISPLAY) {
            return new EchoConvertingBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
        }
        // 烧流体的母岩多一个 fueled 状态（同样只能由子类注册），客户端据此换 _unpowered 材质。
        // 判据用家族表而不是运行时定义：方块类只能在构造期定，而脚本的 modify 是启动期才跑的
        // （边界见 FueledBuddingBlock 的类注释）
        if (family.growth().fluid() != null) {
            return new FueledBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
        }
        return new GenericBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
    }

    public static GenericBuddingBlock createCoralBudding(BuddingFamily family, BlockBehaviour.Properties properties,
                                                         CoralGrowth coral, Supplier<? extends Block> deadBlock) {
        if (anvilCraftLoaded()) {
            return AnvilCraftCompat.newCoralBuddingBlock(family, properties, coral, deadBlock);
        }
        return new CoralBuddingBlock(family, properties, coral, deadBlock);
    }

    public static ScriptedBuddingBlock createScripted(ResourceLocation id, Supplier<GrowthDefinition> definition,
                                                      BlockBehaviour.Properties properties) {
        if (anvilCraftLoaded()) {
            return AnvilCraftCompat.newScriptedBuddingBlock(id, definition, properties);
        }
        return new ScriptedBuddingBlock(id, definition, properties);
    }

    /**
     * 选阶段方块类。只有满级晶簇需要换成兼容类（撼地的破坏模式靠 {@code IBrokenCrystalsCluster}
     * 识别满级晶簇）；小/中/大芽没有接口可识别，走原类。
     * {@code redstoneSignal} 只在红石晶簇上非 0。
     */
    public static YunxianClusterBlock createStage(Stage stage, BlockBehaviour.Properties properties,
                                                  boolean redstone, int redstoneSignal, Particles particles) {
        if (stage == Stage.CLUSTER && anvilCraftLoaded()) {
            return AnvilCraftCompat.newClusterBlock(stage.height, stage.aabbOffset, properties, stage.key,
                    redstone, redstoneSignal, particles);
        }
        if (redstone) {
            return new RedstoneClusterBlock(stage.height, stage.aabbOffset, properties, stage.key,
                    redstoneSignal, particles);
        }
        return new YunxianClusterBlock(stage.height, stage.aabbOffset, properties, stage.key, particles);
    }
}
