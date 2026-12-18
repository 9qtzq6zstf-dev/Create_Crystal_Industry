package com.createcrystalindustry.factory;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * 工厂仪表面板上的「产物配置」：只存玩家在第二界面右侧 3×4 里配的最多 12 个产物。
 *
 * <p>箭头后面那个产物格只是<b>显示</b>仪表自己声明的产物（{@code FactoryPanelBehaviour#getFilter()}），
 * 不参与产物信息——包裹里带的产物完全由这 12 格决定。</p>
 *
 * <p>由 {@code com.createcrystalindustry.mixin.FactoryPanelBehaviourMixin} 挂到 Create 的
 * {@code FactoryPanelBehaviour} 上，随面板的 NBT 一起存盘与同步。12 格里有任何一个
 * 配了东西，仪表请求发出的包裹才带产物信息（见 {@code GaugeProductHints}）；全空就不带。</p>
 */
public interface PanelProductConfig {

    /** 副产物列表（最多 12 个，按槽位顺序，可能为空）。 */
    List<ItemStack> yunxian$getProducts();

    void yunxian$setProducts(List<ItemStack> stacks);

    /**
     * 大格里那个「仪表声明的产物」是否计入产物信息。默认 false（虚化、不计入）；玩家在第二界面点一下大格会把这
     * 个开关翻成 false（物品显示成虚化），此时仪表发的包裹只带右侧 12 格。
     */
    boolean yunxian$isDeclaredProductIncluded();

    void yunxian$setDeclaredProductIncluded(boolean included);

    /**
     * 第一界面的 3×3 网格当前显示的内容（9 个槽位，空格为 {@link ItemStack#EMPTY}）。
     * <p>
     * 第一界面的网格在「已打包的原料」与「动力合成原料」两种状态间切换，且都只存在客户端
     * 的 {@code FactoryPanelScreen} 里，直到关界面才写回面板。第二界面要显示同一张网格，所以
     * 由第一界面在切页时把它推上来暂存，第二界面再取走渲染。
     * </p>
     */
    List<ItemStack> yunxian$getDisplayArrangement();

    /**
     * 与 {@link #yunxian$getDisplayArrangement()} 一一对应的显示数量（第一界面画在格子右下角的那个数）。
     *
     * <p>数量并不属于物品：{@code ItemStack} 的组件编码只接受 1..99，而「已打包的原料」的数量是连接配置
     * 的量，可能是几百，所以数量单独存一份，物品本身一律按 1 存。</p>
     */
    List<Integer> yunxian$getDisplayCounts();

    void yunxian$setDisplayArrangement(List<ItemStack> stacks, List<Integer> counts);

    /**
     * 仪表发出请求（包裹）时要跟随的产物提示：声明产物（仅当 {@link #yunxian$isDeclaredProductIncluded()} 为真）
     * 加上右侧 12 格，去重后每个物品数量按 1。供 Create 的仪表以及兼容的流体/气体仪表共用。
     */
    List<ItemStack> yunxian$getHintProducts();
}
