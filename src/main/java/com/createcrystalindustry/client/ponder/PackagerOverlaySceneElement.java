package com.createcrystalindustry.client.ponder;

import java.util.HashSet;
import java.util.Set;

import com.createcrystalindustry.client.mechanical.PackagerResonanceOverlay;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;

import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.foundation.element.AnimatedSceneElementBase;
import net.createmod.ponder.foundation.instruction.FadeIntoSceneInstruction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * 思索里在方块模型之后补画打包机的共振覆盖层。
 *
 * <p>Ponder 的绘制顺序是先渲染方块实体、再按渲染层渲染方块模型，最后才调用各元素的
 * {@code renderLast}。常规的方块实体渲染器注入点太早，补画的覆盖层会被随后绘制的打包机模型盖住。</p>
 *
 * <p>覆盖层继承 {@link AnimatedSceneElementBase}，并通过与方块区块渐入相同的
 * {@link FadeIntoSceneInstruction} 加入场景：与 {@code showSection} 同一 tick 启动、同方向、
 * 同样 15 tick 的淡入曲线，所以覆盖层的位移与亮度变化都和贴有共振链接站的打包机同步。</p>
 */
public class PackagerOverlaySceneElement extends AnimatedSceneElementBase {

    private final Set<BlockPos> packagers = new HashSet<>();

    public void add(BlockPos pos) {
        packagers.add(pos);
    }

    /**
     * 用与 {@code showSection(selection, fadeInDirection)} 相同的渐入动画把覆盖层加入场景。
     * 必须在对应区块的 {@code showSection} 之后紧接着调用，两者才会在同一 tick 开始渐入。
     */
    public static void show(SceneBuilder scene, Direction fadeInFrom, BlockPos... packagers) {
        PackagerOverlaySceneElement overlay = new PackagerOverlaySceneElement();
        for (BlockPos pos : packagers)
            overlay.add(pos);
        scene.addInstruction(new FadeIntoSceneInstruction<PackagerOverlaySceneElement>(15, fadeInFrom, overlay) {
            @Override
            protected Class<PackagerOverlaySceneElement> getElementClass() {
                return PackagerOverlaySceneElement.class;
            }
        });
    }

    @Override
    protected void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float fade, float pt) {
        int light = lightCoordsFromFade(fade);
        PoseStack ms = graphics.pose();
        for (BlockPos pos : packagers) {
            if (!(world.getBlockEntity(pos) instanceof PackagerBlockEntity packager))
                continue;
            ms.pushPose();
            try {
                ms.translate(pos.getX(), pos.getY(), pos.getZ());
                PackagerResonanceOverlay.renderIfAttached(packager, ms, buffer, light);
            } finally {
                ms.popPose();
            }
        }
    }
}
