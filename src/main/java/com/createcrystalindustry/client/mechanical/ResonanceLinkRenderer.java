package com.createcrystalindustry.client.mechanical;

import com.createcrystalindustry.block.ResonanceLinkBlock;
import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;
import com.createcrystalindustry.resonance.RoseQuartzGradient;
import com.simibubi.create.content.redstone.displayLink.LinkBulbRenderer;
import com.simibubi.create.content.redstone.displayLink.LinkWithBulbBlockEntity;
import com.simibubi.create.foundation.render.RenderTypes;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 鍏辨尟閾炬帴绔欑殑娓叉煋锛氭媶鍖呮椂鐨勬柟鍧楁湰浣撹緣鍏夈€?
 * <p>
 * 鎵撳寘鏈洪偅灞傜帿鐟扮煶鑻辫壊闈㈡澘锛坽@code packager_resonance}锛変笉鍦ㄨ繖閲岀敾 鈥斺€?瀹冪敱鎵撳寘鏈鸿嚜宸辩殑娓叉煋鍣ㄨ礋璐?
 * 锛坽@code PackagerRendererMixin} + {@link PackagerResonanceOverlay}锛夈€傛寕鍦ㄩ摼鎺ョ珯涓婁細鍥犱负閾炬帴绔?
 * 鑷繁鐨勮閿ュ墧闄よ€屽湪澶嶆潅鍦烘櫙閲屾暣鍧楁秷澶憋紝闇插嚭搴曚笅鐨勭豢鑹?{@code linked} 闈㈡澘銆?
 * <p>
 * 杈夊厜涓嶅啀鍊?Create 閭ｆ牴鎮┖鐨?display-link 鐏场锛岃€屾槸鐩存帴鐩栧湪鏈ā鍨?b>鍋忕孩鑹茬殑闀挎柟浣?/b>
 * 锛坽@code block.json} 閲?{@code 3.75,3.75,3.75 鈫?12.25,7.25,12.25} 閭ｄ釜 element锛変笂锛?
 * 鐙珛閮ㄥ垎妯″瀷 {@code bulb_glow} 姣斿畠寰€澶栬儉 0.1px 闃叉 z-fighting锛岀敤鍔犺壊娣峰悎鎸夎緣鍏夊己搴︽煋鑹层€?
 */
public class ResonanceLinkRenderer extends LinkBulbRenderer {

    /** 鎷嗗寘鑴夊啿鏃跺彂浜殑閭ｆ埅绾㈣壊闀挎柟浣擄紙姣旀柟鍧楁ā鍨嬮噷閭ｅ潡鐣ュぇ 0.1px锛?*/
    public static final PartialModel BULB_GLOW =
            PartialModel.of(ResourceLocation.parse(
                    "create_crystal_industry:block/resonance_link/bulb_glow"
            ));

    public ResonanceLinkRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(LinkWithBulbBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        renderBulbGlow(be, partialTicks, ms, buffer);
        if (be instanceof ResonanceLinkBlockEntity link)
            renderNetworkName(link, ms, buffer, light);
    }

    /** 悬浮名字牌的高度（格），以及缩放与可见距离，和 Create 的悬停名牌一致。 */
    private static final float NAME_TAG_HEIGHT = 0.75f;
    private static final float NAME_SCALE = 0.025f;
    private static final double NAME_VISIBLE_DISTANCE_SQ = 64 * 64;

    /** 准星注视链接站时，在其上方显示所属过滤网络的名称（恒定浅玫瑰石英色）。 */
    private void renderNetworkName(ResonanceLinkBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
        String name = be.getNetworkName();
        if (name.isEmpty() || be.isVirtual())
            return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;
        Vec3 labelPos = Vec3.atCenterOf(be.getBlockPos()).add(0, NAME_TAG_HEIGHT, 0);
        if (mc.player.distanceToSqr(labelPos) > NAME_VISIBLE_DISTANCE_SQ)
            return;
        if (!(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() == HitResult.Type.MISS
                || !hit.getBlockPos().equals(be.getBlockPos()))
            return;

        ms.pushPose();
        ms.translate(0.5, NAME_TAG_HEIGHT, 0.5);
        ms.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ms.scale(NAME_SCALE, -NAME_SCALE, NAME_SCALE);

        Matrix4f matrix = ms.last().pose();
        Font font = mc.font;
        Component label = Component.literal(name)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(RoseQuartzGradient.LIGHT)));
        float x = -font.width(label) / 2f;
        int background = (int) (mc.options.getBackgroundOpacity(0.25f) * 255.0f) << 24;
        font.drawInBatch(label, x, 0, 553648127, false, matrix, buffer, Font.DisplayMode.SEE_THROUGH, background, light);
        font.drawInBatch(label, x, 0, -1, false, matrix, buffer, Font.DisplayMode.NORMAL, 0, light);
        ms.popPose();
    }

    /** 鐓?Create 鐨勭伅娉¤緣鍏夋洸绾匡紙{@code LinkBulbRenderer}锛夛紝鍙槸鎶婂彂鍏変綋鎹㈡垚鏂瑰潡鑷繁鐨勭孩鑹查暱鏂逛綋銆?*/
    private void renderBulbGlow(LinkWithBulbBlockEntity be, float partialTicks, PoseStack ms,
                                MultiBufferSource buffer) {
        float glow = be.getGlow(partialTicks);
        if (glow < 0.125f)
            return;

        glow = (float) (1 - (2 * Math.pow(glow - 0.75f, 2)));
        glow = Mth.clamp(glow, -1, 1);
        int color = (int) (200 * glow);

        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof ResonanceLinkBlock))
            return;

        // 鍜?blockstates/resonance_link.json 鐨?x/y 鏃嬭浆瀵归綈锛氱粫鏂瑰潡涓績杞?
        int[] rot = modelRotation(state);
        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        ms.mulPose(new Quaternionf().rotateYXZ(-rot[1] * Mth.DEG_TO_RAD, -rot[0] * Mth.DEG_TO_RAD, 0));
        ms.translate(-0.5, -0.5, -0.5);

        CachedBuffers.partial(BULB_GLOW, state)
                .light(LightTexture.FULL_BRIGHT)
                .color(color, color, color, 255)
                .disableDiffuse()
                .renderInto(ms, buffer.getBuffer(RenderTypes.additive()));
        ms.popPose();
    }

    /** 褰撳墠鏂瑰潡鐘舵€佸湪 blockstate 閲岀殑妯″瀷鏃嬭浆锛坸, y锛夛紝瑙?{@code blockstates/resonance_link.json}銆?*/
    private static int[] modelRotation(BlockState state) {
        AttachFace face = state.getValue(ResonanceLinkBlock.FACE);
        Direction facing = state.getValue(ResonanceLinkBlock.FACING);

        if (face == AttachFace.WALL) {
            int y = switch (facing) {
                case NORTH -> 0;
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            return new int[] { 90, y };
        }

        int y = switch (facing) {
            case SOUTH -> 0;
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
        return new int[] { face == AttachFace.CEILING ? 180 : 0, y };
    }
}
