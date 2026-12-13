package com.minecart.yunxian.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.minecart.yunxian.factory.PanelProductConfig;
import com.minecart.yunxian.resonance.GaugeProductHints;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * 给工厂仪表面板挂上「主产物 + 最多 12 个副产物」的配置（第二界面）。
 *
 * <p>数据写在面板 NBT 的外层：面板自己的数据由一个按槽位命名的 {@code panelTag} 承载，
 * 这里直接用 {@code 键名$槽位名} 的扁平键，避免改 Create 的 panelTag 结构。同一台方块
 * 最多四块面板共用外层 NBT，所以键名带槽位后缀。</p>
 *
 * <p>同时替换第一版「产物＝输出槽物品」的提示：现在只有<b>配了产物</b>的仪表请求才带产物
 * 提示，没配就不带（共振链接站会无视这种包裹）。</p>
 */
@Mixin(FactoryPanelBehaviour.class)
public abstract class FactoryPanelBehaviourMixin implements PanelProductConfig {

    @Unique
    private static final String YUNXIAN_MAIN_KEY = "YunxianMainProduct$";
    @Unique
    private static final String YUNXIAN_PRODUCTS_KEY = "YunxianProducts$";
    @Unique
    private static final String YUNXIAN_ARRANGEMENT_KEY = "YunxianArrangement$";
    @Unique
    private static final int YUNXIAN_MAX_SECONDARY = 12;

    @Unique
    private ItemStack yunxian$mainProduct = ItemStack.EMPTY;

    @Unique
    private List<ItemStack> yunxian$products = List.of();

    @Unique
    private List<ItemStack> yunxian$displayArrangement = List.of();

    @Override
    public ItemStack yunxian$getMainProduct() {
        return yunxian$main();
    }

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
    public void yunxian$setDisplayArrangement(List<ItemStack> stacks) {
        List<ItemStack> copy = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = stacks != null && i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY;
            copy.add(stack == null ? ItemStack.EMPTY : stack.copy());
        }
        yunxian$displayArrangement = List.copyOf(copy);
    }

    /**
     * 惰性初始化：Mixin 的 {@code @Unique} 字段初值在这个目标类上不一定可靠（新放置的仪表
     * 从没走过 {@code read} 时字段会是 null），所以每次取用前补一次。
     */
    @Unique
    private ItemStack yunxian$main() {
        if (yunxian$mainProduct == null)
            yunxian$mainProduct = ItemStack.EMPTY;
        return yunxian$mainProduct;
    }

    @Unique
    private List<ItemStack> yunxian$secondary() {
        if (yunxian$products == null)
            yunxian$products = List.of();
        return yunxian$products;
    }

    @Override
    public void yunxian$setMainProduct(ItemStack stack) {
        yunxian$mainProduct = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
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
        ItemStack main = yunxian$main();
        if (!main.isEmpty())
            nbt.put(YUNXIAN_MAIN_KEY + suffix, main.saveOptional(registries));

        ListTag products = new ListTag();
        for (ItemStack stack : yunxian$secondary()) {
            if (!stack.isEmpty())
                products.add(stack.saveOptional(registries));
        }
        if (!products.isEmpty())
            nbt.put(YUNXIAN_PRODUCTS_KEY + suffix, products);

        ListTag arrangement = new ListTag();
        for (ItemStack stack : yunxian$getDisplayArrangement())
            arrangement.add(stack.saveOptional(registries));
        if (!arrangement.isEmpty())
            nbt.put(YUNXIAN_ARRANGEMENT_KEY + suffix, arrangement);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void yunxian$readProducts(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket,
            CallbackInfo ci) {
        FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
        if (self.slot == null)
            return;

        String suffix = self.slot.name();
        yunxian$mainProduct = nbt.contains(YUNXIAN_MAIN_KEY + suffix)
                ? ItemStack.parseOptional(registries, nbt.getCompound(YUNXIAN_MAIN_KEY + suffix))
                : ItemStack.EMPTY;

        List<ItemStack> products = new ArrayList<>();
        if (nbt.contains(YUNXIAN_PRODUCTS_KEY + suffix, Tag.TAG_LIST)) {
            ListTag list = nbt.getList(YUNXIAN_PRODUCTS_KEY + suffix, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++)
                products.add(ItemStack.parseOptional(registries, list.getCompound(i)));
        }
        yunxian$products = List.copyOf(products);

        List<ItemStack> arrangement = new ArrayList<>();
        if (nbt.contains(YUNXIAN_ARRANGEMENT_KEY + suffix, Tag.TAG_LIST)) {
            ListTag list = nbt.getList(YUNXIAN_ARRANGEMENT_KEY + suffix, Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(9, list.size()); i++)
                arrangement.add(ItemStack.parseOptional(registries, list.getCompound(i)));
        }
        yunxian$displayArrangement = List.copyOf(arrangement);
    }

    @Unique
    private List<ItemStack> yunxian$collectHintProducts() {
        List<ItemStack> products = new ArrayList<>();
        ItemStack main = yunxian$main();
        if (!main.isEmpty())
            products.add(main.copyWithCount(1));
        for (ItemStack stack : yunxian$secondary())
            if (!stack.isEmpty())
                products.add(stack.copyWithCount(1));
        return products;
    }
}
