package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el gorrión, con el plumaje de su sexo. */
public class SparrowRenderer extends FlyingBirdRenderer<Sparrow, SparrowModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("sparrow"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/sparrow.png");
    private static final ResourceLocation FEMALE = Voley.id("textures/entity/sparrow_female.png");
    private static final ResourceLocation CLOSED = Voley.id("textures/entity/sparrow_closed.png");
    private static final ResourceLocation FEMALE_CLOSED = Voley.id("textures/entity/sparrow_female_closed.png");
    private static final float SCALE = 0.7f;

    public SparrowRenderer(EntityRendererProvider.Context context) {
        super(context, new SparrowModel(context.bakeLayer(LAYER)), 0.16f);
    }

    @Override
    protected boolean onPlayerModel() {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(Sparrow bird) {
        if (bird.eyesClosed()) return bird.isFemale() ? FEMALE_CLOSED : CLOSED;
        return bird.isFemale() ? FEMALE : TEXTURE;
    }

    @Override
    protected void scale(Sparrow bird, PoseStack pose, float partialTick) {
        float size = bird.isBaby() ? SCALE * 0.6f : SCALE;
        pose.scale(size, size, size);
    }
}
