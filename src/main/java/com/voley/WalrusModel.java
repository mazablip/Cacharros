package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Modelo de la morsa (generado por walrus.py): cuerpo grueso, hocico de bigotes, colmillos y aletas. */
public class WalrusModel extends EntityModel<Walrus> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart flipFR;
    private final ModelPart flipFL;
    private final ModelPart flipBR;
    private final ModelPart flipBL;

    public WalrusModel(ModelPart root) {
        super(net.minecraft.client.renderer.RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.flipFR = body.getChild("flipFR");
        this.flipFL = body.getChild("flipFL");
        this.flipBR = body.getChild("flipBR");
        this.flipBL = body.getChild("flipBL");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8f, -8f, -12f, 16f, 16f, 24f), PartPose.offset(0f, 16f, 0f));
        PartDefinition hump = body.addOrReplaceChild("hump", CubeListBuilder.create().texOffs(0, 40).addBox(-6f, -11f, -9f, 12f, 3f, 10f), PartPose.offset(0f, 0f, 0f));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(80, 0).addBox(-5.5f, -5f, -9f, 11f, 10f, 9f), PartPose.offset(0f, -1f, -12f));
        PartDefinition muzzle = head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(0, 53).addBox(-5f, 0f, -13f, 10f, 5f, 4f), PartPose.offset(0f, 0f, 0f));
        PartDefinition nose = head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(92, 53).addBox(-2f, -0.5f, -13.6f, 4f, 2f, 1f), PartPose.offset(0f, 0f, 0f));
        PartDefinition tuskR = head.addOrReplaceChild("tuskR", CubeListBuilder.create().texOffs(108, 40).addBox(-1f, 0f, -1f, 2f, 8f, 2f), PartPose.offset(-3.2f, 4.5f, -11f));
        PartDefinition tuskL = head.addOrReplaceChild("tuskL", CubeListBuilder.create().texOffs(116, 40).addBox(-1f, 0f, -1f, 2f, 8f, 2f), PartPose.offset(3.2f, 4.5f, -11f));
        PartDefinition flipFR = body.addOrReplaceChild("flipFR", CubeListBuilder.create().texOffs(28, 53).addBox(-9f, -1f, -3f, 9f, 2f, 7f), PartPose.offset(-8f, 5f, -6f));
        PartDefinition flipFL = body.addOrReplaceChild("flipFL", CubeListBuilder.create().texOffs(60, 53).addBox(0f, -1f, -3f, 9f, 2f, 7f), PartPose.offset(8f, 5f, -6f));
        PartDefinition flipBR = body.addOrReplaceChild("flipBR", CubeListBuilder.create().texOffs(44, 40).addBox(-3f, -1f, 0f, 6f, 2f, 10f), PartPose.offset(-3f, 5f, 12f));
        PartDefinition flipBL = body.addOrReplaceChild("flipBL", CubeListBuilder.create().texOffs(76, 40).addBox(-3f, -1f, 0f, 6f, 2f, 10f), PartPose.offset(3f, 5f, 12f));
        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override
    public void setupAnim(Walrus walrus, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        boolean swimming = walrus.getDeltaMovement().horizontalDistanceSqr() > 1.0E-7 || walrus.isInWater();
        float pitch = headPitch * Mth.DEG_TO_RAD;
        body.xRot = swimming ? pitch : 0f;
        body.yRot = headYaw * Mth.DEG_TO_RAD * 0.35f;
        if (swimming) body.xRot += -0.05f - 0.05f * Mth.cos(age * 0.3f);
        head.xRot = swimming ? -pitch * 0.4f : headPitch * Mth.DEG_TO_RAD;
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.65f;
        float flap = swimming ? Mth.sin(age * 0.35f) * 0.45f : Mth.sin(age * 0.08f) * 0.06f;
        flipFR.zRot = -0.5f + flap;
        flipFL.zRot = 0.5f - flap;
        flipFR.yRot = 0.4f;
        flipFL.yRot = -0.4f;
        float wag = swimming ? Mth.sin(age * 0.3f) * 0.3f : 0f;
        flipBR.yRot = 0.15f + wag;
        flipBL.yRot = -0.15f + wag;
        flipBR.xRot = -0.1f + (swimming ? Mth.cos(age * 0.3f) * 0.15f : 0f);
        flipBL.xRot = flipBR.xRot;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
        root.render(pose, consumer, light, overlay, color);
    }
}
