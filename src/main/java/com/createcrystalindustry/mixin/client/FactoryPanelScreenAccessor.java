package com.createcrystalindustry.mixin.client;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelScreen;

/**
 * 取出 {@code FactoryPanelScreen} 的私有状态：
 * <ul>
 *   <li>{@code behaviour}：右侧 tab 上发起切页请求用；</li>
 *   <li>{@code craftingActive} / {@code craftingIngredients} / {@code inputConfig}：切页前把
 *       第一界面当前显示的那张 3×3 网格原样推给第二界面。</li>
 * </ul>
 */
@Mixin(FactoryPanelScreen.class)
public interface FactoryPanelScreenAccessor {

    @Accessor("behaviour")
    FactoryPanelBehaviour yunxian$getFactoryPanelBehaviour();

    @Accessor("craftingActive")
    boolean yunxian$isCraftingActive();

    @Accessor("craftingIngredients")
    List<BigItemStack> yunxian$getCraftingIngredients();

    @Accessor("inputConfig")
    List<BigItemStack> yunxian$getInputConfig();
}
