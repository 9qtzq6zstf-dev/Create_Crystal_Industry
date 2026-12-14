package com.createcrystalindustry.duck;

import dev.engine_room.flywheel.api.instance.InstancerProvider;

/**
 * 从 Flywheel 的 visual 里取 instancer 提供者，用来在动画里换掉某个部件的模型。
 * <p>
 * {@code AbstractVisual#instancerProvider()} 是 {@code protected}，出了 visual 就调不到；
 * {@code ArmVisual#update} 换爪子模型时正是这条路径。由 {@code AbstractVisualMixin} 转成接口方法。
 * <p>
 * 放在 mixin 包之外的原因见 {@link NightVisionGogglesHolder}。
 */
public interface VisualInstancerAccess {

    InstancerProvider yunxian$instancerProvider();
}
