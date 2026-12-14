package com.createcrystalindustry.network;

import com.createcrystalindustry.Yunxian;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Yunxian.MODID)
public final class ModNetwork {

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(
                EchoRevealPayload.TYPE,
                EchoRevealPayload.STREAM_CODEC,
                EchoRevealPayload::handle
        );
        registrar.playToClient(                                 // 远距离时服务端替客户端解析共振网络
                ResonanceRulesPayload.TYPE,
                ResonanceRulesPayload.STREAM_CODEC,
                ResonanceRulesPayload::handle
        );
        registrar.playToServer(                                 // ← 新增
                SetFilterPayload.TYPE,
                SetFilterPayload.STREAM_CODEC,
                SetFilterPayload::handle
        );
        registrar.playToServer(
                SetNetworkNamePayload.TYPE,
                SetNetworkNamePayload.STREAM_CODEC,
                SetNetworkNamePayload::handle
        );
        registrar.playToServer(
                SetFilterModePayload.TYPE,
                SetFilterModePayload.STREAM_CODEC,
                SetFilterModePayload::handle
        );
        registrar.playToServer(
                NightVisionTogglePayload.TYPE,
                NightVisionTogglePayload.STREAM_CODEC,
                NightVisionTogglePayload::handle
        );
        registrar.playToServer(CameraModePayload.TYPE, CameraModePayload.STREAM_CODEC, CameraModePayload::handle);
        registrar.playToServer(                                 // 工厂仪表第二界面（产物配置页）
                OpenGaugeProductsPayload.TYPE,
                OpenGaugeProductsPayload.STREAM_CODEC,
                OpenGaugeProductsPayload::handle
        );
        registrar.playToServer(                                 // 工厂仪表第二界面的「清空所有配置」
                ResetGaugeProductsPayload.TYPE,
                ResetGaugeProductsPayload.STREAM_CODEC,
                ResetGaugeProductsPayload::handle
        );
        registrar.playToClient(                                 // 第二界面左侧 3×3 的配方排列同步
                GaugeArrangementPayload.TYPE,
                GaugeArrangementPayload.STREAM_CODEC,
                GaugeArrangementPayload::handle
        );
        registrar.playToServer(                                 // 第二界面主动要一次配方排列
                RequestGaugeArrangementPayload.TYPE,
                RequestGaugeArrangementPayload.STREAM_CODEC,
                RequestGaugeArrangementPayload::handle
        );
        registrar.playToServer(                                 // 第一界面切页前把当前网格推上来
                SyncGaugeArrangementPayload.TYPE,
                SyncGaugeArrangementPayload.STREAM_CODEC,
                SyncGaugeArrangementPayload::handle
        );
        registrar.playToServer(                                 // JEI「+」把配方产物整批塞进第二界面
                SetGaugeProductsPayload.TYPE,
                SetGaugeProductsPayload.STREAM_CODEC,
                SetGaugeProductsPayload::handle
        );
        registrar.playToServer(                                 // 点大格：切换声明产物是否计入产物信息
                SetGaugeDeclaredProductPayload.TYPE,
                SetGaugeDeclaredProductPayload.STREAM_CODEC,
                SetGaugeDeclaredProductPayload::handle
        );
    }
}