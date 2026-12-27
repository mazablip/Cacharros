package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el pichoncito. El modelo va al doble de resolución, así que se reduce. */
public class PigeonChickRenderer extends FlyingBirdRenderer<PigeonChick, PigeonChickModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("pigeon_chick"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/pigeon_chick.png");
    private static final float SCALE = 0.42f;

    public PigeonChickRenderer(EntityRendererProvider.Context context) {
        super(context, new PigeonChickModel(context.bakeLayer(LAYER)), 0.18f);
    }

    @Override
    public ResourceLocation getTextureLocation(PigeonChick chick) {
        return TEXTURE;
    }

    @Override
    protected void scale(PigeonChick chick, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }
}
