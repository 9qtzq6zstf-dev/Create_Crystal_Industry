package com.minecart.yunxian.network;

import java.util.List;

import com.minecart.yunxian.Yunxian;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 → 服务端：第二界面要一次工厂仪表的 3×3 配方排列，服务端用
 * {@link GaugeArrangementPayload} 回推。
 */
public record RequestGaugeArrangementPayload(FactoryPanelPosition position) implements CustomPacketPayload {

    public static final Type<RequestGaugeArrangementPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "request_gauge_arrangement"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestGaugeArrangementPayload> STREAM_CODEC =
            StreamCodec.composite(
                    OpenGaugeProductsPayload.POSITION_CODEC, RequestGaugeArrangementPayload::position,
                    RequestGaugeArrangementPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestGaugeArrangementPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(player.level(), payload.position());
            if (behaviour == null)
                return;
            PacketDistributor.sendToPlayer(player,
                    new GaugeArrangementPayload(payload.position(), List.copyOf(behaviour.activeCraftingArrangement)));
        });
    }
}
