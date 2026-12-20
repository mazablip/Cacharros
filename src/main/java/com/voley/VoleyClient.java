package com.voley;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoleyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Voley.NET, NetRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(BallRenderer.LAYER, BallRenderer::createLayer);
        EntityRendererRegistry.register(Voley.BALL, BallRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(VoleyDolphinRenderer.FIN_LAYER, VoleyDolphinRenderer::createFinLayer);
        EntityRendererRegistry.register(Voley.DOLPHIN, VoleyDolphinRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PegasusRenderer.LAYER, () -> PegasusModel.createLayer(0));
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PegasusRenderer.ARMOR_LAYER, () -> PegasusModel.createLayer(1));
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PegasusRenderer.SADDLE_LAYER, () -> PegasusModel.createLayer(2));
        EntityRendererRegistry.register(Voley.PEGASUS, PegasusRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.EDITOR_MENU, PegasusEditorScreen::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Voley.SCORE_BE, ScoreboardRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.SCORE_MENU, ScoreboardScreen::new);
        Voley.SHIFT = net.minecraft.client.gui.screens.Screen::hasShiftDown;
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.BENCH_MENU, TuneBenchScreen::new);
        // Las tres franjas del objeto se tiñen con los colores guardados.
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tint) -> {
            if (BallPatterns.isPeculiar(stack.getOrDefault(Voley.PATTERN, 0))) return 0xFFFFFFFF;
            BallStripes stripes = stack.getOrDefault(Voley.STRIPES, BallStripes.DEFAULT);
            return 0xFF000000 | stripes.get(Math.min(tint, 2));
        }, Voley.BALL_BASIC);
    }
}
