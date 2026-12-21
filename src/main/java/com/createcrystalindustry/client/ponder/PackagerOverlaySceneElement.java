package com.createcrystalindustry.client.ponder;

import java.util.HashSet;
import java.util.Set;

import com.createcrystalindustry.client.mechanical.PackagerResonanceOverlay;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import net.createmod.ponder.api.element.PonderSceneElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.PonderScene;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;

/**
 * 思索里在方块模型之后补画打包机的共振覆盖层。
 *
 * <p>Ponder 的绘制顺序是先渲染方块实体、再按渲染层渲染方块模型，最后才调用各元素的
 * {@code renderLast}。常规的方块实体渲染器注入点太早，补画的覆盖层会被随后绘制的打包机模型盖住。</p>
 *
 * <p>这里不改动 Ponder 的内部类，而是用公开的 {@code SceneBuilder#addInstruction} 与
 * {@code PonderScene#addElement} 往场景里加入这个元素，在模型层都画完之后再画覆盖层。
 * 场景每次播放前都会清空元素，所以元素本身和要画的打包机位置都通过指令在运行时登记。</p>
 */
public class PackagerOverlaySceneElement extends PonderElementBase implements PonderSceneElement {

    private final Set<BlockPos> packagers = new HashSet<>();

    public void clear() {
        packagers.clear();
    }

    public void add(BlockPos pos) {
        packagers.add(pos);
    }

    /**
     * 场景切换时 Ponder 会对旧场景调用 {@code fadeOut()}，其中 {@code HideAllInstruction} 会把
     * 非动画元素一律 {@code setVisible(false)}。下次回到该场景、{@code PonderScene.begin()}
     * 重置上一轮元素时，这里必须把可见性恢复回来，否则重新加入的元素仍是不可见状态，覆盖层就再也不画了。
     */
    @Override
    public void reset(PonderScene scene) {
        packagers.clear();
        setVisible(true);
    }

    @Override
    public void renderFirst(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
    }

    @Override
    public void renderLayer(PonderLevel world, MultiBufferSource buffer, RenderType type, GuiGraphics graphics,
            float pt) {
    }

    @Override
    public void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float pt) {
        PoseStack ms = graphics.pose();
        for (BlockPos pos : packagers) {
            if (!(world.getBlockEntity(pos) instanceof PackagerBlockEntity packager))
                continue;
            ms.pushPose();
            try {
                ms.translate(pos.getX(), pos.getY(), pos.getZ());
                PackagerResonanceOverlay.renderIfAttached(packager, ms, buffer, LevelRenderer.getLightColor(world, pos));
            } finally {
                ms.popPose();
            }
        }
    }
}
