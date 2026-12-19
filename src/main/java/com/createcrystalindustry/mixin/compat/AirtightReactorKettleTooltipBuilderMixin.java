package com.createcrystalindustry.mixin.compat;

import java.util.List;

import com.createcrystalindustry.compat.HeatlessReactorKettleCompat;
import com.createcrystalindustry.resonance.CompatReflection;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 温控室供热时，气密反应釜护目镜里的温度行不再按实际温度显示“超高温”，
 * 而是显示“自适应”。判定沿用与温度旁路相同的
 * {@link HeatlessReactorKettleCompat#isHeatedByChamber(BlockEntity)}。
 */
@Mixin(
        targets = "net.ty.createcraftedbeginning.content.airtights.airtightreactorkettle.AirtightReactorKettleTooltipBuilder",
        remap = false)
public abstract class AirtightReactorKettleTooltipBuilderMixin {

    /** 温控室顶面发光贴图的青色（蓝、青两帧里较亮的那一档）。 */
    private static final int ADAPTIVE_TEXT_COLOR = 0x7FE9FF;

    @Inject(method = "addTemperatureInfo(Ljava/util/List;)V", at = @At("HEAD"), cancellable = true)
    private void yunxian$showAdaptiveTemperature(List<Component> tooltip, CallbackInfo ci) {
        Object kettle = CompatReflection.readField(this, "kettle");
        if (!(kettle instanceof BlockEntity blockEntity)
                || !HeatlessReactorKettleCompat.isHeatedByChamber(blockEntity)) {
            return;
        }

        CreateLang.builder()
                .add(Component.translatable("createcraftedbeginning.gui.airtight_reactor_kettle.temperature_state")
                        .withStyle(ChatFormatting.GRAY))
                .forGoggles(tooltip);
        CreateLang.builder()
                .add(Component.translatable("create_crystal_industry.goggles.temperature_chamber.adaptive")
                        .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(ADAPTIVE_TEXT_COLOR))))
                .forGoggles(tooltip, 1);
        ci.cancel();
    }
}
