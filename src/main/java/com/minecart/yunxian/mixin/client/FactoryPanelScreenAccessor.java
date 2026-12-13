package com.minecart.yunxian.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;

/** 取出 {@code FactoryPanelScreen} 私有的仪表行为对象，用于在右侧 tab 上发起切页请求。 */
@Mixin(FactoryPanelScreen.class)
public interface FactoryPanelScreenAccessor {

    @Accessor("behaviour")
    FactoryPanelBehaviour yunxian$getFactoryPanelBehaviour();
}
