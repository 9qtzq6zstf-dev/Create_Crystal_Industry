package com.minecart.yunxian.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.minecart.yunxian.Yunxian;
import com.minecart.yunxian.menu.FactoryGaugeProductsMenu;
import com.minecart.yunxian.network.OpenGaugeProductsPayload;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;

/**
 * 工厂仪表第一界面右侧的竖 tab 条：上面一条是配方设置（当前页，选中），下面一条是产物配置，
 * 点击下面那条切到第二界面（{@code FactoryGaugeProductsScreen}）。
 *
 * <p>tab 画在窗口右缘之外，位置与第二界面的 tab 完全一致。</p>
 */
@Mixin(FactoryPanelScreen.class)
public abstract class FactoryPanelScreenMixin {

    private static final ResourceLocation YUNXIAN_TAB = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/tab.png");
    private static final ResourceLocation YUNXIAN_TAB_SELECTED = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/tab_selected.png");
    private static final ResourceLocation YUNXIAN_MAIN_ICON = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/main.png");
    private static final ResourceLocation YUNXIAN_PRODUCT_ICON = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/product.png");

    /** Create 的仪表窗口宽 200，但面板本体只占 0..192，右边 8px 是底部三角装饰。
     *  tab 贴图左侧画了 5px 的接口，要压在面板右缘上才连得上，所以起点是 192 - 5。 */
    private static final int TAB_OFFSET_X = 186;
    private static final int TAB_MAIN_Y = 40;
    private static final int TAB_PRODUCT_Y = 68;
    private static final int TAB_WIDTH = 20;
    private static final int TAB_HEIGHT = 26;

    private int yunxian$tabX() {
        return ((AbstractSimiScreenAccessor) this).yunxian$getGuiLeft() + TAB_OFFSET_X;
    }

    private int yunxian$tabY(int offsetY) {
        return ((AbstractSimiScreenAccessor) this).yunxian$getGuiTop() + offsetY;
    }

    private boolean yunxian$hovering(double mouseX, double mouseY, int offsetY) {
        int x = yunxian$tabX();
        int y = yunxian$tabY(offsetY);
        return mouseX >= x && mouseX < x + TAB_WIDTH && mouseY >= y && mouseY < y + TAB_HEIGHT;
    }

    @Inject(method = "renderWindow", at = @At("TAIL"))
    private void yunxian$renderTabs(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks,
                                    CallbackInfo ci) {
        int x = yunxian$tabX();

        // 配方设置：本页选中
        int mainY = yunxian$tabY(TAB_MAIN_Y);
        graphics.blit(YUNXIAN_TAB_SELECTED, x, mainY, 0, 0, TAB_WIDTH, TAB_HEIGHT, 26, 26);
        graphics.blit(YUNXIAN_MAIN_ICON, x, mainY, 0, 0, 26, 26, 26, 26);

        // 产物配置：未选中
        int productY = yunxian$tabY(TAB_PRODUCT_Y);
        graphics.blit(YUNXIAN_TAB, x, productY, 0, 0, TAB_WIDTH, TAB_HEIGHT, 26, 26);
        graphics.blit(YUNXIAN_PRODUCT_ICON, x, productY, 0, 0, 26, 26, 26, 26);

        if (yunxian$hovering(mouseX, mouseY, TAB_MAIN_Y))
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable(FactoryGaugeProductsMenu.mainTitleKey()), mouseX, mouseY);
        else if (yunxian$hovering(mouseX, mouseY, TAB_PRODUCT_Y))
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable(FactoryGaugeProductsMenu.titleKey()), mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void yunxian$clickTab(double mouseX, double mouseY, int button,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (!yunxian$hovering(mouseX, mouseY, TAB_PRODUCT_Y))
            return;
        FactoryPanelBehaviour behaviour =
                ((FactoryPanelScreenAccessor) this).yunxian$getFactoryPanelBehaviour();
        if (behaviour != null) {
            com.minecart.yunxian.client.factory.FactoryGaugeProductsScreen.rememberCursorForRestore();
            PacketDistributor.sendToServer(new OpenGaugeProductsPayload(behaviour.getPanelPosition()));
        }
        cir.setReturnValue(true);
    }
}
