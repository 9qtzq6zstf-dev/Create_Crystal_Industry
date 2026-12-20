package com.createcrystalindustry.network;

import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.factory.PanelProductConfig;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端 → 服务端：第一界面在切到第二界面之前，把它当前显示的那张 3×3 网格推上来暂存。
 *
 * <p>第一界面的网格有两种状态（「已打包的原料」连接、或「动力合成」原料），都只存在客户端
 * 的 {@code FactoryPanelScreen} 里，关界面时才写回面板，所以服务端那份
 * {@code activeCraftingArrangement} 在编辑过程中是旧的。第二界面要显示的正是第一界面这一刻
 * 的网格，因此切页时先把当前网格送到面板上，第二界面再向服务端取（见
 * {@link RequestGaugeArrangementPayload}）。</p>
 */
public record SyncGaugeArrangementPayload(FactoryPanelPosition position, List<ItemStack> arrangement,
        List<Integer> counts) implements CustomPacketPayload {

    public static final Type<SyncGaugeArrangementPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "sync_gauge_arrangement"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncGaugeArrangementPayload> STREAM_CODEC =
            StreamCodec.composite(
                    OpenGaugeProductsPayload.POSITION_CODEC, SyncGaugeArrangementPayload::position,
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC, SyncGaugeArrangementPayload::arrangement,
                    CountListCodec.STREAM_CODEC, SyncGaugeArrangementPayload::counts,
                    SyncGaugeArrangementPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncGaugeArrangementPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(player.level(), payload.position());
            if (!(behaviour instanceof PanelProductConfig config))
                return;
            if (!GaugePayloadGuards.canReach(player, behaviour))
                return;

            config.yunxian$setDisplayArrangement(payload.arrangement(), payload.counts());
            if (behaviour.blockEntity instanceof FactoryPanelBlockEntity panelBlockEntity) {
                panelBlockEntity.redraw = true;
                panelBlockEntity.notifyUpdate();
            }
        });
    }
}
