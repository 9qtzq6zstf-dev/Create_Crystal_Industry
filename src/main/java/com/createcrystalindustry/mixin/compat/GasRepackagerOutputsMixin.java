package com.createcrystalindustry.mixin.compat;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.resonance.CompatReflection;
import com.createcrystalindustry.resonance.PackageProducts;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * 机巧新生的气体混合理包（{@code createMixedOrderOutput}）最终只把 orderContext 挂在最后
 * 一个输出包上，且 budget.planItems 会把 count=0 的提示条目丢掉。这里从输入包裹取出提示，
 * 在方法返回时挂回所有非配方输出包（配方包保留自己的 singleRecipe 上下文）。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.content.airtights.gaspackager.gasrepackager.GasRepackagerOutputs", remap = false)
public abstract class GasRepackagerOutputsMixin {

    @Inject(method = "createMixedOrderOutput(ILjava/util/List;JLnet/minecraft/util/RandomSource;)Lnet/ty/createcraftedbeginning/content/airtights/gaspackager/gasrepackager/GasRepackagerOutputs$OutputResult;",
            at = @At("RETURN"))
    private static void yunxian$reapplyHint(int orderId, List<?> candidates, long ambientPressurePa,
            RandomSource random, CallbackInfoReturnable<Object> cir) {
        PackageOrderWithCrafts hint = null;
        for (Object candidate : candidates) {
            if (!(CompatReflection.invokeNoArg(candidate, "box") instanceof ItemStack box))
                continue;
            PackageOrderWithCrafts context = PackageItem.getOrderContext(box);
            if (PackageProducts.isHintOnly(context)) {
                hint = context;
                break;
            }
        }
        if (hint == null)
            return;
        Object result = cir.getReturnValue();
        if (!(CompatReflection.invokeNoArg(result, "packages") instanceof List<?> packages))
            return;
        for (Object entry : packages) {
            if (!(entry instanceof BigItemStack big))
                continue;
            ItemStack stack = big.stack;
            PackageOrderWithCrafts existing = PackageItem.getOrderContext(stack);
            if (existing != null && !existing.orderedCrafts().isEmpty() && !PackageProducts.isHintOnly(existing))
                continue;
            if (PackageItem.getOrderId(stack) == -1) {
                PackageItem.setOrder(stack, orderId, 0, true, 0, true, hint);
            } else {
                PackageItem.setOrder(stack, PackageItem.getOrderId(stack), PackageItem.getLinkIndex(stack),
                        PackageItem.isFinalLink(stack), PackageItem.getIndex(stack), PackageItem.isFinal(stack), hint);
            }
        }
    }
}
