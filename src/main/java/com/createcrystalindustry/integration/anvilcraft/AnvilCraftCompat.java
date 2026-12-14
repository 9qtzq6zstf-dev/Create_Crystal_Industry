package com.createcrystalindustry.integration.anvilcraft;

import com.createcrystalindustry.blockentity.AcceleratorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * AnvilCraft 电网联动的软依赖入口。
 * <p>
 * 本类与 {@link AnvilAcceleratorBlockEntity} 只在 {@code anvilcraft} 已加载时由
 * {@code ModBlockEntities} 触达；返回类型刻意不出现任何 AnvilCraft 类型，
 * 这样 AnvilCraft 缺席时，常驻类 {@code ModBlockEntities} 的签名/描述符里
 * 不会带出需要解析的软依赖类。
 */
public final class AnvilCraftCompat {
    private AnvilCraftCompat() {
    }

    public static BlockEntityType.BlockEntitySupplier<? extends AcceleratorBlockEntity> acceleratorSupplier() {
        return AnvilAcceleratorBlockEntity::new;
    }
}
