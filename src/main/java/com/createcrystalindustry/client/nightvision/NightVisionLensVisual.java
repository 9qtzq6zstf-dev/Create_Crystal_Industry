package com.createcrystalindustry.client.nightvision;

import dev.engine_room.flywheel.api.instance.InstancerProvider;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.LightTexture;

/**
 * Flywheel 可视化路径下的「镜片自发光」。
 * <p>
 * Flywheel 的实例只有一份统一光照（{@code TransformedInstance.light}），且没有逐 quad 的光照属性，
 * 所以镜片单独建一个实例，每帧跟着护目镜本体实例的 pose 走、把光照钉在
 * {@code LightTexture.FULL_BRIGHT}；本体的实例光照不动。对应 BER 路径的
 * {@link NightVisionLensBuffers}。
 * <p>
 * 由各个护目镜 visual 的 {@code beginFrame} 末尾调用 {@link #sync}：{@code animate} 已经把本体实例
 * 的位置算好，这里只负责复制。镜片模型换型（大号/小号）时重建实例。
 * <p>
 * 排序：Flywheel 的 draw 排序键依次是 bias、模型内 mesh 序号、材质
 * （{@code InstancedDrawManager.DRAW_COMPARATOR}）。镜片模型只有 1 个 mesh，序号恒为 0，而本体模型
 * 按贴图拆成多个 mesh，画正面的那个 mesh 序号不为 0 —— 不指定 bias 时本体可能画在镜片之后把镜片盖住，
 * 所以镜片实例统一用 {@code bias = 1}，保证永远在本体之后绘制。
 */
public final class NightVisionLensVisual {

    private TransformedInstance instance;
    private PartialModel appliedLens;

    /**
     * 让镜片实例跟上本体实例；{@code lens} 为 null（没戴夜视仪 / 没有对应镜片）时删掉镜片实例。
     */
    public void sync(InstancerProvider provider, PartialModel lens, TransformedInstance body) {
        if (lens == null || body == null) {
            clear();
            return;
        }
        if (instance == null || appliedLens != lens) {
            clear();
            // bias = 1：让镜片的 draw 排在本体（bias 0）之后，见类注释
            instance = provider.instancer(InstanceTypes.TRANSFORMED, Models.partial(lens), 1).createInstance();
            appliedLens = lens;
        }
        instance.pose.set(body.pose);
        instance.light = LightTexture.FULL_BRIGHT;
        instance.setChanged();
    }

    /** visual 被删除、或不再戴夜视仪时调用。 */
    public void clear() {
        if (instance != null) {
            instance.delete();
            instance = null;
        }
        appliedLens = null;
    }
}
