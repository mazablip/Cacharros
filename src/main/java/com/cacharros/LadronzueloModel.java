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

    public LadronzueloModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        sack = root.getChild("sack");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -7, -3.5f, 8, 7, 7),
                PartPose.offset(0, 11, 0));
        head.addOrReplaceChild("ears",
                CubeListBuilder.create().texOffs(40, 0).addBox(-7, -5, -0.5f, 3, 3, 1)
                        .texOffs(40, 0).addBox(4, -5, -0.5f, 3, 3, 1),
                PartPose.ZERO);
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
        parts.addOrReplaceChild("sack",
                CubeListBuilder.create().texOffs(0, 26).addBox(-2.5f, 0, 0, 5, 5, 3),
                PartPose.offset(0, 12, 2));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Ladronzuelo mob, float swing, float amount, float age, float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        leftLeg.xRot = Mth.cos(swing * 0.8f) * 1.3f * amount;
        rightLeg.xRot = -leftLeg.xRot;
        leftArm.xRot = -leftLeg.xRot;
        // Con botín, lo lleva levantado mientras huye.
        rightArm.xRot = mob.hasLoot() ? -2.4f : leftLeg.xRot;
        sack.visible = true;
        float bulge = mob.hasLoot() ? 1.4f : 1f;
        sack.xScale = bulge;
        sack.yScale = bulge;
        sack.zScale = bulge;
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack pose) {
        (arm == HumanoidArm.LEFT ? leftArm : rightArm).translateAndRotate(pose);
    }
}
