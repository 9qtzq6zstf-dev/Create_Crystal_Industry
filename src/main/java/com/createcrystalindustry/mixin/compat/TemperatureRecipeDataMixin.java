package com.createcrystalindustry.mixin.compat;

import com.createcrystalindustry.compat.HeatlessReactorKettleCompat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 只放行由 {@link ReactorKettleCraftPlannerMixin} 标记的那一次温度检查。
 */
@Mixin(targets = "net.ty.createcraftedbeginning.recipe.temperature.TemperatureRecipeData", remap = false)
public abstract class TemperatureRecipeDataMixin {

    @Inject(method = "test(F)Z", at = @At("HEAD"), cancellable = true)
    private void yunxian$ignoreTemperatureWhenHeated(float temperature, CallbackInfoReturnable<Boolean> cir) {
        if (HeatlessReactorKettleCompat.consumeTemperatureBypass()) {
            cir.setReturnValue(true);
        }
    }
}
