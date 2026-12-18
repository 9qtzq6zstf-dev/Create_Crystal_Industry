package com.createcrystalindustry.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.createcrystalindustry.factory.PanelProductConfig;
import com.createcrystalindustry.resonance.GaugeProductHints;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

/**
 * 流体包裹的流体仪表（{@code ResourceFactoryPanelBehaviour} 且 {@code gaugeTypeId != null}）的补料/合成请求
 * 不经过 Create 的 {@code tickRequests}/{@code tryRestock}，而是走自己的 {@code tickResourceRequests()}。
 * 在这里包一层产物提示，让流体仪表发出的包裹也带上第二页面配置的产物。
 *
 * <p>只在装了流体包裹时由 compat mixin 配置加载（目标类用字符串指定，不引入编译期依赖）。</p>
 */
@Mixin(targets = "com.yision.fluidlogistics.content.logistics.factoryGauge.ResourceFactoryPanelBehaviour", remap = false)
public abstract class ResourceFactoryPanelBehaviourMixin {

    @Inject(method = "tickResourceRequests()V", at = @At("HEAD"))
    private void yunxian$pushProductHints(CallbackInfo ci) {
        FactoryPanelBehaviour self = (FactoryPanelBehaviour) (Object) this;
        GaugeProductHints.push(((PanelProductConfig) self).yunxian$getHintProducts());
    }

    @Inject(method = "tickResourceRequests()V", at = @At("RETURN"))
    private void yunxian$popProductHints(CallbackInfo ci) {
        GaugeProductHints.pop();
    }
}
