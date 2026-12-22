package com.voley;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoleyClient implements ClientModInitializer {
    public static net.minecraft.client.KeyMapping trickKey;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Voley.NET, NetRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(BallRenderer.LAYER, BallRenderer::createLayer);
        EntityRendererRegistry.register(Voley.BALL, BallRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(VoleyDolphinRenderer.FIN_LAYER, VoleyDolphinRenderer::createFinLayer);
        EntityRendererRegistry.register(Voley.DOLPHIN, VoleyDolphinRenderer::new);
        for (int i = 0; i < WingStyle.ALL.length; i++) {
            WingStyle style = WingStyle.ALL[i];
            net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PegasusRenderer.WINGS_LAYERS[i], () -> PegasusWingsModel.createLayer(style));
        }
        trickKey = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(new net.minecraft.client.KeyMapping(
                "key.voley.trick", com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.voley"));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (trickKey.consumeClick()) {
                if (client.player != null && client.player.getVehicle() instanceof Pegasus p && p.isFlying() && p.trickKind() == 0) {
                    net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new TrickPayload(
                            PegasusTricks.kindFor(client.player.input.forwardImpulse, client.player.input.leftImpulse)));
                }
            }
        });
        EntityRendererRegistry.register(Voley.PEGASUS, PegasusRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.EDITOR_MENU, PegasusEditorScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.DNA_MENU, PegasusDnaScreen::new);
        PegasusHud.register();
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
