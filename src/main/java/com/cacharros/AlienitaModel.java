package com.cacharros;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Alienita: cabezona con antenas, coletas y unos muslazos. */
public class AlienitaModel extends HierarchicalModel<Alienita> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart lids;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart leftCalf;
    private final ModelPart rightCalf;
    private final ModelPart leftStalk;
    private final ModelPart rightStalk;
    private final ModelPart leftTail;
    private final ModelPart rightTail;
    private final ModelPart leftEar;
    private final ModelPart rightEar;

    public AlienitaModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        lids = head.getChild("lids");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        leftCalf = leftLeg.getChild("calf");
        rightCalf = rightLeg.getChild("calf");
        leftStalk = head.getChild("left_stalk");
        rightStalk = head.getChild("right_stalk");
        leftTail = head.getChild("left_tail");
        rightTail = head.getChild("right_tail");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3, -6, -2, 6, 6, 4), PartPose.offset(0, 15, 0));
        body.addOrReplaceChild("skirt",
                CubeListBuilder.create().texOffs(32, 12).addBox(-3.5f, -0.5f, -2.5f, 7, 2, 5), PartPose.ZERO);
        PartDefinition head = parts.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, 9, 0));
        head.addOrReplaceChild("hair",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4, -8, -4, 8, 3, 8, new CubeDeformation(0.4f)), PartPose.ZERO);
        head.addOrReplaceChild("lids",
                CubeListBuilder.create().texOffs(48, 40).addBox(-3.5f, -5, -4.05f, 7, 3, 1), PartPose.ZERO);
        CubeListBuilder stalk = CubeListBuilder.create().texOffs(10, 40).addBox(-0.5f, -4, -0.5f, 1, 4, 1);
        CubeListBuilder bulb = CubeListBuilder.create().texOffs(16, 40).addBox(-1, -2, -1, 2, 2, 2);
        head.addOrReplaceChild("left_stalk", stalk, PartPose.offsetAndRotation(2, -8, -1, -0.2f, 0, -0.25f))
                .addOrReplaceChild("bulb", bulb, PartPose.offset(0, -4, 0));
        head.addOrReplaceChild("right_stalk", stalk, PartPose.offsetAndRotation(-2, -8, -1, -0.2f, 0, 0.25f))
                .addOrReplaceChild("bulb", bulb, PartPose.offset(0, -4, 0));
        CubeListBuilder tail = CubeListBuilder.create().texOffs(26, 40).addBox(-1, 0, -1, 2, 6, 2);
        head.addOrReplaceChild("left_tail", tail, PartPose.offset(5, -5, 1));
        head.addOrReplaceChild("right_tail", tail, PartPose.offset(-5, -5, 1));
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(36, 40).addBox(0, -1.5f, -0.5f, 3, 3, 1), PartPose.offset(4, -4, 0));
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create().mirror().texOffs(36, 40).addBox(-3, -1.5f, -0.5f, 3, 3, 1), PartPose.offset(-4, -4, 0));
        parts.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 40).addBox(0, -1, -1, 2, 6, 2), PartPose.offset(3, 10, 0));
        parts.addOrReplaceChild("right_arm",
                CubeListBuilder.create().mirror().texOffs(0, 40).addBox(-2, -1, -1, 2, 6, 2), PartPose.offset(-3, 10, 0));
        for (String side : new String[]{"left", "right"}) {
            float x = side.equals("left") ? 2.7f : -2.7f;
            PartDefinition leg = parts.addOrReplaceChild(side + "_leg",
                    CubeListBuilder.create().texOffs(0, 28).addBox(-2.5f, 0, -2.5f, 5, 5, 5), PartPose.offset(x, 15, 0));
            PartDefinition calf = leg.addOrReplaceChild("calf",
                    CubeListBuilder.create().texOffs(20, 28).addBox(-1.5f, 0, -1.5f, 3, 4, 3), PartPose.offset(0, 5, 0));
            calf.addOrReplaceChild("foot",
                    CubeListBuilder.create().texOffs(32, 28).addBox(-1.5f, 3, -3, 3, 1, 4), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Alienita mob, float swing, float amount, float age, float yaw, float pitch) {
        float partial = age - mob.tickCount;
        float happy = mob.happy(partial);
        float hop = happy > 0 ? Mth.sin(happy * Mth.PI * 3) * (1 - happy) : 0;
        float sit = mob.isInSittingPose() ? 1 : 0;
        float stride = swing * 0.8f;
        float walk = amount;

        // Piernas: muslos grandes que se balancean, rodillas que se doblan.
        float thigh = Mth.cos(stride) * 1.0f * walk;
        leftLeg.xRot = thigh;
        rightLeg.xRot = -thigh;
        leftCalf.xRot = Math.max(0, -Mth.cos(stride + 0.9f)) * 1.0f * walk;
        rightCalf.xRot = Math.max(0, Mth.cos(stride + 0.9f)) * 1.0f * walk;
        // Patada al atacar.
        if (mob.attackAnim > 0) {
            float kick = Mth.sin(mob.attackAnim * Mth.PI);
            rightLeg.xRot = -1.7f * kick;
            rightCalf.xRot = 0.3f * kick;
            body.xRot = -0.25f * kick;
        } else {
            body.xRot = 0;
        }
        if (sit > 0) {
            leftLeg.xRot = rightLeg.xRot = -1.45f;
            leftCalf.xRot = rightCalf.xRot = 1.45f;
            leftLeg.zRot = -0.12f;
            rightLeg.zRot = 0.12f;
        } else {
            leftLeg.zRot = rightLeg.zRot = 0;
        }
        root.y = 5.5f * sit - hop * 3f - Math.abs(Mth.sin(stride)) * 0.7f * walk * (1 - sit);

        // Cabeza y brazos.
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        leftArm.xRot = -thigh * 0.8f;
        rightArm.xRot = thigh * 0.8f;
        leftArm.zRot = -0.1f - Mth.sin(age * 0.08f) * 0.05f;
        rightArm.zRot = -leftArm.zRot;
        if (sit > 0) {
            leftArm.xRot = rightArm.xRot = -0.9f;
            leftArm.zRot = 0.15f;
            rightArm.zRot = -0.15f;
        }
        if (happy > 0) {
            leftArm.xRot = rightArm.xRot = -2.8f + Mth.sin(age * 1.2f) * 0.3f;
            leftArm.zRot = 0.3f;
            rightArm.zRot = -0.3f;
        }

        // Antenas con retardo, coletas y orejas.
        float sway = Mth.sin(age * 0.12f);
        leftStalk.xRot = -0.2f - walk * 0.5f + sway * 0.12f - happy * 0.4f;
        rightStalk.xRot = -0.2f - walk * 0.5f - sway * 0.12f - happy * 0.4f;
        leftStalk.zRot = -0.25f + Mth.sin(age * 0.09f + 1) * 0.1f;
        rightStalk.zRot = 0.25f + Mth.sin(age * 0.09f + 2) * 0.1f;
        float bob = Math.abs(Mth.sin(stride)) * walk;
        leftTail.xRot = -0.15f - bob * 0.6f * 0.5f;
        rightTail.xRot = leftTail.xRot;
        leftTail.zRot = -0.12f + Mth.sin(stride) * 0.2f * walk + sway * 0.04f;
        rightTail.zRot = 0.12f + Mth.sin(stride) * 0.2f * walk - sway * 0.04f;
        float earTwitch = (age + mob.getId() * 5) % 80 < 6 ? Mth.sin(age * 2.2f) * 0.3f : 0;
        leftEar.zRot = -0.3f + earTwitch - sit * 0.3f;
        rightEar.zRot = 0.3f - earTwitch + sit * 0.3f;
        lids.visible = (age + mob.getId() * 13) % 70 < 4;
    }
}
