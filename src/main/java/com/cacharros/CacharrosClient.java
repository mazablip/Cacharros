package com.cacharros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class CacharrosClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MobRenderers.register();
        EntityRendererRegistry.register(Cacharros.HOOK, HookRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(GrapplePhysics::tick);
    }
}
