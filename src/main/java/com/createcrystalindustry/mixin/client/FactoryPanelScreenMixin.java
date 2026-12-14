package com.createcrystalindustry.mixin.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.createcrystalindustry.network.OpenGaugeProductsPayload;
import com.createcrystalindustry.network.ResetGaugeProductsPayload;
import com.createcrystalindustry.network.SyncGaugeArrangementPayload;
import com.simibubi.create.content.logistics.BigItemStack;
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
    private static final int TAB_MAIN_Y = 41;
    private static final int TAB_PRODUCT_Y = 69;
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
        FactoryPanelBehaviour behaviour =
                ((FactoryPanelScreenAccessor) this).yunxian$getFactoryPanelBehaviour();

        // 底栏的垃圾桶：Create 自己会把 reset 标志随配置包发出去，我们额外清掉第二界面的产物。
        if (button == 0 && behaviour != null && yunxian$insideDeleteButton(mouseX, mouseY)) {
            PacketDistributor.sendToServer(new ResetGaugeProductsPayload(behaviour.getPanelPosition()));
            return;
        }

        if (!yunxian$hovering(mouseX, mouseY, TAB_PRODUCT_Y))
            return;
        if (behaviour != null) {
            // 先把第一界面此刻显示的网格推给服务端，第二界面再取，切过去就是同一张图。
            PacketDistributor.sendToServer(new SyncGaugeArrangementPayload(behaviour.getPanelPosition(),
                    yunxian$currentArrangement(), yunxian$currentCounts()));
            com.createcrystalindustry.client.factory.FactoryGaugeProductsScreen.rememberCursorForRestore();
            PacketDistributor.sendToServer(new OpenGaugeProductsPayload(behaviour.getPanelPosition()));
        }
        cir.setReturnValue(true);
    }

    /** 底栏垃圾桶：窗口 200×160，垃圾桶在 (sizeX-55, sizeY-25)，18×18。 */
    private boolean yunxian$insideDeleteButton(double mouseX, double mouseY) {
        AbstractSimiScreenAccessor screen = (AbstractSimiScreenAccessor) this;
        int x = screen.yunxian$getGuiLeft() + 145;
        int y = screen.yunxian$getGuiTop() + 135;
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    /** 第一界面当前显示的那张 3×3 网格（动力合成原料或已打包的原料），按槽位顺序共 9 格。
     *  物品一律按 1 送，数量另走 {@link #yunxian$currentCounts()}（连接数量可能远大于 99，
     *  塞进 ItemStack 会让面板存盘报 {@code Value must be within range [1;99]}）。 */
    private List<ItemStack> yunxian$currentArrangement() {
        List<BigItemStack> source = yunxian$currentSource();
        List<ItemStack> arrangement = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            BigItemStack stack = source != null && i < source.size() ? source.get(i) : null;
            if (stack == null || stack.stack == null || stack.stack.isEmpty())
                arrangement.add(ItemStack.EMPTY);
            else
                arrangement.add(stack.stack.copyWithCount(1));
        }
        return arrangement;
    }

    /** 第一界面真正画出来的数量：动力合成是 1（此时不画数量），已打包的原料是连接配置的数量。 */
    private List<Integer> yunxian$currentCounts() {
        List<BigItemStack> source = yunxian$currentSource();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            BigItemStack stack = source != null && i < source.size() ? source.get(i) : null;
            if (stack == null || stack.stack == null || stack.stack.isEmpty())
                counts.add(1);
            else
                counts.add(yunxian$craftingActive() ? 1 : Math.max(1, stack.count));
        }
        return counts;
    }

    /** 名字不能与 {@link FactoryPanelScreenAccessor#yunxian$isCraftingActive()} 相同：同名会让接入器的
     *  实现被 mixin 里这个辅助方法顶掉（Mixin 报 method overwrite conflict 后跳过接入器方法，运行时抛
     *  AbstractMethodError，第二界面直接打不开）。 */
    private boolean yunxian$craftingActive() {
        return ((FactoryPanelScreenAccessor) this).yunxian$isCraftingActive();
    }

    private List<BigItemStack> yunxian$currentSource() {
        FactoryPanelScreenAccessor screen = (FactoryPanelScreenAccessor) this;
        return yunxian$craftingActive() ? screen.yunxian$getCraftingIngredients() : screen.yunxian$getInputConfig();
    }
}
