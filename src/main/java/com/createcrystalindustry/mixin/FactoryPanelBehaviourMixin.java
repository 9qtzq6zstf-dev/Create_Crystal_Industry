package com.createcrystalindustry.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createcrystalindustry.factory.PanelProductConfig;
import com.createcrystalindustry.resonance.GaugeProductHints;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * 给工厂仪表面板挂上「最多 12 个副产物」的配置（第二界面右侧 3×4）。
 *
 * <p>数据写在面板 NBT 的外层：面板自己的数据由一个按槽位命名的 {@code panelTag} 承载，
 * 这里直接用 {@code 键名$槽位名} 的扁平键，避免改 Create 的 panelTag 结构。同一台方块
 * 最多四块面板共用外层 NBT，所以键名带槽位后缀。</p>
 *
 * <p>同时替换第一版「产物＝输出槽物品」的提示：现在<b>只有那 12 格里配了东西</b>的仪表请求
 * 才带产物信息，仪表自己声明的产物不参与；没配就不带（共振链接站会无视这种包裹）。</p>
 */
@Mixin(FactoryPanelBehaviour.class)
public abstract class FactoryPanelBehaviourMixin implements PanelProductConfig {

    @Unique
    private static final String YUNXIAN_PRODUCTS_KEY = "YunxianProducts$";
    @Unique
    private static final String YUNXIAN_ARRANGEMENT_KEY = "YunxianArrangement$";
    @Unique
    private static final String YUNXIAN_ARRANGEMENT_COUNTS_KEY = "YunxianArrangementCounts$";
    @Unique
    private static final String YUNXIAN_DECLARED_INCLUDED_KEY = "YunxianDeclaredIncluded$";
    @Unique
    private static final int YUNXIAN_MAX_SECONDARY = 12;

    @Unique
    private List<ItemStack> yunxian$products = List.of();

    @Unique
    private boolean yunxian$declaredProductIncluded = false;

    @Unique
    private List<ItemStack> yunxian$displayArrangement = List.of();

    @Unique
    private List<Integer> yunxian$displayCounts = List.of();

    @Override
    public List<ItemStack> yunxian$getProducts() {
        return yunxian$secondary();
    }

    @Override
    public List<ItemStack> yunxian$getDisplayArrangement() {
        if (yunxian$displayArrangement == null)
            yunxian$displayArrangement = List.of();
        return yunxian$displayArrangement;
    }

    @Override
    public List<Integer> yunxian$getDisplayCounts() {
        if (yunxian$displayCounts == null || yunxian$displayCounts.size() != 9)
            return yunxian$countsFor(yunxian$getDisplayArrangement());
        return yunxian$displayCounts;
    }

    @Override
    public void yunxian$setDisplayArrangement(List<ItemStack> stacks, List<Integer> counts) {
        List<ItemStack> copy = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = stacks != null && i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY;
            // 数量不写进 ItemStack：组件编码只认 1..99，连接数量可能上百，塞进去会让面板存盘报错。
            copy.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }
        yunxian$displayArrangement = List.copyOf(copy);
        yunxian$displayCounts = yunxian$sanitizeCounts(counts, copy);
    }

    /** 数量列表按槽位补齐/截断到 9 个，空槽位记 1，且不得小于 1。 */
    @Unique
    private static List<Integer> yunxian$sanitizeCounts(List<Integer> counts, List<ItemStack> stacks) {
        List<Integer> result = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            int count = counts != null && i < counts.size() && counts.get(i) != null ? counts.get(i) : 1;
            result.add(Math.max(1, count));
        }
        return List.copyOf(result);
    }

    /** 没有单独数量时（例如旧存档），退回物品栈自带的数量，仍按 1..99 截断。 */
    @Unique
    private static List<Integer> yunxian$countsFor(List<ItemStack> stacks) {
        List<Integer> counts = new ArrayList<>(9);
        for (int i = 0; i < 9; i++) {
            ItemStack stack = i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY;
            counts.add(stack == null || stack.isEmpty() ? 1 : Math.max(1, Math.min(99, stack.getCount())));
        }
        return List.copyOf(counts);
    }

    @Unique
    private List<ItemStack> yunxian$secondary() {
        if (yunxian$products == null)
            yunxian$products = List.of();
        return yunxian$products;
    }

    @Override
    public void yunxian$setProducts(List<ItemStack> stacks) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty() || copy.size() >= YUNXIAN_MAX_SECONDARY)
                continue;
            copy.add(stack.copyWithCount(1));
        }
        yunxian$products = List.copyOf(copy);
    }

    @Override
    public boolean yunxian$isDeclaredProductIncluded() {
        return yunxian$declaredProductIncluded;
    }

    @Override
    public void yunxian$setDeclaredProductIncluded(boolean included) {
        yunxian$declaredProductIncluded = included;
    }

    @Inject(method = "tickRequests", at = @At("HEAD"))
    private void yunxian$pushProduct(CallbackInfo ci) {
        GaugeProductHints.push(yunxian$collectHintProducts());
    }

    @Inject(method = "tickRequests", at = @At("RETURN"))
    private void yunxian$popProduct(CallbackInfo ci) {
        GaugeProductHints.pop();
    }

    @Inject(method = "tryRestock", at = @At("HEAD"))
    private void yunxian$pushRestockProduct(CallbackInfo ci) {
        GaugeProductHints.push(yunxian$collectHintProducts());
    }

    @Inject(method = "tryRestock", at = @At("RETURN"))
    private void yunxian$popRestockProduct(CallbackInfo ci) {
        GaugeProductHints.pop();
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void yunxian$writeProducts(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket,
            CallbackInfo ci) {
        FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
        if (!self.isActive() || self.slot == null)
            return;

        String suffix = self.slot.name();
        ListTag products = new ListTag();
        for (ItemStack stack : yunxian$secondary()) {
            if (!stack.isEmpty())
                products.add(stack.saveOptional(registries));
        }
        if (!products.isEmpty())
            nbt.put(YUNXIAN_PRODUCTS_KEY + suffix, products);

        if (yunxian$declaredProductIncluded)
            nbt.putBoolean(YUNXIAN_DECLARED_INCLUDED_KEY + suffix, true);

        ListTag arrangement = new ListTag();
        for (ItemStack stack : yunxian$getDisplayArrangement())
            arrangement.add(stack.saveOptional(registries));
        if (!arrangement.isEmpty()) {
            nbt.put(YUNXIAN_ARRANGEMENT_KEY + suffix, arrangement);
            List<Integer> counts = yunxian$getDisplayCounts();
            int[] countArray = new int[counts.size()];
            for (int i = 0; i < countArray.length; i++)
                countArray[i] = counts.get(i);
            nbt.putIntArray(YUNXIAN_ARRANGEMENT_COUNTS_KEY + suffix, countArray);
        }
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void yunxian$readProducts(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket,
            CallbackInfo ci) {
        FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
        if (self.slot == null)
            return;

        String suffix = self.slot.name();
        List<ItemStack> products = new ArrayList<>();
        if (nbt.contains(YUNXIAN_PRODUCTS_KEY + suffix, Tag.TAG_LIST)) {
            ListTag list = nbt.getList(YUNXIAN_PRODUCTS_KEY + suffix, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++)
                products.add(ItemStack.parseOptional(registries, list.getCompound(i)));
        }
        yunxian$products = List.copyOf(products);

        yunxian$declaredProductIncluded = nbt.contains(YUNXIAN_DECLARED_INCLUDED_KEY + suffix)
                && nbt.getBoolean(YUNXIAN_DECLARED_INCLUDED_KEY + suffix);

        List<ItemStack> arrangement = new ArrayList<>();
        if (nbt.contains(YUNXIAN_ARRANGEMENT_KEY + suffix, Tag.TAG_LIST)) {
            ListTag list = nbt.getList(YUNXIAN_ARRANGEMENT_KEY + suffix, Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(9, list.size()); i++) {
                // 旧存档里可能存过数量 > 99 的栈（1.0.17-beta.1 那版会因此存盘崩服），读回来时先夹到 1。
                ItemStack stack = ItemStack.parseOptional(registries, list.getCompound(i));
                arrangement.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
            }
        }
        yunxian$displayArrangement = List.copyOf(arrangement);

        List<Integer> counts = new ArrayList<>();
        if (nbt.contains(YUNXIAN_ARRANGEMENT_COUNTS_KEY + suffix, Tag.TAG_INT_ARRAY)) {
            for (int count : nbt.getIntArray(YUNXIAN_ARRANGEMENT_COUNTS_KEY + suffix))
                counts.add(count);
        }
        yunxian$displayCounts = yunxian$sanitizeCounts(counts, yunxian$displayArrangement);
    }

    /**
     * 仪表请求要带的产物提示：第二界面右侧 12 格里配的东西，加上仪表自己声明的产物
     * （{@code getFilter()}，也就是那个只读大格显示的物品），一共 13 个位置。
     *
     * <p>只有声明产物与 12 格全空时才返回空表，仪表发的包裹就跟原版一样不带产物信息，链接站会无视。</p>
     */
    @Unique
    private List<ItemStack> yunxian$collectHintProducts() {
        List<ItemStack> products = new ArrayList<>();
        ItemStack declared = ((FactoryPanelBehaviour) (Object) this).getFilter();
        if (yunxian$declaredProductIncluded && declared != null && !declared.isEmpty())
            products.add(declared.copyWithCount(1));
        for (ItemStack stack : yunxian$secondary()) {
            if (stack.isEmpty())
                continue;
            boolean duplicate = products.stream()
                    .anyMatch(existing -> ItemStack.isSameItemSameComponents(existing, stack));
            if (duplicate)
                continue;
            products.add(stack.copyWithCount(1));
        }
        return List.copyOf(products);
    }
}
