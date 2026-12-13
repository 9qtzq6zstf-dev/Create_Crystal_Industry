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
import com.minecart.yunxian.network.OpenGaugeProductsPayload;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;

/**
 * 工厂仪表第一界面右上角的竖 tab：点击切到第二界面（产物配置页）。
 *
 * <p>tab 画在窗口右侧外沿，位置与第二界面的 tab 对齐（见
 * {@code FactoryGaugeProductsScreen}）。</p>
 */
@Mixin(FactoryPanelScreen.class)
public abstract class FactoryPanelScreenMixin {

    private static final ResourceLocation YUNXIAN_TAB =
            ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "textures/gui/sprites/container/factory_gauge_product/tab.png");
    private static final ResourceLocation YUNXIAN_TAB_SELECTED = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/tab_selected.png");
    private static final ResourceLocation YUNXIAN_MAIN_ICON = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/main.png");
    private static final int TAB_SIZE = 26;
    private static final int TAB_OFFSET_X = 180;
    private static final int TAB_OFFSET_Y = 67;

    private int yunxian$tabX() {
        AbstractSimiScreenAccessor self = (AbstractSimiScreenAccessor) this;
        return self.yunxian$getGuiLeft() + TAB_OFFSET_X;
    }

    private int yunxian$tabY() {
        AbstractSimiScreenAccessor self = (AbstractSimiScreenAccessor) this;
        return self.yunxian$getGuiTop() + TAB_OFFSET_Y;
    }

    @Inject(method = "renderWindow", at = @At("TAIL"))
    private void yunxian$renderTab(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks,
                                   CallbackInfo ci) {
        int x = yunxian$tabX();
        int y = yunxian$tabY();
        graphics.blit(YUNXIAN_TAB, x, y, 0, 0, TAB_SIZE, TAB_SIZE);
        graphics.blit(YUNXIAN_MAIN_ICON, x, y, 0, 0, TAB_SIZE, TAB_SIZE);
        if (mouseX >= x && mouseX < x + TAB_SIZE && mouseY >= y && mouseY < y + TAB_SIZE)
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable("create_crystal_industry.gui.factory_gauge_products.tab"), mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void yunxian$clickTab(double mouseX, double mouseY, int button,
                                  CallbackInfoReturnable<Boolean> cir) {
        int x = yunxian$tabX();
        int y = yunxian$tabY();
        if (mouseX < x || mouseX >= x + TAB_SIZE || mouseY < y || mouseY >= y + TAB_SIZE)
            return;
        FactoryPanelBehaviour behaviour =
                ((FactoryPanelScreenAccessor) this).yunxian$getFactoryPanelBehaviour();
        if (behaviour != null)
            PacketDistributor.sendToServer(new OpenGaugeProductsPayload(behaviour.getPanelPosition()));
        cir.setReturnValue(true);
    }
}
