package com.createcrystalindustry.network;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock.PanelSlot;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import io.netty.handler.codec.DecoderException;

/**
 * 客户端 → 服务端：打开工厂仪表的第二界面（产物配置页）。
 *
 * <p>第二界面是一个容器菜单（{@link FactoryGaugeProductsMenu}），必须由服务端
 * {@code openMenu} 下发，客户端不能自己开，否则幽灵槽写入不会同步。</p>
 */
public record OpenGaugeProductsPayload(FactoryPanelPosition position) implements CustomPacketPayload {

    public static final StreamCodec<RegistryFriendlyByteBuf, FactoryPanelPosition> POSITION_CODEC = StreamCodec.of(
            (buf, pos) -> {
                buf.writeBlockPos(pos.pos());
                buf.writeByte(pos.slot()
                        .ordinal());
            },
            buf -> {
                var pos = buf.readBlockPos();
                int slot = buf.readUnsignedByte();
                PanelSlot[] values = PanelSlot.values();
                if (slot >= values.length)
                    throw new DecoderException("Unknown factory panel slot: " + slot);
                return new FactoryPanelPosition(pos, values[slot]);
            });

    public static final Type<OpenGaugeProductsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "open_gauge_products"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGaugeProductsPayload> STREAM_CODEC =
            StreamCodec.composite(POSITION_CODEC, OpenGaugeProductsPayload::position, OpenGaugeProductsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenGaugeProductsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(player.level(), payload.position());
            if (behaviour == null || !GaugePayloadGuards.canReach(player, behaviour))
                return;
            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> FactoryGaugeProductsMenu.create(id, inv, behaviour),
                    Component.translatable(FactoryGaugeProductsMenu.titleKey())),
                    buf -> FactoryPanelPosition.STREAM_CODEC.encode(buf, payload.position()));
        });
    }
}
