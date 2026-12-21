package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.DolphinModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Dolphin;

/** Delfín de vóley: el de siempre, con una pequeña aleta dorsal y un parche naranja en la cola. */
public class VoleyDolphinRenderer extends DolphinRenderer {
    public static final ModelLayerLocation FIN_LAYER = new ModelLayerLocation(Voley.id("dolphin_fin"), "main");
    private static final ResourceLocation FIN_TEXTURE = Voley.id("textures/entity/dolphin_fin.png");

    @Override
    public ResourceLocation getTextureLocation(Dolphin dolphin) {
        return dolphin instanceof VoleyDolphin ? DolphinTextures.patched() : super.getTextureLocation(dolphin);
    }

    public VoleyDolphinRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new FinLayer(this, context.bakeLayer(FIN_LAYER)));
    }

    public static LayerDefinition createFinLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // Coordenadas del cuerpo del delfín: sobresale por encima del lomo, hacia la cola.
        mesh.getRoot().addOrReplaceChild("fin", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -9.5f, 8.5f, 1, 3, 4)
                .texOffs(0, 8).addBox(-0.5f, -11.5f, 10.5f, 1, 2, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    private static final class FinLayer extends RenderLayer<Dolphin, DolphinModel<Dolphin>> {
        private final ModelPart fin;

        FinLayer(RenderLayerParent<Dolphin, DolphinModel<Dolphin>> parent, ModelPart root) {
            super(parent);
            this.fin = root.getChild("fin");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Dolphin dolphin, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(dolphin instanceof VoleyDolphin) || dolphin.isInvisible()) return;
            // Sigue la inclinación del cuerpo del delfín.
            fin.copyFrom(getParentModel().root().getChild("body"));
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(FIN_TEXTURE));
            fin.render(pose, consumer, light, LivingEntityRenderer.getOverlayCoords(dolphin, 0f));
        }
    }
}
