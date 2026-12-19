package com.createcrystalindustry.compat;

import java.util.ArrayList;
import java.util.List;

import com.createcrystalindustry.client.factory.FactoryGaugeProductsScreen;
import com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket;

import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * 工厂仪表第二界面 12 格产物栏的 JEI 拖拽：只处理流体与气体，分别转成
 * 「流体包裹」的流体 key 物品与「机巧新生」的虚拟气体物品后写入幽灵槽。
 *
 * <p>物品拖拽继续由 Create 自带的 {@code GhostIngredientHandler} 处理（它只认
 * {@code VanillaTypes.ITEM_STACK}），两者处理的对象不重叠，可同时注册在同一个界面上。</p>
 */
public class FactoryGaugeProductsGhostHandler
        implements IGhostIngredientHandler<FactoryGaugeProductsScreen> {

    /** Create 的 GhostItemMenu 先放 36 个玩家物品栏槽位，幽灵槽从 36 开始。 */
    private static final int PLAYER_SLOTS = 36;

    @Override
    public <I> List<Target<I>> getTargetsTyped(FactoryGaugeProductsScreen gui,
                                               ITypedIngredient<I> ingredient, boolean doStart) {
        ItemStack key = keyOf(ingredient.getIngredient());
        if (key.isEmpty())
            return List.of();

        List<Target<I>> targets = new ArrayList<>();
        List<Slot> slots = gui.getMenu().slots;
        for (int i = PLAYER_SLOTS; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (!slot.isActive())
                continue;
            Rect2i area = new Rect2i(gui.getGuiLeft() + slot.x, gui.getGuiTop() + slot.y, 16, 16);
            targets.add(new KeyTarget<>(gui, area, i - PLAYER_SLOTS));
        }
        return targets;
    }

    @Override
    public void onComplete() {}

    @Override
    public boolean shouldHighlightTargets() {
        return true;
    }

    private static <I> ItemStack keyOf(I ingredient) {
        if (ingredient instanceof FluidStack fluid)
            return PackageKeyCompat.fluidKey(fluid);
        if (PackageKeyCompat.isGasStack(ingredient))
            return PackageKeyCompat.gasKey(ingredient);
        return ItemStack.EMPTY;
    }

    private static final class KeyTarget<I> implements Target<I> {

        private final FactoryGaugeProductsScreen gui;
        private final Rect2i area;
        private final int ghostSlot;

        private KeyTarget(FactoryGaugeProductsScreen gui, Rect2i area, int ghostSlot) {
            this.gui = gui;
            this.area = area;
            this.ghostSlot = ghostSlot;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public void accept(I ingredient) {
            ItemStack key = keyOf(ingredient);
            if (key.isEmpty())
                return;
            gui.getMenu().ghostInventory.setStackInSlot(ghostSlot, key);
            gui.getMenu().getSlot(PLAYER_SLOTS + ghostSlot).setChanged();
            CatnipServices.NETWORK.sendToServer(new GhostItemSubmitPacket(key, ghostSlot));
        }
    }
}
