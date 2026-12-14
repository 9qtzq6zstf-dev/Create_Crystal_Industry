package com.createcrystalindustry.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.createmod.catnip.gui.AbstractSimiScreen;

/** {@code AbstractSimiScreen} 的窗口左上角坐标是 {@code guiLeft}/{@code guiTop}（protected），取出来给 tab 定位。 */
@Mixin(AbstractSimiScreen.class)
public interface AbstractSimiScreenAccessor {

    @Accessor("guiLeft")
    int yunxian$getGuiLeft();

    @Accessor("guiTop")
    int yunxian$getGuiTop();
}
