package com.voley;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoleyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Voley.NET, NetRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(BallRenderer.LAYER, BallRenderer::createLayer);
        EntityRendererRegistry.register(Voley.BALL, BallRenderer::new);
    }
}
