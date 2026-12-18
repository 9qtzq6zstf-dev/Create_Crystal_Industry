package com.createcrystalindustry.mixin.compat;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.resonance.CompatReflection;
import com.createcrystalindustry.resonance.PackageProducts;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;

import net.minecraft.world.item.ItemStack;

/**
 * 流体包裹理包（{@code ResourceRepackagingPlan}）会逐条校验 crafts、按 crafts 分组：
 * 产物提示是 count=0 的 CraftingEntry，会被它当成真实配方（甚至因为产物是流体 key 而抛
 * 「resource ingredients cannot be repacked as crafting items」或冲突异常）。
 * 这里让规划阶段看不到提示条目，finish 后再把提示挂回所有非配方输出包。
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.packageResource.ResourceRepackagingPlan", remap = false)
public abstract class FluidResourceRepackagingPlanMixin {

    @Unique
    private PackageOrderWithCrafts yunxian$hint;

    // 注意：构造器里的 @Inject 若放在 HEAD，位于 super() 之前，处理器必须是 static；
    // 这里要写实例字段 yunxian$hint，所以放在 RETURN。
    @Inject(method = "<init>(ILjava/util/List;)V", at = @At("RETURN"))
    private void yunxian$captureHint(int orderId, List<?> inspections, CallbackInfo ci) {
        for (Object inspection : inspections) {
            if (!(CompatReflection.invokeNoArg(inspection, "packageStack") instanceof ItemStack box))
                continue;
            PackageOrderWithCrafts context = PackageItem.getOrderContext(box);
            if (PackageProducts.isHintOnly(context)) {
                this.yunxian$hint = context;
                return;
            }
        }
    }

    @Redirect(method = "<init>(ILjava/util/List;)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/logistics/box/PackageItem;getOrderContext(Lnet/minecraft/world/item/ItemStack;)Lcom/simibubi/create/content/logistics/stockTicker/PackageOrderWithCrafts;"))
    private static PackageOrderWithCrafts yunxian$stripHintCrafts(ItemStack source) {
        PackageOrderWithCrafts context = PackageItem.getOrderContext(source);
        if (!PackageProducts.isHintOnly(context))
            return context;
        return new PackageOrderWithCrafts(context.orderedStacks(), List.of());
    }

    @Inject(method = "finish(ILjava/util/List;Ljava/util/List;)Ljava/util/List;", at = @At("RETURN"))
    private void yunxian$reapplyHint(int orderId, List<?> recipes, List<?> remainder,
            CallbackInfoReturnable<List<BigItemStack>> cir) {
        if (this.yunxian$hint == null || cir.getReturnValue() == null)
            return;
        for (BigItemStack entry : cir.getReturnValue()) {
            ItemStack stack = entry.stack;
            PackageOrderWithCrafts existing = PackageItem.getOrderContext(stack);
            if (existing != null && !existing.orderedCrafts().isEmpty() && !PackageProducts.isHintOnly(existing))
                continue;
            if (PackageItem.getOrderId(stack) == -1) {
                PackageItem.setOrder(stack, orderId, 0, true, 0, true, this.yunxian$hint);
            } else {
                PackageItem.setOrder(stack, PackageItem.getOrderId(stack), PackageItem.getLinkIndex(stack),
                        PackageItem.isFinalLink(stack), PackageItem.getIndex(stack), PackageItem.isFinal(stack),
                        this.yunxian$hint);
            }
        }
    }
}
