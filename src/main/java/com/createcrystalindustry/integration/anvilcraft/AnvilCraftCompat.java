package com.createcrystalindustry.integration.anvilcraft;

import java.util.function.Supplier;

import com.createcrystalindustry.block.budding.GenericBuddingBlock;
import com.createcrystalindustry.block.budding.ScriptedBuddingBlock;
import com.createcrystalindustry.block.budding.YunxianClusterBlock;
import com.createcrystalindustry.blockentity.AcceleratorBlockEntity;
import com.createcrystalindustry.budding.BuddingFamily;
import com.createcrystalindustry.budding.BuddingFamily.BlockEntityKind;
import com.createcrystalindustry.budding.BuddingFamily.CoralGrowth;
import com.createcrystalindustry.budding.BuddingFamily.Particles;
import com.createcrystalindustry.budding.GrowthDefinition;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * AnvilCraft 联动的软依赖入口（电网 + 撼地破坏模式）。
 * <p>
 * 本类与同包的 {@code AnvilCraft*} 兼容类只在 {@code anvilcraft} 已加载时由
 * {@link com.createcrystalindustry.block.budding.BuddingBlocks} 或 {@code ModBlockEntities} 触达；
 * 返回类型刻意不出现任何 AnvilCraft 类型，这样 AnvilCraft 缺席时，常驻类的
 * 签名/描述符里不会带出需要解析的软依赖类。
 */
public final class AnvilCraftCompat {
    private AnvilCraftCompat() {
    }

    public static BlockEntityType.BlockEntitySupplier<? extends AcceleratorBlockEntity> acceleratorSupplier() {
        return AnvilAcceleratorBlockEntity::new;
    }

    /**
     * 按家族形态挑对应的兼容母岩类：状态完全由原类决定（回响的 {@code CAN_SUMMON}、
     * 烧流体母岩的 {@code fuel} 只能由原类子类注册），这里只是多实现一个接口。
     */
    public static GenericBuddingBlock newBuddingBlock(BuddingFamily family, BlockBehaviour.Properties properties,
                                                      Block smallBud, Block mediumBud, Block largeBud, Block cluster) {
        if (family.appearance().blockEntity() == BlockEntityKind.ECHO_DISPLAY) {
            return new AnvilCraftEchoBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
        }
        if (family.growth().fluid() != null) {
            return new AnvilCraftFueledBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
        }
        return new AnvilCraftGenericBuddingBlock(family, properties, smallBud, mediumBud, largeBud, cluster);
    }

    public static GenericBuddingBlock newCoralBuddingBlock(BuddingFamily family, BlockBehaviour.Properties properties,
                                                           CoralGrowth coral, Supplier<? extends Block> deadBlock) {
        return new AnvilCraftCoralBuddingBlock(family, properties, coral, deadBlock);
    }

    public static ScriptedBuddingBlock newScriptedBuddingBlock(ResourceLocation id,
                                                               Supplier<GrowthDefinition> definition,
                                                               BlockBehaviour.Properties properties) {
        return new AnvilCraftScriptedBuddingBlock(id, definition, properties);
    }

    /** 芽保持原类（撼地对小/中/大芽没有接口可识别）；只有满级晶簇需要实现 {@code IBrokenCrystalsCluster} */
    public static YunxianClusterBlock newClusterBlock(float height, float aabbOffset, BlockBehaviour.Properties properties,
                                                      String stageKey, boolean redstone, int signalStrength,
                                                      Particles particles) {
        if (redstone) {
            return new AnvilCraftRedstoneClusterBlock(height, aabbOffset, properties, stageKey, signalStrength, particles);
        }
        return new AnvilCraftClusterBlock(height, aabbOffset, properties, stageKey, particles);
    }
}
