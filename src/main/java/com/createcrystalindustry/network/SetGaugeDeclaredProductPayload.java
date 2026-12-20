package com.createcrystalindustry.network;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.factory.PanelProductConfig;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 → 服务端：第二界面里点一下右侧上方的大格，切换「仪表声明的产物」是否计入产物信息。
 *
 * <p>虚化状态存在面板自己的 NBT 里（见 {@code FactoryPanelBehaviourMixin}），所以这里要落到服务端
 * 那份 {@link FactoryPanelBehaviour} 上并让方块实体存盘；否则关界面后服务端算产物提示时还是旧值。</p>
 */
public record SetGaugeDeclaredProductPayload(FactoryPanelPosition position,
        boolean included) implements CustomPacketPayload {

    public static final Type<SetGaugeDeclaredProductPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "set_gauge_declared_product"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SetGaugeDeclaredProductPayload> STREAM_CODEC =
            StreamCodec.composite(
                    OpenGaugeProductsPayload.POSITION_CODEC, SetGaugeDeclaredProductPayload::position,
                    ByteBufCodecs.BOOL, SetGaugeDeclaredProductPayload::included,
                    SetGaugeDeclaredProductPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SetGaugeDeclaredProductPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(player.level(), payload.position());
            if (!(behaviour instanceof PanelProductConfig config))
                return;
            if (GaugePayloadGuards.openProductMenu(player, payload.position()) == null)
                return;
            config.yunxian$setDeclaredProductIncluded(payload.included());
            if (behaviour.blockEntity instanceof FactoryPanelBlockEntity panelBlockEntity) {
                panelBlockEntity.redraw = true;
                panelBlockEntity.setChanged();
                panelBlockEntity.notifyUpdate();
            }
        });
    }
}
