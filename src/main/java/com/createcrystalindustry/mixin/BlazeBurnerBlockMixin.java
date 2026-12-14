package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.item.NightVisionGogglesItem;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让烈焰人燃烧室也能戴上我们的夜视仪护目镜，与 {@link FrogportBlockEntityMixin}、{@link ArmBlockMixin}
 * 同一思路：把 {@code BlazeBurnerBlock#useItemOn} 里那句精确比较的 {@code AllItems.GOGGLES.isIn(stack)} 拓宽。
 * <p>
 * 与另外两处不同的地方：
 * <ul>
 *   <li>上游的判据是 {@code isIn(stack) && heat != HeatLevel.NONE}。热量为 {@code NONE} 时炉子里根本没有
 *       烈焰人，原版也戴不上，所以我们的物品这时同样不能当护目镜用——handler 里原样返回
 *       {@code entry.isIn(stack)}，不改变原版在空炉子上的任何分支；</li>
 *   <li>上游的 lambda 里有 {@code if (bbte.goggles) return PASS_TO_DEFAULT_BLOCK_INTERACTION}，也就是
 *       已经戴着时再右键会「什么都不做」。为了让我们的物品在这种情况下也走同一条路，热量不为
 *       {@code NONE} 时 handler 一律返回 {@code true}（相当于「手里就是一把护目镜」），
 *       是否真的戴上交给上游的 lambda 判断；</li>
 *   <li>燃烧室还有一条<b>空手取下护目镜</b>的分支（同方法 L141-148），取下时要连带清掉我们的标记，
 *       否则模型会一直停在我们那一支上——由方法 RETURN 处的注入统一兜底。</li>
 * </ul>
 */
@Mixin(BlazeBurnerBlock.class)
public abstract class BlazeBurnerBlockMixin {

    @Redirect(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;"
                    + "Lnet/minecraft/world/phys/BlockHitResult;)"
                    + "Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tterrag/registrate/util/entry/ItemEntry;"
                            + "isIn(Lnet/minecraft/world/item/ItemStack;)Z"
            )
    )
    // 参数顺序是 Mixin 的硬性约定：先被重定向调用自身的参数（接收者 ItemEntry、实参 ItemStack），
    // 再是被注入方法 useItemOn 的完整参数表（顺序与声明一致），见 ArmBlockMixin 里踩过的坑。
    private boolean yunxian$acceptNightVisionGoggles(
            ItemEntry<?> entry, ItemStack stack,
            ItemStack targetStack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        boolean createGoggles = entry.isIn(stack);
        boolean nightVisionGoggles = stack.getItem() instanceof NightVisionGogglesItem;
        if (!createGoggles && !nightVisionGoggles)
            return false;
        // 空炉子：原版戴不上，我们的也当不了护目镜
        if (state.getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.NONE)
            return createGoggles;
        // 只在那次「真的装上」里记标记；已经戴着（Create 的或我们的）就交给上游 lambda 去 PASS
        if (nightVisionGoggles) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof BlazeBurnerBlockEntity burner
                    && !burner.goggles
                    && blockEntity instanceof NightVisionGogglesHolder holder)
                holder.yunxian$setNightVisionGoggles(true);
        }
        return true;
    }

    /** 空手取下 Create 护目镜时（上游把 {@code goggles} 置回 false），顺带把「戴的是夜视仪」也清掉。 */
    @Inject(
            method = "useItemOn(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/entity/player/Player;"
                    + "Lnet/minecraft/world/InteractionHand;"
                    + "Lnet/minecraft/world/phys/BlockHitResult;)"
                    + "Lnet/minecraft/world/ItemInteractionResult;",
            at = @At("RETURN")
    )
    private void yunxian$clearNightVisionWhenRemoved(
            ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult,
            CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (level.getBlockEntity(pos) instanceof BlazeBurnerBlockEntity burner
                && !burner.goggles
                && burner instanceof NightVisionGogglesHolder holder)
            holder.yunxian$setNightVisionGoggles(false);
    }
}
