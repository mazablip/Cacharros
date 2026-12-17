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
    private final ModelPart hairBack;
    private final ModelPart tail;
    private final ModelPart leftLid;
    private final ModelPart rightLid;

    public AlienitaModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        leftLid = head.getChild("left_lid");
        rightLid = head.getChild("right_lid");
        hairBack = head.getChild("hair_back");
        tail = body.getChild("tail");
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
                CubeListBuilder.create().texOffs(32, 12).addBox(-3.5f, -0.5f, -2.5f, 7, 2, 5, new CubeDeformation(0.7f)), PartPose.ZERO);
        body.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(0, 58).addBox(-3.5f, -6.4f, -2.5f, 7, 1, 5), PartPose.ZERO);
        body.addOrReplaceChild("belt",
                CubeListBuilder.create().texOffs(24, 58).addBox(-3.5f, -1.5f, -2.5f, 7, 1, 5), PartPose.ZERO);
        body.addOrReplaceChild("gem",
                CubeListBuilder.create().texOffs(48, 58).addBox(-1, -2.1f, -3, 2, 2, 1), PartPose.ZERO);
        PartDefinition tail = body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(16, 50).addBox(-0.5f, -0.5f, 0, 1, 1, 5), PartPose.offset(0, -0.5f, 2.2f));
        tail.addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(30, 50).addBox(-1, -1, -1, 2, 2, 2), PartPose.offset(0, 0, 5.6f));

        PartDefinition head = parts.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, 9, 0));
        head.addOrReplaceChild("hair",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4, -8, -4, 8, 3, 8, new CubeDeformation(0.4f)), PartPose.ZERO);
        head.addOrReplaceChild("bangs",
                CubeListBuilder.create().texOffs(32, 19).addBox(-4, -7.6f, -4.6f, 8, 2, 1), PartPose.rotation(0.12f, 0, 0));
        head.addOrReplaceChild("hair_back",
                CubeListBuilder.create().texOffs(32, 23).addBox(-4, 0, 0, 8, 7, 2), PartPose.offset(0, -7.4f, 4.2f));
        CubeListBuilder lock = CubeListBuilder.create().texOffs(48, 50).addBox(-0.5f, 0, -1, 1, 5, 2);
        head.addOrReplaceChild("left_lock", lock, PartPose.offset(4.3f, -6, -2.5f));
        head.addOrReplaceChild("right_lock", lock, PartPose.offset(-4.3f, -6, -2.5f));
        CubeListBuilder lid = CubeListBuilder.create().texOffs(48, 40).addBox(0, -6, -4.05f, 3, 4, 1);
        head.addOrReplaceChild("left_lid", CubeListBuilder.create().texOffs(48, 40).addBox(1, -6, -4.05f, 3, 4, 1), PartPose.ZERO);
        head.addOrReplaceChild("right_lid", CubeListBuilder.create().texOffs(48, 40).addBox(-4, -6, -4.05f, 3, 4, 1), PartPose.ZERO);
        CubeListBuilder stalk = CubeListBuilder.create().texOffs(10, 40).addBox(-0.5f, -4, -0.5f, 1, 4, 1);
        CubeListBuilder bulb = CubeListBuilder.create().texOffs(16, 40).addBox(-1, -2, -1, 2, 2, 2);
        head.addOrReplaceChild("left_stalk", stalk, PartPose.offsetAndRotation(2, -8, -1, -0.2f, 0, -0.25f))
                .addOrReplaceChild("bulb", bulb, PartPose.offset(0, -4, 0));
        head.addOrReplaceChild("right_stalk", stalk, PartPose.offsetAndRotation(-2, -8, -1, -0.2f, 0, 0.25f))
                .addOrReplaceChild("bulb", bulb, PartPose.offset(0, -4, 0));
        CubeListBuilder tailL = CubeListBuilder.create().texOffs(26, 40).addBox(-1, 0, -1, 2, 6, 2);
        CubeListBuilder bow = CubeListBuilder.create().texOffs(40, 50).addBox(-1.5f, -1, -1.5f, 3, 1, 1);
        head.addOrReplaceChild("left_tail", tailL, PartPose.offset(5, -5, 1))
                .addOrReplaceChild("bow", bow, PartPose.offset(0, 0.4f, -0.5f));
        head.addOrReplaceChild("right_tail", tailL, PartPose.offset(-5, -5, 1))
                .addOrReplaceChild("bow", bow, PartPose.offset(0, 0.4f, -0.5f));
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(36, 40).addBox(0, -1.5f, -0.5f, 3, 3, 1), PartPose.offset(4, -3.5f, 0.5f));
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create().mirror().texOffs(36, 40).addBox(-3, -1.5f, -0.5f, 3, 3, 1), PartPose.offset(-4, -3.5f, 0.5f));

        PartDefinition leftArm = parts.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 40).addBox(0, -1, -1, 2, 6, 2), PartPose.offset(3, 10, 0));
        leftArm.addOrReplaceChild("pad", CubeListBuilder.create().texOffs(52, 45).addBox(-0.5f, -1.8f, -1.5f, 3, 1, 3), PartPose.ZERO);
        leftArm.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(36, 45).addBox(-0.5f, 3.5f, -1.5f, 3, 2, 3), PartPose.ZERO);
        PartDefinition rightArm = parts.addOrReplaceChild("right_arm",
                CubeListBuilder.create().mirror().texOffs(0, 40).addBox(-2, -1, -1, 2, 6, 2), PartPose.offset(-3, 10, 0));
        rightArm.addOrReplaceChild("pad", CubeListBuilder.create().texOffs(52, 45).addBox(-2.5f, -1.8f, -1.5f, 3, 1, 3), PartPose.ZERO);
        rightArm.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(36, 45).addBox(-2.5f, 3.5f, -1.5f, 3, 2, 3), PartPose.ZERO);

        for (String side : new String[]{"left", "right"}) {
            float x = side.equals("left") ? 2.7f : -2.7f;
            PartDefinition leg = parts.addOrReplaceChild(side + "_leg",
                    CubeListBuilder.create().texOffs(0, 28).addBox(-2.5f, 0, -2.5f, 5, 5, 5), PartPose.offset(x, 15, 0));
            PartDefinition calf = leg.addOrReplaceChild("calf",
                    CubeListBuilder.create().texOffs(20, 28).addBox(-1.5f, 0, -1.5f, 3, 4, 3), PartPose.offset(0, 5, 0));
            calf.addOrReplaceChild("foot",
                    CubeListBuilder.create().texOffs(0, 50).addBox(-1.5f, 3, -3, 3, 1, 4), PartPose.ZERO);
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
        boolean blink = (age + mob.getId() * 13) % 70 < 4;
        leftLid.visible = blink;
        rightLid.visible = blink;

        // Respiración, cola, pelo y caderas.
        float breath = Mth.sin(age * 0.1f) * 0.02f;
        body.yScale = 1 + breath;
        body.yRot = Mth.sin(stride) * 0.1f * walk;
        tail.yRot = Mth.sin(age * 0.15f) * 0.35f - body.yRot * 2 + (happy > 0 ? Mth.sin(age * 1.5f) * 0.6f : 0);
        tail.xRot = -0.35f - walk * 0.25f - sit * 0.5f + Mth.sin(age * 0.07f) * 0.05f;
        hairBack.xRot = 0.08f + walk * 0.35f + sway * 0.03f + sit * 0.05f + Math.abs(hop) * 0.3f;
    }
}
