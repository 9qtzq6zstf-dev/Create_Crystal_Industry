package com.createcrystalindustry.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.MouseHandler;

/** 读写 {@code MouseHandler} 记录的鼠标坐标（物理像素），用于打开第二界面时把鼠标放回原处。 */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    @Accessor("xpos")
    double yunxian$getXPos();

    @Accessor("ypos")
    double yunxian$getYPos();

    @Accessor("xpos")
    void yunxian$setXPos(double x);

    @Accessor("ypos")
    void yunxian$setYPos(double y);
}
