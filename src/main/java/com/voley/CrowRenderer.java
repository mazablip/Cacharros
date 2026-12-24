package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el cuervo y lo inclina en las curvas, al subir y al bajar. */
public class CrowRenderer extends MobRenderer<Crow, CrowModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("crow"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/crow.png");
    private static final float SCALE = 0.75f;
    private static final float CENTER = 0.26f;

    public CrowRenderer(EntityRendererProvider.Context context) {
        super(context, new CrowModel(context.bakeLayer(LAYER)), 0.2f);
    }

    @Override
    public ResourceLocation getTextureLocation(Crow crow) {
        return TEXTURE;
    }

    @Override
    protected void scale(Crow crow, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(Crow crow, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(crow, pose, bob, yBodyRot, partialTick, scale);
        if (!crow.airborne()) return;
        pose.translate(0f, CENTER, 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-crow.bank(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(crow.climb(partialTick)));
        pose.translate(0f, -CENTER, 0f);
    }
}
