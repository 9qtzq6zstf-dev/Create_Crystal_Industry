package com.createcrystalindustry.ponder;

import java.util.ArrayList;
import java.util.List;

import com.createcrystalindustry.budding.BuddingFamilies;
import com.createcrystalindustry.budding.BuddingFamilies.RegisteredFamily;
import com.createcrystalindustry.ponder.scenes.CrystalScenes;
import com.createcrystalindustry.ponder.scenes.MechanicalCleanerScenes;
import com.createcrystalindustry.ponder.scenes.PressureReliefHatchScenes;
import com.createcrystalindustry.ponder.scenes.ResonanceLinkScenes;
import com.createcrystalindustry.ponder.scenes.ResonanceScenes;
import com.createcrystalindustry.ponder.scenes.SmartDrillScenes;
import com.createcrystalindustry.ponder.scenes.TemperatureChamberScenes;
import com.createcrystalindustry.registry.ModBlocks;
import com.createcrystalindustry.registry.ModItems;

import com.simibubi.create.AllBlocks;

import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 思索分镜的注册表：<b>一个功能一条分镜</b>，同一台机器的几条按「入门 → 进阶」排。
 * <p>
 * 多条分镜共用同一张蓝图是刻意为之：蓝图只决定场上摆了什么，讲什么由脚本决定。
 */
public class AllYunxianPonderScenes {

    public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        // 把所有“方块 → ResourceLocation”的注册统一换成 Block 视角
        PonderSceneRegistrationHelper<Block> blocks = helper.withKeyFunction(BuiltInRegistries.BLOCK::getKey);

        // 1) 母岩：怎么长、催生器怎么帮它
        List<Block> buddingBlocks = new ArrayList<>();
        buddingBlocks.add(Blocks.BUDDING_AMETHYST);
        for (RegisteredFamily family : BuddingFamilies.ALL) {
            if (family.isRegistered()) {
                buddingBlocks.add(family.budding().get());
            }
        }
        blocks.forComponents(buddingBlocks)
                .addStoryBoard("budding/accelerated_growth", CrystalScenes::buddingGrowth, AllYunxianPonderTags.BUDDING);

        // 2) 电力催生器：供能 / 随机刻还加速什么
        blocks.forComponents(ModBlocks.ACCELERATOR.get())
                .addStoryBoard("accelerator/electric", CrystalScenes::electricAccelerator,
                        AllYunxianPonderTags.ACCELERATORS)
                .addStoryBoard("accelerator/electric", CrystalScenes::randomTickTargets,
                        AllYunxianPonderTags.ACCELERATORS);

        // 3) 动力催生器：供能（转速决定快慢）
        blocks.forComponents(ModBlocks.MECHANICAL_ACCELERATOR.get())
                .addStoryBoard("accelerator/mechanical", CrystalScenes::mechanicalAccelerator,
                        AllYunxianPonderTags.ACCELERATORS);

        // 4) 智能钻头：速度 / 切模式 / 精准采集母岩 / 受红石控制
        blocks.forComponents(ModBlocks.SMART_DRILL.get())
                .addStoryBoard("smart_drill/smart_drill", SmartDrillScenes::smartDrillSpeed,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("smart_drill/smart_drill", SmartDrillScenes::smartDrillModes,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("smart_drill/smart_drill", SmartDrillScenes::smartDrillSilkTouch,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("smart_drill/smart_drill", SmartDrillScenes::smartDrillRedstone,
                        AllYunxianPonderTags.MACHINES);

        // 5) 动力吸尘器：气流与收集 / 前方容器 / 配置
        blocks.forComponents(ModBlocks.MECHANICAL_CLEANER.get())
                .addStoryBoard("mechanical_cleaner/mechanical_cleaner", MechanicalCleanerScenes::cleanerAirflow,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("mechanical_cleaner/mechanical_cleaner", MechanicalCleanerScenes::cleanerContainer,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("mechanical_cleaner/mechanical_cleaner", MechanicalCleanerScenes::cleanerConfig,
                        AllYunxianPonderTags.MACHINES);

        // 6) 共振台一族：台面 / 规则来源 / 组网与共享过滤 / 列表与属性 / 红石冻结 / 显示
        blocks.forComponents(ModBlocks.RESONANCE_TABLE.get())
                .addStoryBoard("resonance_table/resonance_table", ResonanceScenes::resonanceTable,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilter,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceNetwork,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilterTypes,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilterRedstone,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_display", ResonanceScenes::resonanceDisplay,
                        AllYunxianPonderTags.MACHINES);

        // 7) 智能温控室：把工作盆调到配方要的温度 / 拼起来共享容量 / 当蒸汽锅炉的热源
        blocks.forComponents(ModBlocks.SMART_TEMPERATURE_CHAMBER.get())
                .addStoryBoard("temperature_chamber/heating", TemperatureChamberScenes::chamberHeating,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("temperature_chamber/sharing", TemperatureChamberScenes::chamberSharing,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("temperature_chamber/boiler", TemperatureChamberScenes::chamberBoiler,
                        AllYunxianPonderTags.MACHINES);

        // 8) 泄压舱口：侧风吐货 / 分散网盖住的范围 / 智能版的数量与红石锁
        //    智能版额外索引普通版的两条，免得拿到智能版时看不到基础用法
        blocks.forComponents(ModBlocks.PRESSURE_RELIEF_HATCH.get())
                .addStoryBoard("pressure_relief_hatch/relief_hatch",
                        PressureReliefHatchScenes::reliefHatchVenting, AllYunxianPonderTags.MACHINES)
                .addStoryBoard("pressure_relief_hatch/relief_hatch_nozzle",
                        PressureReliefHatchScenes::reliefHatchNozzle, AllYunxianPonderTags.MACHINES);
        blocks.forComponents(ModBlocks.SMART_PRESSURE_RELIEF_HATCH.get())
                .addStoryBoard("pressure_relief_hatch/relief_hatch",
                        PressureReliefHatchScenes::reliefHatchVenting, AllYunxianPonderTags.MACHINES)
                .addStoryBoard("pressure_relief_hatch/relief_hatch_nozzle",
                        PressureReliefHatchScenes::reliefHatchNozzle, AllYunxianPonderTags.MACHINES)
                .addStoryBoard("pressure_relief_hatch/smart_relief_hatch",
                        PressureReliefHatchScenes::smartReliefHatch, AllYunxianPonderTags.MACHINES);

        // 9) 共振过滤器：与共振台挂同一整套分镜，鼠标停在物品上也能直接看全部
        helper.withKeyFunction(BuiltInRegistries.ITEM::getKey)
                .forComponents(ModItems.RESONANCE_FILTER.get())
                .addStoryBoard("resonance_table/resonance_table", ResonanceScenes::resonanceTable,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilter,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceNetwork,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilterTypes,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_filter", ResonanceScenes::resonanceFilterRedstone,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_table/resonance_display", ResonanceScenes::resonanceDisplay,
                        AllYunxianPonderTags.MACHINES);

        // 10) 共振链接站：体系与入网 / 读取包裹的目标产物 / 应用 / 工厂仪表的产物配置与过滤器嵌套
        blocks.forComponents(ModBlocks.RESONANCE_LINK.get())
                .addStoryBoard("resonance_link/network", ResonanceLinkScenes::resonanceLinkNetwork,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_link/reading", ResonanceLinkScenes::resonanceLinkReading,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_link/application", ResonanceLinkScenes::resonanceLinkApplication,
                        AllYunxianPonderTags.MACHINES)
                .addStoryBoard("resonance_link/gauge", ResonanceLinkScenes::resonanceLinkGauge,
                        AllYunxianPonderTags.MACHINES);
        // 第三条同时挂在 Create 的工厂仪表上
        helper.withKeyFunction(BuiltInRegistries.ITEM::getKey)
                .forComponents(AllBlocks.FACTORY_GAUGE.get().asItem())
                .addStoryBoard("resonance_link/gauge", ResonanceLinkScenes::resonanceLinkGauge,
                        AllYunxianPonderTags.MACHINES);
    }

}
