package com.createcrystalindustry.client.factory;

import java.lang.reflect.Method;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * 流体仪表界面右下角「仪表方块上方的流体预览」：直接借用 fluidlogistics 自带的资源预览渲染
 * （{@code PackageResourceClient.tryRenderFactoryPanelPreview}），它会把流体 key 交给
 * {@code GuiFluidBlockRenderer} 当作方块做 3D 渲染，而不是画 2D 代理物品贴图。
 *
 * <p>
 * 软兼容：fluidlogistics 未安装时反射解析失败，返回 {@code false}，调用方回退到普通物品渲染。
 * </p>
 */
final class FluidGaugePreview {

    private static final String API_CLASS = "com.yision.fluidlogistics.api.packager.client.PackageResourceClient";
    private static final String RENDER_METHOD = "tryRenderFactoryPanelPreview";

    private static boolean resolved;
    private static Method renderMethod;

    private FluidGaugePreview() {
    }

    /** @return true 表示已由 fluidlogistics 渲染（不要再画 2D 物品） */
    static boolean tryRender(GuiGraphics graphics, ItemStack key, int x, int y) {
        Method method = resolve();
        if (method == null)
            return false;
        try {
            return Boolean.TRUE.equals(method.invoke(null, graphics, key, x, y));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Method resolve() {
        if (resolved)
            return renderMethod;
        resolved = true;
        try {
            Class<?> api = Class.forName(API_CLASS);
            renderMethod = api.getMethod(RENDER_METHOD, GuiGraphics.class, ItemStack.class, int.class, int.class);
        } catch (Throwable ignored) {
            renderMethod = null;
        }
        return renderMethod;
    }
}
