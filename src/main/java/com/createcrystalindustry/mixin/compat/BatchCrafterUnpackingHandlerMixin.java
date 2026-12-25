package com.createcrystalindustry.mixin.compat;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.createcrystalindustry.block.ResonanceLinkBlock;
import com.createcrystalindustry.blockentity.ResonanceLinkBlockEntity;
import com.createcrystalindustry.resonance.PackageProducts;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 兼容「机械动力：改进」（createimp）的批量合成器拆包处理器（{@code BatchCrafterUnpackingHandler}）。
 *
 * <p>createimp 会把「{@code orderedCrafts} 非空」的包裹一律当成批合成订单：本模组的产物提示是
 * {@code count = 0} 的标记条目，既不会被批量合成消耗，又会在 {@code unpack(simulate = true)} 里
 * 谎报可拆，在 {@code processBatchPackage} 里什么都不做，包裹会卡在打包机里或被吞。</p>
 *
 * <p>这里把「只含提示」的上下文按「没有上下文」处理：{@code unpack} 走 Create 默认拆包；
 * {@code processBatchPackage} 不再按批合成处理，而是复刻 Create
 * {@code PackagerBlockEntity#unwrapBox} 的普通拆包流程（含通知贴着的共振链接站），
 * 让提示包裹经过批量合成器时与经过普通方块一致。</p>
 */
@Mixin(targets = "com.molox.createimp.block.batch_mechanical_crafter.BatchCrafterUnpackingHandler", remap = false)
public abstract class BatchCrafterUnpackingHandlerMixin {

    @Inject(method = "unpack", at = @At("HEAD"), cancellable = true)
    private void yunxian$unpackHintAsPlain(Level level, BlockPos pos, BlockState state, Direction side,
            List<ItemStack> items, @Nullable PackageOrderWithCrafts orderContext, boolean simulate,
            CallbackInfoReturnable<Boolean> cir) {
        if (!PackageProducts.isHintOnly(orderContext))
            return;

        cir.setReturnValue(UnpackingHandler.DEFAULT.unpack(level, pos, state, side, items, null, simulate));
    }

    @Inject(method = "processBatchPackage", at = @At("HEAD"), cancellable = true)
    private static void yunxian$processHintAsPlain(PackagerBlockEntity packager, @Coerce Object crafter,
            CallbackInfo ci) {
        ItemStack box = packager.heldBox;
        if (box.isEmpty())
            return;

        PackageOrderWithCrafts orderContext = PackageItem.getOrderContext(box);
        if (!PackageProducts.isHintOnly(orderContext))
            return;
        ci.cancel();

        Level level = packager.getLevel();
        if (level == null || level.isClientSide)
            return;

        List<ItemStack> items = ItemHelper.getNonEmptyStacks(PackageItem.getContents(box));
        if (items.isEmpty())
            return;

        Direction facing = packager.getBlockState()
                .getOptionalValue(PackagerBlock.FACING)
                .orElse(Direction.UP);
        BlockPos target = packager.getBlockPos()
                .relative(facing.getOpposite());
        BlockState targetState = level.getBlockState(target);
        UnpackingHandler handler = UnpackingHandler.REGISTRY.get(targetState);
        UnpackingHandler toUse = handler != null ? handler : UnpackingHandler.DEFAULT;
        boolean unpacked = toUse.unpack(level, target, targetState, facing, items, null, false);
        if (!unpacked)
            return;

        packager.previouslyUnwrapped = box;
        packager.heldBox = ItemStack.EMPTY;
        packager.animationInward = true;
        packager.animationTicks = PackagerBlockEntity.CYCLE;
        packager.notifyUpdate();

        BlockPos linkPos = ResonanceLinkBlock.findAttached(level, packager.getBlockPos());
        if (linkPos != null && level.getBlockEntity(linkPos) instanceof ResonanceLinkBlockEntity link)
            link.onPackageContents(box);
    }
}
