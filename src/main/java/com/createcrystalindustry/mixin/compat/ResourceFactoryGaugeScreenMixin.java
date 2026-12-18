package com.createcrystalindustry.mixin.compat;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.client.factory.GaugeProductsUi;
import com.createcrystalindustry.mixin.client.AbstractSimiScreenAccessor;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 流体包裹的流体仪表第一页面：右侧补上与 Create 仪表一致的两条竖 tab（上=配方设置，下=产物配置），
 * 点下面那条把当前 3×3 输入同步给服务端并打开 {@code FactoryGaugeProductsScreen}。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.factoryGauge.client.ResourceFactoryGaugeScreen", remap = false)
public abstract class ResourceFactoryGaugeScreenMixin {

    @Inject(method = "renderWindow(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("TAIL"))
    private void yunxian$renderTabs(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks,
            CallbackInfo ci) {
        AbstractSimiScreenAccessor screen = (AbstractSimiScreenAccessor) this;
        GaugeProductsUi.renderTabs(graphics, screen.yunxian$getGuiLeft(), screen.yunxian$getGuiTop(), false, mouseX,
                mouseY, Minecraft.getInstance().font);
    }

    @Inject(method = "mouseClicked(DDI)Z", at = @At("HEAD"), cancellable = true)
    private void yunxian$clickTabs(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        AbstractSimiScreenAccessor screen = (AbstractSimiScreenAccessor) this;
        int guiLeft = screen.yunxian$getGuiLeft();
        int guiTop = screen.yunxian$getGuiTop();
        boolean mainTab = GaugeProductsUi.isOverMainTab(mouseX, mouseY, guiLeft, guiTop);
        boolean productTab = GaugeProductsUi.isOverProductTab(mouseX, mouseY, guiLeft, guiTop);
        if (!mainTab && !productTab)
            return;

        if (productTab) {
            Object behaviour = GaugeProductsUi.readField(this, "behaviour");
            if (behaviour instanceof FactoryPanelBehaviour panel) {
                List<BigItemStack> source = new ArrayList<>();
                Object state = GaugeProductsUi.readField(this, "state");
                Object inputs = state == null ? null : GaugeProductsUi.invokeNoArg(state, "inputConfig");
                if (inputs instanceof List<?> list) {
                    for (Object input : list) {
                        if (input instanceof BigItemStack big)
                            source.add(big);
                    }
                }
                GaugeProductsUi.openProductsFromBigStacks(panel, source);
            }
        }
        cir.setReturnValue(true);
    }
}
