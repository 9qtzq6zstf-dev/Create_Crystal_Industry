package com.createcrystalindustry.mixin;

import com.createcrystalindustry.duck.MechanicalArmGogglesAccess;
import com.createcrystalindustry.duck.NightVisionGogglesHolder;
import com.createcrystalindustry.item.NightVisionGogglesItem;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 让动力臂也能戴上我们的夜视仪护目镜，与 {@link FrogportBlockEntityMixin} 同一思路：
 * 把 {@code ArmBlock#useItemOn} 里那句精确比较的 {@code AllItems.GOGGLES.isIn(stack)} 拓宽。
 * <p>
 * 两处与蛙港不同、必须处理的细节：
 * <ul>
 *   <li>上游这里<b>没有</b> {@code !goggles} 守卫（{@code goggles} 的检查在 lambda 里），所以不能在
 *       handler 里无条件置位——已经戴着 Create 护目镜时那一句 {@code isIn} 同样会命中，必须先用
 *       {@link MechanicalArmGogglesAccess} 确认还没装过；</li>
 *   <li>动力臂的这套逻辑是服务端与客户端都会跑的（手持物品的取回分支两端都判），所以标记在两端都会被打上，
 *       正好省掉一次自行同步。</li>
 * </ul>
 */
@Mixin(ArmBlock.class)
public abstract class ArmBlockMixin {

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
    // 参数顺序是 Mixin 的硬性约定：先是被重定向的调用自身参数（接收者 ItemEntry、实参 ItemStack），
    // 然后才是被注入方法 useItemOn 的完整参数表（顺序与声明一致）。写成「(Level, BlockPos, ...)」
    // 会被 Mixin 判成签名不合法，客户端在 mod 加载阶段直接崩。
    private boolean yunxian$acceptNightVisionGoggles(
            ItemEntry<?> entry, ItemStack stack,
            ItemStack targetStack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (entry.isIn(stack))
            return true;
        if (!(stack.getItem() instanceof NightVisionGogglesItem))
            return false;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof NightVisionGogglesHolder holder
                && blockEntity instanceof MechanicalArmGogglesAccess access
                && !access.yunxian$hasCreateGoggles())
            holder.yunxian$setNightVisionGoggles(true);
        return true;
    }
}
