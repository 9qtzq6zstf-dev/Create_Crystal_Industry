package com.minecart.yunxian.menu;

import java.util.ArrayList;
import java.util.List;

import com.minecart.yunxian.Yunxian;
import com.minecart.yunxian.factory.PanelProductConfig;
import com.minecart.yunxian.registry.ModMenus;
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
 * 工厂仪表的第二界面：一个主产物槽 + 12 个副产物槽，外加玩家背包（用于点击放入物品）。
 *
 * <p>用 Create 的 {@link GhostItemMenu}：槽位是「幽灵槽」，点击背包物品即写入、空手点击
 * 即清空，JEI 拖拽也由 Create 的 {@code GhostIngredientHandler} 自动支持。槽位 0 是主产物，
 * 1..12 是副产物，按 3 列 × 4 行排布。</p>
 */
    @MethodsReturnNonnullByDefault
public class FactoryGaugeProductsMenu extends GhostItemMenu<FactoryPanelBehaviour> {

    public static final int PRODUCT_SLOTS = 13;
    public static final int MAIN_SLOT = 0;
    public static final int MAX_SECONDARY = 12;

    /** 点了「重置所有设置」：关界面时即使幽灵槽里还有东西，也强制写成空。 */
    private boolean resetRequested;

    /** 服务端推过来的 3×3 配方排列（客户端只用它显示，不参与槽位）。 */
    private List<ItemStack> syncedArrangement;

    /** {@link #syncedArrangement} 每格的显示数量（与物品分开传，数量可能远大于 99）。 */
    private List<Integer> syncedCounts;

    /** 主产物槽（贴图 (138,48) 的 16×16 内格；背景从 x=32 起裁，故窗口内是 106）。 */
    public static final int MAIN_X = 106;
    public static final int MAIN_Y = 48;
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
            ItemStack main = config.yunxian$getMainProduct().copy();
            // 默认值：仪表自己声明的产物（配方页的输出 / 补货页的过滤物）
            if (main.isEmpty()) {
                ItemStack declared = contentHolder.getFilter();
                if (declared != null && !declared.isEmpty())
                    main = declared.copyWithCount(1);
            }
            ghostInventory.setStackInSlot(MAIN_SLOT, main);
            List<ItemStack> products = config.yunxian$getProducts();
            for (int i = 0; i < Math.min(MAX_SECONDARY, products.size()); i++)
                ghostInventory.setStackInSlot(MAIN_SLOT + 1 + i, products.get(i).copy());
        }
    }

    @Override
    protected void addSlots() {
        addPlayerSlots(INVENTORY_X, INVENTORY_Y);
        addSlot(new SlotItemHandler(ghostInventory, MAIN_SLOT, MAIN_X, MAIN_Y));
        for (int i = 0; i < MAX_SECONDARY; i++)
            addSlot(new SlotItemHandler(ghostInventory, MAIN_SLOT + 1 + i,
                    GRID_X + i % 3 * GRID_STEP, GRID_Y + i / 3 * GRID_STEP));
    }

    @Override
    protected void saveData(FactoryPanelBehaviour contentHolder) {
        if (!(contentHolder instanceof PanelProductConfig config))
            return;

        if (resetRequested) {
            config.yunxian$setMainProduct(ItemStack.EMPTY);
            config.yunxian$setProducts(List.of());
        } else {
            ItemStack main = ghostInventory.getStackInSlot(MAIN_SLOT);
            List<ItemStack> products = new ArrayList<>();
            for (int i = 0; i < MAX_SECONDARY; i++) {
                ItemStack stack = ghostInventory.getStackInSlot(MAIN_SLOT + 1 + i);
                if (!stack.isEmpty())
                    products.add(stack.copyWithCount(1));
            }
            config.yunxian$setMainProduct(main);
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

    public void yunxian$setSyncedArrangement(List<ItemStack> arrangement, List<Integer> counts) {
        this.syncedArrangement = arrangement;
        this.syncedCounts = counts;
    }

    public void clearProducts() {
        resetRequested = true;
        for (int i = 0; i < PRODUCT_SLOTS; i++)
            ghostInventory.setStackInSlot(i, ItemStack.EMPTY);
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
