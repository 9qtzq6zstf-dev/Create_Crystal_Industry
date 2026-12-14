package com.createcrystalindustry.registry;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.config.ModConfig;
import com.createcrystalindustry.worldgen.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(BuiltInRegistries.FEATURE, Yunxian.MODID);

    public static final DeferredHolder<Feature<?>, OreBuddingVeinFeature> ORE_BUDDING_VEIN =
            FEATURES.register("ore_budding_vein",
                    () -> new OreBuddingVeinFeature(OreBuddingVeinConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, ConfigGatedOreFeature> ECHO_BUDDING_IN_SCULK =
            FEATURES.register("echo_budding_in_sculk",
                    () -> new ConfigGatedOreFeature(OreConfiguration.CODEC, "echo"));

    // 经验矿石：普通矿脉，生成开关走配置 generateExperienceOre
    public static final DeferredHolder<Feature<?>, ConfigGatedOreFeature> EXPERIENCE_ORE =
            FEATURES.register("experience_ore",
                    () -> new ConfigGatedOreFeature(OreConfiguration.CODEC, ModConfig.Common.EXPERIENCE_ORE_GATE));

    public static final DeferredHolder<Feature<?>, GlowstoneBuddingBlobFeature> GLOWSTONE_BUDDING_BLOB =
            FEATURES.register("glowstone_budding_blob",
                    () -> new GlowstoneBuddingBlobFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, FlammableIceFeature> FLAMMABLE_ICE =
            FEATURES.register("flammable_ice",
                    () -> new FlammableIceFeature(NoneFeatureConfiguration.CODEC));

    // 珊瑚母岩：三种珊瑚形状的「原版特征 + 替换一块珊瑚」版本，整体覆写
    // minecraft:warm_ocean_vegetation 那个配置（见 data/minecraft/worldgen/configured_feature/）
    public static final DeferredHolder<Feature<?>, CoralTreeBuddingFeature> CORAL_TREE_BUDDING =
            FEATURES.register("coral_tree_budding",
                    () -> new CoralTreeBuddingFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CoralClawBuddingFeature> CORAL_CLAW_BUDDING =
            FEATURES.register("coral_claw_budding",
                    () -> new CoralClawBuddingFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, CoralMushroomBuddingFeature> CORAL_MUSHROOM_BUDDING =
            FEATURES.register("coral_mushroom_budding",
                    () -> new CoralMushroomBuddingFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {
    }

    public static void register(IEventBus modEventBus) {
        FEATURES.register(modEventBus);
    }
}