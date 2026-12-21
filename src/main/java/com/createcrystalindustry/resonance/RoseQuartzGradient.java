package com.createcrystalindustry.resonance;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * 玫瑰石英渐变色：包裹的「目标产物」悬浮提示、Ponder 里的渐变文字，以及共振链接站的护目镜信息
 * 共用这一份取色，保证三处用色与流动节奏一致。
 */
public final class RoseQuartzGradient {

    /** 浅玫瑰石英。 */
    public static final int LIGHT = 0xFFD6E1;
    /** 玫瑰石英主色，取自 polished_rose_quartz 贴图的平均色。 */
    public static final int MAIN = 0xE9A5B4;
    /** 深玫瑰石英。 */
    public static final int DEEP = 0xB97A91;

    /** 色带整体流动一圈的周期（毫秒）。 */
    public static final long FLOW_PERIOD_MS = 4000L;

    private RoseQuartzGradient() {}

    /**
     * 第 {@code index} 个字符（共 {@code length} 个）在给定时刻的玫瑰石英渐变色。
     */
    public static int colorAt(int index, int length, long millis) {
        double flow = (millis % FLOW_PERIOD_MS) / (double) FLOW_PERIOD_MS;
        double position = (double) index / Math.max(1, length);
        double wave = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * (position + flow));
        return quartz(wave);
    }

    /** 把整段文字逐字符染成会流动的玫瑰石英渐变色。 */
    public static MutableComponent gradient(String text, long millis) {
        MutableComponent line = Component.empty();
        int length = Math.max(1, text.length());
        for (int i = 0; i < text.length(); i++)
            line.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(colorAt(i, length, millis)))));
        return line;
    }

    /** wave 0 → 浅色，0.5 → 主色，1 → 深色。 */
    private static int quartz(double wave) {
        double clamped = Math.max(0.0, Math.min(1.0, wave));
        return clamped < 0.5
                ? lerp(LIGHT, MAIN, clamped * 2.0)
                : lerp(MAIN, DEEP, (clamped - 0.5) * 2.0);
    }

    private static int lerp(int from, int to, double t) {
        int r = (int) Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (r << 16) | (g << 8) | b;
    }
}
