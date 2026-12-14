package com.createcrystalindustry.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.createcrystalindustry.network.SetGaugeProductsPayload;
import com.createcrystalindustry.registry.ModMenus;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IUniversalRecipeTransferHandler;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 工厂仪表第二界面（产物配置）对 JEI 的「+」按钮：清空右侧 12 格，再把配方自己的产物填进去。
 *
 * <p>产物一律从 JEI 画出来的 <em>输出槽</em> 里读，而不是 {@code recipe.getResultItem()}：
 * 机械动力的加工类配方（研磨、粉碎、挤压……）会在输出槽里额外列出「概率产物」，
 * 多产物配方也各自占一个输出槽，这样两边都能读到。</p>
 */
@MethodsReturnNonnullByDefault
public class FactoryGaugeProductsTransferHandler implements IUniversalRecipeTransferHandler<FactoryGaugeProductsMenu> {

    @Override
    public Class<? extends FactoryGaugeProductsMenu> getContainerClass() {
        return FactoryGaugeProductsMenu.class;
    }

    @Override
    public Optional<MenuType<FactoryGaugeProductsMenu>> getMenuType() {
        return Optional.of(ModMenus.FACTORY_GAUGE_PRODUCTS.get());
    }

    @Override
    @Nullable
    public IRecipeTransferError transferRecipe(FactoryGaugeProductsMenu container, Object recipe,
                                               IRecipeSlotsView recipeSlots, Player player,
                                               boolean maxTransfer, boolean doTransfer) {
        // 幽灵槽位只存在于界面这一侧，服务端那份由 SetGaugeProductsPayload 同步过去
        if (!player.level().isClientSide())
            return null;

        List<ItemStack> products = collectProducts(recipeSlots);
        if (products.isEmpty())
            return new NoProductsError(Component.translatable(
                    "create_crystal_industry.gui.factory_gauge_products.no_products"));

        if (!doTransfer)
            return null;

        container.applyProducts(products);
        PacketDistributor.sendToServer(new SetGaugeProductsPayload(products));
        return null;
    }

    /** 读所有输出槽：多产物、概率产物都在这里；同一物品只记一次，超过 12 个截断。 */
    private static List<ItemStack> collectProducts(IRecipeSlotsView recipeSlots) {
        List<ItemStack> products = new ArrayList<>();
        for (IRecipeSlotView slot : recipeSlots.getSlotViews(RecipeIngredientRole.OUTPUT)) {
            ItemStack stack = slot.getDisplayedItemStack()
                    .orElseGet(() -> slot.getItemStacks().findFirst().orElse(ItemStack.EMPTY));
            if (stack.isEmpty())
                continue;
            boolean duplicate = products.stream()
                    .anyMatch(existing -> ItemStack.isSameItemSameComponents(existing, stack));
            if (duplicate)
                continue;
            products.add(stack.copyWithCount(1));
            if (products.size() >= FactoryGaugeProductsMenu.PRODUCT_SLOTS)
                break;
        }
        return products;
    }

    /** JEI 的 API 包里没有现成的「带一行文字的转移错误」，这里自己实现一个。 */
    private record NoProductsError(Component message) implements IRecipeTransferError {

        @Override
        public Type getType() {
            return Type.USER_FACING;
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.add(message);
        }
    }
}
