package com.cci.integration.curios;

import com.cci.registry.ModItems;
import com.cci.client.nightvision.GogglesCurioRenderer;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

public final class CuriosClientIntegration {
    private CuriosClientIntegration() {}

    public static void registerRenderers() {
        CuriosRendererRegistry.register(ModItems.NIGHT_VISION_GOGGLES.get(), GogglesCurioRenderer::new);
    }
}