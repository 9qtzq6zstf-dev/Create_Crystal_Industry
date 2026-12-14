package com.createcrystalindustry.menu;

import java.util.ArrayList;
import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.factory.PanelProductConfig;
import com.createcrystalindustry.registry.ModMenus;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.foundation.gui.menu.GhostItemMenu;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * 工厂仪表的第二界面：右侧 3×4 共 12 个副产物槽，外加玩家背包（用于点击放入物品）。
 *
 * <p>主产物不在这里：箭头后面那个产物格跟第一界面同步显示 {@code getFilter()}，只读、不占槽。
 * 槽位用 Create 的 {@link GhostItemMenu}：点击背包物品即写入、空手点击即清空，JEI 拖拽也由
 * Create 的 {@code GhostIngredientHandler} 自动支持（它只认索引 ≥36 的幽灵槽，本界面正好是
 * 36..47）。</p>
 */
@MethodsReturnNonnullByDefault
public class FactoryGaugeProductsMenu extends GhostItemMenu<FactoryPanelBehaviour> {

    public static final int PRODUCT_SLOTS = 12;

    /** 点了「重置所有设置」：关界面时即使幽灵槽里还有东西，也强制写成空。 */
    private boolean resetRequested;

    /** 服务端推过来的 3×3 配方排列（客户端只用它显示，不参与槽位）。 */
    private List<ItemStack> syncedArrangement;

    /** {@link #syncedArrangement} 每格的显示数量（与物品分开传，数量可能远大于 99）。 */
    private List<Integer> syncedCounts;

    /** 大格里的声明产物是否计入产物信息；由 {@link com.createcrystalindustry.network.GaugeArrangementPayload} 推来。 */
    private boolean syncedDeclaredProductIncluded = false;

    /** 副产物 3×4 网格左上角内格，间距 20（贴图 x=161 → 窗口内 129）。 */
    public static final int GRID_X = 129;
    public static final int GRID_Y = 48;
    public static final int GRID_STEP = 20;

    /** 玩家背包在窗口里的位置（窗口宽 200、面板高 160，背包贴图接在下方）。 */
    public static final int INVENTORY_X = 20;
    public static final int INVENTORY_Y = 184;

    public FactoryGaugeProductsMenu(MenuType<?> type, int id, Inventory inv, FactoryPanelBehaviour contentHolder) {
        super(type, id, inv, contentHolder);
    }

    public FactoryGaugeProductsMenu(MenuType<?> type, int id, Inventory inv, RegistryFriendlyByteBuf extraData) {
        super(type, id, inv, extraData);
    }

    /** 供 {@code IMenuTypeExtension.create} 使用：从额外数据里解出仪表位置。 */
    public FactoryGaugeProductsMenu(int id, Inventory inv, RegistryFriendlyByteBuf extraData) {
        this(ModMenus.FACTORY_GAUGE_PRODUCTS.get(), id, inv, extraData);
    }

    public static FactoryGaugeProductsMenu create(int id, Inventory inv, FactoryPanelBehaviour behaviour) {
        return new FactoryGaugeProductsMenu(ModMenus.FACTORY_GAUGE_PRODUCTS.get(), id, inv, behaviour);
    }

    @Override
    protected ItemStackHandler createGhostInventory() {
        return new ItemStackHandler(PRODUCT_SLOTS);
    }

    @Override
    protected boolean allowRepeats() {
        return true;
    }

    @Override
    protected void initAndReadInventory(FactoryPanelBehaviour contentHolder) {
        super.initAndReadInventory(contentHolder);
        if (contentHolder instanceof PanelProductConfig config) {
            List<ItemStack> products = config.yunxian$getProducts();
            for (int i = 0; i < Math.min(PRODUCT_SLOTS, products.size()); i++)
                ghostInventory.setStackInSlot(i, products.get(i).copy());
        }
    }

    @Override
    protected void addSlots() {
        addPlayerSlots(INVENTORY_X, INVENTORY_Y);
        // 按「每排从左往右、再下一排」编号：一排 3 个，槽位 0..2 是第一排、3..5 第二排，依此类推。
        // 产物信息写进包裹时按同样的顺序排列。
        for (int i = 0; i < PRODUCT_SLOTS; i++)
            addSlot(new SlotItemHandler(ghostInventory, i,
                    GRID_X + i % 3 * GRID_STEP, GRID_Y + i / 3 * GRID_STEP));
    }

    @Override
    protected void saveData(FactoryPanelBehaviour contentHolder) {
        if (!(contentHolder instanceof PanelProductConfig config))
            return;

        if (resetRequested) {
            config.yunxian$setProducts(List.of());
        } else {
            List<ItemStack> products = new ArrayList<>();
            for (int i = 0; i < PRODUCT_SLOTS; i++) {
                ItemStack stack = ghostInventory.getStackInSlot(i);
                if (!stack.isEmpty())
                    products.add(stack.copyWithCount(1));
            }
            config.yunxian$setProducts(products);
        }

        if (contentHolder.blockEntity instanceof FactoryPanelBlockEntity panelBlockEntity
                && panelBlockEntity.getLevel() != null && !panelBlockEntity.getLevel().isClientSide) {
            panelBlockEntity.redraw = true;
            panelBlockEntity.notifyUpdate();
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected FactoryPanelBehaviour createOnClient(RegistryFriendlyByteBuf extraData) {
        FactoryPanelPosition position = FactoryPanelPosition.STREAM_CODEC.decode(extraData);
        return FactoryPanelBehaviour.at(Minecraft.getInstance().level, position);
    }

    /** 客户端：服务端推来的配方排列，{@code null} 表示还没收到。 */
    public List<ItemStack> yunxian$getSyncedArrangement() {
        return syncedArrangement;
    }

    public List<Integer> yunxian$getSyncedCounts() {
        return syncedCounts;
    }

    public void yunxian$setSyncedArrangement(List<ItemStack> arrangement, List<Integer> counts,
            boolean declaredProductIncluded) {
        this.syncedArrangement = arrangement;
        this.syncedCounts = counts;
        this.syncedDeclaredProductIncluded = declaredProductIncluded;
    }

    /** 大格里的声明产物是否计入产物信息（服务端推来的值，默认 true）。 */
    public boolean yunxian$isSyncedDeclaredProductIncluded() {
        return syncedDeclaredProductIncluded;
    }

    public void clearProducts() {
        resetRequested = true;
        for (int i = 0; i < PRODUCT_SLOTS; i++)
            ghostInventory.setStackInSlot(i, ItemStack.EMPTY);
    }

    /** 整批替换 12 格：先清空，再按顺序填（JEI「+」按钮、以及服务端同步都走这里）。 */
    public void applyProducts(List<ItemStack> products) {
        resetRequested = false;
        List<ItemStack> cleaned = sanitizeProducts(products);
        for (int i = 0; i < PRODUCT_SLOTS; i++)
            ghostInventory.setStackInSlot(i, i < cleaned.size() ? cleaned.get(i).copy() : ItemStack.EMPTY);
    }

    /** 只保留非空物品、数量压到 1、最多 12 个。 */
    public static List<ItemStack> sanitizeProducts(List<ItemStack> products) {
        List<ItemStack> cleaned = new ArrayList<>();
        for (ItemStack stack : products) {
            if (cleaned.size() >= PRODUCT_SLOTS)
                break;
            if (stack == null || stack.isEmpty())
                continue;
            cleaned.add(stack.copyWithCount(1));
        }
        return cleaned;
    }

    public static String titleKey() {
        return "create_crystal_industry.gui.factory_gauge_products.title";
    }

    /** 第一界面（配方设置）tab 的悬浮提示。 */
    public static String mainTitleKey() {
        return "create_crystal_industry.gui.factory_gauge_products.tab_main";
    }

    public static net.minecraft.resources.ResourceLocation titleIcon() {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Yunxian.MODID,
                "textures/gui/sprites/container/factory_gauge_product/product.png");
    }
}
