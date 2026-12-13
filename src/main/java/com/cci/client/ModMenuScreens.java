package com.cci.client;

import com.cci.registry.ModMenus;
import com.cci.Yunxian;
import com.cci.client.echo.EchoSpyglassFilterScreen;
import com.cci.client.factory.FactoryGaugeProductsScreen;
import com.cci.client.mechanical.MechanicalCleanerScreen;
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