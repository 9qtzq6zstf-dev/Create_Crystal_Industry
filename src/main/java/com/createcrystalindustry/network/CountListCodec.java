package com.createcrystalindustry.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import io.netty.handler.codec.DecoderException;

/**
 * 3×3 网格每格「显示数量」的编解码。
 *
 * <p>数量单独传、不塞进 {@link net.minecraft.world.item.ItemStack}：第一界面「已打包的原料」那一列
 * 画的是连接配置的数量，可能远大于 99，而 {@code ItemStack} 的组件编码只接受 1..99，塞进去会让
 * 面板存盘直接报错。所以物品一律按 1 保存，数量走这条独立通道。</p>
 */
public final class CountListCodec {

    /** 工厂仪表只有 3×3 网格，超过 9 个的列表没有合法来源。 */
    public static final int MAX_ENTRIES = 9;

    public static final StreamCodec<RegistryFriendlyByteBuf, List<Integer>> STREAM_CODEC = StreamCodec.of(
            (buffer, counts) -> {
                int size = Math.min(counts.size(), MAX_ENTRIES);
                buffer.writeVarInt(size);
                for (int i = 0; i < size; i++)
                    buffer.writeVarInt(counts.get(i));
            },
            buffer -> {
                int size = buffer.readVarInt();
                if (size < 0 || size > MAX_ENTRIES)
                    throw new DecoderException("Invalid gauge count list size: " + size);
                List<Integer> counts = new ArrayList<>(size);
                for (int i = 0; i < size; i++)
                    counts.add(buffer.readVarInt());
                return counts;
            });

    private CountListCodec() {
    }
}
