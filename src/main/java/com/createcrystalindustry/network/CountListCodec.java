package com.createcrystalindustry.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 3×3 网格每格「显示数量」的编解码。
 *
 * <p>数量单独传、不塞进 {@link net.minecraft.world.item.ItemStack}：第一界面「已打包的原料」那一列
 * 画的是连接配置的数量，可能远大于 99，而 {@code ItemStack} 的组件编码只接受 1..99，塞进去会让
 * 面板存盘直接报错。所以物品一律按 1 保存，数量走这条独立通道。</p>
 */
public final class CountListCodec {

    public static final StreamCodec<RegistryFriendlyByteBuf, List<Integer>> STREAM_CODEC = StreamCodec.of(
            (buffer, counts) -> {
                buffer.writeVarInt(counts.size());
                for (int count : counts)
                    buffer.writeVarInt(count);
            },
            buffer -> {
                int size = buffer.readVarInt();
                List<Integer> counts = new ArrayList<>(size);
                for (int i = 0; i < size; i++)
                    counts.add(buffer.readVarInt());
                return counts;
            });

    private CountListCodec() {
    }
}
