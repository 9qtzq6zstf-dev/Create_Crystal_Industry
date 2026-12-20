package com.createcrystalindustry.client.mechanical;

import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 打包机 y=4 那块 {@code linked} 指示面板的共振配色覆盖层。
 *
 * <p>这个薄片模型（{@code block/resonance_link/packager_resonance}）的顶面在 y=4.01、贴图 uv 与打包机
 * 本体那块 {@code #2} 贴图完全同槽，所以它正好盖在 Create 的品红指示灯上。</p>
 *
 * <p><b>为什么由打包机的渲染器来画、而不是贴在链接站的渲染器上</b>：方块实体的渲染要靠视锥剔除，
 * 剔除用的是<em>方块实体自己</em>的包围盒。挂在链接站上时，只要链接站那一格出了视野（复杂场景里
 * 玩家侧着看打包机很常见），覆盖层就整块不画，底下 Create 的绿色 {@code linked} 面板便露出来。
 * 改由打包机来画，覆盖层的显示与否就只跟打包机本身是否可见一致。</p>
 *
 * <p><b>思索中的绘制时机</b>：思索界面是正交投影，深度精度分辨不出这层 0.01 个模型单位（约
 * 0.000625 格）的偏移，而且它先画方块实体、再画方块模型，所以按普通渲染器补画会被随后的打包机模型盖掉。思索场景中改由
 * {@code PackagerOverlaySceneElement}（通过 Ponder 公开的场景元素接口加入）在所有方块模型之后补画。</p>
 */
public final class PackagerResonanceOverlay {

    /** 打包机 y=4 那块指示面板的共振配色替换层 */
    public static final PartialModel PACKAGER_PANEL = PartialModel.of(ResourceLocation.parse(
            "create_crystal_industry:block/resonance_link/packager_resonance"));

    /** 在打包机自己的方块空间里画覆盖层（调用时 {@code ms} 已经位于打包机那一格）。 */
    public static void render(BlockState packagerState, PoseStack ms, MultiBufferSource buffer, int light) {
        if (!packagerState.hasProperty(PackagerBlock.FACING))
            return;
        Direction facing = packagerState.getValue(PackagerBlock.FACING);
        float yRot = switch (facing) {
            case NORTH -> 180;
            case WEST -> 90;
            case EAST -> 270;
            default -> 0;   // SOUTH / UP / DOWN：上下朝向的模型本来就水平，不转
        };

        ms.pushPose();
        // 绕方块中心转，和 blockstate 的 y 旋转同号
        ms.translate(0.5, 0, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(-yRot));
        ms.translate(-0.5, 0, -0.5);

        SuperByteBuffer panel = CachedBuffers.partial(PACKAGER_PANEL, packagerState);
        panel.light(light);
        panel.renderInto(ms, buffer.getBuffer(RenderType.cutout()));
        ms.popPose();
    }

    /**
     * 若 {@code be} 旁边贴着有效（未红石关闭）的共振链接站，就在它自己的空间里画覆盖层。
     * Create 打包机与「流体包裹」「机巧新生」的几个打包/解包机器共用这一判定。
     */
    public static void renderIfAttached(PackagerBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
        if (be.getLevel() == null)
            return;
        for (Direction direction : Direction.values()) {
            BlockPos pos = be.getBlockPos().relative(direction);
            if (!(be.getLevel().getBlockEntity(pos) instanceof ResonanceLinkBlockEntity link))
                continue;
            // 只认真的贴在这台机器上的链接站（redstone 关闭时 getPackager() 为 null，此时不画）
            if (link.getPackager() != be)
                continue;
            render(be.getBlockState(), ms, buffer, light);
            return;
        }
    }

    private PackagerResonanceOverlay() {
    }
}
