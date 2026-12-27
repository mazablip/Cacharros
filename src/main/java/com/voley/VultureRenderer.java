package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el buitre y lo inclina en los círculos, al subir y al bajar. */
public class VultureRenderer extends FlyingBirdRenderer<Vulture, VultureModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("vulture"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/vulture.png");
    private static final float SCALE = 0.95f;
    /** En el brazo se dibuja más recogido, para que no tape a quien lo lleva. */
    private static final float ARM_SCALE = 0.65f;
    private static final float CENTER = 0.6f;

    public VultureRenderer(EntityRendererProvider.Context context) {
        super(context, new VultureModel(context.bakeLayer(LAYER)), 0.45f);
    }

    @Override
    public ResourceLocation getTextureLocation(Vulture bird) {
        return TEXTURE;
    }

    @Override
    protected void scale(Vulture bird, PoseStack pose, float partialTick) {
        float size = (bird.perched() ? ARM_SCALE : SCALE) * (bird.isBaby() ? 0.55f : 1f);
        pose.scale(size, size, size);
    }

    @Override
    protected void setupRotations(Vulture bird, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(bird, pose, bob, yBodyRot, partialTick, scale);
        if (!bird.airborne()) return;
        pose.translate(0f, CENTER, 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-bird.bank(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(bird.climb(partialTick)));
        pose.translate(0f, -CENTER, 0f);
    }
}
