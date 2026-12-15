package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

class DragonRenderer extends MobRenderer<Dragon, DragonModel> {
    private static final float SCALE = 1.3f;
    private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/dragon.png");

    DragonRenderer(EntityRendererProvider.Context context) {
        super(context, new DragonModel(context.bakeLayer(MobRenderers.DRAGON)), 1.6f);
        addLayer(new Eyes(this));
        addLayer(new Glow(this));
    }

    @Override
    protected void scale(Dragon dragon, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(Dragon dragon, PoseStack pose, float bob, float yaw, float partial, float scale) {
        super.setupRotations(dragon, pose, bob, yaw, partial, scale);
        // Cabeceo y alabeo alrededor del centro del cuerpo.
        pose.translate(0, 1.4f, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-dragon.anim.pitch(partial)));
        pose.mulPose(Axis.ZP.rotationDegrees(-dragon.anim.roll(partial) - dragon.anim.barrel(partial)));
        pose.translate(0, -1.4f, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(Dragon dragon) {
        return TEXTURE;
    }

    private static final class Eyes extends EyesLayer<Dragon, DragonModel> {
        private static final RenderType TYPE = RenderType.eyes(Cacharros.id("textures/entity/dragon_eyes.png"));

        Eyes(RenderLayerParent<Dragon, DragonModel> parent) {
            super(parent);
        }

        @Override
        public RenderType renderType() {
            return TYPE;
        }
    }

    /** La garganta y el vientre se encienden al escupir fuego. */
    private static final class Glow extends RenderLayer<Dragon, DragonModel> {
        private static final RenderType TYPE = RenderType.eyes(Cacharros.id("textures/entity/dragon_glow.png"));

        Glow(RenderLayerParent<Dragon, DragonModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Dragon dragon, float swing,
                           float amount, float partial, float age, float headYaw, float headPitch) {
            if (dragon.anim.breath(partial) < 0.3f) return;
            VertexConsumer vertices = buffers.getBuffer(TYPE);
            getParentModel().renderToBuffer(pose, vertices, 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }
}
