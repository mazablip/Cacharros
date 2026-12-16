package com.cacharros;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class ChispinModel extends HierarchicalModel<Chispin> {
    private static final int SPIKES = 8;
    private static final int BALL_SPIKES = 6;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftEar;
    private final ModelPart rightEar;
    private final ModelPart tail;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] spikes = new ModelPart[SPIKES];
    private final ModelPart[] ballSpikes = new ModelPart[BALL_SPIKES];

    public ChispinModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        tail = body.getChild("tail");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
        for (int i = 0; i < SPIKES; i++) spikes[i] = body.getChild("spike" + i);
        for (int i = 0; i < BALL_SPIKES; i++) ballSpikes[i] = body.getChild("ball" + i);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5f, -3, -4.5f, 7, 6, 9), PartPose.offset(0, 18, 0));
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 16).addBox(-3, -3, -5, 6, 5, 5), PartPose.offset(0, 0.5f, -4));
        head.addOrReplaceChild("nose",
                CubeListBuilder.create().texOffs(24, 16).addBox(-1, 0, -2, 2, 2, 2), PartPose.offset(0, -0.5f, -5));
        head.addOrReplaceChild("left_ear",
                CubeListBuilder.create().texOffs(36, 16).addBox(0, -2, -0.5f, 2, 2, 1), PartPose.offset(2.5f, -3, -1));
        head.addOrReplaceChild("right_ear",
                CubeListBuilder.create().texOffs(36, 16).addBox(-2, -2, -0.5f, 2, 2, 1), PartPose.offset(-2.5f, -3, -1));
        body.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(20, 28).addBox(-1, -1, 0, 2, 2, 2), PartPose.offset(0, 0, 4.5f));
        CubeListBuilder spike = CubeListBuilder.create().texOffs(12, 28).addBox(-0.5f, -3, -0.5f, 1, 3, 1);
        float[] xs = {-2.2f, 2.2f, 0, 0, -2.2f, 2.2f, 0, 0};
        float[] zs = {-3, -3, -1.5f, 1.5f, 1, 1, 3.5f, -0.2f};
        for (int i = 0; i < SPIKES; i++) {
            body.addOrReplaceChild("spike" + i, spike,
                    PartPose.offsetAndRotation(xs[i], -3, zs[i], 0.4f, 0, xs[i] * 0.1f));
        }
        // Pinchos extra que solo se ven cuando se hace bola.
        float[][] ball = {{3.5f, -1, -2, 0, 0, 1.5f}, {3.5f, -1, 2, 0, 0, 1.5f}, {-3.5f, -1, -2, 0, 0, -1.5f},
                {-3.5f, -1, 2, 0, 0, -1.5f}, {0, 3, -2, 3.14f, 0, 0}, {0, 3, 2, 3.14f, 0, 0}};
        for (int i = 0; i < BALL_SPIKES; i++) {
            body.addOrReplaceChild("ball" + i, spike, PartPose.offsetAndRotation(
                    ball[i][0], ball[i][1], ball[i][2], ball[i][3], ball[i][4], ball[i][5]));
        }
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 28).addBox(-1, 0, -1, 2, 3, 2);
        float[][] pos = {{-2.5f, 21, -3}, {2.5f, 21, -3}, {-2.5f, 21, 3}, {2.5f, 21, 3}};
        for (int i = 0; i < 4; i++) parts.addOrReplaceChild("leg" + i, leg, PartPose.offset(pos[i][0], pos[i][1], pos[i][2]));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Chispin mob, float swing, float amount, float age, float yaw, float pitch) {
        float curl = mob.curl(age - mob.tickCount);
        boolean ball = curl > 0.5f;
        head.visible = !ball;
        for (ModelPart leg : legs) leg.visible = !ball;
        for (ModelPart spike : ballSpikes) spike.visible = ball;

        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD;
        float twitch = Math.max(0, Mth.sin(age * 0.13f)) > 0.9f ? Mth.sin(age * 2.5f) * 0.25f : 0;
        leftEar.zRot = 0.3f + twitch;
        rightEar.zRot = -0.3f - twitch;
        tail.yRot = Mth.sin(age * 0.2f) * 0.3f;

        float step = Mth.cos(swing * 1.3f) * 1.1f * amount;
        legs[0].xRot = step;
        legs[1].xRot = -step;
        legs[2].xRot = -step;
        legs[3].xRot = step;

        // Al hacerse bola rueda y el cuerpo se hunde un poco.
        body.y = 18 + curl * 1.5f;
        body.xRot = curl * (swing * 0.9f + (amount < 0.05f ? Mth.sin(age * 0.9f) * 0.08f : 0));
        for (int i = 0; i < SPIKES; i++) {
            float shiver = Mth.sin(age * (0.4f + curl) + i) * (0.04f + curl * 0.12f);
            spikes[i].xRot = Mth.lerp(curl, 0.4f, 0.05f) + shiver;
        }
    }
}
