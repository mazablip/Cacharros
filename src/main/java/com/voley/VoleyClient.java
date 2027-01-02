package com.voley;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class VoleyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LinkHighlight.register();
        EntityRendererRegistry.register(Voley.NET, NetRenderer::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(Voley.CHALK_LINE,
                net.minecraft.client.renderer.RenderType.cutout());
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(Voley.CHALK_RUNE,
                net.minecraft.client.renderer.RenderType.cutout());
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(BallRenderer.LAYER, BallRenderer::createLayer);
        EntityRendererRegistry.register(Voley.BALL, BallRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(VoleyDolphinRenderer.RIBBON_LAYER, VoleyDolphinRenderer::createRibbonLayer);
        EntityRendererRegistry.register(Voley.DOLPHIN, VoleyDolphinRenderer::new);
        for (int i = 0; i < WingStyle.ALL.length; i++) {
            WingStyle style = WingStyle.ALL[i];
            net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PegasusRenderer.WINGS_LAYERS[i], () -> PegasusWingsModel.createLayer(style));
        }
        EntityRendererRegistry.register(Voley.PEGASUS, PegasusRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(CrowRenderer.LAYER, CrowModel::createLayer);
        EntityRendererRegistry.register(Voley.CROW, CrowRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(SparrowRenderer.LAYER, SparrowMesh::createLayer);
        EntityRendererRegistry.register(Voley.SPARROW, SparrowRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(VultureRenderer.LAYER, VultureModel::createLayer);
        EntityRendererRegistry.register(Voley.VULTURE, VultureRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(PhoenixRenderer.LAYER, PhoenixMesh::createLayer);
        EntityRendererRegistry.register(Voley.PHOENIX, PhoenixRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry.registerModelLayer(SharkRenderer.LAYER, SharkMesh::createLayer);
        EntityRendererRegistry.register(Voley.SHARK, SharkRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.SHARK_MENU, SharkMouthScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.PHOENIX_MENU, PhoenixSkinScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.EDITOR_MENU, PegasusEditorScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.DNA_MENU, PegasusDnaScreen::new);
        PegasusHud.register();
        PandoraBoxItem.open = mob -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            mc.setScreen(new GuideScreen(mob));
        };
        var breath = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
                new net.minecraft.client.KeyMapping("key.voley.phoenix_fire", org.lwjgl.glfw.GLFW.GLFW_KEY_R, "key.categories.voley"));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean tapped = false;
            while (breath.consumeClick()) tapped = true;
            if ((tapped || breath.isDown()) && client.player != null && (client.player.getVehicle() instanceof Phoenix || client.player.getVehicle() instanceof Pegasus)) {
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new PhoenixBreathPayload());
            }
        });
        EntityRendererRegistry.register(Voley.BIRD_EGG, net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        // Cuervos y gorriones posados se dibujan como parte del jugador que los lleva.
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player) {
                helper.register(new PerchedBirdsLayer(player));
            }
        });
        // Las llamas de la llamarada del fénix, más grandes que las normales.
        PhoenixControls.flame = (at, motion, size) -> {
            var particle = net.minecraft.client.Minecraft.getInstance().particleEngine.createParticle(
                    net.minecraft.core.particles.ParticleTypes.FLAME, at.x, at.y, at.z, motion.x, motion.y, motion.z);
            if (particle != null) particle.scale(size);
        };
        // Aliento de los aspectos especiales: llama de alma (azul), vapor verde con almas, ventisca o aliento del End.
        PhoenixControls.jet = (skin, at, motion, size) -> {
            var engine = net.minecraft.client.Minecraft.getInstance().particleEngine;
            double roll = Math.random();
            net.minecraft.core.particles.ParticleOptions kind = switch (skin) {
                case PegasusGenes.SKIN_FIRE -> net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME;
                case PegasusGenes.SKIN_FROST -> roll < 0.45 ? net.minecraft.core.particles.ParticleTypes.SNOWFLAKE
                        : net.minecraft.core.particles.ParticleTypes.CLOUD;
                case PegasusGenes.SKIN_VOID -> roll < 0.12 ? net.minecraft.core.particles.ParticleTypes.END_ROD
                        : net.minecraft.core.particles.ParticleTypes.DRAGON_BREATH;
                default -> roll < 0.15 ? net.minecraft.core.particles.ParticleTypes.SCULK_SOUL
                        : net.minecraft.core.particles.ParticleTypes.CLOUD;
            };
            var particle = engine.createParticle(kind, at.x, at.y, at.z, motion.x, motion.y, motion.z);
            if (particle == null) return;
            particle.scale(size);
            float shade = (float) Math.random();
            // La nube es blanca: se tiñe de verde fantasmal o de azul hielo. Las chispas del End, de magenta.
            if (kind == net.minecraft.core.particles.ParticleTypes.CLOUD) {
                if (skin == PegasusGenes.SKIN_FROST) particle.setColor(0.55f + shade * 0.4f, 0.82f + shade * 0.16f, 1f);
                else particle.setColor(0.25f + shade * 0.25f, 1f, 0.45f + shade * 0.2f);
            } else if (kind == net.minecraft.core.particles.ParticleTypes.END_ROD) {
                particle.setColor(0.9f, 0.45f + shade * 0.3f, 1f);
            }
        };
        // Las teclas del jinete del fénix.
        PhoenixControls.read = rider -> {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (rider != mc.player) return new PhoenixControls.Keys(false, false, false, rider.zza, rider.xxa);
            var input = mc.player.input;
            return new PhoenixControls.Keys(input.jumping, input.shiftKeyDown, mc.options.keySprint.isDown(),
                    input.forwardImpulse, input.leftImpulse);
        };
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Voley.SCORE_BE, ScoreboardRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.SCORE_MENU, ScoreboardScreen::new);
        Voley.SHIFT = net.minecraft.client.gui.screens.Screen::hasShiftDown;
        net.minecraft.client.gui.screens.MenuScreens.register(Voley.BENCH_MENU, TuneBenchScreen::new);
        // Las pelotas con forma de cabeza se dibujan en el inventario como las cabezas.
        net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Voley.BALL_BASIC,
                (stack, mode, pose, buffers, light, overlay) -> {
                    var profile = stack.get(net.minecraft.core.component.DataComponents.PROFILE);
                    if (profile == null) return;
                    var models = net.minecraft.client.Minecraft.getInstance().getEntityModels();
                    var head = new net.minecraft.client.model.SkullModel(
                            models.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_HEAD));
                    net.minecraft.client.renderer.blockentity.SkullBlockRenderer.renderSkull(null, 180f, 0f, pose, buffers, light, head,
                            net.minecraft.client.renderer.blockentity.SkullBlockRenderer.getRenderType(
                                    net.minecraft.world.level.block.SkullBlock.Types.PLAYER, profile));
                });
        // Las tres franjas del objeto se tiñen con los colores guardados.
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.ITEM.register((stack, tint) -> {
            if (BallPatterns.isPeculiar(stack.getOrDefault(Voley.PATTERN, 0))) return 0xFFFFFFFF;
            BallStripes stripes = stack.getOrDefault(Voley.STRIPES, BallStripes.DEFAULT);
            return 0xFF000000 | stripes.get(Math.min(tint, 2));
        }, Voley.BALL_BASIC);
    }
}
