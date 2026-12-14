package com.createcrystalindustry.resonance;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * 工厂仪表请求期间要跟随包裹一起发出去的「产物」（就是第二界面右侧 12 格里配的东西；
 * 仪表自己声明的产物不参与）。
 *
 * <p>为什么需要它：仓储管理员的订单自带 9 格合成网格，产物能按网格反推；工厂仪表
 * （{@code FactoryPanelBehaviour}）的下单只是「要哪些原料」，配方网格只在面板配置了
 * 排列时才有，而它要写进包裹的产物完全由玩家在第二界面决定。</p>
 *
 * <p>用 {@link ThreadLocal} 传递：{@code tickRequests}/{@code tryRestock} 与
 * {@code LogisticsManager#findPackagersForRequest} 在同一线程里一层套一层地执行，
 * 不需要改 Create 的任何签名。{@code tryRestock} 会嵌在 {@code tickRequests} 里，
 * 所以用栈来 push/pop，内层返回后外层的产物提示仍然有效。</p>
 */
public final class GaugeProductHints {

    private static final ThreadLocal<Deque<List<ItemStack>>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private GaugeProductHints() {
    }

    public static void push(List<ItemStack> products) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack product : products) {
            if (product != null && !product.isEmpty())
                copy.add(product.copyWithCount(1));
        }
        STACK.get()
                .push(List.copyOf(copy));
    }

    public static void pop() {
        Deque<List<ItemStack>> stack = STACK.get();
        if (!stack.isEmpty())
            stack.pop();
    }

    public static void clear() {
        STACK.remove();
    }

    /** 当前仪表请求声明的产物；没有则为空列表。 */
    public static List<ItemStack> current() {
        Deque<List<ItemStack>> stack = STACK.get();
        return stack.isEmpty() ? List.of() : stack.peek();
    }
}
