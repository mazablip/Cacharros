package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class MobRenderers {
    private static final ModelLayerLocation BOMBUCHO = new ModelLayerLocation(Cacharros.id("bombucho"), "main");
    private static final ModelLayerLocation LADRONZUELO = new ModelLayerLocation(Cacharros.id("ladronzuelo"), "main");

    static final ModelLayerLocation DRAGON = new ModelLayerLocation(Cacharros.id("dragon"), "main");

    static final ModelLayerLocation ALIENITA = new ModelLayerLocation(Cacharros.id("alienita"), "main");

    static final ModelLayerLocation CHISPIN = new ModelLayerLocation(Cacharros.id("chispin"), "main");

    static final ModelLayerLocation FANTASMITA = new ModelLayerLocation(Cacharros.id("fantasmita"), "main");

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(ALIENITA, AlienitaModel::create);
        EntityRendererRegistry.register(Mobs.ALIENITA, AlienitaRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(CHISPIN, ChispinModel::create);
        EntityRendererRegistry.register(Mobs.CHISPIN, ChispinRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(FANTASMITA, FantasmitaModel::create);
        EntityRendererRegistry.register(Mobs.FANTASMITA, FantasmitaRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(DRAGON, DragonModelData::create);
        EntityRendererRegistry.register(Mobs.DRAGON, DragonRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(BOMBUCHO, BombuchoModel::create);
        EntityModelLayerRegistry.registerModelLayer(LADRONZUELO, LadronzueloModel::create);
        EntityRendererRegistry.register(Mobs.BOMBUCHO, BombuchoRenderer::new);
        EntityRendererRegistry.register(Mobs.LADRONZUELO, LadronzueloRenderer::new);
    }

    /** Ojos que brillan en la oscuridad. */
    private static final class Glow<T extends Entity, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType type;

        Glow(RenderLayerParent<T, M> parent, String texture) {
            super(parent);
            type = RenderType.eyes(Cacharros.id(texture));
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }

    /** Iris, gema, antenas y puntitos de la piel brillan, con el color de cada variante. */
    private static final class AlienGlow extends net.minecraft.client.renderer.entity.layers.RenderLayer<Alienita, AlienitaModel> {
        private static final ResourceLocation[] GLOW = {
                Cacharros.id("textures/entity/alienita_glow_0.png"), Cacharros.id("textures/entity/alienita_glow_1.png"),
                Cacharros.id("textures/entity/alienita_glow_2.png"), Cacharros.id("textures/entity/alienita_glow_3.png")};

        AlienGlow(RenderLayerParent<Alienita, AlienitaModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                           Alienita mob, float a, float b, float c, float d, float e, float f) {
            if (mob.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW[mob.variant()])),
                    0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        }
    }

    private static final class AlienitaRenderer extends MobRenderer<Alienita, AlienitaModel> {
        private static final ResourceLocation[] TEXTURES = {
                Cacharros.id("textures/entity/alienita_0.png"), Cacharros.id("textures/entity/alienita_1.png"),
                Cacharros.id("textures/entity/alienita_2.png"), Cacharros.id("textures/entity/alienita_3.png")};

        AlienitaRenderer(EntityRendererProvider.Context context) {
            super(context, new AlienitaModel(context.bakeLayer(ALIENITA)), 0.45f);
            addLayer(new AlienGlow(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Alienita mob) {
            return TEXTURES[mob.variant()];
        }
    }

    private static final class ChispinRenderer extends MobRenderer<Chispin, ChispinModel> {
        private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/chispin.png");

        ChispinRenderer(EntityRendererProvider.Context context) {
            super(context, new ChispinModel(context.bakeLayer(CHISPIN)), 0.3f);
            addLayer(new Glow<>(this, "textures/entity/chispin_glow.png"));
        }

        @Override
        protected float getWhiteOverlayProgress(Chispin mob, float partialTick) {
            return mob.isCurled() && mob.tickCount % 6 < 2 ? 0.35f : 0;
        }

        @Override
        public ResourceLocation getTextureLocation(Chispin mob) {
            return TEXTURE;
        }
    }

    private static final class BombuchoRenderer extends MobRenderer<Bombucho, BombuchoModel> {
        private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/bombucho.png");

        BombuchoRenderer(EntityRendererProvider.Context context) {
            super(context, new BombuchoModel(context.bakeLayer(BOMBUCHO)), 0.4f);
            addLayer(new Glow<>(this, "textures/entity/bombucho_eyes.png"));
        }

        @Override
        protected void scale(Bombucho mob, PoseStack pose, float partialTick) {
            float lit = Math.min(1f, mob.litTicks() / (float) Bombucho.FUSE);
            float swell = 1 + lit * 0.4f;
            // Se estira al saltar y se aplasta al caer.
            float stretch = Mth.clamp((float) (mob.getY() - mob.yOld) * 0.8f, -0.2f, 0.25f);
            pose.scale(swell * (1 - stretch * 0.5f), swell * (1 + stretch), swell * (1 - stretch * 0.5f));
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
            addLayer(new Glow<>(this, "textures/entity/ladronzuelo_eyes.png"));
        }

        @Override
        public ResourceLocation getTextureLocation(Ladronzuelo mob) {
            return TEXTURE;
        }
    }
}
