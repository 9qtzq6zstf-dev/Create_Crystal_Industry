package com.createcrystalindustry.mixin;

import com.createcrystalindustry.config.ModConfig;
import com.mojang.datafixers.util.Either;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * 让 {@code worldgen.generate_experience} 真正控制经验母岩的自然生成。
 * <p>
 * 经验母岩没有独立的 placed_feature，它来自本模组覆写原版远古城市结构池时塞进去的
 * {@code create_crystal_industry:experience_budding_plot} 地块（权重 2）。配置是运行期数据，
 * 静态模板池 JSON 表达不了开关；NeoForge 21.1 也没有公开的模板池元素级修改入口，所以这里在
 * 取打乱后的候选表时把该地块换成 {@link EmptyPoolElement#INSTANCE}。
 * <p>
 * 换成空元素而不是直接删掉：原版拿到空元素就停止尝试这一格，和池里本来就有的
 * {@code empty_pool_element} 权重语义一致，关掉只是让这一格空着，不会把权重转给别的结构；
 * 也不会像在 {@code SinglePoolElement#place} 里提前返回那样留下一个仍占着包围盒的空地块。
 * 开关开着时直接返回，不改动原版返回的列表。
 */
@Mixin(StructureTemplatePool.class)
public class StructureTemplatePoolMixin {

    @Unique
    private static final ResourceLocation YUNXIAN$EXPERIENCE_PLOT =
            ResourceLocation.fromNamespaceAndPath("create_crystal_industry", "experience_budding_plot");

    @Inject(method = "getShuffledTemplates", at = @At("RETURN"))
    private void yunxian$skipExperiencePlot(RandomSource random,
                                            CallbackInfoReturnable<List<StructurePoolElement>> cir) {
        if (ModConfig.Common.enabled(ModConfig.Common.EXPERIENCE_BUDDING_GATE)) {
            return;
        }
        List<StructurePoolElement> original = cir.getReturnValue();
        List<StructurePoolElement> filtered = null;
        for (int i = 0; i < original.size(); i++) {
            StructurePoolElement element = original.get(i);
            if (!(element instanceof SinglePoolElement single)) {
                continue;
            }
            Either<ResourceLocation, StructureTemplate> template =
                    ((SinglePoolElementAccessor) single).yunxian$getTemplate();
            if (template.left().filter(YUNXIAN$EXPERIENCE_PLOT::equals).isEmpty()) {
                continue;
            }
            if (filtered == null) {
                filtered = new ArrayList<>(original);
            }
            filtered.set(i, EmptyPoolElement.INSTANCE);
        }
        if (filtered != null) {
            cir.setReturnValue(filtered);
        }
    }
}
