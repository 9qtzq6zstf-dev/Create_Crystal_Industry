package com.createcrystalindustry.network;

import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 → 服务端：第二界面里点 JEI 的「+」时，把配方产物整批同步到服务端那份幽灵库存。
 *
 * <p>幽灵槽位只活在 {@link FactoryGaugeProductsMenu} 里，服务端那份要靠这条包更新；否则关界面时
 * 服务端 {@code saveData} 会拿旧的幽灵库存把刚点进来的产物覆盖回去。</p>
 */
public record SetGaugeProductsPayload(List<ItemStack> products) implements CustomPacketPayload {

    public static final Type<SetGaugeProductsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "set_gauge_products"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetGaugeProductsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC, SetGaugeProductsPayload::products,
                    SetGaugeProductsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetGaugeProductsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            if (player.containerMenu instanceof FactoryGaugeProductsMenu menu
                    && GaugePayloadGuards.canReach(player, menu.contentHolder))
                menu.applyProducts(payload.products());
        });
    }
}
