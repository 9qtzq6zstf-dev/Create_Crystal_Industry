package com.createcrystalindustry.client.ponder;

import java.util.List;
import java.util.function.Supplier;

import com.createcrystalindustry.client.tooltip.PackageTargetTooltip;
import com.mojang.blaze3d.vertex.PoseStack;

import net.createmod.catnip.gui.element.BoxElement;
import net.createmod.catnip.theme.Color;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.PonderScene.SceneTransform;
import net.createmod.ponder.foundation.element.TextWindowElement;
import net.createmod.ponder.foundation.instruction.TextInstruction;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * 与包裹悬浮提示同款的玫瑰石英渐变文字，用于 Ponder 里展示「目标产物：xxx」的提示。
 *
 * <p>Ponder 自带的 {@code showText} 只支持单色（{@code PonderPalette}），所以这里继承
 * {@link TextWindowElement}，沿用它的文字框布局与淡入淡出指令（{@link TextInstruction}），
 * 只把文字改为逐字符玫瑰石英色，并沿用 {@link PackageTargetTooltip#quartzColorAt} 的
 * 渐变与流动相位，做到与包裹悬浮提示同款。</p>
 */
public class RoseGradientTextElement extends TextWindowElement {

    private Supplier<String> roseText = () -> "";
    private Vec3 rosePoint;
    private boolean roseNearTarget;
    private int roseY;

    /** 用法与 {@code scene.overlay().showText(duration)} 相同的链式入口。 */
    public static Builder show(SceneBuilder scene, int duration) {
        RoseGradientTextElement element = new RoseGradientTextElement();
        scene.addInstruction(new TextInstruction(element, duration));
        return new Builder(scene.getScene(), element);
    }

    @Override
    public void render(PonderScene scene, PonderUI screen, GuiGraphics graphics, float partialTicks, float fade) {
        if (fade < 1 / 16f)
            return;
        String baked = roseText.get();
        if (baked == null || baked.isEmpty())
            return;

        SceneTransform transform = scene.getTransform();
        Vec2 sceneToScreen = rosePoint != null
                ? transform.sceneToScreen(rosePoint, partialTicks)
                : new Vec2(screen.width / 2f, (screen.height - 200) / 2f + roseY - 8);

        boolean settled = transform.xRotation.settled() && transform.yRotation.settled();
        float pY = settled ? (int) sceneToScreen.y : sceneToScreen.y;

        float yDiff = (screen.height / 2f - sceneToScreen.y - 10) / 100f;
        float targetX = (screen.width * Mth.lerp(yDiff * yDiff, 6f / 8, 5f / 8));

        if (roseNearTarget)
            targetX = Math.min(targetX, sceneToScreen.x + 50);

        if (settled)
            targetX = (int) targetX;

        Font font = screen.getFontRenderer();
        int textWidth = (int) Math.min(screen.width - targetX, 180);

        List<FormattedText> lines = font.getSplitter()
                .splitLines(baked, textWidth, Style.EMPTY);

        int boxWidth = 0;
        for (FormattedText line : lines)
            boxWidth = Math.max(boxWidth, font.width(line));

        int boxHeight = font.wordWrapHeight(baked, boxWidth);

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(0, pY, 400);

        new BoxElement()
                .withBackground(PonderUI.BACKGROUND_FLAT)
                .gradientBorder(COLOR_WINDOW_BORDER)
                .at(targetX - 10, 3, -101)
                .withBounds(boxWidth, boxHeight - 1)
                .render(graphics);

        // 指向目标的引导线也用玫瑰石英色（与文字同色系）
        Color rose = new Color(0xff_E9A5B4, false).setImmutable();
        Color roseDeep = new Color(0xff_8E5D72, false).setImmutable();
        Color roseDeeper = new Color(0xff_6F485A, false).setImmutable();
        if (rosePoint != null) {
            poseStack.pushPose();
            poseStack.translate(sceneToScreen.x, 0, 0);
            double lineTarget = (targetX - sceneToScreen.x) * fade;
            poseStack.scale((float) lineTarget, 1, 1);
            graphics.fillGradient(0, 0, 1, 1, -100,
                    rose.scaleAlphaForText(fade).getRGB(), rose.scaleAlphaForText(fade).getRGB());
            graphics.fillGradient(0, 1, 1, 2, -100,
                    roseDeep.scaleAlphaForText(fade).getRGB(), roseDeeper.scaleAlphaForText(fade).getRGB());
            poseStack.popPose();
        }

        poseStack.translate(0, 0, 400);
        long millis = System.currentTimeMillis();
        int totalLength = Math.max(1, baked.length());
        int searchFrom = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).getString();
            int start = baked.indexOf(line, searchFrom);
            if (start < 0)
                start = searchFrom;
            searchFrom = Math.min(baked.length(), start + line.length());

            int baseX = (int) (targetX - 10);
            int lineY = 3 + 9 * i;
            for (int j = 0; j < line.length(); j++) {
                int x = baseX + font.width(line.substring(0, j));
                int rgb = PackageTargetTooltip.quartzColorAt(start + j, totalLength, millis);
                int argb = new Color(rgb, false).scaleAlphaForText(fade).getRGB();
                graphics.drawString(font, String.valueOf(line.charAt(j)), x, lineY, argb, false);
            }
        }
        poseStack.popPose();
    }

    /** 只暴露与内置 showText 相同的链式调用：text / pointAt / placeNearTarget / independent / attachKeyFrame。 */
    public static final class Builder {

        private final PonderScene scene;
        private final RoseGradientTextElement element;

        private Builder(PonderScene scene, RoseGradientTextElement element) {
            this.scene = scene;
            this.element = element;
        }

        public Builder text(String defaultText) {
            element.roseText = scene.registerText(defaultText);
            return this;
        }

        public Builder text(String defaultText, Object... params) {
            element.roseText = scene.registerText(defaultText, params);
            return this;
        }

        public Builder pointAt(Vec3 vec) {
            element.rosePoint = vec;
            return this;
        }

        public Builder placeNearTarget() {
            element.roseNearTarget = true;
            return this;
        }

        public Builder independent(int y) {
            element.roseY = y;
            return this;
        }

        public Builder attachKeyFrame() {
            scene.builder().addLazyKeyframe();
            return this;
        }
    }
}
