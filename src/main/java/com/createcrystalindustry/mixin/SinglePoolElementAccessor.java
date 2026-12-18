package com.createcrystalindustry.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 只读访问 {@link SinglePoolElement} 的模板字段，供 {@link StructureTemplatePoolMixin} 认出
 * 经验母岩地块（{@code create_crystal_industry:experience_budding_plot}）。
 * <p>
 * 那个字段是 {@code protected} 的且没有公开 getter，跨包拿不到，只能开一个访问器。
 * 放 mixins.json 的 {@code "mixins"} 段 —— 结构池在双端都会加载。
 */
@Mixin(SinglePoolElement.class)
public interface SinglePoolElementAccessor {

    @Accessor("template")
    Either<ResourceLocation, StructureTemplate> yunxian$getTemplate();
}
