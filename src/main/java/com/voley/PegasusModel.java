package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Modelo del pegaso (generado por /root/gen/pegasus.py): cuerpo de caballo con alas. Textura 128x80. */
public class PegasusModel extends EntityModel<Pegasus> {
    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart legFR;
    private final ModelPart legFL;
    private final ModelPart legBR;
    private final ModelPart legBL;
    private final ModelPart wingR;
    private final ModelPart wingR2;
    private final ModelPart wingL;
    private final ModelPart wingL2;

    public PegasusModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        neck = root.getChild("neck");
        head = neck.getChild("head");
        tail = root.getChild("tail");
        legFR = root.getChild("legFR");
        legFL = root.getChild("legFL");
        legBR = root.getChild("legBR");
        legBL = root.getChild("legBL");
        wingR = root.getChild("wingR");
        wingR2 = wingR.getChild("wingR2");
        wingL = root.getChild("wingL");
        wingL2 = wingL.getChild("wingL2");
    }

    /** mode 0 = cuerpo, 1 = armadura, 2 = silla. */
    public static LayerDefinition createLayer(int mode) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        switch (mode) {
            case 1 -> {
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-5.0f, 3.0f, -11.0f, 10.0f, 10.0f, 22.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                    .texOffs(64, 0).addBox(-2.0f, -11.0f, -3.0f, 4.0f, 13.0f, 6.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(0.0f, 5.0f, -9.0f, 0.5f, 0.0f, 0.0f));
            PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-3.0f, -3.0f, -6.0f, 6.0f, 6.0f, 9.0f, new CubeDeformation(0.5f))
                    .texOffs(76, 47).addBox(-2.0f, -1.0f, -12.0f, 5.0f, 4.0f, 6.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(0.0f, -11.0f, 0.0f, 0.3f, 0.0f, 0.0f));
            PartDefinition earR = head.addOrReplaceChild("earR", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition earL = head.addOrReplaceChild("earL", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition forelock = head.addOrReplaceChild("forelock", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, -3.0f, -5.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition mane = neck.addOrReplaceChild("mane", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, -11.0f, 3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, 4.0f, 10.0f, 0.9f, 0.0f, 0.0f));
            PartDefinition legFR = root.addOrReplaceChild("legFR", CubeListBuilder.create()
                    .texOffs(38, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(-3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legFL = root.addOrReplaceChild("legFL", CubeListBuilder.create()
                    .texOffs(54, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBR = root.addOrReplaceChild("legBR", CubeListBuilder.create()
                    .texOffs(70, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(-3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBL = root.addOrReplaceChild("legBL", CubeListBuilder.create()
                    .texOffs(86, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.5f)), PartPose.offsetAndRotation(3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR2 = wingR.addOrReplaceChild("wingR2", CubeListBuilder.create(), PartPose.offsetAndRotation(-9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL2 = wingL.addOrReplaceChild("wingL2", CubeListBuilder.create(), PartPose.offsetAndRotation(9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            }
            case 2 -> {
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-4.5f, 1.5f, -4.0f, 9.0f, 2.0f, 9.0f, new CubeDeformation(0.0f))
                    .texOffs(0, 0).addBox(-5.5f, 2.5f, -1.0f, 11.0f, 11.0f, 3.0f, new CubeDeformation(0.0f))
                    .texOffs(0, 0).addBox(-2.0f, 0.5f, -5.0f, 4.0f, 2.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, 5.0f, -9.0f, 0.5f, 0.0f, 0.0f));
            PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, -11.0f, 0.0f, 0.3f, 0.0f, 0.0f));
            PartDefinition earR = head.addOrReplaceChild("earR", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition earL = head.addOrReplaceChild("earL", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition forelock = head.addOrReplaceChild("forelock", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, -3.0f, -5.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition mane = neck.addOrReplaceChild("mane", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, -11.0f, 3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0f, 4.0f, 10.0f, 0.9f, 0.0f, 0.0f));
            PartDefinition legFR = root.addOrReplaceChild("legFR", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legFL = root.addOrReplaceChild("legFL", CubeListBuilder.create(), PartPose.offsetAndRotation(3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBR = root.addOrReplaceChild("legBR", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBL = root.addOrReplaceChild("legBL", CubeListBuilder.create(), PartPose.offsetAndRotation(3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR2 = wingR.addOrReplaceChild("wingR2", CubeListBuilder.create(), PartPose.offsetAndRotation(-9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create(), PartPose.offsetAndRotation(4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL2 = wingL.addOrReplaceChild("wingL2", CubeListBuilder.create(), PartPose.offsetAndRotation(9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            }
            default -> {
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-5.0f, 3.0f, -11.0f, 10.0f, 10.0f, 22.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                    .texOffs(64, 0).addBox(-2.0f, -11.0f, -3.0f, 4.0f, 13.0f, 6.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 5.0f, -9.0f, 0.5f, 0.0f, 0.0f));
            PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-3.0f, -3.0f, -6.0f, 6.0f, 6.0f, 9.0f, new CubeDeformation(0.0f))
                    .texOffs(76, 47).addBox(-2.0f, -1.0f, -12.0f, 5.0f, 4.0f, 6.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -11.0f, 0.0f, 0.3f, 0.0f, 0.0f));
            PartDefinition earR = head.addOrReplaceChild("earR", CubeListBuilder.create()
                    .texOffs(68, 58).addBox(-1.0f, -3.0f, -1.0f, 2.0f, 3.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition earL = head.addOrReplaceChild("earL", CubeListBuilder.create()
                    .texOffs(76, 58).addBox(-1.0f, -3.0f, -1.0f, 2.0f, 3.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(2.0f, -3.0f, 1.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition forelock = head.addOrReplaceChild("forelock", CubeListBuilder.create()
                    .texOffs(84, 58).addBox(-1.0f, -1.0f, -1.0f, 2.0f, 2.0f, 3.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -3.0f, -5.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition mane = neck.addOrReplaceChild("mane", CubeListBuilder.create()
                    .texOffs(30, 32).addBox(-1.0f, 0.0f, 0.0f, 2.0f, 13.0f, 2.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, -11.0f, 3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                    .texOffs(84, 0).addBox(-2.0f, 0.0f, -1.0f, 4.0f, 12.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(0.0f, 4.0f, 10.0f, 0.9f, 0.0f, 0.0f));
            PartDefinition legFR = root.addOrReplaceChild("legFR", CubeListBuilder.create()
                    .texOffs(38, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legFL = root.addOrReplaceChild("legFL", CubeListBuilder.create()
                    .texOffs(54, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(3.0f, 13.0f, -9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBR = root.addOrReplaceChild("legBR", CubeListBuilder.create()
                    .texOffs(70, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition legBL = root.addOrReplaceChild("legBL", CubeListBuilder.create()
                    .texOffs(86, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 11.0f, 4.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(3.0f, 13.0f, 9.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR = root.addOrReplaceChild("wingR", CubeListBuilder.create()
                    .texOffs(94, 58).addBox(-9.0f, -1.0f, -1.0f, 9.0f, 2.0f, 2.0f, new CubeDeformation(0.0f))
                    .texOffs(0, 47).addBox(-9.0f, 0.0f, 0.0f, 9.0f, 1.0f, 10.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingR2 = wingR.addOrReplaceChild("wingR2", CubeListBuilder.create()
                    .texOffs(0, 67).addBox(-9.0f, -1.0f, -1.0f, 9.0f, 2.0f, 2.0f, new CubeDeformation(0.0f))
                    .texOffs(0, 58).addBox(-9.0f, 0.0f, 0.0f, 9.0f, 1.0f, 8.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(-9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL = root.addOrReplaceChild("wingL", CubeListBuilder.create()
                    .texOffs(22, 67).addBox(0.0f, -1.0f, -1.0f, 9.0f, 2.0f, 2.0f, new CubeDeformation(0.0f))
                    .texOffs(38, 47).addBox(0.0f, 0.0f, 0.0f, 9.0f, 1.0f, 10.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(4.0f, 4.0f, -3.0f, 0.0f, 0.0f, 0.0f));
            PartDefinition wingL2 = wingL.addOrReplaceChild("wingL2", CubeListBuilder.create()
                    .texOffs(44, 67).addBox(0.0f, -1.0f, -1.0f, 9.0f, 2.0f, 2.0f, new CubeDeformation(0.0f))
                    .texOffs(34, 58).addBox(0.0f, 0.0f, 0.0f, 9.0f, 1.0f, 8.0f, new CubeDeformation(0.0f)), PartPose.offsetAndRotation(9.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f));
            }
        }
        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override
    public void setupAnim(Pegasus pegasus, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float wing = pegasus.wingSpread();
        float swing = Mth.cos(limbSwing * 0.6662f) * 1.3f * limbSwingAmount;
        neck.xRot = 0.5f + headPitch * ((float) Math.PI / 180f) * 0.5f;
        head.xRot = 0.3f + headPitch * ((float) Math.PI / 180f) * 0.5f;
        neck.yRot = headYaw * ((float) Math.PI / 180f) * 0.5f;
        head.yRot = headYaw * ((float) Math.PI / 180f) * 0.5f;
        float tuck = wing;
        legFR.xRot = Mth.lerp(tuck, swing, 0.7f + Mth.sin(age * 0.3f) * 0.08f);
        legFL.xRot = Mth.lerp(tuck, -swing, 0.7f - Mth.sin(age * 0.3f) * 0.08f);
        legBR.xRot = Mth.lerp(tuck, -swing, -0.35f + Mth.sin(age * 0.3f) * 0.08f);
        legBL.xRot = Mth.lerp(tuck, swing, -0.35f - Mth.sin(age * 0.3f) * 0.08f);
        tail.xRot = Mth.lerp(tuck, 0.9f + Mth.sin(age * 0.08f) * 0.05f, 0.55f);
        tail.yRot = Mth.sin(age * 0.11f) * 0.12f;
        // Alas: plegadas junto al cuerpo en tierra; abiertas y batiendo en el aire.
        float flap = Mth.sin(age * 0.7f);
        float open = 0.25f + flap * 0.7f;
        float a = Mth.lerp(wing, -1.25f, open);
        wingR.zRot = a;
        wingL.zRot = -a;
        wingR.yRot = (1 - wing) * -0.3f;
        wingL.yRot = (1 - wing) * 0.3f;
        float outer = Mth.lerp(wing, -0.9f, -0.2f + Mth.sin(age * 0.7f - 0.9f) * 0.45f);
        wingR2.zRot = outer;
        wingL2.zRot = -outer;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
        root.render(pose, consumer, light, overlay, color);
    }
}
