package com.voley;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WalrusRenderer extends MobRenderer<Walrus, WalrusModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("walrus"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/walrus.png");

    public WalrusRenderer(EntityRendererProvider.Context context) {
        super(context, new WalrusModel(context.bakeLayer(LAYER)), 0.8f);
    }

    @Override
    public ResourceLocation getTextureLocation(Walrus walrus) {
        return TEXTURE;
    }
}
