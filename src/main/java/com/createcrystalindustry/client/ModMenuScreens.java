package com.createcrystalindustry.client;

import com.createcrystalindustry.registry.ModMenus;
import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.client.echo.EchoSpyglassFilterScreen;
import com.createcrystalindustry.client.factory.FactoryGaugeProductsScreen;
import com.createcrystalindustry.client.mechanical.MechanicalCleanerScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Yunxian.MODID, value = Dist.CLIENT)
public final class ModMenuScreens {

    private ModMenuScreens() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ECHO_FILTER_MENU.get(), EchoSpyglassFilterScreen::new);
        event.register(ModMenus.MECHANICAL_CLEANER.get(), MechanicalCleanerScreen::new);
        event.register(ModMenus.RESONANCE_FILTER_MENU.get(), ResonanceFilterScreen::new);
        event.register(ModMenus.FACTORY_GAUGE_PRODUCTS.get(), FactoryGaugeProductsScreen::new);
    }
}