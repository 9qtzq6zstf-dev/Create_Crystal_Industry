package com.createcrystalindustry.resonance;

import com.createcrystalindustry.item.ResonanceFilterItem;
import com.createcrystalindustry.registry.ModDataComponents;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;

import net.createmod.catnip.data.Pair;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * 把「一个物品」翻译成要显示的文字：普通物品给名字，过滤器给里面的内容。
 *
 * <p>共振台/共振链接站的网络文字（显示链接器、显示板）和包裹的「目标产物」悬浮提示
 * 都用这一份逻辑，免得两边展开规则（列表过滤器递归、黑名单叉号、属性过滤器）
 * 各写一遍、慢慢走样。</p>
 */
public final class FilterText {

    /** 展开深度上限：列表过滤器可以套列表过滤器，而不设限就是个自引用陷阱。 */
    public static final int MAX_EXPAND_DEPTH = 4;

    /**
     * 黑名单条目的叉号，以及它在去重表里的键前缀。
     * <p>
     * <b>用的是大写字母 X，不是「✗」。</b> 显示链接器的主要去向是显示板（翻牌显示器），
     * 而它的字符集是 lang 里写死的 {@code create.flap_display.cycles.alphabet} ——
     * 只有大写 A-Z 和空格（{@code FlapDisplaySection} 会先把文字 toUpperCase 再按这个集合出字），
     * 集合外的字符一律显示成空白。用「✗」的话在板上是一片空，叉号反而看不见。
     * <p>
     * 顺带：去重键也带上了前缀，所以白名单里的"铁锭"和黑名单里的"X 铁锭"是两条、不会互相顶掉。
     */
    public static final String DENY_MARKER = "X ";
    private static final String DENY_KEY_PREFIX = "deny:";

    private FilterText() {}

    /**
     * 把 {@code filterStack} 展开成一到多条文字写进 {@code out}（用 {@code TreeMap} 来保序与去重）。
     */
    public static void collect(ItemStack filterStack, Map<String, Component> out, int depth) {
        if (depth > MAX_EXPAND_DEPTH) {
            putItemName(out, filterStack);
            return;
        }

        // 必须传副本：FilterItemStack.of 对 FilterItem 会调 trimFilterComponents，
        // 那个方法会 remove 掉附魔与属性修饰符 —— 直接传等于把台面上那份物品改掉。
        FilterItemStack filter = FilterItemStack.of(filterStack.copy());

        if (filter instanceof FilterItemStack.ListFilterItemStack list) {
            if (list.containedItems.isEmpty()) {
                putItemName(out, filterStack);   // 空列表过滤器：展开不出东西，显示它本身
                return;
            }

            if (!list.isBlacklist) {
                for (FilterItemStack contained : list.containedItems)
                    collect(contained.item(), out, depth + 1);
                return;
            }

            // 黑名单模式：里面的东西是"排除"的意思，逐条加个叉号再并进来 ——
            // 不然它和白名单在板上长得一模一样。
            // 先在临时表里展开：递归是直接往传进去的那张表里写的，事后没法逐条加前缀。
            Map<String, Component> denied = new TreeMap<>();
            for (FilterItemStack contained : list.containedItems)
                collect(contained.item(), denied, depth + 1);
            for (Map.Entry<String, Component> entry : denied.entrySet())
                out.putIfAbsent(DENY_KEY_PREFIX + entry.getKey(),
                        Component.literal(DENY_MARKER).append(entry.getValue()));
            return;
        }

        if (filter instanceof FilterItemStack.AttributeFilterItemStack attribute) {
            if (attribute.attributeTests.isEmpty()) {
                putItemName(out, filterStack);
                return;
            }
            // 这里不能用 ItemAttribute#format —— 它标了 @OnlyIn(CLIENT)，而 provideText 是
            // 服务端跑的（DisplayLinkBlockEntity#tickSource 里 `if (!level.isClientSide)`），
            // 专用服务端调到它会直接崩。所以照它的写法自己拼，用的都是双端都有的 getter。
            for (Pair<ItemAttribute, Boolean> test : attribute.attributeTests) {
                ItemAttribute attr = test.getFirst();
                boolean inverted = test.getSecond();
                // 去重键必须带上参数：属性是可以带参数的（比如"某个标签"），
                // 只看 translationKey 的话两个不同的标签会被当成同一条丢掉。
                out.putIfAbsent(
                        "attribute:" + attr.getTranslationKey() + inverted
                                + Arrays.toString(attr.getTranslationParameters()),
                        Component.translatable(
                                "create.item_attributes." + attr.getTranslationKey()
                                        + (inverted ? ".inverted" : ""),
                                attr.getTranslationParameters()));
            }
            return;
        }

        putItemName(out, filterStack);   // 普通物品（也含没配过的过滤器）
    }

    /**
     * 展开成一条可读文字：普通物品是名字，过滤器是「名字（内容）」，内容多条用逗号隔开。
     * <p>
     * 产物本身是<b>绑了网络的共振过滤器</b>时，会顺着那个网络递归展开（与显示链接器的网络文字一致）；
     * 环由 {@code visited} 挡住 —— 上一次展开过的网络不再进入，链条里出现 A→B→A 时就在 B 处停住，
     * 不会无限递归。只用于一行式展示（比如包裹的目标产物提示）；需要逐条列表时用 {@link #collect}。
     */
    public static Component describe(ItemStack stack, boolean clientSide) {
        Component name = stack.copyWithCount(1)
                .getHoverName();
        String selfKey = itemKey(stack);

        Map<String, Component> texts = new TreeMap<>();
        UUID network = stack.getItem() instanceof ResonanceFilterItem
                ? stack.get(ModDataComponents.RESONANCE_NETWORK.get())
                : null;
        if (network != null)
            collectNetwork(network, clientSide, texts, new HashSet<>(), 0);
        else
            collect(stack, texts, 0);

        // 展开后只剩它自己 → 普通物品（或空过滤器），直接给名字
        if (texts.isEmpty() || (texts.size() == 1 && texts.containsKey(selfKey)))
            return name;

        List<Component> parts = new ArrayList<>(texts.values());
        return Component.empty()
                .append(name)
                .append(Component.literal(" ("))
                .append(join(parts))
                .append(Component.literal(")"));
    }

    /**
     * 把一个网络里所有成员的规则展开进 {@code out}；规则本身是别的网络的共振过滤器时，
     * 以「名字（内容）」的形式嵌套展开，而不是只留内容或只留名字。
     * <p>
     * {@code visited} 记的是<b>这条链上</b>走过的网络（离开时摘掉），用来挡互相指向的环：
     * 环处只保留那个共振过滤器的名字，不再往里走。
     * {@code depth} 顺手给链条收个上界。
     */
    public static void collectNetwork(UUID network, boolean clientSide, Map<String, Component> out,
                                      Set<UUID> visited, int depth) {
        if (network == null || depth > MAX_EXPAND_DEPTH || !visited.add(network))
            return;
        try {
            // 双端各读各的那张注册表，和滤波器那边一样
            for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(
                    network, false, clientSide)) {

                if (!link.freqId.equals(network))
                    continue;
                if (!(link.blockEntity instanceof ResonanceNetworkMember member))
                    continue;

                // 一个成员可能贡献多条规则（共振链接站的白名单），逐条展开
                for (ItemStack onTable : member.getNetworkFilterContents()) {
                    if (onTable.isEmpty())
                        continue;

                    // 规则本身是共振过滤器：绑了网络就按「名字（内容）」嵌套展开，环在这里停住
                    if (onTable.getItem() instanceof ResonanceFilterItem) {
                        UUID next = onTable.get(ModDataComponents.RESONANCE_NETWORK.get());
                        if (next == null) {
                            collect(onTable, out, 0);
                            continue;
                        }
                        Component nestedName = onTable.copyWithCount(1)
                                .getHoverName();
                        if (visited.contains(next)) {
                            // 环：这条链上已经展开过那个网络，只留名字，不再进去
                            out.putIfAbsent(itemKey(onTable), nestedName);
                            continue;
                        }
                        Map<String, Component> inner = new TreeMap<>();
                        collectNetwork(next, clientSide, inner, visited, depth + 1);
                        if (inner.isEmpty()) {
                            out.putIfAbsent(itemKey(onTable), nestedName);
                            continue;
                        }
                        out.putIfAbsent(itemKey(onTable), Component.empty()
                                .append(nestedName)
                                .append(Component.literal(" ("))
                                .append(join(new ArrayList<>(inner.values())))
                                .append(Component.literal(")")));
                        continue;
                    }

                    collect(onTable, out, 0);
                }
            }
        } finally {
            visited.remove(network);
        }
    }

    private static Component join(List<Component> parts) {
        var out = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0)
                out.append(Component.literal(", "));
            out.append(parts.get(i));
        }
        return out;
    }

    private static String itemKey(ItemStack stack) {
        return "item:" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + stack.getComponents();
    }

    private static void putItemName(Map<String, Component> out, ItemStack stack) {
        // 名字必须取「这一份栈」的显示名：药水、附魔书、成书这类物品的名字写在组件里，
        // 重新 new ItemStack(item) 会丢组件，药水一律变成「不可合成的药水」。
        // 去重键也带上组件，否则不同药水会被并成同一条。
        out.putIfAbsent(
                itemKey(stack),
                stack.copyWithCount(1)
                        .getHoverName());
    }
}
