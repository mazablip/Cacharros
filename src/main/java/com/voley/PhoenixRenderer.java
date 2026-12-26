package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el ave fénix, que brilla con luz propia mientras no sea ceniza. */
public class PhoenixRenderer extends FlyingBirdRenderer<Phoenix, PhoenixModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("phoenix"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/phoenix.png");
    private static final float SCALE = 1.15f;
    private static final float CENTER = 0.75f;

    public PhoenixRenderer(EntityRendererProvider.Context context) {
        super(context, new PhoenixModel(context.bakeLayer(LAYER)), 0.55f);
    }

    @Override
    protected void scale(Phoenix phoenix, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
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
        if (!phoenix.airborne()) return;
        pose.translate(0f, CENTER, 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-phoenix.bank(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(phoenix.climb(partialTick)));
        pose.translate(0f, -CENTER, 0f);
    }
}
