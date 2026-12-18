package com.createcrystalindustry.client.factory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.createcrystalindustry.network.OpenGaugeProductsPayload;
import com.createcrystalindustry.network.SyncGaugeArrangementPayload;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

/**
 * 工厂仪表第二页面在各类仪表（Create 普通仪表、流体包裹的流体仪表、机巧新生的气体仪表）之间的
 * 共用界面逻辑：竖 tab 的绘制、点击判定、打开第二页面，以及流体/气体贴图的切换。
 *
 * <p>
 * 流体包裹与机巧新生都不作为编译期依赖引入，所以「是不是气体仪表」以及跨 mod 屏幕字段的
 * 读取都走类名字符串与反射。
 * </p>
 */
public final class GaugeProductsUi {

    public static final int TAB_OFFSET_X = 186;
    public static final int TAB_MAIN_Y = 41;
    public static final int TAB_PRODUCT_Y = 69;
    public static final int TAB_WIDTH = 20;
    public static final int TAB_HEIGHT = 26;
    private static final int TAB_TEXTURE_SIZE = 26;

    private static final String FL_PANEL_CLASS = "com.yision.fluidlogistics.content.logistics.factoryGauge.ResourceFactoryPanelBehaviour";
    private static final String CCB_GAS_BEHAVIOUR_CLASS = "net.ty.createcraftedbeginning.content.airtights.gasfactorygauge.GasFactoryGaugeBehaviour";
    private static final String CCB_GAS_GAUGE_ID = "createcraftedbeginning:gas_factory_gauge";

    private static final Style FLUID_STYLE = new Style(false);
    private static final Style GAS_STYLE = new Style(true);

    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();

    private GaugeProductsUi() {
    }

    public static Style styleFor(boolean gas) {
        return gas ? GAS_STYLE : FLUID_STYLE;
    }

    public static Style styleFor(FactoryPanelBehaviour behaviour) {
        return styleFor(isGasGauge(behaviour));
    }

    /** 机巧新生的气体仪表（它自己的行为类）；装了流体包裹时它使用流体包裹的仪表类 + 气体 gaugeTypeId。 */
    public static boolean isGasGauge(FactoryPanelBehaviour behaviour) {
        if (behaviour == null)
            return false;
        String name = behaviour.getClass().getName();
        if (CCB_GAS_BEHAVIOUR_CLASS.equals(name))
            return true;
        if (FL_PANEL_CLASS.equals(name)) {
            Object type = gaugeTypeId(behaviour);
            return type != null && CCB_GAS_GAUGE_ID.equals(type.toString());
        }
        return false;
    }

    /**
     * 仅 fluidlogistics 的流体仪表：必须是其仪表行为类、不是气体仪表，
     * 且 gaugeTypeId 的路径部分包含 fluid、排除 item/gas。
     */
    public static boolean isFluidGauge(FactoryPanelBehaviour behaviour) {
        if (behaviour == null)
            return false;
        if (!FL_PANEL_CLASS.equals(behaviour.getClass().getName()))
            return false;
        if (isGasGauge(behaviour))
            return false;

        Object type = gaugeTypeId(behaviour);
        if (type == null)
            return false;

        String id = type.toString().toLowerCase();
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return path.contains("fluid") && !path.contains("item") && !path.contains("gas");
    }

    private static Object gaugeTypeId(FactoryPanelBehaviour behaviour) {
        Object type = invokeNoArg(behaviour, "gaugeTypeId");
        if (type == null)
            type = readField(behaviour, "gaugeTypeId");
        return type;
    }

    public static void renderTabs(GuiGraphics graphics, int guiLeft, int guiTop, boolean gas, int mouseX, int mouseY,
            Font font) {
        Style style = styleFor(gas);
        int x = guiLeft + TAB_OFFSET_X;

        int mainY = guiTop + TAB_MAIN_Y;
        graphics.blit(style.tabSelected, x, mainY, 0, 0, TAB_WIDTH, TAB_HEIGHT, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE);
        graphics.blit(style.mainIcon, x, mainY, 0, 0, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE,
                TAB_TEXTURE_SIZE);

        int productY = guiTop + TAB_PRODUCT_Y;
        graphics.blit(style.tab, x, productY, 0, 0, TAB_WIDTH, TAB_HEIGHT, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE);
        graphics.blit(style.productIcon, x, productY, 0, 0, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE, TAB_TEXTURE_SIZE,
                TAB_TEXTURE_SIZE);

        if (isOverMainTab(mouseX, mouseY, guiLeft, guiTop))
            graphics.renderTooltip(font, Component.translatable(FactoryGaugeProductsMenu.mainTitleKey()), mouseX,
                    mouseY);
        else if (isOverProductTab(mouseX, mouseY, guiLeft, guiTop))
            graphics.renderTooltip(font, Component.translatable(FactoryGaugeProductsMenu.titleKey()), mouseX, mouseY);
    }

    public static boolean isOverMainTab(double mouseX, double mouseY, int guiLeft, int guiTop) {
        int x = guiLeft + TAB_OFFSET_X;
        int y = guiTop + TAB_MAIN_Y;
        return mouseX >= x && mouseX < x + TAB_WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT;
    }

    public static boolean isOverProductTab(double mouseX, double mouseY, int guiLeft, int guiTop) {
        int x = guiLeft + TAB_OFFSET_X;
        int y = guiTop + TAB_PRODUCT_Y;
        return mouseX >= x && mouseX < x + TAB_WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT;
    }

    /** 从第二页面点上方 tab 回到第一页面：交给面板自己的 displayScreen，按仪表种类打开对应界面。 */
    public static void openMainScreen(FactoryPanelBehaviour behaviour) {
        Minecraft minecraft = Minecraft.getInstance();
        if (behaviour != null && minecraft != null && minecraft.player != null)
            behaviour.displayScreen(minecraft.player);
    }

    /** 把第一页面当前显示的 3×3 排列同步给服务端，再打开第二页面。 */
    public static void openProducts(FactoryPanelBehaviour behaviour, List<ItemStack> arrangement,
            List<Integer> counts) {
        if (behaviour == null)
            return;
        List<ItemStack> normalized = new ArrayList<>(9);
        List<Integer> normalizedCounts = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = arrangement != null && i < arrangement.size() ? arrangement.get(i) : null;
            if (stack == null || stack.isEmpty()) {
                normalized.add(ItemStack.EMPTY);
                normalizedCounts.add(1);
                continue;
            }
            normalized.add(stack.copyWithCount(1));
            int count = counts != null && i < counts.size() && counts.get(i) != null ? counts.get(i) : 1;
            normalizedCounts.add(Math.max(1, count));
        }
        PacketDistributor.sendToServer(
                new SyncGaugeArrangementPayload(behaviour.getPanelPosition(), normalized, normalizedCounts));
        FactoryGaugeProductsScreen.rememberCursorForRestore();
        PacketDistributor.sendToServer(new OpenGaugeProductsPayload(behaviour.getPanelPosition()));
    }

    /** 流体包裹的状态列表与机巧新生的输入连接列表都是 Create 的 {@link BigItemStack}，统一转换。 */
    public static void openProductsFromBigStacks(FactoryPanelBehaviour behaviour, List<BigItemStack> source) {
        List<ItemStack> arrangement = new ArrayList<>(9);
        List<Integer> counts = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            BigItemStack big = source != null && i < source.size() ? source.get(i) : null;
            ItemStack stack = big == null || big.stack == null ? ItemStack.EMPTY : big.stack;
            if (stack.isEmpty()) {
                arrangement.add(ItemStack.EMPTY);
                counts.add(1);
            } else {
                arrangement.add(stack.copyWithCount(1));
                counts.add(Math.max(1, big.count));
            }
        }
        openProducts(behaviour, arrangement, counts);
    }

    public static Object readField(Object target, String name) {
        if (target == null)
            return null;
        Class<?> type = target.getClass();
        Field field = FIELDS.computeIfAbsent(type.getName() + "#" + name, key -> {
            try {
                Field found = type.getDeclaredField(name);
                found.setAccessible(true);
                return found;
            } catch (Throwable ignored) {
                return null;
            }
        });
        if (field == null)
            return null;
        try {
            return field.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Object invokeNoArg(Object target, String name) {
        if (target == null)
            return null;
        Class<?> type = target.getClass();
        String key = type.getName() + "#" + name;
        Method method = METHODS.computeIfAbsent(key, k -> {
            try {
                Method found = type.getMethod(name);
                found.setAccessible(true);
                return found;
            } catch (Throwable ignored) {
                return null;
            }
        });
        if (method == null)
            return null;
        try {
            return method.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 两套贴图：流体仪表沿用 Create 风格的暖色套，气体仪表用机巧新生色调的配套贴图。 */
    public static final class Style {
        public final ResourceLocation container;
        public final ResourceLocation tab;
        public final ResourceLocation tabSelected;
        public final ResourceLocation mainIcon;
        public final ResourceLocation productIcon;
        public final ResourceLocation excludedOverlay;

        private Style(boolean gas) {
            String set = gas ? "gas_factory_gauge_product" : "factory_gauge_product";
            this.container = resource("textures/gui/container/" + set + ".png");
            this.tab = resource("textures/gui/sprites/container/" + set + "/tab.png");
            this.tabSelected = resource("textures/gui/sprites/container/" + set + "/tab_selected.png");
            this.mainIcon = resource("textures/gui/sprites/container/" + set + "/main.png");
            this.productIcon = resource("textures/gui/sprites/container/" + set + "/product.png");
            this.excludedOverlay = resource("textures/gui/sprites/container/" + set + "/factory_gauge_product.png");
        }

        private static ResourceLocation resource(String path) {
            return ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, path);
        }
    }
}
