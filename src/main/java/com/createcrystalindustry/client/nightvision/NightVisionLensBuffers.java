package com.createcrystalindustry.client.nightvision;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 方块实体渲染器（BER）路径下的「镜片自发光」队列。
 * <p>
 * 玩家身上那支护目镜的写法是：同一批顶点先按 {@code combinedLight} 画一遍，再把镜片那一批用
 * {@code LightTexture.FULL_BRIGHT} 画一遍（见 {@code NightVisionGogglesBewlr}）。{@link SuperByteBuffer}
 * 拿不到逐 quad 的裁剪能力，所以这里换成「镜片单独一份模型、单独再画一遍」：
 * <ol>
 *   <li>各兼容 mixin 在把护目镜换成夜视仪模型时调用 {@link #queue}，把那块 buffer、对应镜片模型、
 *       方块状态记下来；</li>
 *   <li>{@code ShadeSeparatingSuperByteBufferMixin} 在 {@code renderInto} 的 HEAD 命中这块 buffer 时，
 *       把当前已经施加完的变换抄成矩阵（{@code renderInto} 结束时会 {@code reset()}，只剩这一刻能取）；</li>
 *   <li>同一个 {@code renderInto} 的 TAIL 再取镜片模型，按同一套变换、{@code FULL_BRIGHT} + 关掉
 *       diffuse 再画一遍。</li>
 * </ol>
 * 这样本体的受光完全不变，只有镜片不受世界光照/阴影影响。
 */
public final class NightVisionLensBuffers {

    private static SuperByteBuffer pendingBody;
    private static PartialModel pendingLens;
    private static BlockState pendingState;
    private static Matrix4f pendingPose;
    private static Matrix3f pendingNormal;

    /**
     * 记下「这块护目镜本体 buffer 之后要用哪个镜片模型补画一遍」。镜片模型由
     * {@link NightVisionGogglePartials#lensFor(PartialModel)} 从本体模型推出来，没有对应镜片时不会补画。
     */
    public static SuperByteBuffer queue(SuperByteBuffer body, PartialModel bodyModel, BlockState state) {
        pendingBody = body;
        pendingLens = NightVisionGogglePartials.lensFor(bodyModel);
        pendingState = state;
        pendingPose = null;
        pendingNormal = null;
        return body;
    }

    /** 在 {@code renderInto} 的 HEAD 调用：命中排队的那块 buffer 就把已施加完的变换抄下来。 */
    public static boolean capture(SuperByteBuffer body) {
        if (pendingBody == null || pendingBody != body)
            return false;
        PoseStack.Pose last = body.getTransforms().last();
        pendingPose = new Matrix4f(last.pose());
        pendingNormal = new Matrix3f(last.normal());
        return true;
    }

    /** 在 {@code renderInto} 的 TAIL 调用：用同一套变换、满亮、无 diffuse 再画一遍镜片。 */
    public static void renderCaptured(PoseStack ms, VertexConsumer consumer) {
        PartialModel lens = pendingLens;
        BlockState state = pendingState;
        Matrix4f pose = pendingPose;
        Matrix3f normal = pendingNormal;
        clear();
        if (lens == null || state == null || pose == null || normal == null)
            return;
        SuperByteBuffer buffer = CachedBuffers.partial(lens, state);
        buffer.mulPose(pose);
        buffer.mulNormal(normal);
        buffer.light(LightTexture.FULL_BRIGHT);
        buffer.disableDiffuse();
        buffer.renderInto(ms, consumer);
    }

    /** 画完 / 渲染器返回前清空，避免静态位跨方块实体、跨帧泄给别的 buffer。 */
    public static void clear() {
        pendingBody = null;
        pendingLens = null;
        pendingState = null;
        pendingPose = null;
        pendingNormal = null;
    }

    private NightVisionLensBuffers() {
    }
}
