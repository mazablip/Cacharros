package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

public class LadronzueloModel extends HierarchicalModel<Ladronzuelo> implements ArmedModel {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;
    private final ModelPart sack;
    private final ModelPart body;
    private final ModelPart leftEar;
    private final ModelPart rightEar;
    private final ModelPart lids;

    public LadronzueloModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        sack = root.getChild("sack");
        body = root.getChild("body");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        lids = head.getChild("lids");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -7, -3.5f, 8, 7, 7),
                PartPose.offset(0, 11, 0));
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(40, 0).addBox(0, -1.5f, -0.5f, 3, 3, 1),
                PartPose.offset(4, -3.5f, 0));
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create().texOffs(40, 0).addBox(-3, -1.5f, -0.5f, 3, 3, 1),
                PartPose.offset(-4, -3.5f, 0));
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(48, 0).addBox(-1, -3, -5, 2, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("lids",
                CubeListBuilder.create().texOffs(0, 40).addBox(-3, -4, -3.7f, 6, 1, 1), PartPose.ZERO);
        parts.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 14).addBox(-3, 0, -2, 6, 7, 4),
                PartPose.offset(0, 11, 0));
        parts.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(20, 14).addBox(-1.5f, 0, -1.5f, 3, 6, 3),
                PartPose.offset(1.6f, 18, 0));
        parts.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(20, 14).addBox(-1.5f, 0, -1.5f, 3, 6, 3),
                PartPose.offset(-1.6f, 18, 0));
        parts.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(32, 14).addBox(0, -1, -1, 2, 7, 2),
                PartPose.offset(3, 12, 0));
        parts.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(32, 14).addBox(-2, -1, -1, 2, 7, 2),
                PartPose.offset(-3, 12, 0));
        PartDefinition sack = parts.addOrReplaceChild("sack",
                CubeListBuilder.create().texOffs(0, 26).addBox(-3, 0, 0, 6, 6, 4),
                PartPose.offset(0, 11.5f, 2));
        sack.addOrReplaceChild("knot",
                CubeListBuilder.create().texOffs(24, 26).addBox(-1, -2, 1, 2, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Ladronzuelo mob, float swing, float amount, float age, float headYaw, float headPitch) {
        boolean loot = mob.hasLoot();
        boolean stalking = mob.isAggressive() && !loot;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        leftLeg.xRot = Mth.cos(swing * 0.9f) * 1.3f * amount;
        rightLeg.xRot = -leftLeg.xRot;

        // Agachado al acechar, inclinado al huir.
        float lean = stalking ? 0.45f : loot ? 0.25f * Math.min(1, amount * 2) : 0;
        float shift = -Mth.sin(lean) * 7;
        body.xRot = lean;
        body.z = shift;
        head.z = shift;
        leftArm.z = shift;
        rightArm.z = shift;
        sack.z = 2 + shift * 0.5f;

        if (stalking) { // se frota las manos
            float rub = Mth.sin(age * 0.9f) * 0.25f;
            leftArm.xRot = -1.3f + rub;
            rightArm.xRot = -1.3f - rub;
            leftArm.zRot = 0.35f;
            rightArm.zRot = -0.35f;
        } else {
            leftArm.xRot = -leftLeg.xRot;
            rightArm.xRot = loot ? -2.4f : leftLeg.xRot; // con botín, lo lleva en alto
            leftArm.zRot = -0.08f - Mth.sin(age * 0.08f) * 0.05f;
            rightArm.zRot = -leftArm.zRot;
        }

        float twitch = (age + mob.getId() * 7) % 50 < 6 ? Mth.sin(age * 2) * 0.35f : 0;
        float flap = Mth.cos(swing * 0.9f) * 0.3f * amount;
        leftEar.zRot = -0.25f + twitch + flap;
        rightEar.zRot = 0.25f - flap;
        lids.visible = (age + mob.getId() * 11) % 60 < 4;

        float bulge = loot ? 1.35f : 1;
        sack.xScale = bulge;
        sack.yScale = bulge;
        sack.zScale = bulge;
        sack.xRot = Math.abs(Mth.sin(swing * 0.9f)) * 0.5f * amount;
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack pose) {
        (arm == HumanoidArm.LEFT ? leftArm : rightArm).translateAndRotate(pose);
    }
}
