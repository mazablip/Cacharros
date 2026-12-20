package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Horse;

/** Pegaso: el modelo de caballo de siempre (con su silla y armadura) teñido por sus genes, más unas alas con plumas. */
public class PegasusRenderer extends HorseRenderer {
    public static final ModelLayerLocation WINGS_LAYER = new ModelLayerLocation(Voley.id("pegasus"), "wings");

    public PegasusRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new WingsLayer(this, new PegasusWingsModel(context.bakeLayer(WINGS_LAYER))));
    }

    @Override
    public ResourceLocation getTextureLocation(Horse horse) {
        if (horse instanceof Pegasus pegasus) {
            return PegasusTextures.body(pegasus.color(PegasusGenes.COAT), pegasus.color(PegasusGenes.MANE), pegasus.color(PegasusGenes.SOCKS));
        }
        return super.getTextureLocation(horse);
    }

    private static final class WingsLayer extends RenderLayer<Horse, HorseModel<Horse>> {
        private final PegasusWingsModel model;

        WingsLayer(RenderLayerParent<Horse, HorseModel<Horse>> parent, PegasusWingsModel model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(horse instanceof Pegasus pegasus) || horse.isBaby() || horse.isInvisible()) return;
            model.setupAnim(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(PegasusTextures.wing(pegasus.color(PegasusGenes.WINGS)))),
                    light, LivingEntityRenderer.getOverlayCoords(horse, 0f), -1);
        }
    }
}
