package com.minecart.yunxian.mixin;

import java.util.List;

import com.minecart.yunxian.advancement.YunxianAdvancements;
import com.minecart.yunxian.util.FanImmunityHelper;
import com.simibubi.create.content.kinetics.fan.AirCurrent;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AirCurrent.class)
public abstract class AirCurrentMixin {

    @Shadow
    protected List<Entity> caughtEntities;

    @Inject(method = "tickAffectedEntities", at = @At("HEAD"))
    private void yunxian$removeFanImmunePlayers(Level world, CallbackInfo ci) {
        int before = caughtEntities.size();
        caughtEntities.removeIf(entity -> {
            if (!FanImmunityHelper.isImmune(entity)) {
                return false;
            }
            if (entity instanceof ServerPlayer player) {
                YunxianAdvancements.award(player, YunxianAdvancements.GEAR_UNSHAKEN);
            }
            return true;
        });
    }
}
