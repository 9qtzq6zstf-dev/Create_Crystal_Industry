package com.createcrystalindustry.network;

import java.util.ArrayList;
import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.factory.PanelProductConfig;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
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
            if (GaugePayloadGuards.openProductMenu(player, payload.position()) == null)
                return;

            // 第一界面切页时会先把当前显示的网格推上来（SyncGaugeArrangementPayload），优先用它；
            // 没推过（例如刚放下的仪表）才退回面板上真正保存的排列。
            List<ItemStack> arrangement = null;
            List<Integer> counts = null;
            boolean declaredProductIncluded = false;
            if (behaviour instanceof PanelProductConfig config) {
                List<ItemStack> display = config.yunxian$getDisplayArrangement();
                if (display != null && !display.isEmpty()) {
                    arrangement = display;
                    counts = config.yunxian$getDisplayCounts();
                }
                declaredProductIncluded = config.yunxian$isDeclaredProductIncluded();
            }
            if (arrangement == null) {
                arrangement = behaviour.activeCraftingArrangement;
                counts = new ArrayList<>();
                for (int i = 0; i < (arrangement == null ? 0 : arrangement.size()); i++) {
                    ItemStack stack = arrangement.get(i);
                    counts.add(stack == null || stack.isEmpty() ? 1 : Math.max(1, Math.min(99, stack.getCount())));
                }
            }
            if (arrangement == null)
                arrangement = List.of();
            if (counts == null)
                counts = List.of();

            PacketDistributor.sendToPlayer(player,
                    new GaugeArrangementPayload(payload.position(), List.copyOf(arrangement), List.copyOf(counts),
                            declaredProductIncluded));
        });
    }
}
