package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.DolphinModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.animal.Dolphin;

/** Delfín de vóley: el de siempre, con una cinta naranja alrededor de la aleta derecha. */
public class VoleyDolphinRenderer extends DolphinRenderer {
    public static final ModelLayerLocation RIBBON_LAYER = new ModelLayerLocation(Voley.id("dolphin_ribbon"), "main");

    public VoleyDolphinRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new RibbonLayer(this, context.bakeLayer(RIBBON_LAYER)));
    }

    /** La aleta derecha del delfín, apenas más gruesa. Las dos aletas comparten textura, por eso va en capa aparte. */
    public static LayerDefinition createRibbonLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("fin", CubeListBuilder.create().texOffs(48, 20)
                .addBox(-0.5f, -4f, 0, 1, 4, 7, new CubeDeformation(0.03f)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static final class RibbonLayer extends RenderLayer<Dolphin, DolphinModel<Dolphin>> {
        private final ModelPart fin;

        RibbonLayer(RenderLayerParent<Dolphin, DolphinModel<Dolphin>> parent, ModelPart root) {
            super(parent);
            this.fin = root.getChild("fin");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Dolphin dolphin, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(dolphin instanceof VoleyDolphin) || dolphin.isInvisible()) return;
            ModelPart body = getParentModel().root().getChild("body");
            fin.copyFrom(body.getChild("right_fin"));
            pose.pushPose();
            body.translateAndRotate(pose);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(DolphinTextures.ribbon()));
            fin.render(pose, consumer, light, LivingEntityRenderer.getOverlayCoords(dolphin, 0f));
            pose.popPose();
        }
    }
}
