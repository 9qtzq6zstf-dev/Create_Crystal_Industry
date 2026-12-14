package com.createcrystalindustry.registry;

import com.createcrystalindustry.menu.FactoryGaugeProductsMenu;
import com.createcrystalindustry.menu.MechanicalCleanerMenu;
import com.createcrystalindustry.Yunxian;
import com.createcrystalindustry.menu.EchoSpyglassFilterMenu;
import com.createcrystalindustry.menu.ResonanceFilterMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Yunxian.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<EchoSpyglassFilterMenu>> ECHO_FILTER_MENU =
            MENUS.register("echo_spyglass_filter",
                    () -> IMenuTypeExtension.create(EchoSpyglassFilterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<MechanicalCleanerMenu>> MECHANICAL_CLEANER =
            MENUS.register("mechanical_cleaner",
                    () -> IMenuTypeExtension.create(MechanicalCleanerMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<ResonanceFilterMenu>> RESONANCE_FILTER_MENU =
            MENUS.register("resonance_filter",
                    () -> IMenuTypeExtension.create(ResonanceFilterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<FactoryGaugeProductsMenu>> FACTORY_GAUGE_PRODUCTS =
            MENUS.register("factory_gauge_products",
                    () -> IMenuTypeExtension.create(FactoryGaugeProductsMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
    }
}