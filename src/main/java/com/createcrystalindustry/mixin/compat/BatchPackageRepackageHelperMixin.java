package com.createcrystalindustry.mixin.compat;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.resonance.PackageProducts;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * 兼容「机械动力：改进」（createimp）的批量理包机（{@code BatchPackageRepackageHelper}）。
 *
 * <p>本模组的产物提示是 {@code orderedCrafts} 里 {@code count = 0} 的标记条目。
 * 批量理包机把它们当作合成配方逐条按 {@code requestedBatches = entry.count()} 计算，提示订单
 * 因此 0 输出；而 {@code BatchRepackagerBlockEntity#attemptToRepackage} 随后会把原订单的所有包裹
 * 都删掉——包裹直接消失。这里在入口识别「只含提示」的上下文，改走普通物料重打包，并给输出包
 * 回挂提示，等价于 Create 自带理包机在本模组 {@code PackageRepackageHelperMixin} 下的处理。</p>
 *
 * <p>如果上下文同时含真配方和提示（其它模组拼出来的混合订单），原方法只会把真配方打进输出包；
 * 这里在返回时把提示补到没有配方上下文的输出包上，真配方包保留自己的 {@code singleRecipe} 上下文。</p>
 */
@Mixin(targets = "com.molox.createimp.block.batch_repackager.BatchPackageRepackageHelper", remap = false)
public abstract class BatchPackageRepackageHelperMixin {

    @Shadow
    public abstract List<BigItemStack> repackPlainMaterials(InventorySummary summary, String address,
            int orderId);

    @Inject(method = "repackBasedOnRecipes", at = @At("HEAD"), cancellable = true)
    private void yunxian$hintOnlyAsPlain(InventorySummary summary, PackageOrderWithCrafts order, String address,
            int orderId, RandomSource random, CallbackInfoReturnable<List<BigItemStack>> cir) {
        if (!PackageProducts.isHintOnly(order))
            return;

        List<BigItemStack> boxes = this.repackPlainMaterials(summary, address, orderId);
        yunxian$attachHint(boxes, order, orderId);
        cir.setReturnValue(boxes);
    }

    @Inject(method = "repackBasedOnRecipes", at = @At("RETURN"))
    private void yunxian$reapplyHint(InventorySummary summary, PackageOrderWithCrafts order, String address,
            int orderId, RandomSource random, CallbackInfoReturnable<List<BigItemStack>> cir) {
        if (!yunxian$hasHintEntries(order))
            return;

        yunxian$attachHint(cir.getReturnValue(), order, orderId);
    }

    @Unique
    private static boolean yunxian$hasHintEntries(@Nullable PackageOrderWithCrafts order) {
        if (order == null)
            return false;
        for (CraftingEntry entry : order.orderedCrafts())
            if (entry.count() <= 0)
                return true;
        return false;
    }

    @Unique
    private static void yunxian$attachHint(@Nullable List<BigItemStack> boxes, PackageOrderWithCrafts hint,
            int fallbackOrderId) {
        if (boxes == null)
            return;
        for (BigItemStack entry : boxes) {
            ItemStack stack = entry.stack;
            PackageOrderWithCrafts existing = PackageItem.getOrderContext(stack);
            if (existing != null && !existing.orderedCrafts()
                    .isEmpty() && !PackageProducts.isHintOnly(existing))
                continue;
            if (PackageItem.getOrderId(stack) == -1) {
                PackageItem.setOrder(stack, fallbackOrderId, 0, true, 0, true, hint);
            } else {
                PackageItem.setOrder(stack, PackageItem.getOrderId(stack), PackageItem.getLinkIndex(stack),
                        PackageItem.isFinalLink(stack), PackageItem.getIndex(stack), PackageItem.isFinal(stack),
                        hint);
            }
        }
    }
}
