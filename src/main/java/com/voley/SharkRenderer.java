package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SharkRenderer extends MobRenderer<Shark, SharkModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("basking_shark"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/basking_shark.png");

    public SharkRenderer(EntityRendererProvider.Context context) {
        super(context, new SharkModel(context.bakeLayer(LAYER)), 1.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(Shark shark) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(Shark shark, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(shark, pose, bob, yBodyRot, partialTick, scale);
        pose.translate(0f, 0.75f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(shark.pitch(partialTick)));
        pose.translate(0f, -0.75f, 0f);
    }
}
