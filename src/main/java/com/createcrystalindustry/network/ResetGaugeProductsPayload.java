package com.createcrystalindustry.network;

import java.util.List;

import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.factory.PanelProductConfig;
import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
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
 * 客户端 → 服务端：第二界面的「清空所有配置」按钮。
 *
 * <p>语义对齐 Create 工厂仪表底栏的垃圾桶：清掉第一页的地址、配方排列、承诺过期时间、
 * 过滤器与连接，同时清掉第二页的主产物与副产物。</p>
 */
public record ResetGaugeProductsPayload(FactoryPanelPosition position) implements CustomPacketPayload {

    public static final Type<ResetGaugeProductsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Yunxian.MODID, "reset_gauge_products"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResetGaugeProductsPayload> STREAM_CODEC =
            StreamCodec.composite(OpenGaugeProductsPayload.POSITION_CODEC, ResetGaugeProductsPayload::position,
                    ResetGaugeProductsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResetGaugeProductsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;
            FactoryPanelBehaviour behaviour = FactoryPanelBehaviour.at(player.level(), payload.position());
            if (behaviour == null || !GaugePayloadGuards.canReach(player, behaviour))
                return;

            if (behaviour instanceof PanelProductConfig config) {
                config.yunxian$setProducts(List.of());
                config.yunxian$setDeclaredProductIncluded(false);
            }

            // 与 Create 的 FactoryPanelConfigurationPacket(reset = true) 分支保持一致
            behaviour.recipeAddress = "";
            behaviour.recipeOutput = 1;
            behaviour.promiseClearingInterval = -1;
            behaviour.activeCraftingArrangement = List.of();
            behaviour.forceClearPromises = true;
            behaviour.disconnectAll();
            behaviour.setFilter(ItemStack.EMPTY);
            behaviour.count = 0;

            if (behaviour.blockEntity instanceof FactoryPanelBlockEntity panelBlockEntity) {
                panelBlockEntity.redraw = true;
                panelBlockEntity.notifyUpdate();
            }

            if (player.containerMenu instanceof FactoryGaugeProductsMenu menu && menu.contentHolder != null
                    && payload.position().equals(menu.contentHolder.getPanelPosition()))
                menu.clearProducts();
        });
    }
}
