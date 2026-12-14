package com.createcrystalindustry.mixin;

import java.util.ArrayList;
import java.util.UUID;
import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.google.common.collect.Multimap;
import com.createcrystalindustry.resonance.GaugeProductHints;
import com.createcrystalindustry.resonance.PackageProducts;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.simibubi.create.content.logistics.packagerLink.LogisticsManager;
import com.simibubi.create.content.logistics.stockTicker.PackageOrder;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

import org.apache.commons.lang3.mutable.MutableBoolean;
import net.createmod.catnip.data.Pair;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;


/**
 * 让<b>同一个订单的每一个包裹</b>都带上「目标产物」提示。
 *
 * <p>Create 的做法是「订单细节只挂第一个包裹」：{@code findPackagersForRequest} 在第 168 行
 * （{@code if (processedCount > 0 && usedIndex == -1) context = null;}）把上下文清空，理由是
 * 解包时靠第一包做「碎片判定」（defrag）。后果是：输入物品分散在多个容器/多台打包机时，
 * 第二包起既没有配方信息，包裹提示框也显示不出目标产物。</p>
 *
 * <p>这里不改「第一包带真上下文」的约定，只在后续包裹拿到 {@code null} 上下文时，补上一个
 * <b>只含产物提示</b>的上下文：{@code CraftingEntry.count = 0} 是本模组的产物提示标记
 * （真实合成网格的次数恒 ≥ 1），Create 的重打包机 {@code repackBasedOnRecipes} 会按
 * {@code count} 循环 0 次，因此对拆包/重打包逻辑是惰性的。</p>
 */
@Mixin(LogisticsManager.class)
public abstract class LogisticsManagerMixin {

    /** 当前这次分派请求对应的原始订单，供 {@code @Redirect} 使用（静态方法里没有别的通道）。 */
    private static final ThreadLocal<PackageOrderWithCrafts> yunxian$order = new ThreadLocal<>();

    @Inject(method = "findPackagersForRequest", at = @At("HEAD"))
    private static void yunxian$captureOrder(UUID freqId, PackageOrderWithCrafts order,
            @Nullable IdentifiedInventory ignoredHandler, String address,
            CallbackInfoReturnable<Multimap<PackagerBlockEntity, PackagingRequest>> cir) {
        yunxian$order.set(order);
    }

    @Inject(method = "findPackagersForRequest", at = @At("RETURN"))
    private static void yunxian$clearOrder(UUID freqId, PackageOrderWithCrafts order,
            @Nullable IdentifiedInventory ignoredHandler, String address,
            CallbackInfoReturnable<Multimap<PackagerBlockEntity, PackagingRequest>> cir) {
        yunxian$order.remove();
    }

    /**
     * 把 {@code null} 上下文换成「只含产物提示」的上下文，让同订单的后续包裹也带提示。
     */
    @Redirect(
            method = "findPackagersForRequest",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/logistics/packagerLink/LogisticallyLinkedBehaviour;processRequest(Lnet/minecraft/world/item/ItemStack;ILjava/lang/String;ILorg/apache/commons/lang3/mutable/MutableBoolean;ILcom/simibubi/create/content/logistics/stockTicker/PackageOrderWithCrafts;Lcom/simibubi/create/content/logistics/packager/IdentifiedInventory;)Lnet/createmod/catnip/data/Pair;"))
    private static Pair<PackagerBlockEntity, PackagingRequest> yunxian$fillContext(LogisticallyLinkedBehaviour link,
            ItemStack stack, int amount, String address, int linkIndex, MutableBoolean finalLink, int orderId,
            PackageOrderWithCrafts context, @Nullable IdentifiedInventory ignoredHandler) {
        boolean hasCrafts = context != null && !context.orderedCrafts()
                .isEmpty();
        PackageOrderWithCrafts effective = hasCrafts ? context : yunxian$hintOnlyOrder();
        if (effective == null)
            effective = context;
        return link.processRequest(stack, amount, address, linkIndex, finalLink, orderId, effective, ignoredHandler);
    }

    /** 由原始订单解析出的产物提示（{@code count = 0}）组成的上下文；解析不出产物时返回 {@code null}。 */
    @Nullable
    private static PackageOrderWithCrafts yunxian$hintOnlyOrder() {
        PackageOrderWithCrafts order = yunxian$order.get();
        if (order == null)
            return null;

        List<ItemStack> products = PackageProducts.resolve(yunxian$level(), order);
        // 工厂仪表下的是「原料」而不是合成网格：产物是玩家在仪表第二界面配的主产物 + 副产物。
        List<ItemStack> gaugeProducts = GaugeProductHints.current();
        if (!gaugeProducts.isEmpty()) {
            List<ItemStack> merged = new ArrayList<>(products);
            merged.addAll(gaugeProducts);
            products = merged;
        }
        if (products.isEmpty())
            return null;

        // 合成订单也要补：后续包裹里虽然装的是原料，但下游（提示框、共振链接站）要的是产物。
        // 这里给的是「只含产物提示」的上下文——末尾的空标记条目让 hasCraftingInformation 保持
        // false，机械合成器的拆包处理器不会把它误当 9 格网格，仍按原逻辑摆原料。
        return PackageProducts.hintContext(order, products);
    }

    @Nullable
    private static Level yunxian$level() {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.overworld();
    }
}
