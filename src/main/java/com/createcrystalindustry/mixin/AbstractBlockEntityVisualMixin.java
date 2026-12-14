package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.VisualBlockEntityAccess;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 给所有 Flywheel 方块实体 visual 补一个「拿回自己的方块实体」的出口（原因见
 * {@link VisualBlockEntityAccess}）。字段确实声明在 {@code AbstractBlockEntityVisual} 自己身上，
 * 所以 @Shadow 一定能解析；visual 那侧再把它转成接口用，不去赌「继承来的字段能不能 @Shadow」。
 */
@Mixin(AbstractBlockEntityVisual.class)
public abstract class AbstractBlockEntityVisualMixin implements VisualBlockEntityAccess {

    @Shadow
    @Final
    protected BlockEntity blockEntity;

    @Override
    public BlockEntity yunxian$visualBlockEntity() {
        return blockEntity;
    }
}
