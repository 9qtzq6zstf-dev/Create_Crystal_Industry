package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.VisualInstancerAccess;
import dev.engine_room.flywheel.api.instance.InstancerProvider;
import dev.engine_room.flywheel.lib.visual.AbstractVisual;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * 给所有 Flywheel visual 补一个取 instancer 的出口（原因见 {@link VisualInstancerAccess}）。
 * 父类方法在 mixin 里没法直接 @Shadow 过去调用，这里把同名同签名的方法声明成 abstract shadow，
 * 合并后就是目标类自己那个实现。
 */
@Mixin(AbstractVisual.class)
public abstract class AbstractVisualMixin implements VisualInstancerAccess {

    @Shadow
    protected abstract InstancerProvider instancerProvider();

    @Override
    public InstancerProvider yunxian$instancerProvider() {
        return instancerProvider();
    }
}
