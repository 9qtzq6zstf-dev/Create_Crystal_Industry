package com.createcrystalindustry.client.nightvision;

import com.createcrystalindustry.attachment.EchoAttachments;
import com.createcrystalindustry.util.NightVisionWearHelper;
import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.client.ModKeybinds;
import com.createcrystalindustry.network.NightVisionTogglePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 护目镜的夜视开与关。
 * <p>
 * 护目镜的夜视是<b>客户端</b>给自己续的一份原版夜视效果（客户端加的效果不会回传服务端，
 * 只影响本地渲染）。关键难点是「取下护目镜时，只能收回我们自己加的那份」——
 * 玩家身上可能已经有药水、指令或其它模组给的夜视，那些一份都不能动。
 * <p>
 * 因此所有权<b>不能靠效果的时长/等级去猜</b>：1.21.1 里无限时长的效果
 * {@code duration == -1}（{@link MobEffectInstance#INFINITE_DURATION}），
 * 任何 {@code duration <= N} 的判定都会把无限夜视一起算进来；
 * 而 {@code /effect give ... true} 造出的「不显示粒子」夜视，时长、等级、ambient
 * 也与我们自己那份完全相同。这里改成记「这份是不是我们建的」，
 * 时长等参数只当兜底指纹用（见 {@link #isOwnEffect}）。
 */
@EventBusSubscriber(modid = Yunxian.MODID, value = Dist.CLIENT)
public final class NightVisionToggle {
    private NightVisionToggle() {}

    /** 护目镜自己那份夜视的刷新时长（每 tick 刷一次，所以取下时不需要等它自然结束）。 */
    private static final int OWN_EFFECT_DURATION = 210;

    /** 本客户端当前玩家：换玩家（重生、换世界）后所有权记录作废。 */
    private static Player effectOwner;

    /** 当前这份夜视是不是护目镜自己加上去的。 */
    private static boolean ownsEffect;

    /** 任意玩家（本地已知实体）的夜视状态 —— 读取同步后的 attachment */
    public static boolean isEnabled(Player player) {
        return player != null && player.getData(EchoAttachments.NIGHT_VISION);
    }

    /** 本地玩家的夜视状态（兼容旧的无参调用，如遮罩/着色器） */
    public static boolean isEnabled() {
        Player player = Minecraft.getInstance().player;
        return player != null && player.getData(EchoAttachments.NIGHT_VISION);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            effectOwner = null;
            ownsEffect = false;
            return;
        }

        while (ModKeybinds.TOGGLE_NIGHT_VISION.consumeClick()) {
            boolean wearing = NightVisionWearHelper.isWearingGoggles(player);
            if (!wearing) {
                player.displayClientMessage(
                        Component.translatable("message." + Yunxian.MODID + ".goggles_not_worn"), true);
                continue;
            }
            // 真正的翻转在服务端，改完自动同步回来；这里只发请求 + 乐观提示
            PacketDistributor.sendToServer(new NightVisionTogglePayload());
            boolean newState = !isEnabled(player);
            player.displayClientMessage(
                    Component.translatable(newState
                            ? "message." + Yunxian.MODID + ".night_vision.on"
                            : "message." + Yunxian.MODID + ".night_vision.off"),
                    true);
        }

        boolean enabled = isEnabled(player);
        boolean wearing = NightVisionWearHelper.isWearingGoggles(player);
        if (wearing && enabled) {
            applyOwnNightVision(player);
            if (player.hasEffect(MobEffects.DARKNESS)) {
                player.removeEffect(MobEffects.DARKNESS);
            }
        } else {
            dropOwnNightVision(player);
        }
    }

    /**
     * 保证自己那份夜视在续时，但只在「玩家身上没有夜视」或「现有的这份本来就是我们的」时动手。
     */
    private static void applyOwnNightVision(Player player) {
        trackPlayer(player);

        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null) {
            // 玩家身上没有任何夜视：由我们建立这一份，并记下所有权
            // （addEffect 返回 false 表示这次没能加上，那就不能认领）
            ownsEffect = player.addEffect(newOwnEffect());
            return;
        }
        if (!ownsEffect) {
            // 玩家本来就有别的夜视（药水 / 指令 / 其它模组）：原样保留，不续时。
            // 这里绝不能调 addEffect —— 合并会把那份实例的显示标志改成我们的（图标与粒子消失），
            // 之后也就再也分不清哪一份是我们的了
            return;
        }
        if (!isOwnEffect(current)) {
            // 期间被外部效果并入了（变长、变成无限、变成可见……）：这份已经不属于我们，交还控制权
            ownsEffect = false;
            return;
        }
        player.addEffect(newOwnEffect());
    }

    /**
     * 收回自己那份夜视；不属于我们的一律不删。
     */
    private static void dropOwnNightVision(Player player) {
        trackPlayer(player);
        if (!ownsEffect) {
            return;
        }
        ownsEffect = false;

        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || !isOwnEffect(current)) {
            // 已经自然消失，或者已经变成别人的（比如指令刚给了无限夜视）
            return;
        }
        player.removeEffect(MobEffects.NIGHT_VISION);
    }

    private static void trackPlayer(Player player) {
        if (effectOwner != player) {
            // 换玩家后旧的记录不能沿用，否则会把别人身上的夜视当成自己的
            effectOwner = player;
            ownsEffect = false;
        }
    }

    private static MobEffectInstance newOwnEffect() {
        return new MobEffectInstance(MobEffects.NIGHT_VISION, OWN_EFFECT_DURATION, 0, false, false, true);
    }

    /**
     * 这份实例还是不是我们加的那份。
     * <p>
     * {@link MobEffectInstance#update} 会把外部效果并入同一个实例（原地改时长/等级/标志），
     * 服务端同步效果时则是整份替换，两种情况都得能认出来，所以除了「我们建的」这一事实，
     * 还要核对这些参数：
     * <ul>
     *   <li>{@link MobEffectInstance#endsWithin}：有限时长且不超过我们续时用的时长。
     *       <b>无限时长是 -1，只能靠它排除</b>，不能写成 {@code duration <= 210}；</li>
     *   <li>{@code showIcon}：我们这份是「不显示粒子但显示图标」，而指令的
     *       {@code /effect give ... true} 是 visible=false、showIcon=false，靠这一位区分；</li>
     *   <li>等级与 ambient 也都是我们自己设定的值。</li>
     * </ul>
     * 任何一项不符就放弃所有权，宁可让它留到自然结束，也不误删别人的夜视。
     */
    private static boolean isOwnEffect(MobEffectInstance effect) {
        return effect.endsWithin(OWN_EFFECT_DURATION)
                && effect.getAmplifier() == 0
                && !effect.isAmbient()
                && !effect.isVisible()
                && effect.showIcon();
    }
}
