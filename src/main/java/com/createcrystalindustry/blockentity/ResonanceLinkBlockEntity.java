package com.createcrystalindustry.blockentity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.createcrystalindustry.block.ResonanceLinkBlock;
import com.createcrystalindustry.registry.ModBlockEntities;
import com.createcrystalindustry.resonance.FilterText;
import com.createcrystalindustry.resonance.PackageProducts;
import com.createcrystalindustry.resonance.ResonanceNetworkDisplay;
import com.createcrystalindustry.resonance.ResonanceNetworkMember;
import com.createcrystalindustry.resonance.ResonanceNetworkNames;
import com.createcrystalindustry.resonance.ResonanceRulesSync;
import com.createcrystalindustry.resonance.RoseQuartzGradient;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.WiFiParticle;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.redstone.displayLink.LinkWithBulbBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;


/**
 * 共振链接站的方块实体：一枚挂在打包机上的「共振网络接入点」。
 * <p>
 * 与 Create 的 {@code PackagerLinkBlockEntity} 是同一套骨架（都是 {@link LinkWithBulbBlockEntity}：
 * 辉光 + 灯泡位置 + 脉冲同步），区别只有两点：
 * <ul>
 *   <li>{@link LogisticallyLinkedBehaviour} 传 <b>false</b>：走的是我们自己的共振网络
 *       （和共振台同一套 UUID 注册表），完全不碰 {@code Create.LOGISTICS}；</li>
 *   <li>不参与库存/订货，而是有两个额外的职责 —— 拆开<b>网络订单包裹</b>时解读出「将要合成的
 *       产物」并<b>整体重写</b>白名单（上一次的条目全删，普通包裹完全不动）、
 *       以及给所贴的打包机当「linked 指示灯」。后者由方块侧的
 *       {@code PackagerBlockEntity} 链接检查（见 {@code PackagerBlockEntityLinkMixin}）驱动。</li>
 * </ul>
 * <p>
 * <b>闪烁怎么传到客户端</b>：Create 原本发 {@code WiFiEffectPacket}，但那个包的客户端处理器
 * 只认 {@code PackagerLinkBlockEntity} 与 {@code StockTickerBlockEntity}，认不了我们。
 * 这里改用基类自带的脉冲通道：服务端 {@code sendPulseNextSync()} 把 "Pulse" 标记写进
 * update tag，客户端 {@code read(..., clientPacket=true)} 收到后播 {@link #playEffect()}。
 */
public class ResonanceLinkBlockEntity extends LinkWithBulbBlockEntity
        implements ResonanceNetworkMember, IHaveGoggleInformation {

    public LogisticallyLinkedBehaviour behaviour;
    public UUID placedBy;

    /** 拆包粒子相对方块中心的竖直偏移（格子单位），0.5 就是方块正中。 */
    public static final double PARTICLE_UP_OFFSET = 0.2;

    /** 白名单条目上限，防跨维度刷数量。 */
    private static final int MAX_WHITELIST_ENTRIES = 64;

    /**
     * 拆包时记下来的白名单。每一条都会被网络侧的三个消费方当成一条过滤规则
     * （见 {@link ResonanceNetworkMember#getNetworkFilterContents()}）。
     */
    private final List<ItemStack> whitelist = new ArrayList<>();

    /**
     * 上一次解读的订单 id；{@code -1} 表示还没有解读过。用来识别「同一个订单的后续包裹」：
     * Create 只会把订单上下文挂在<b>第一个包裹</b>上（{@code LogisticsManager#findPackagersForRequest}
     * 第 168 行 {@code context = null}），输入物品分散在多个容器时，第二个包裹就没有配方信息了，
     * 那时候不能拿它的原料去覆盖第一个包裹解析出来的产物。
     */
    private int lastOrderId = -1;

    /**
     * 本链接站所在网络的<b>名字缓存</b>，给护目镜信息用。
     * <p>
     * 名字的正主在 {@link ResonanceNetworkNames}（按网络 id 记在世界存档里的一张表，只有服务端读得到），
     * 这里照共振台 {@code ResonanceTableBlockEntity} 的做法存一份跟着 NBT 走、也同步给客户端的副本。
     * 服务端负责在链接站加载时、并入新网络后、以及网络被改名后把它刷新，见 {@link #refreshNetworkName()}。
     */
    private String networkName = "";

    public ResonanceLinkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESONANCE_LINK.get(), pos, state);
        setLazyTickRate(10);
        placedBy = null;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // global=false：只借它的「UUID → 同伙们」注册表，不碰库存网络那一套
        behaviours.add(behaviour = new LogisticallyLinkedBehaviour(this, false));
    }

    @Override
    public void initialize() {
        super.initialize();
        refreshNetworkName();
        behaviour.redstonePowerChanged(ResonanceLinkBlock.getPower(getBlockState(), getLevel(), worldPosition));
        PackagerBlockEntity packager = getPackager();
        if (packager != null)
            packager.recheckIfLinksPresent();
    }

    /** 所贴的打包机；被红石充能（{@code POWERED}）或贴的不是打包机时为 null。 */
    @Nullable
    public PackagerBlockEntity getPackager() {
        if (getLevel() == null)
            return null;
        if (behaviour.redstonePower == 15)
            return null;
        BlockPos source = worldPosition.relative(ResonanceLinkBlock.getConnectedDirection(getBlockState())
                .getOpposite());
        if (!(getLevel().getBlockEntity(source) instanceof PackagerBlockEntity packager))
            return null;
        // 打包机（重新打包）不接收快递，链接站挂上去也读不到库存
        if (packager instanceof RepackagerBlockEntity)
            return null;
        return packager;
    }

    // ==================== 拆包 → 白名单 / 闪烁 ====================

    /**
     * 打包机拆开一个包裹时被调用（服务端）。
     * <p>
     * 只解读<b>带产物信息</b>的包裹；解析不出产物的包裹（普通包裹、手动打包、碎片包裹、
     * 同订单里不带细节的后续包裹）<b>完全无视</b>：白名单不变、也不闪、没有粒子与音效。
     * <p>
     * 白名单<b>整体重写</b>：先清空上一次写进去的条目，再写入本次结果，
     * 所以它永远只反映「最近一次解读的包裹」，不会只增不减。
     * <p>
     * 产物来源按优先级：
     * <ol>
     *   <li>包裹里的配方信息里，{@code count <= 0} 的条目是发货端塞进来的<b>产物提示</b>
     *       （熔炉/烟熏/高炉/切石机这类非合成配方，客户端在发货时把产物写进订单，见
     *       {@code StockKeeperRequestScreenMixin}）；</li>
     *   <li>{@code count > 0} 的条目是合成网格，按网格反推产物（和机械合成器一致）。</li>
     * </ol>
     */
    public void onPackageContents(ItemStack box) {
        if (getLevel() == null || getLevel().isClientSide)
            return;
        // 被红石充能到 15 时与打包机断开，不再读取包裹
        if (behaviour.redstonePower == 15)
            return;
        if (!isNetworkPackage(box))
            return;

        int orderId = PackageItem.getOrderId(box);
        // Create 只把订单细节挂在第一个包裹上，同订单的后续包裹上下文为空：
        // 这时保留第一包解析出的白名单，不当作「无产物的新包裹」处理。
        if (orderId != -1 && orderId == lastOrderId && !carriesRecipeInfo(box))
            return;

        List<ItemStack> products = resolvePackageContents(box);
        if (products.isEmpty())
            return;

        whitelist.clear();
        for (ItemStack stack : products)
            addToWhitelist(stack);
        lastOrderId = orderId;

        setChanged();
        sendData();
        flash();
        ResonanceNetworkDisplay.refresh(getLevel(), getNetwork());
    }

    /** 是否是我们该解读的「网络订单包裹」；玩家自己做的包裹没有订单数据。 */
    private static boolean isNetworkPackage(ItemStack box) {
        return box.has(AllDataComponents.PACKAGE_ORDER_DATA);
    }

    /** 包裹是否带着配方条目（带产物提示或合成网格）；没有就只说明它是订单里「不带细节」的后续包裹。 */
    private static boolean carriesRecipeInfo(ItemStack box) {
        PackageOrderWithCrafts order = PackageItem.getOrderContext(box);
        return order != null && !order.orderedCrafts()
                .isEmpty();
    }

    /** 包裹要被记进白名单的物品；空列表表示这次解读没有解析出任何产物。 */
    private List<ItemStack> resolvePackageContents(ItemStack box) {
        PackageOrderWithCrafts order = PackageItem.getOrderContext(box);
        if (order == null || order.orderedCrafts()
                .isEmpty())
            return List.of();
        // 只认产物；一条都没解析出来（碎片包裹、配方被数据包改过）时也返回空，不退回原料
        return PackageProducts.resolve(getLevel(), order);
    }

    /** 去重、限长地记一条白名单；返回是否真的写入了新条目。 */
    private boolean addToWhitelist(ItemStack stack) {
        if (stack.isEmpty() || whitelist.size() >= MAX_WHITELIST_ENTRIES)
            return false;
        ItemStack entry = stack.copyWithCount(1);
        for (ItemStack existing : whitelist)
            if (ItemStack.isSameItemSameComponents(existing, entry))
                return false;
        whitelist.add(entry);
        return true;
    }

    /** 闪一下：辉光脉冲 + 声音 + 粒子（客户端在读到 "Pulse" 时执行 {@link #playEffect()}）。 */
    public void flash() {
        sendPulseNextSync();
        sendData();
    }

    /** 照抄 {@code PackagerLinkBlockEntity#playEffect} 的音效，粒子挪到方块中心偏上的位置。 */
    public void playEffect() {
        if (getLevel() == null)
            return;
        AllSoundEvents.STOCK_LINK.playAt(getLevel(), worldPosition, 0.75f, 1.25f, false);

        // 粒子从方块中心偏上冒出来。原来照抄的是「贴着贴附面再往外偏 1/8 格」，
        // 视觉上会跑到方块边缘外；现在只保留竖直方向的上浮，水平方向回到方块中心。
        Vec3 vec3 = Vec3.atCenterOf(worldPosition).add(0, PARTICLE_UP_OFFSET, 0);
        AttachFace face = getBlockState().getOptionalValue(ResonanceLinkBlock.FACE)
                .orElse(AttachFace.FLOOR);

        pulse();
        getLevel().addParticle(new WiFiParticle.Data(), vec3.x, vec3.y, vec3.z,
                1, face == AttachFace.CEILING ? -1 : 1, 1);
    }

    // ==================== 护目镜信息 ====================

    /**
     * 戴护目镜看向链接站时显示：所属过滤网络的名字，以及本站当前正往网络过滤名单里添加的过滤物。
     * <p>
     * 两个标签用偏浅的玫瑰石英纯色（无渐变）；过滤物沿用包裹「目标产物」提示、Ponder 渐变文字的同款
     * 玫瑰石英渐变（{@link RoseQuartzGradient}）。过滤物逐条用 {@link FilterText#describe} 展开，
     * 所以列表过滤器、绑了网络的共振过滤器也会展开成「名字（内容）」。
     */
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (!networkName.isBlank()) {
            CreateLang.builder()
                    .add(gogglesLabel("create_crystal_industry.goggles.resonance_link.network"))
                    .add(Component.literal(networkName))
                    .forGoggles(tooltip, 1);
        }

        MutableComponent names = Component.empty();
        List<ItemStack> filters = getNetworkFilterContents();
        for (int i = 0; i < filters.size(); i++) {
            if (i > 0)
                names.append(Component.literal(", "));
            names.append(FilterText.describe(filters.get(i), true));
        }

        String joined = names.getString();
        Component filtersText = joined.isEmpty()
                ? tooltipPlaceholder("create_crystal_industry.goggles.resonance_link.none")
                : RoseQuartzGradient.gradient(joined, System.currentTimeMillis());
        CreateLang.builder()
                .add(gogglesLabel("create_crystal_industry.goggles.resonance_link.filters"))
                .add(filtersText)
                .forGoggles(tooltip, 1);
        return true;
    }

    private static MutableComponent gogglesLabel(String translationKey) {
        return Component.translatable(translationKey)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(RoseQuartzGradient.LIGHT)));
    }

    /** 空网络名/空过滤物列表的占位文字：纯白色、无渐变。 */
    private static MutableComponent tooltipPlaceholder(String translationKey) {
        return Component.translatable(translationKey)
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFFF)));
    }

    // ==================== 共振网络成员 ====================

    @Override
    public UUID getNetwork() {
        return behaviour.freqId;
    }

    @Override
    public List<ItemStack> getNetworkFilterContents() {
        // 给出去必须是副本：FilterItemStack.of 会 trim 掉附魔/属性修饰符等组件
        List<ItemStack> contents = new ArrayList<>(whitelist.size());
        for (ItemStack stack : whitelist)
            contents.add(stack.copy());
        return List.copyOf(contents);
    }

    @Override
    public void joinNetwork(UUID network) {
        if (behaviour.freqId.equals(network))
            return;
        LogisticallyLinkedBehaviour.remove(behaviour);
        behaviour.freqId = network;
        LogisticallyLinkedBehaviour.keepAlive(behaviour);
        setChanged();
        sendData();
        ResonanceNetworkDisplay.refresh(getLevel(), network);
        // 换了网络就得换名字（新网络可能叫别的，也可能根本没名字）
        refreshNetworkName();
    }

    /** 本链接站所在网络的名字，没有名字就是空串。名字牌读它。 */
    public String getNetworkName() {
        return networkName;
    }

    /**
     * 把名字正主（{@link ResonanceNetworkNames}）里这张网络的名字抄一份到本链接站。
     * <p>
     * 只在服务端动手：客户端那份是跟着 NBT 同步过来的。抄完发现跟原来不一样才
     * {@link #notifyUpdate()} —— 既存盘也把新的名字推给正看着它的客户端。
     * 调用点：链接站加载完（{@link #initialize()}）、并入新网络之后（{@link #joinNetwork(UUID)}），
     * 以及网络被改名之后（{@link ResonanceTableBlockEntity#refreshNetworkNames(UUID, net.minecraft.world.level.Level)}）。
     */
    public void refreshNetworkName() {
        if (level == null || level.isClientSide)
            return;
        MinecraftServer server = level.getServer();
        if (server == null)
            return;

        String name = ResonanceNetworkNames.get(server).getName(getNetwork());
        if (networkName.equals(name))
            return;
        networkName = name;
        notifyUpdate();
    }

    /**
     * 方块被拆掉（玩家挖掉、扳手快捷拆）时调用：把自己从网络上摘掉，并清空它记的白名单。
     * <p>
     * 清白名单是为了「拆掉就不再有贡献」——网络里其他成员（共振台）的规则照旧生效；
     * 若这一台是网络的最后一员，还要让所有客户端立刻丢掉这个网络的旧快照，否则拿旧白名单
     * 过滤的物品会一直持续到下一次仓储界面同步为止。
     * </p>
     */
    public void onStationRemoved() {
        if (getLevel() == null || getLevel().isClientSide)
            return;
        UUID network = getNetwork();
        LogisticallyLinkedBehaviour.remove(behaviour);
        whitelist.clear();
        lastOrderId = -1;
        setChanged();
        ResonanceRulesSync.invalidateNetwork(network);
        ResonanceNetworkDisplay.refresh(getLevel(), network);
    }

    // ==================== 同步与存档 ====================

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (placedBy != null)
            tag.putUUID("PlacedBy", placedBy);

        ListTag list = new ListTag();
        for (ItemStack stack : whitelist)
            if (!stack.isEmpty())
                list.add(stack.saveOptional(registries));
        tag.put("Whitelist", list);
        tag.putInt("LastOrderId", lastOrderId);
        // 名字两遍都写：存盘是为了区块刚加载、客户端还没拿到推送时也有名字可读；
        // 同步给客户端是为了护目镜信息。服务端随后会用正主（ResonanceNetworkNames）把它刷成最新的。
        tag.putString("NetworkName", networkName);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        placedBy = tag.contains("PlacedBy") ? tag.getUUID("PlacedBy") : null;

        whitelist.clear();
        ListTag list = tag.getList("Whitelist", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++)
            whitelist.add(ItemStack.parseOptional(registries, list.getCompound(i)));

        lastOrderId = tag.contains("LastOrderId") ? tag.getInt("LastOrderId") : -1;
        networkName = tag.getString("NetworkName");

        // 基类只负责把辉光脉冲起来；声音和粒子在这一层补
        if (clientPacket && tag.contains("Pulse"))
            playEffect();
    }

    // ==================== 渲染 ====================

    @Override
    public Direction getBulbFacing(BlockState state) {
        return ResonanceLinkBlock.getConnectedDirection(state);
    }

    private static final java.util.Map<BlockState, Vec3> bulbOffsets = new java.util.HashMap<>();

    @Override
    public Vec3 getBulbOffset(BlockState state) {
        return bulbOffsets.computeIfAbsent(state, s -> {
            Vec3 offset = VecHelper.voxelSpace(5, 6, 11);
            Vec3 wallOffset = VecHelper.voxelSpace(11, 6, 5);
            AttachFace face = s.getValue(ResonanceLinkBlock.FACE);
            Vec3 vec = face == AttachFace.WALL ? wallOffset : offset;
            float angle = AngleHelper.horizontalAngle(s.getValue(ResonanceLinkBlock.FACING));
            if (face == AttachFace.CEILING)
                angle = -angle;
            if (face == AttachFace.WALL)
                angle = 0;
            return VecHelper.rotateCentered(vec, angle, Axis.Y);
        });
    }
}
