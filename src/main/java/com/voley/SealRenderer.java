package com.voley;

import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Dolphin;

/** Foca: modelo de delfín con piel de foca. */
public class SealRenderer extends DolphinRenderer {
    public SealRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Dolphin dolphin) {
        return dolphin instanceof Seal ? SealTextures.skin() : super.getTextureLocation(dolphin);
    }
}
