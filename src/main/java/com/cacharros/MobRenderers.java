package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class MobRenderers {
    private static final ModelLayerLocation BOMBUCHO = new ModelLayerLocation(Cacharros.id("bombucho"), "main");
    private static final ModelLayerLocation LADRONZUELO = new ModelLayerLocation(Cacharros.id("ladronzuelo"), "main");

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(BOMBUCHO, BombuchoModel::create);
        EntityModelLayerRegistry.registerModelLayer(LADRONZUELO, LadronzueloModel::create);
        EntityRendererRegistry.register(Mobs.BOMBUCHO, BombuchoRenderer::new);
        EntityRendererRegistry.register(Mobs.LADRONZUELO, LadronzueloRenderer::new);
    }

    private static final class BombuchoRenderer extends MobRenderer<Bombucho, BombuchoModel> {
        private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/bombucho.png");

        BombuchoRenderer(EntityRendererProvider.Context context) {
            super(context, new BombuchoModel(context.bakeLayer(BOMBUCHO)), 0.4f);
        }

        @Override
        protected void scale(Bombucho mob, PoseStack pose, float partialTick) {
            float lit = Math.min(1f, mob.litTicks() / (float) Bombucho.FUSE);
            float swell = 1 + lit * 0.4f;
            pose.scale(swell, swell, swell);
        }

        @Override
        protected float getWhiteOverlayProgress(Bombucho mob, float partialTick) {
            int lit = mob.litTicks();
            return lit > 0 && (lit / 4) % 2 == 0 ? Mth.clamp(lit / (float) Bombucho.FUSE, 0.5f, 1f) : 0;
        }

        @Override
        public ResourceLocation getTextureLocation(Bombucho mob) {
            return TEXTURE;
        }
    }

    private static final class LadronzueloRenderer extends MobRenderer<Ladronzuelo, LadronzueloModel> {
        private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/ladronzuelo.png");

        LadronzueloRenderer(EntityRendererProvider.Context context) {
            super(context, new LadronzueloModel(context.bakeLayer(LADRONZUELO)), 0.35f);
            addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
        }

        @Override
        public ResourceLocation getTextureLocation(Ladronzuelo mob) {
            return TEXTURE;
        }
    }
}
