package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el ave fénix, que brilla con luz propia mientras no sea ceniza. */
public class PhoenixRenderer extends FlyingBirdRenderer<Phoenix, PhoenixModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("phoenix"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/phoenix.png");
    private static final ResourceLocation GLOW = Voley.id("textures/entity/phoenix_glow.png");
    private static final float SCALE = 1.1f;

    public PhoenixRenderer(EntityRendererProvider.Context context) {
        super(context, new PhoenixModel(context.bakeLayer(LAYER)), 1.5f);
        addLayer(new Glow(this));
    }

    @Override
    protected void scale(Phoenix phoenix, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** Las cenizas son un montoncito: su sombra también. */
    @Override
    protected float getShadowRadius(Phoenix phoenix) {
        return phoenix.inAshes() ? 0.5f : super.getShadowRadius(phoenix);
    }

    @Override
    public ResourceLocation getTextureLocation(Phoenix phoenix) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(Phoenix phoenix, BlockPos pos) {
        return phoenix.inAshes() ? super.getBlockLightLevel(phoenix, pos) : 15;
    }

    @Override
    protected void setupRotations(Phoenix phoenix, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(phoenix, pose, bob, yBodyRot, partialTick, scale);
        float bank = phoenix.bank(partialTick);
        float climb = phoenix.climb(partialTick);
        if (Math.abs(bank) < 0.1f && Math.abs(climb) < 0.1f) return;
        pose.translate(0f, phoenix.pivot(), 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-bank));
        pose.mulPose(Axis.XP.rotationDegrees(climb));
        pose.translate(0f, -phoenix.pivot(), 0f);
    }

    /** Ojos, ojos de la cola y filos encendidos, que brillan en la oscuridad. */
    private static final class Glow extends RenderLayer<Phoenix, PhoenixModel> {
        Glow(RenderLayerParent<Phoenix, PhoenixModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Phoenix phoenix, float limbSwing,
                float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (phoenix.inAshes() || phoenix.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), 0xF00000, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
