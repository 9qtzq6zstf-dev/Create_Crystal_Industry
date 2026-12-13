package com.minecart.yunxian.client.factory;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import com.minecart.yunxian.Yunxian;
import com.minecart.yunxian.menu.FactoryGaugeProductsMenu;
import com.minecart.yunxian.network.ResetGaugeProductsPayload;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;

/**
 * 工厂仪表第二界面：主产物 1 格 + 副产物 12 格，外加玩家背包（点击放入、右键清空，JEI 可拖拽）。
 *
 * <p>底栏两个勾选框与贴图对齐：左边是「清空所有配置」（等价 Create 的垃圾桶），右边是「确定」。
 * 右侧竖 tab 回到第一界面。</p>
 */
public class FactoryGaugeProductsScreen extends AbstractSimiContainerScreen<FactoryGaugeProductsMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/container/factory_gauge_product.png");
    private static final ResourceLocation TAB_SELECTED = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/tab_selected.png");
    private static final ResourceLocation TAB = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/tab.png");
    private static final ResourceLocation PRODUCT_ICON = ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
            "textures/gui/sprites/container/factory_gauge_product/product.png");

    public static final int PANEL_WIDTH = 240;
    public static final int PANEL_HEIGHT = 160;
    private static final int TAB_X = PANEL_WIDTH - 20;
    private static final int TAB_Y = 67;
    private static final int TAB_SIZE = 26;

    private final FactoryPanelBehaviour behaviour;
    private IconButton confirmButton;
    private IconButton deleteButton;

    public FactoryGaugeProductsScreen(FactoryGaugeProductsMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.behaviour = menu.contentHolder;
    }

    @Override
    protected void init() {
        setWindowSize(PANEL_WIDTH,
                PANEL_HEIGHT + AllGuiTextures.PLAYER_INVENTORY.getHeight() + 6);
        super.init();
        clearWidgets();

        int x = leftPos;
        int y = topPos;

        deleteButton = new IconButton(x + 177, y + 135, AllIcons.I_TRASH);
        deleteButton.withCallback(this::sendReset);
        confirmButton = new IconButton(x + 199, y + 135, AllIcons.I_CONFIRM);
        confirmButton.withCallback(() -> {
            if (minecraft != null && minecraft.player != null)
                minecraft.player.closeContainer();
        });
        addRenderableWidgets(deleteButton, confirmButton);
    }

    private void sendReset() {
        if (behaviour != null) {
            FactoryPanelBehaviour panel = behaviour;
            PacketDistributor.sendToServer(new ResetGaugeProductsPayload(panel.getPanelPosition()));
        }
        FactoryGaugeProductsMenu menu = getMenu();
        if (menu != null)
            menu.clearProducts();
        if (minecraft != null && minecraft.player != null)
            minecraft.player.closeContainer();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.blit(TEXTURE, x, y, 0, 0, PANEL_WIDTH, PANEL_HEIGHT);
        renderPlayerInventory(graphics, x + 39, y + 166);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);

        int tabX = leftPos + TAB_X;
        int tabY = topPos + TAB_Y;
        graphics.blit(TAB_SELECTED, tabX, tabY, 0, 0, TAB_SIZE, TAB_SIZE);
        graphics.blit(PRODUCT_ICON, tabX, tabY, 0, 0, TAB_SIZE, TAB_SIZE);

        if (mouseX >= tabX && mouseX < tabX + TAB_SIZE && mouseY >= tabY && mouseY < tabY + TAB_SIZE)
            graphics.renderTooltip(font, Component.translatable(FactoryGaugeProductsMenu.titleKey()), mouseX,
                    mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int tabX = leftPos + TAB_X;
        int tabY = topPos + TAB_Y;
        if (mouseX >= tabX && mouseX < tabX + TAB_SIZE && mouseY >= tabY && mouseY < tabY + TAB_SIZE) {
            if (behaviour != null && minecraft != null) {
                FactoryPanelBehaviour panel = behaviour;
                minecraft.setScreen(new FactoryPanelScreen(panel));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(keyCode, scanCode) && buttonVisible())
            return super.keyPressed(keyCode, scanCode, modifiers);
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private boolean buttonVisible() {
        return confirmButton != null && confirmButton.visible;
    }
}
