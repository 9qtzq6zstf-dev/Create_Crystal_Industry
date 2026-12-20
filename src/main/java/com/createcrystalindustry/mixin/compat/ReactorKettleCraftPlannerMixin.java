package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.compat.HeatlessReactorKettleCompat;
import com.createcrystalindustry.resonance.CompatReflection;

import java.util.Optional;

import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 机巧新生的气密反应釜只在自己的配方计划器里检查温度；
 * 温控室供热时，在 {@code TemperatureRecipeData#test} 调用前放行这一次检查。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.recipe.ReactorKettleCraftPlanner", remap = false)
public abstract class ReactorKettleCraftPlannerMixin {

    @Inject(
            method = "planInputs()Ljava/util/Optional;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/ty/createcraftedbeginning/recipe/temperature/TemperatureRecipeData;test(F)Z"))
    private void yunxian$ignoreTemperatureWhenHeated(CallbackInfoReturnable<Optional<?>> cir) {
        Object kettle = CompatReflection.readField(this, "kettle");
        if (kettle instanceof BlockEntity blockEntity
                && HeatlessReactorKettleCompat.isHeatedByChamber(blockEntity)) {
            HeatlessReactorKettleCompat.armTemperatureBypass();
        }
    }
}
