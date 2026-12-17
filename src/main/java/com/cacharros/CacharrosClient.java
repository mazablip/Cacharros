package com.cacharros;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;

public class CacharrosClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MobRenderers.register();
        net.minecraft.client.gui.screens.MenuScreens.register(Banco.MENU, BancoScreen::new);
        EntityModelLayerRegistry.registerModelLayer(HookRenderer.LAYER, HookModel::create);
        EntityRendererRegistry.register(Cacharros.HOOK, HookRenderer::new);
        ItemProperties.register(Cacharros.GANCHO, Cacharros.id("lanzado"), (stack, level, holder, seed) ->
                level != null && holder != null && hasHook(level, holder.getId()) ? 1 : 0);
        ItemProperties.register(Cacharros.GUANTE, Cacharros.id("activo"), (stack, level, holder, seed) ->
                stack.has(DataComponents.CUSTOM_MODEL_DATA) ? 1 : 0);
        ClientTickEvents.END_CLIENT_TICK.register(GrapplePhysics::tick);
        DragonControls.register();
        SandevistanClient.register();
        ClientTickEvents.END_CLIENT_TICK.register(DragonControls::tick);
    }

    private static boolean hasHook(ClientLevel level, int ownerId) {
        for (Entity e : level.entitiesForRendering()) {
            if (e instanceof HookEntity hook && hook.getOwnerId() == ownerId) return true;
        }
        return false;
    }
}
