package com.createcrystalindustry.menu;

import com.createcrystalindustry.blockentity.ResonanceTableBlockEntity;
import com.createcrystalindustry.network.SetNetworkNamePayload;
import com.createcrystalindustry.registry.ModDataComponents;
import com.createcrystalindustry.registry.ModMenus;
import com.createcrystalindustry.resonance.ResonanceNetworkNames;
import com.simibubi.create.content.logistics.filter.AbstractFilterMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 共振过滤器右键打开的界面。
 * <p>
 * 版式整套是 Create「包裹过滤器」那一套（{@code PackageFilterMenu}）：面板同样是 218×79、
 * 玩家槽位同样在 (40,101)、同样没有幽灵槽 —— 因为这里没有「往里放东西」这回事，
 * 界面只做两件事：固定显示一台共振台，以及给这张网络起个名字。
 * <p>
 * 接的仍是 {@link AbstractFilterMenu}（幽灵槽的处理、玩家物品栏槽位、「手持物品被换走就关界面」
 * 都由那条继承链做好），只是槽位一个都不加。服务端实例由 {@code FilterItem#use} 里的
 * {@code openMenu} 创建，客户端实例由 {@link ModMenus#RESONANCE_FILTER_MENU} 的工厂
 * 从数据流里读出手持物品重建。
 * <p>
 * <b>名字存在 {@link ResonanceNetworkNames} 里（按网络 id，落在世界存档）</b>，
 * 不是存在物品上：同一张网络上的每个过滤器看到的必须是同一个名字。客户端没有那份存档，
 * 所以开界面时由 {@code ResonanceFilterItem#use} 把当前名字一起塞进数据流，
 * 之后每敲一下字由 {@link SetNetworkNamePayload} 送回服务端落盘。
 */
public class ResonanceFilterMenu extends AbstractFilterMenu {

    /**
     * 玩家槽位第一格，跟着 {@code player_inventory.png} 在窗口里的落点走。三个数叠出来：
     * <ol>
     *   <li>窗口左移 11（{@code ResonanceFilterScreen#WINDOW_X_OFFSET}）；</li>
     *   <li>贴图按 {@code getLeftOfCentered} 摆，再让出 (218-176)/2 = 21 —— 合起来横坐标 32；</li>
     *   <li>贴图内部第一格恒定在 (8,18)：{@code MenuBase#addPlayerSlots} 传进去的 (x,y) 就是第一格。</li>
     * </ol>
     * 纵向 = 面板 79 + 间隙 4 + 18。后面三行 / 快捷栏的间距由 {@code addPlayerSlots} 按 18 / 58 排。
     * <b>改动界面的窗口尺寸或偏移时，这两个数必须跟着对一遍。</b>
     */
    public static final int PLAYER_SLOT_X = 40;
    public static final int PLAYER_ROW0_Y = 101;

    /**
     * 手里这件过滤器接入的网络 id，没接入就是 {@code null}（那时输入框整个禁用）。
     * <p>
     * <b>不能带字段初始值</b>：这两个字段是在构造器链里被赋值的（{@link #initAndReadInventory}
     * 由 {@code MenuBase} 的构造器调、{@link #createOnClient} 更是先于子类字段初始化跑），
     * 写 {@code = ""} 之类的初始值会在 {@code super()} 返回后把刚读到的东西清掉。
     */
    @Nullable
    private UUID network;
    @Nullable
    private String networkName;

    /**
     * 界面下方那四个按钮的两位状态（名单模式、匹配模式）。和 Create 的 {@code FilterMenu} 一样：
     * 按钮改的是这两份菜单字段，物品上的组件由 {@link #saveData} 在关界面时统一写回。
     * <p>
     * <b>同样不能带字段初始值</b>，理由和上面两个字段一样：{@link #initAndReadInventory} 是在
     * {@code super()} 里跑完的，这里写 {@code = false} 会把刚读到的 {@code true} 清掉。
     */
    private boolean blacklist;
    private boolean respectData;

    /** 客户端：手持物品与当前名字都从数据流里读，顺序必须与 {@code ResonanceFilterItem#use} 的写法人一致 */
    public ResonanceFilterMenu(int id, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(ModMenus.RESONANCE_FILTER_MENU.get(), id, playerInventory, extraData);
    }

    /** 服务端：手持物品直接给 */
    public ResonanceFilterMenu(int id, Inventory playerInventory, ItemStack filter) {
        super(ModMenus.RESONANCE_FILTER_MENU.get(), id, playerInventory, filter);
    }

    public static ResonanceFilterMenu create(int id, Inventory playerInventory, ItemStack filter) {
        return new ResonanceFilterMenu(id, playerInventory, filter);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    protected ItemStack createOnClient(RegistryFriendlyByteBuf extraData) {
        ItemStack filter = super.createOnClient(extraData);
        networkName = extraData.readUtf(SetNetworkNamePayload.MAX_LENGTH);
        return filter;
    }

    @Override
    protected void initAndReadInventory(ItemStack filterItem) {
        network = filterItem.get(ModDataComponents.RESONANCE_NETWORK.get());
        // 缺省组件 = 白名单 + 沿用调用方的匹配要求，与加这两个开关之前的行为完全一致
        blacklist = filterItem.getOrDefault(ModDataComponents.RESONANCE_FILTER_BLACKLIST.get(), false);
        respectData = filterItem.getOrDefault(ModDataComponents.RESONANCE_FILTER_RESPECT_DATA.get(), false);

        // 名字只在服务端查得到（客户端没有世界存档），客户端那份是 createOnClient 刚读进来的，
        // 所以这里绝不能无条件盖掉 —— isClientSide 就是那条分界线。
        if (player.level().isClientSide || network == null)
            return;
        MinecraftServer server = player.level().getServer();
        if (server != null)
            networkName = ResonanceNetworkNames.get(server).getName(network);
    }

    @Override
    protected int getPlayerInventoryXOffset() {
        return PLAYER_SLOT_X;
    }

    @Override
    protected int getPlayerInventoryYOffset() {
        return PLAYER_ROW0_Y;
    }

    /** 没有可放东西的槽：面板上那个格子是固定渲染的共振台，不是槽位 */
    @Override
    protected void addFilterSlots() {
    }

    @Override
    protected ItemStackHandler createGhostInventory() {
        return new ItemStackHandler();
    }

    /**
     * shift 快速转移整个不做。<b>必须覆盖</b>：基类那套会往编号 36 的槽里塞东西
     * （{@code GhostItemMenu#quickMoveStack} 里的 {@code getSlot(i + 36)}），而这里
     * 一个过滤槽都没加，直接 shift 点物品栏就是越界崩 —— Create 的包裹过滤器
     * （同样没有过滤槽）也是这么挡的。
     */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    /**
     * 规则本身仍然不落在这里：名字属于网络（存 {@link ResonanceNetworkNames}），
     * 规则属于台面。写回的只有界面下方那四个按钮的两位。
     * <p>
     * 关掉的开关一律 {@code remove}：缺省就是 {@code false}，把默认值塞进 NBT 只会让每个
     * 过滤器都背两个没用的组件（Create 的 {@code FilterMenu#saveData} 也是这么省的）。
     * <p>
     * 基类那套 {@code create:filter_items} 的回写照旧被挡掉 —— 这里不给过滤槽写任何东西。
     */
    @Override
    protected void saveData(ItemStack contentHolder) {
        if (blacklist)
            contentHolder.set(ModDataComponents.RESONANCE_FILTER_BLACKLIST.get(), true);
        else
            contentHolder.remove(ModDataComponents.RESONANCE_FILTER_BLACKLIST.get());

        if (respectData)
            contentHolder.set(ModDataComponents.RESONANCE_FILTER_RESPECT_DATA.get(), true);
        else
            contentHolder.remove(ModDataComponents.RESONANCE_FILTER_RESPECT_DATA.get());
    }

    // ==================== 给界面用的 ====================

    /** 当前网络的名字，没名字就是空串 */
    public String networkName() {
        return networkName == null ? "" : networkName;
    }

    /** 这件过滤器接入网络了没有 —— 没接入就没有名字可起，界面据此禁用输入框 */
    public boolean isLinked() {
        return network != null;
    }

    /** 名单模式：{@code true} = 黑名单（网络判定的结果取反） */
    public boolean isBlacklist() {
        return blacklist;
    }

    /** 匹配模式：{@code true} = 连数据组件一起比（见 {@code ResonanceFilterItemStack}） */
    public boolean respectsData() {
        return respectData;
    }

    /**
     * 界面点那四个按钮时改这两位。客户端先改本端那份（画面立刻响应），同时把两位发到服务端
     * 由 {@code SetFilterModePayload} 改服务端这份；物品上的组件等关界面时由 {@link #saveData} 写回。
     */
    public void applyFilterMode(boolean blacklist, boolean respectData) {
        this.blacklist = blacklist;
        this.respectData = respectData;
    }

    /**
     * 改名。界面每敲一下先在本端调一次（client 那份菜单的字段跟着变），
     * 同时把名字发到服务端由 {@link SetNetworkNamePayload} 落到这里真正落盘。
     * <p>
     * <b>网络 id 只从本端手里这件物品上取</b>（客户端发来的只有名字），空名字等于取消命名。
     */
    public void setNetworkName(String name) {
        String trimmed = name.length() > SetNetworkNamePayload.MAX_LENGTH
                ? name.substring(0, SetNetworkNamePayload.MAX_LENGTH)
                : name;
        networkName = trimmed;

        if (network == null || player.level().isClientSide)
            return;
        MinecraftServer server = player.level().getServer();
        if (server == null)
            return;
        ResonanceNetworkNames.get(server).setName(network, trimmed);

        // 台子上方的名字牌读的是各自缓存的那一份，改完名字得把在加载中的台子推一遍
        ResonanceTableBlockEntity.refreshNetworkNames(network, player.level());
    }
}
