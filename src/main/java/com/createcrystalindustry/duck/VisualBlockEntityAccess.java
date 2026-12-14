package com.createcrystalindustry.duck;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 从 Flywheel 的 visual 里取回它托着的方块实体。
 * <p>
 * {@code AbstractBlockEntityVisual.blockEntity} 是 {@code protected final}，visual 之外拿不到；
 * 我们又要按方块实体上的「夜视仪」标记决定用哪个模型，所以由 {@code AbstractBlockEntityVisualMixin}
 * 把它转成一个接口方法。
 * <p>
 * 放在 mixin 包之外的原因见 {@link NightVisionGogglesHolder}。
 */
public interface VisualBlockEntityAccess {

    BlockEntity yunxian$visualBlockEntity();
}
