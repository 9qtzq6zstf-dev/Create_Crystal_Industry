package com.createcrystalindustry.client.factory;

import net.minecraft.ChatFormatting;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import com.createcrystalindustry.factory.PanelProductConfig;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.createcrystalindustry.mixin.client.MouseHandlerAccessor;
import com.createcrystalindustry.network.RequestGaugeArrangementPayload;
import com.createcrystalindustry.network.ResetGaugeProductsPayload;
import com.createcrystalindustry.registry.ModBlocks;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.widget.IconButton;
import net.createmod.catnip.gui.element.GuiGameElement;

import org.lwjgl.glfw.GLFW;

/**
 * 工厂仪表第二界面：右侧 3×4 共 12 个副产物槽，外加玩家背包（点击放入、右键清空，JEI 可拖拽）。
 *
 * <p>
 * 箭头后面那个产物格不做成槽：它和第一界面一样只读显示仪表自己声明的产物
 * （{@code getFilter()}，数量用 {@code recipeOutput}），没有点击与 JEI 交互。
 * </p>
 *
 * <p>
 * 底栏两个按钮与贴图对齐：左边是「清空所有配置」（等价 Create 的垃圾桶），右边是「确定」。
 * 右侧竖排两条 tab：上面是配方设置（main），下面是产物配置（product），当前页对应的那条用
 * {@code tab_selected} 底图。
 * </p>
 */
public class FactoryGaugeProductsScreen extends AbstractSimiContainerScreen<FactoryGaugeProductsMenu> {

    private static final int EXCLUDED_OVERLAY_SIZE = 26;

    /** 背景贴图里面板本体从 (32,0) 开始，左侧 32px 是画师的对齐色块，必须裁掉。 */
    private static final int PANEL_U = 32;
    /** 面板本体宽 192，右边还有 8px 的底栏三角装饰，所以整窗取 200（与 Create 的仪表一致）。 */
    private static final int BODY_WIDTH = 192;
    public static final int PANEL_WIDTH = 200;
    public static final int PANEL_HEIGHT = 160;

    private static final int TAB_WIDTH = 20;
    private static final int TAB_HEIGHT = 26;
    private static final int TAB_X = BODY_WIDTH - 6;
    private static final int TAB_MAIN_Y = 41;
    private static final int TAB_PRODUCT_Y = 69;

    private static final int BUTTON_SIZE = 18;
    private static final int DELETE_X = 145;
    private static final int DELETE_Y = 135;
    private static final int CONFIRM_X = 167;
    private static final int CONFIRM_Y = 135;

    /**
     * 左侧 3×3 配方网格的内格起点（贴图格线 48/68/88/108 与 24/44/64/84，减面板原点的 32 得 16/36/56 与
     * 28/48/68）。
     */
    private static final int ARRANGEMENT_X = 17;
    private static final int ARRANGEMENT_Y = 28;
    private static final int ARRANGEMENT_STEP = 20;

    /**
     * 箭头后面那个产物格（贴图 (138,48) 的 16×16 内格；背景从 x=32 起裁，故窗口内是 106）。
     * 只读显示：内容与第一界面的产物同步。
     */
    private static final int MAIN_X = 106;
    private static final int MAIN_Y = 48;
    /** 新贴图在右侧 12 格上方加的那个 24×24 大格：内区 (161,20)–(184,43)，16×16 物品居中。 */
    private static final int BIG_PRODUCT_BOX_X = 161;
    private static final int BIG_PRODUCT_BOX_Y = 20;
    private static final int BIG_PRODUCT_BOX_SIZE = 24;
    private static final int BIG_PRODUCT_X = 165;
    private static final int BIG_PRODUCT_Y = 24;
    /** 左下角摆件格（贴图 18×18 外框在 (40,135)，内格 16×16 从贴图 (41,136) 起）。 */
    private static final int LINK_SLOT_X = 9;
    private static final int LINK_SLOT_Y = 136;

    // ==================== 流体仪表局部贴图模板 ====================
    /**
     * fluidlogistics 流体仪表 GUI 贴图（256x）
     * 路径：assets/fluidlogistics/textures/gui/fluid_factory_gauge/factory_gauge.png
     */
    private static final ResourceLocation FLUID_GAUGE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "fluidlogistics", "textures/gui/fluid_factory_gauge/factory_gauge.png");

    /**
     * 【位置调整模板】绘制起点相对窗口左上角 (leftPos, topPos) 的偏移：
     * - 改大 X：向右移；改小 X：向左移
     * - 改大 Y：向下移；改小 Y：向上移
     */
    private static final int FLUID_GAUGE_OFFSET_X = -15;
    private static final int FLUID_GAUGE_OFFSET_Y = 0;

    /**
     * 【裁切调整模板】源图中的裁切区域：从 (17, 0) 到 (238, 15)。
     * 注意 blit 的宽高为像素跨度：
     * - 左闭右开/上闭下开：宽 = 238 - 17 = 221，高 = 15 - 0 = 15
     * - 如需包含最右/最下边界像素：宽 = 222，高 = 16
     */
    private static final int FLUID_GAUGE_SRC_U = 17;
    private static final int FLUID_GAUGE_SRC_V = 0;
    private static final int FLUID_GAUGE_SRC_WIDTH = 238 - 17; // 221，如需包含边界改成 222
    private static final int FLUID_GAUGE_SRC_HEIGHT = 16; // 15，如需包含边界改成 16

    /** 【源图尺寸模板】贴图总宽高（当前为 256x256）；若原图高度不是 256 请同步修改 */
    private static final int FLUID_GAUGE_TEX_WIDTH = 256;
    private static final int FLUID_GAUGE_TEX_HEIGHT = 256;

    /**
     * 【缩放调整模板】如果 1:1 绘制尺寸不合适，可以修改缩放倍率（1.0F 为原尺寸）。
     * 例如缩小一半改成 0.5F，放大两倍改成 2.0F。
     */
    private static final float FLUID_GAUGE_SCALE_X = 1.0F;
    private static final float FLUID_GAUGE_SCALE_Y = 1.0F;
    // ===============================================================

    private final FactoryPanelBehaviour behaviour;
    /** 按仪表类型选贴图：流体仪表沿用暖色套，气体仪表（机巧新生）用配套的冷色套。 */
    private final GaugeProductsUi.Style style;
    private IconButton confirmButton;
    private IconButton deleteButton;

    /**
     * 打开第二界面时鼠标会被 MC 拽回屏幕中心（{@code MouseHandler#releaseMouse} 用旧的 xpos/ypos），
     * 这里记住点 tab 那一刻的物理像素坐标，{@code init()} 里再放回去。
     */
    private static double pendingCursorX;
    private static double pendingCursorY;
    private static boolean pendingCursorValid;

    /** 每 10 tick 向服务端要一次配方排列，保证第一界面那边改完切过来能立刻看到。 */
    private int arrangementTimer;

    /** 第一界面点产物 tab 时调用：记住鼠标位置，等第二界面 {@code init()} 时还原。 */
    public static void rememberCursorForRestore() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        pendingCursorX = mc.mouseHandler.xpos();
        pendingCursorY = mc.mouseHandler.ypos();
        pendingCursorValid = true;
    }

    public FactoryGaugeProductsScreen(FactoryGaugeProductsMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.behaviour = menu.contentHolder;
        this.style = GaugeProductsUi.styleFor(this.behaviour);
    }

    @Override
    protected void init() {
        setWindowSize(PANEL_WIDTH,
                PANEL_HEIGHT + AllGuiTextures.PLAYER_INVENTORY.getHeight() + 6);
        super.init();
        clearWidgets();

        int x = leftPos;
        int y = topPos;

        deleteButton = new IconButton(x + DELETE_X, y + DELETE_Y, AllIcons.I_TRASH);
        deleteButton.withCallback(this::sendReset);
        confirmButton = new IconButton(x + CONFIRM_X, y + CONFIRM_Y, AllIcons.I_CONFIRM);
        confirmButton.withCallback(() -> {
            if (minecraft != null && minecraft.player != null)
                minecraft.player.closeContainer();
        });
        addRenderableWidgets(deleteButton, confirmButton);

        restoreCursor();
        arrangementTimer = 0;
        requestArrangement();
    }

    /** 把鼠标放回点 tab 的位置，并同步 {@code MouseHandler} 里的坐标。 */
    private void restoreCursor() {
        if (!pendingCursorValid || minecraft == null)
            return;
        pendingCursorValid = false;
        GLFW.glfwSetCursorPos(minecraft.getWindow().getWindow(), pendingCursorX, pendingCursorY);
        MouseHandlerAccessor handler = (MouseHandlerAccessor) minecraft.mouseHandler;
        handler.yunxian$setXPos(pendingCursorX);
        handler.yunxian$setYPos(pendingCursorY);
    }

    private void requestArrangement() {
        if (behaviour != null)
            PacketDistributor.sendToServer(new RequestGaugeArrangementPayload(behaviour.getPanelPosition()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (++arrangementTimer % 10 == 0)
            requestArrangement();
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
        graphics.blit(style.container, x, y, PANEL_U, 0, PANEL_WIDTH, PANEL_HEIGHT);

        // 流体仪表专属叠加贴图（在底图之后、背包与物品之前绘制）
        renderFluidGaugeBanner(graphics);

        renderPlayerInventory(graphics, x + 12, y + 166);
    }

    /**
     * 是否为 fluidlogistics 的流体仪表（排除普通工厂仪表和气体仪表）。
     */
    private boolean isFluidGauge() {
        return GaugeProductsUi.isFluidGauge(behaviour);
    }

    /**
     * 绘制 fluidlogistics 流体仪表局部贴图。
     * <p>
     * 位置与尺寸调整模板：
     * 1. 位置：修改 {@link #FLUID_GAUGE_OFFSET_X} / {@link #FLUID_GAUGE_OFFSET_Y}
     * 2. 裁切范围：修改 {@link #FLUID_GAUGE_SRC_U} / {@link #FLUID_GAUGE_SRC_V} / WIDTH /
     * HEIGHT
     * 3. 源图总尺寸：修改 {@link #FLUID_GAUGE_TEX_WIDTH} / {@link #FLUID_GAUGE_TEX_HEIGHT}
     * 4. 缩放：修改 {@link #FLUID_GAUGE_SCALE_X} / {@link #FLUID_GAUGE_SCALE_Y}
     */
    private void renderFluidGaugeBanner(GuiGraphics graphics) {
        if (!isFluidGauge())
            return;

        int drawX = leftPos + FLUID_GAUGE_OFFSET_X;
        int drawY = topPos + FLUID_GAUGE_OFFSET_Y;

        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(drawX, drawY, 0);
        pose.scale(FLUID_GAUGE_SCALE_X, FLUID_GAUGE_SCALE_Y, 1.0F);
        graphics.blit(
                FLUID_GAUGE_TEXTURE,
                0, 0,
                FLUID_GAUGE_SRC_U, FLUID_GAUGE_SRC_V,
                FLUID_GAUGE_SRC_WIDTH, FLUID_GAUGE_SRC_HEIGHT,
                FLUID_GAUGE_TEX_WIDTH, FLUID_GAUGE_TEX_HEIGHT);
        pose.popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);

        // 顶部标题：位置与颜色对齐 Create 仪表（x + 97 居中、y + 4、0x3D3C48）
        Component pageTitle = Component.translatable(FactoryGaugeProductsMenu.titleKey());
        graphics.drawString(font, pageTitle, leftPos + 97 - font.width(pageTitle) / 2, topPos + 4, 0x3D3C48, false);

        // 3x3 只读显示仪表当前的配方原料排列（同 Create 配方页的网格内容）
        renderGaugeArrangement(graphics);

        // 箭头后的产物格与大格：都只读，跟第一界面同步显示仪表自己声明的产物
        renderMainProduct(graphics, MAIN_X, MAIN_Y, true);
        renderMainProduct(graphics, BIG_PRODUCT_X, BIG_PRODUCT_Y, false);

        // 不计入产物信息时：把烘成 50% alpha 的大格贴图盖在物品上，做出「虚化」观感
        if (!isDeclaredProductIncluded())
            renderExcludedOverlay(graphics, leftPos + BIG_PRODUCT_BOX_X - 1, topPos + BIG_PRODUCT_BOX_Y - 1);

        // 右下角渲染工作元件模型（同 Create 的仪表界面）
        renderPanelModel(graphics);

        // 左下角摆件格：始终显示共振链接站（纯展示，不接收点击）
        graphics.renderItem(new ItemStack(ModBlocks.RESONANCE_LINK.get()), leftPos + LINK_SLOT_X,
                topPos + LINK_SLOT_Y);

        // 上面那条（配方设置）本页未选中，下面那条（产物配置）选中
        drawTab(graphics, TAB_MAIN_Y, false, style.mainIcon);
        drawTab(graphics, TAB_PRODUCT_Y, true, style.productIcon);

        if (isHoveringTab(mouseX, mouseY, TAB_MAIN_Y))
            graphics.renderTooltip(font, Component.translatable(FactoryGaugeProductsMenu.mainTitleKey()), mouseX,
                    mouseY);
        else if (isHoveringTab(mouseX, mouseY, TAB_PRODUCT_Y))
            graphics.renderTooltip(font, Component.translatable(FactoryGaugeProductsMenu.titleKey()), mouseX, mouseY);
        else if (isHovering(mouseX, mouseY, DELETE_X, DELETE_Y))
            graphics.renderTooltip(font,
                    Component.translatable("create_crystal_industry.gui.factory_gauge_products.reset_all"), mouseX,
                    mouseY);
        else if (isHovering(mouseX, mouseY, CONFIRM_X, CONFIRM_Y))
            graphics.renderTooltip(font,
                    Component.translatable("create_crystal_industry.gui.factory_gauge_products.save_and_close"),
                    mouseX, mouseY);
        else if (isHoveringArea(mouseX, mouseY, BIG_PRODUCT_BOX_X, BIG_PRODUCT_BOX_Y, BIG_PRODUCT_BOX_SIZE,
                BIG_PRODUCT_BOX_SIZE) && behaviour != null && behaviour.getFilter() != null
                && !behaviour.getFilter().isEmpty()) {
            ItemStack product = behaviour.getFilter();
            java.util.List<Component> lines = new java.util.ArrayList<>(Screen.getTooltipFromItem(minecraft, product));
            if (!isDeclaredProductIncluded())
                lines.add(Component
                        .translatable("create_crystal_industry.gui.factory_gauge_products.declared_excluded")
                        .withStyle(ChatFormatting.RED));
            graphics.renderTooltip(font, lines, product.getTooltipImage(), mouseX, mouseY);
        } else if (isHoveringArea(mouseX, mouseY, LINK_SLOT_X, LINK_SLOT_Y, 16, 16)) {
            // 摆件格走标准物品提示框：名称/描述照常显示，思索（按住 W）由 Ponder 的
            // ItemTooltipEvent 挂进同一份提示框，注册了该物品的思索后自动可用。
            ItemStack link = new ItemStack(ModBlocks.RESONANCE_LINK.get());
            graphics.renderTooltip(font, Screen.getTooltipFromItem(minecraft, link), link.getTooltipImage(),
                    mouseX, mouseY);
        }
    }

    private boolean isHoveringArea(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + width && mouseY >= topPos + y
                && mouseY < topPos + y + height;
    }

    private boolean isHovering(double mouseX, double mouseY, int x, int y) {
        return mouseX >= leftPos + x && mouseX < leftPos + x + BUTTON_SIZE && mouseY >= topPos + y
                && mouseY < topPos + y + BUTTON_SIZE;
    }

    /** 3x3 只读：优先画服务端推来的排列，其次退回客户端 behaviour 里的旧值。 */
    private void renderGaugeArrangement(GuiGraphics graphics) {
        java.util.List<ItemStack> arrangement = getMenu() == null ? null : getMenu().yunxian$getSyncedArrangement();
        java.util.List<Integer> counts = getMenu() == null ? null : getMenu().yunxian$getSyncedCounts();
        if (arrangement == null && behaviour != null)
            arrangement = behaviour.activeCraftingArrangement;
        if (arrangement == null)
            return;
        for (int i = 0; i < Math.min(9, arrangement.size()); i++) {
            ItemStack stack = arrangement.get(i);
            if (stack == null || stack.isEmpty())
                continue;
            int sx = leftPos + ARRANGEMENT_X + i % 3 * ARRANGEMENT_STEP;
            int sy = topPos + ARRANGEMENT_Y + i / 3 * ARRANGEMENT_STEP;
            graphics.renderItem(stack, sx, sy);
            int count = counts != null && i < counts.size() && counts.get(i) != null ? counts.get(i)
                    : stack.getCount();
            if (count > 1)
                graphics.renderItemDecorations(font, stack.copyWithCount(1), sx, sy, String.valueOf(count));
        }
    }

    /**
     * 虚化覆盖：贴图本身已带 50% alpha，所以带混合画；同时关掉深度测试，
     * 否则物品的深度会把覆盖层压在下面（普通 fill/贴图都过不了 LEQUAL）。
     */
    private void renderExcludedOverlay(GuiGraphics graphics, int x, int y) {
        graphics.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        graphics.blit(style.excludedOverlay, x, y, 0, 0, EXCLUDED_OVERLAY_SIZE, EXCLUDED_OVERLAY_SIZE,
                EXCLUDED_OVERLAY_SIZE, EXCLUDED_OVERLAY_SIZE);
        RenderSystem.enableDepthTest();
    }

    /** 箭头后的产物格与右侧上方的大格：只读显示 {@code getFilter()}。 */
    private void renderMainProduct(GuiGraphics graphics, int offsetX, int offsetY, boolean showCount) {
        if (behaviour == null)
            return;
        ItemStack product = behaviour.getFilter();
        if (product == null || product.isEmpty())
            return;
        int x = leftPos + offsetX;
        int y = topPos + offsetY;
        graphics.renderItem(product, x, y);
        if (showCount) {
            int count = Math.max(1, behaviour.recipeOutput);
            graphics.renderItemDecorations(font, product, x, y, String.valueOf(count));
        }
    }

    /** 大格里的声明产物当前是否计入产物信息（默认 false＝虚化，点一下才计入）。 */
    private boolean isDeclaredProductIncluded() {
        return !(behaviour instanceof PanelProductConfig config) || config.yunxian$isDeclaredProductIncluded();
    }

    /** 点大格：本地先翻状态让画面立刻变，再通知服务端落盘。 */
    private void toggleDeclaredProduct() {
        if (!(behaviour instanceof PanelProductConfig config) || minecraft == null)
            return;
        boolean included = !config.yunxian$isDeclaredProductIncluded();
        config.yunxian$setDeclaredProductIncluded(included);
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                new com.createcrystalindustry.network.SetGaugeDeclaredProductPayload(behaviour.getPanelPosition(),
                        included));
    }

    /** 右下角的工作元件模型 + 其上的过滤物，位置与 Create 的仪表界面一致（它先 translate 了 60）。 */
    private void renderPanelModel(GuiGraphics graphics) {
        if (behaviour == null)
            return;
        ItemStack model = gaugeModelStack();
        if (!model.isEmpty())
            GuiGameElement.of(model)
                    .scale(4.0)
                    .at(0, 0, -200f)
                    .render(graphics, leftPos + 195, topPos + 115);
        ItemStack filter = behaviour.getFilter();
        if (filter != null && !filter.isEmpty()) {
            // 流体 key 用 fluidlogistics 自带的预览渲染（当方块做 3D 流体渲染），失败再退回 2D 物品
            if (!FluidGaugePreview.tryRender(graphics, filter, leftPos + 214, topPos + 128))
                GuiGameElement.of(filter)
                        .scale(1.625)
                        .at(0, 0, 100f)
                        .render(graphics, leftPos + 214, topPos + 128);
        }
    }

    /**
     * 右下角陈列的仪表物品：流体/气体仪表显示各自模组的仪表物品（与它们自己的第一界面一致），
     * 普通工厂仪表仍显示原版仪表方块。软兼容：对应模组未安装时退回原版仪表方块。
     */
    private ItemStack gaugeModelStack() {
        if (isFluidGauge()) {
            ItemStack fluidGauge = gaugeItem("fluidlogistics", "fluid_factory_gauge");
            if (!fluidGauge.isEmpty())
                return fluidGauge;
        } else if (GaugeProductsUi.isGasGauge(behaviour)) {
            ItemStack gasGauge = gaugeItem("createcraftedbeginning", "gas_factory_gauge");
            if (!gasGauge.isEmpty())
                return gasGauge;
        }
        FactoryPanelBlockEntity panelBE = behaviour.panelBE();
        return panelBE == null ? ItemStack.EMPTY : new ItemStack(panelBE.getBlockState().getBlock());
    }

    private static ItemStack gaugeItem(String namespace, String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .map(ItemStack::new)
                .orElse(ItemStack.EMPTY);
    }

    private void drawTab(GuiGraphics graphics, int tabY, boolean selected, ResourceLocation icon) {
        int tabX = leftPos + TAB_X;
        int y = topPos + tabY;
        if (selected)
            graphics.blit(style.tabSelected, tabX, y, 0, 0, TAB_WIDTH, TAB_HEIGHT, 26, 26);
        else
            graphics.blit(style.tab, tabX, y, 0, 0, TAB_WIDTH, TAB_HEIGHT, 26, 26);
        // 图标画在同一张 26x26 画布上，图片本身留了内边距
        graphics.blit(icon, tabX, y, 0, 0, 26, 26, 26, 26);
    }

    private boolean isHoveringTab(double mouseX, double mouseY, int tabY) {
        int tabX = leftPos + TAB_X;
        return mouseX >= tabX && mouseX < tabX + TAB_WIDTH && mouseY >= topPos + tabY
                && mouseY < topPos + tabY + TAB_HEIGHT;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0
                && isHoveringArea(mouseX, mouseY, BIG_PRODUCT_BOX_X, BIG_PRODUCT_BOX_Y, BIG_PRODUCT_BOX_SIZE,
                        BIG_PRODUCT_BOX_SIZE)
                && behaviour != null && behaviour.getFilter() != null && !behaviour.getFilter().isEmpty()) {
            toggleDeclaredProduct();
            return true;
        }
        if (isHoveringTab(mouseX, mouseY, TAB_MAIN_Y)) {
            GaugeProductsUi.openMainScreen(behaviour);
            return true;
        }
        if (isHoveringTab(mouseX, mouseY, TAB_PRODUCT_Y))
            return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
