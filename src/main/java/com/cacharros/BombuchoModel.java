package com.cacharros;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class BombuchoModel extends HierarchicalModel<Bombucho> {
    private final ModelPart root;
    private final ModelPart leftFoot;
    private final ModelPart rightFoot;
    private final ModelPart body;

    public BombuchoModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        leftFoot = root.getChild("left_foot");
        rightFoot = root.getChild("right_foot");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5, -10, -5, 10, 10, 10),
                PartPose.offset(0, 21, 0));
        body.addOrReplaceChild("wick",
                CubeListBuilder.create().texOffs(16, 20).addBox(-1, -4, -1, 2, 4, 2)
                        .texOffs(24, 20).addBox(-1, -6, -1, 2, 2, 2),
                PartPose.offset(0, -10, 0));
        parts.addOrReplaceChild("left_foot",
                CubeListBuilder.create().texOffs(0, 20).addBox(-1.5f, 0, -2.5f, 3, 3, 4),
                PartPose.offset(2.5f, 21, 0));
        parts.addOrReplaceChild("right_foot",
                CubeListBuilder.create().texOffs(0, 20).addBox(-1.5f, 0, -2.5f, 3, 3, 4),
                PartPose.offset(-2.5f, 21, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Bombucho mob, float swing, float amount, float age, float headYaw, float headPitch) {
        leftFoot.xRot = Mth.cos(swing * 1.2f) * 1.2f * amount;
        rightFoot.xRot = -leftFoot.xRot;
        body.zRot = Mth.sin(swing * 0.6f) * 0.2f * amount;
        body.yRot = headYaw * Mth.DEG_TO_RAD * 0.3f;
    }
}
