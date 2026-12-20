package com.createcrystalindustry.network;

import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;

import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 服务端 → 客户端：把工厂仪表当前的 3×3 配方排列推给第二界面。
 *
 * <p>第二界面左侧那格是只读显示，不能读客户端那份 {@code FactoryPanelBehaviour.activeCraftingArrangement}
 * ——第一界面的配方排列是玩家在界面里改的，只有关掉第一界面时才会打包发给服务端，客户端那份是旧的。
 * 所以由第二界面定时向服务端要一次（见 {@link RequestGaugeArrangementPayload}）。</p>
 */
public record GaugeArrangementPayload(FactoryPanelPosition position, List<ItemStack> arrangement,
        List<Integer> counts, boolean declaredProductIncluded) implements CustomPacketPayload {

    public static final Type<GaugeArrangementPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "gauge_arrangement"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GaugeArrangementPayload> STREAM_CODEC =
            StreamCodec.composite(
                    OpenGaugeProductsPayload.POSITION_CODEC, GaugeArrangementPayload::position,
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC, GaugeArrangementPayload::arrangement,
                    CountListCodec.STREAM_CODEC, GaugeArrangementPayload::counts,
                    ByteBufCodecs.BOOL, GaugeArrangementPayload::declaredProductIncluded,
                    GaugeArrangementPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GaugeArrangementPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null || minecraft.player == null)
                return;
            if (!(minecraft.player.containerMenu instanceof FactoryGaugeProductsMenu menu)
                    || menu.contentHolder == null
                    || !payload.position().equals(menu.contentHolder.getPanelPosition()))
                return;
            com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour behaviour =
                    com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour.at(
                            minecraft.level, payload.position());
            if (behaviour instanceof com.createcrystalindustry.factory.PanelProductConfig config)
                config.yunxian$setDeclaredProductIncluded(payload.declaredProductIncluded());
            menu.yunxian$setSyncedArrangement(payload.arrangement(), payload.counts(),
                    payload.declaredProductIncluded());
        });
    }
}
