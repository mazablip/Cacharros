package com.voley;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría del ave fénix. GENERADO por tools/phoenix.py: no editar a mano. */
public final class PhoenixMesh {
    private PhoenixMesh() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        body(root);
        legL(root);
        legR(root);
        ashes(root);
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void body(PartDefinition root) {
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .mirror(false).texOffs(0, 43).addBox(-8f, -8f, -13f, 16, 15, 14)
                .mirror(false).texOffs(192, 60).addBox(-7f, -7f, 1f, 14, 13, 9)
                .mirror(false).texOffs(0, 72).addBox(-5f, -6.5f, 10f, 10, 10, 9)
                .mirror(false).texOffs(118, 71).addBox(-6f, 5f, -12f, 12, 6, 13, new CubeDeformation(0.015f))
                .mirror(false).texOffs(114, 90).addBox(-7f, -7f, -16f, 14, 13, 4)
                .mirror(false).texOffs(228, 9).addBox(0f, -14f, -11f, 0, 7, 14)
                .mirror(false).texOffs(0, 7).addBox(0.015f, -12.5f, 0f, 0, 6, 13),
                PartPose.offsetAndRotation(0f, -2f, 0f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("shoulderL", CubeListBuilder.create()
                .mirror(false).texOffs(207, 82).addBox(-3.5f, 0f, 0f, 7, 0, 17)
                .mirror(false).texOffs(31, 0).addBox(-2.5f, -0.6f, -1f, 5, 0, 11),
                PartPose.offsetAndRotation(7.5f, -7.5f, -10f, -0.18f, 0.28f, 0.35f));
        PartDefinition p3 = p1.addOrReplaceChild("shoulderR", CubeListBuilder.create()
                .mirror(false).texOffs(207, 82).addBox(-3.5f, 0f, 0f, 7, 0, 17)
                .mirror(false).texOffs(31, 0).addBox(-2.5f, -0.6f, -1f, 5, 0, 11),
                PartPose.offsetAndRotation(-7.5f, -7.5f, -10f, -0.18f, -0.28f, -0.35f));
        PartDefinition p4 = p1.addOrReplaceChild("neck1", CubeListBuilder.create()
                .mirror(false).texOffs(108, 48).addBox(-5.5f, -10f, -5f, 11, 13, 10)
                .mirror(false).texOffs(0, 0).addBox(0.03f, -11f, 3.5f, 0, 8, 12),
                PartPose.offsetAndRotation(0f, -3f, -13f, 0f, 0f, 0f));
        PartDefinition p5 = p4.addOrReplaceChild("neck2", CubeListBuilder.create()
                .mirror(false).texOffs(160, 82).addBox(-4.5f, -9f, -4f, 9, 11, 8)
                .mirror(false).texOffs(192, 38).addBox(0f, -10f, 2.5f, 0, 8, 12),
                PartPose.offsetAndRotation(0f, -9f, 0f, 0f, 0f, 0f));
        PartDefinition p6 = p5.addOrReplaceChild("neck3", CubeListBuilder.create()
                .mirror(false).texOffs(61, 91).addBox(-3.5f, -8f, -3.5f, 7, 10, 7)
                .mirror(false).texOffs(228, 19).addBox(0f, -9f, 2f, 0, 7, 11),
                PartPose.offsetAndRotation(0f, -8f, 0f, 0f, 0f, 0f));
        PartDefinition p7 = p6.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(76, 71).addBox(-5f, -8f, -7f, 10, 9, 11)
                .mirror(false).texOffs(82, 91).addBox(-5.5f, -9f, -7.5f, 11, 2, 5)
                .mirror(false).texOffs(0, 0).addBox(-2.5f, -5f, -15f, 5, 4, 8)
                .mirror(false).texOffs(0, 43).addBox(-1.5f, -3.5f, -17.5f, 3, 5, 3),
                PartPose.offsetAndRotation(0f, -7f, 0f, 0f, 0f, 0f));
        PartDefinition p8 = p7.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(229, 60).addBox(-2f, 0f, -7f, 4, 2, 7),
                PartPose.offsetAndRotation(0f, -0.5f, -6f, 0f, 0f, 0f));
        PartDefinition p9 = p7.addOrReplaceChild("crest0", CubeListBuilder.create()
                .mirror(false).texOffs(64, 0).addBox(0f, -3.5f, 0f, 0, 7, 30),
                PartPose.offsetAndRotation(0f, -9f, -2f, 0.52f, 0f, 0f));
        PartDefinition p10 = p7.addOrReplaceChild("crest1", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(0f, -3f, 0f, 0, 6, 26),
                PartPose.offsetAndRotation(2.5f, -8f, -2f, 0.28f, 0.22f, 0f));
        PartDefinition p11 = p7.addOrReplaceChild("crest2", CubeListBuilder.create()
                .mirror(false).texOffs(120, 11).addBox(0f, -3f, 0f, 0, 6, 26),
                PartPose.offsetAndRotation(-2.5f, -8f, -2f, 0.28f, -0.22f, 0f));
        PartDefinition p12 = p7.addOrReplaceChild("crest3", CubeListBuilder.create()
                .mirror(false).texOffs(192, 25).addBox(0f, -2.5f, 0f, 0, 5, 20),
                PartPose.offsetAndRotation(4.5f, -5.5f, -2f, 0.02f, 0.4f, 0f));
        PartDefinition p13 = p7.addOrReplaceChild("crest4", CubeListBuilder.create()
                .mirror(false).texOffs(192, 25).addBox(0f, -2.5f, 0f, 0, 5, 20),
                PartPose.offsetAndRotation(-4.5f, -5.5f, -2f, 0.02f, -0.4f, 0f));
        PartDefinition p14 = p7.addOrReplaceChild("cheekL", CubeListBuilder.create()
                .mirror(false).texOffs(238, 28).addBox(0f, -2.5f, 0f, 0, 5, 9),
                PartPose.offsetAndRotation(5.1f, -1f, 0f, -0.1f, 0.35f, 0f));
        PartDefinition p15 = p7.addOrReplaceChild("cheekR", CubeListBuilder.create()
                .mirror(false).texOffs(238, 28).addBox(0f, -2.5f, 0f, 0, 5, 9),
                PartPose.offsetAndRotation(-5.1f, -1f, 0f, -0.1f, -0.35f, 0f));
        PartDefinition p16 = p1.addOrReplaceChild("wingL", CubeListBuilder.create()
                .mirror(false).texOffs(83, 107).addBox(-1f, -2f, -4f, 18, 4, 6)
                .mirror(false).texOffs(130, 45).addBox(0f, -0.2f, -1f, 18, 0, 26)
                .mirror(false).texOffs(178, 100).addBox(0f, -1.3f, -3f, 18, 0, 16)
                .mirror(false).texOffs(146, 71).addBox(0f, -2.2f, -4.4f, 18, 0, 9),
                PartPose.offsetAndRotation(7f, -5f, -7f, 0f, 0f, 0f));
        PartDefinition p17 = p16.addOrReplaceChild("fore", CubeListBuilder.create()
                .mirror(false).texOffs(126, 113).addBox(0f, -1.5f, -3.5f, 22, 3, 5)
                .mirror(false).texOffs(35, 42).addBox(0f, -0.1f, -1f, 22, 0, 29)
                .mirror(false).texOffs(0, 91).addBox(0f, -1f, -2.6f, 22, 0, 17)
                .mirror(false).texOffs(0, 108).addBox(0f, -1.8f, -3.8f, 22, 0, 9),
                PartPose.offsetAndRotation(16f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p18 = p17.addOrReplaceChild("hand", CubeListBuilder.create()
                .mirror(false).texOffs(217, 128).addBox(0f, -1f, -3f, 14, 2, 4)
                .mirror(false).texOffs(138, 101).addBox(0f, -1.4f, -3.4f, 16, 0, 12),
                PartPose.offsetAndRotation(21f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p19 = p18.addOrReplaceChild("p0", CubeListBuilder.create()
                .mirror(false).texOffs(56, 135).addBox(0f, 0f, -3.5f, 27, 0, 7),
                PartPose.offsetAndRotation(0f, -0.48f, -1f, 0f, -1.45f, 0f));
        PartDefinition p20 = p18.addOrReplaceChild("p1", CubeListBuilder.create()
                .mirror(false).texOffs(148, 128).addBox(0f, 0f, -3.5f, 31, 0, 7),
                PartPose.offsetAndRotation(1.8f, -0.36f, -1f, 0f, -1.25f, 0f));
        PartDefinition p21 = p18.addOrReplaceChild("p2", CubeListBuilder.create()
                .mirror(false).texOffs(78, 128).addBox(0f, 0f, -3.5f, 35, 0, 7),
                PartPose.offsetAndRotation(3.6f, -0.24f, -1f, 0f, -1.05f, 0f));
        PartDefinition p22 = p18.addOrReplaceChild("p3", CubeListBuilder.create()
                .mirror(false).texOffs(0, 124).addBox(0f, 0f, -3.5f, 39, 0, 7),
                PartPose.offsetAndRotation(5.4f, -0.12f, -1f, 0f, -0.85f, 0f));
        PartDefinition p23 = p18.addOrReplaceChild("p4", CubeListBuilder.create()
                .mirror(false).texOffs(0, 117).addBox(0f, 0f, -3.5f, 42, 0, 7),
                PartPose.offsetAndRotation(7.2f, 0f, -1f, 0f, -0.65f, 0f));
        PartDefinition p24 = p18.addOrReplaceChild("p5", CubeListBuilder.create()
                .mirror(false).texOffs(84, 121).addBox(0f, 0f, -3.5f, 41, 0, 7),
                PartPose.offsetAndRotation(9f, 0.12f, -1f, 0f, -0.45f, 0f));
        PartDefinition p25 = p18.addOrReplaceChild("p6", CubeListBuilder.create()
                .mirror(false).texOffs(166, 121).addBox(0f, 0f, -3.5f, 36, 0, 7),
                PartPose.offsetAndRotation(10.8f, 0.24f, -1f, 0f, -0.25f, 0f));
        PartDefinition p26 = p18.addOrReplaceChild("p7", CubeListBuilder.create()
                .mirror(false).texOffs(0, 131).addBox(0f, 0f, -3.5f, 28, 0, 7),
                PartPose.offsetAndRotation(12.6f, 0.36f, -1f, 0f, -0.05f, 0f));
        PartDefinition p27 = p1.addOrReplaceChild("wingR", CubeListBuilder.create()
                .mirror(true).texOffs(83, 107).addBox(-17f, -2f, -4f, 18, 4, 6)
                .mirror(true).texOffs(130, 45).addBox(-18f, -0.2f, -1f, 18, 0, 26)
                .mirror(true).texOffs(178, 100).addBox(-18f, -1.3f, -3f, 18, 0, 16)
                .mirror(true).texOffs(146, 71).addBox(-18f, -2.2f, -4.4f, 18, 0, 9),
                PartPose.offsetAndRotation(-7f, -5f, -7f, 0f, 0f, 0f));
        PartDefinition p28 = p27.addOrReplaceChild("fore", CubeListBuilder.create()
                .mirror(true).texOffs(126, 113).addBox(-22f, -1.5f, -3.5f, 22, 3, 5)
                .mirror(true).texOffs(35, 42).addBox(-22f, -0.1f, -1f, 22, 0, 29)
                .mirror(true).texOffs(0, 91).addBox(-22f, -1f, -2.6f, 22, 0, 17)
                .mirror(true).texOffs(0, 108).addBox(-22f, -1.8f, -3.8f, 22, 0, 9),
                PartPose.offsetAndRotation(-16f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p29 = p28.addOrReplaceChild("hand", CubeListBuilder.create()
                .mirror(true).texOffs(217, 128).addBox(-14f, -1f, -3f, 14, 2, 4)
                .mirror(true).texOffs(138, 101).addBox(-16f, -1.4f, -3.4f, 16, 0, 12),
                PartPose.offsetAndRotation(-21f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p30 = p29.addOrReplaceChild("p0", CubeListBuilder.create()
                .mirror(true).texOffs(56, 135).addBox(-27f, 0f, -3.5f, 27, 0, 7),
                PartPose.offsetAndRotation(0f, -0.48f, -1f, 0f, 1.45f, 0f));
        PartDefinition p31 = p29.addOrReplaceChild("p1", CubeListBuilder.create()
                .mirror(true).texOffs(148, 128).addBox(-31f, 0f, -3.5f, 31, 0, 7),
                PartPose.offsetAndRotation(-1.8f, -0.36f, -1f, 0f, 1.25f, 0f));
        PartDefinition p32 = p29.addOrReplaceChild("p2", CubeListBuilder.create()
                .mirror(true).texOffs(78, 128).addBox(-35f, 0f, -3.5f, 35, 0, 7),
                PartPose.offsetAndRotation(-3.6f, -0.24f, -1f, 0f, 1.05f, 0f));
        PartDefinition p33 = p29.addOrReplaceChild("p3", CubeListBuilder.create()
                .mirror(true).texOffs(0, 124).addBox(-39f, 0f, -3.5f, 39, 0, 7),
                PartPose.offsetAndRotation(-5.4f, -0.12f, -1f, 0f, 0.85f, 0f));
        PartDefinition p34 = p29.addOrReplaceChild("p4", CubeListBuilder.create()
                .mirror(true).texOffs(0, 117).addBox(-42f, 0f, -3.5f, 42, 0, 7),
                PartPose.offsetAndRotation(-7.2f, 0f, -1f, 0f, 0.65f, 0f));
        PartDefinition p35 = p29.addOrReplaceChild("p5", CubeListBuilder.create()
                .mirror(true).texOffs(84, 121).addBox(-41f, 0f, -3.5f, 41, 0, 7),
                PartPose.offsetAndRotation(-9f, 0.12f, -1f, 0f, 0.45f, 0f));
        PartDefinition p36 = p29.addOrReplaceChild("p6", CubeListBuilder.create()
                .mirror(true).texOffs(166, 121).addBox(-36f, 0f, -3.5f, 36, 0, 7),
                PartPose.offsetAndRotation(-10.8f, 0.24f, -1f, 0f, 0.25f, 0f));
        PartDefinition p37 = p29.addOrReplaceChild("p7", CubeListBuilder.create()
                .mirror(true).texOffs(0, 131).addBox(-28f, 0f, -3.5f, 28, 0, 7),
                PartPose.offsetAndRotation(-12.6f, 0.36f, -1f, 0f, 0.05f, 0f));
        PartDefinition p38 = p1.addOrReplaceChild("foldL", CubeListBuilder.create()
                .mirror(false).texOffs(219, 37).addBox(7f, -8f, -11f, 3, 10, 13, new CubeDeformation(0.015f))
                .mirror(false).texOffs(124, 0).addBox(10.1f, -7.5f, -9f, 0, 13, 24)
                .mirror(false).texOffs(218, 0).addBox(10.5f, -7f, -10f, 0, 6, 17)
                .mirror(false).texOffs(0, 0).addBox(9.5f, -5f, -5f, 0, 11, 32),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p39 = p38.addOrReplaceChild("f_tip1", CubeListBuilder.create()
                .mirror(false).texOffs(172, 0).addBox(0f, -3f, 0f, 0, 6, 28),
                PartPose.offsetAndRotation(8.9f, -4f, 12f, -0.1f, 0.06f, 0f));
        PartDefinition p40 = p38.addOrReplaceChild("f_tip2", CubeListBuilder.create()
                .mirror(false).texOffs(172, 6).addBox(0f, -3f, 0f, 0, 6, 28),
                PartPose.offsetAndRotation(8.5f, -1f, 8f, -0.22f, 0.07f, 0f));
        PartDefinition p41 = p38.addOrReplaceChild("f_tip3", CubeListBuilder.create()
                .mirror(false).texOffs(108, 19).addBox(0f, -2.5f, 0f, 0, 5, 24),
                PartPose.offsetAndRotation(8.2f, 1f, 3f, -0.3f, 0.07f, 0f));
        PartDefinition p42 = p1.addOrReplaceChild("foldR", CubeListBuilder.create()
                .mirror(true).texOffs(219, 37).addBox(-10f, -8f, -11f, 3, 10, 13, new CubeDeformation(0.015f))
                .mirror(true).texOffs(124, 0).addBox(-10.1f, -7.5f, -9f, 0, 13, 24)
                .mirror(true).texOffs(218, 0).addBox(-10.5f, -7f, -10f, 0, 6, 17)
                .mirror(true).texOffs(0, 0).addBox(-9.5f, -5f, -5f, 0, 11, 32),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p43 = p42.addOrReplaceChild("f_tip1", CubeListBuilder.create()
                .mirror(true).texOffs(172, 0).addBox(0f, -3f, 0f, 0, 6, 28),
                PartPose.offsetAndRotation(-8.9f, -4f, 12f, -0.1f, -0.06f, 0f));
        PartDefinition p44 = p42.addOrReplaceChild("f_tip2", CubeListBuilder.create()
                .mirror(true).texOffs(172, 6).addBox(0f, -3f, 0f, 0, 6, 28),
                PartPose.offsetAndRotation(-8.5f, -1f, 8f, -0.22f, -0.07f, 0f));
        PartDefinition p45 = p42.addOrReplaceChild("f_tip3", CubeListBuilder.create()
                .mirror(true).texOffs(108, 19).addBox(0f, -2.5f, 0f, 0, 5, 24),
                PartPose.offsetAndRotation(-8.2f, 1f, 3f, -0.3f, -0.07f, 0f));
        PartDefinition p46 = p1.addOrReplaceChild("tail0", CubeListBuilder.create()
                .mirror(false).texOffs(74, 0).addBox(-5f, 0f, -1.5f, 10, 0, 28)
                .mirror(false).texOffs(172, 14).addBox(0f, -2f, 0f, 0, 5, 26),
                PartPose.offsetAndRotation(0f, -4.5f, 17f, 0f, 0f, 0f));
        PartDefinition p47 = p46.addOrReplaceChild("t1", CubeListBuilder.create()
                .mirror(false).texOffs(54, 0).addBox(-4.5f, 0f, -1.5f, 9, 0, 30)
                .mirror(false).texOffs(64, 9).addBox(0f, -2f, 0f, 0, 5, 28),
                PartPose.offsetAndRotation(0f, -0.05f, 26f, 0f, 0f, 0f));
        PartDefinition p48 = p47.addOrReplaceChild("t2", CubeListBuilder.create()
                .mirror(false).texOffs(22, 0).addBox(-8f, 0f, -1.5f, 16, 0, 30),
                PartPose.offsetAndRotation(0f, -0.05f, 28f, 0f, 0f, 0f));
        PartDefinition p49 = p1.addOrReplaceChild("tail1", CubeListBuilder.create()
                .mirror(false).texOffs(175, 0).addBox(-4.5f, 0f, -1.5f, 9, 0, 25),
                PartPose.offsetAndRotation(3.5f, -3.5f, 16f, 0f, 0f, 0f));
        PartDefinition p50 = p49.addOrReplaceChild("t1", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-4f, 0f, -1.5f, 8, 0, 26),
                PartPose.offsetAndRotation(0f, -0.05f, 23f, 0f, 0f, 0f));
        PartDefinition p51 = p50.addOrReplaceChild("t2", CubeListBuilder.create()
                .mirror(false).texOffs(144, 0).addBox(-7f, 0f, -1.5f, 14, 0, 28),
                PartPose.offsetAndRotation(0f, -0.05f, 24f, 0f, 0f, 0f));
        PartDefinition p52 = p1.addOrReplaceChild("tail2", CubeListBuilder.create()
                .mirror(false).texOffs(175, 0).addBox(-4.5f, 0.015f, -1.5f, 9, 0, 25),
                PartPose.offsetAndRotation(-3.5f, -3.5f, 16f, 0f, 0f, 0f));
        PartDefinition p53 = p52.addOrReplaceChild("t1", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-4f, 0.015f, -1.5f, 8, 0, 26),
                PartPose.offsetAndRotation(0f, -0.05f, 23f, 0f, 0f, 0f));
        PartDefinition p54 = p53.addOrReplaceChild("t2", CubeListBuilder.create()
                .mirror(false).texOffs(144, 0).addBox(-7f, 0.015f, -1.5f, 14, 0, 28),
                PartPose.offsetAndRotation(0f, -0.05f, 24f, 0f, 0f, 0f));
        PartDefinition p55 = p1.addOrReplaceChild("tail3", CubeListBuilder.create()
                .mirror(false).texOffs(40, 71).addBox(-4f, 0f, -1.5f, 8, 0, 20),
                PartPose.offsetAndRotation(4.5f, -1f, 15f, 0f, 0f, 0f));
        PartDefinition p56 = p55.addOrReplaceChild("t1", CubeListBuilder.create()
                .mirror(false).texOffs(125, 0).addBox(-3.5f, 0f, -1.5f, 7, 0, 21),
                PartPose.offsetAndRotation(0f, -0.05f, 18f, 0f, 0f, 0f));
        PartDefinition p57 = p56.addOrReplaceChild("t2", CubeListBuilder.create()
                .mirror(false).texOffs(98, 0).addBox(-6f, 0f, -1.5f, 12, 0, 24),
                PartPose.offsetAndRotation(0f, -0.05f, 19f, 0f, 0f, 0f));
        PartDefinition p58 = p1.addOrReplaceChild("tail4", CubeListBuilder.create()
                .mirror(false).texOffs(40, 71).addBox(-4f, 0f, -1.5f, 8, 0, 20),
                PartPose.offsetAndRotation(-4.5f, -1f, 15f, 0f, 0f, 0f));
        PartDefinition p59 = p58.addOrReplaceChild("t1", CubeListBuilder.create()
                .mirror(false).texOffs(125, 0).addBox(-3.5f, 0f, -1.5f, 7, 0, 21),
                PartPose.offsetAndRotation(0f, -0.05f, 18f, 0f, 0f, 0f));
        PartDefinition p60 = p59.addOrReplaceChild("t2", CubeListBuilder.create()
                .mirror(false).texOffs(98, 0).addBox(-6f, 0.015f, -1.5f, 12, 0, 24),
                PartPose.offsetAndRotation(0f, -0.05f, 19f, 0f, 0f, 0f));
        PartDefinition p61 = p1.addOrReplaceChild("covert0", CubeListBuilder.create()
                .mirror(false).texOffs(201, 0).addBox(-4.5f, 0f, 0f, 9, 0, 17),
                PartPose.offsetAndRotation(3f, -6.8f, 12f, 0.02f, 0.3f, 0f));
        PartDefinition p62 = p1.addOrReplaceChild("covert1", CubeListBuilder.create()
                .mirror(false).texOffs(201, 0).addBox(-4.5f, 0f, 0f, 9, 0, 17),
                PartPose.offsetAndRotation(-3f, -6.8f, 12f, 0.02f, -0.3f, 0f));
        PartDefinition p63 = p1.addOrReplaceChild("covert2", CubeListBuilder.create()
                .mirror(false).texOffs(21, 72).addBox(-4.5f, 0f, 0f, 9, 0, 17),
                PartPose.offsetAndRotation(0f, -7.2f, 12f, 0.02f, 0f, 0f));
    }

    private static void legL(PartDefinition root) {
        PartDefinition p64 = root.addOrReplaceChild("legL", CubeListBuilder.create()
                .mirror(false).texOffs(194, 82).addBox(-3.5f, -4f, -4f, 7, 10, 8)
                .mirror(false).texOffs(238, 34).addBox(3.55f, 3f, -4f, 0, 6, 8)
                .mirror(false).texOffs(46, 35).addBox(-3.55f, 3f, -4f, 0, 6, 8),
                PartPose.offsetAndRotation(5.5f, 7f, 2f, 0f, 0f, 0f));
        PartDefinition p65 = p64.addOrReplaceChild("shank", CubeListBuilder.create()
                .mirror(false).texOffs(236, 0).addBox(-2f, 0f, -2f, 4, 11, 4),
                PartPose.offsetAndRotation(0f, 5f, 1f, 0f, 0f, 0f));
        PartDefinition p66 = p65.addOrReplaceChild("foot", CubeListBuilder.create()
                .mirror(false).texOffs(107, 71).addBox(-2.5f, -0.5f, -2.5f, 5, 2, 5),
                PartPose.offsetAndRotation(0f, 10f, 0f, 0f, 0f, 0f));
        PartDefinition p67 = p66.addOrReplaceChild("toe0", CubeListBuilder.create()
                .mirror(false).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7)
                .mirror(false).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2)
                .mirror(false).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(1.6f, 0f, -1f, 0f, -0.42f, 0f));
        PartDefinition p68 = p66.addOrReplaceChild("toe1", CubeListBuilder.create()
                .mirror(false).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7, new CubeDeformation(0.015f))
                .mirror(false).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2)
                .mirror(false).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, -1f, 0f, 0f, 0f));
        PartDefinition p69 = p66.addOrReplaceChild("toe2", CubeListBuilder.create()
                .mirror(false).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7)
                .mirror(false).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2)
                .mirror(false).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(-1.6f, 0f, -1f, 0f, 0.42f, 0f));
        PartDefinition p70 = p66.addOrReplaceChild("toe3", CubeListBuilder.create()
                .mirror(false).texOffs(140, 48).addBox(-1f, -0.4f, 0f, 2, 2, 5)
                .mirror(false).texOffs(250, 13).addBox(-0.5f, 0.1f, 5f, 1, 1, 2)
                .mirror(false).texOffs(236, 0).addBox(-0.5f, 0.6f, 6.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, 1f, 0f, 0f, 0f));
    }

    private static void legR(PartDefinition root) {
        PartDefinition p71 = root.addOrReplaceChild("legR", CubeListBuilder.create()
                .mirror(true).texOffs(194, 82).addBox(-3.5f, -4f, -4f, 7, 10, 8)
                .mirror(true).texOffs(238, 34).addBox(-3.55f, 3f, -4f, 0, 6, 8)
                .mirror(true).texOffs(46, 35).addBox(3.55f, 3f, -4f, 0, 6, 8),
                PartPose.offsetAndRotation(-5.5f, 7f, 2f, 0f, 0f, 0f));
        PartDefinition p72 = p71.addOrReplaceChild("shank", CubeListBuilder.create()
                .mirror(true).texOffs(236, 0).addBox(-2f, 0f, -2f, 4, 11, 4),
                PartPose.offsetAndRotation(0f, 5f, 1f, 0f, 0f, 0f));
        PartDefinition p73 = p72.addOrReplaceChild("foot", CubeListBuilder.create()
                .mirror(true).texOffs(107, 71).addBox(-2.5f, -0.5f, -2.5f, 5, 2, 5),
                PartPose.offsetAndRotation(0f, 10f, 0f, 0f, 0f, 0f));
        PartDefinition p74 = p73.addOrReplaceChild("toe0", CubeListBuilder.create()
                .mirror(true).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7)
                .mirror(true).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2)
                .mirror(true).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(-1.6f, 0f, -1f, 0f, 0.42f, 0f));
        PartDefinition p75 = p73.addOrReplaceChild("toe1", CubeListBuilder.create()
                .mirror(true).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7, new CubeDeformation(0.015f))
                .mirror(true).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2)
                .mirror(true).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, -1f, 0f, 0f, 0f));
        PartDefinition p76 = p73.addOrReplaceChild("toe2", CubeListBuilder.create()
                .mirror(true).texOffs(153, 14).addBox(-1f, -0.4f, -7f, 2, 2, 7)
                .mirror(true).texOffs(250, 13).addBox(-0.5f, 0.1f, -9f, 1, 1, 2, new CubeDeformation(0.015f))
                .mirror(true).texOffs(236, 0).addBox(-0.5f, 0.6f, -9.8f, 1, 1, 1),
                PartPose.offsetAndRotation(1.6f, 0f, -1f, 0f, -0.42f, 0f));
        PartDefinition p77 = p73.addOrReplaceChild("toe3", CubeListBuilder.create()
                .mirror(true).texOffs(140, 48).addBox(-1f, -0.4f, 0f, 2, 2, 5)
                .mirror(true).texOffs(250, 13).addBox(-0.5f, 0.1f, 5f, 1, 1, 2)
                .mirror(true).texOffs(236, 0).addBox(-0.5f, 0.6f, 6.8f, 1, 1, 1, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, 1f, 0f, 0f, 0f));
    }

    private static void ashes(PartDefinition root) {
        PartDefinition p78 = root.addOrReplaceChild("ashes", CubeListBuilder.create()
                .mirror(false).texOffs(18, 5).addBox(-10f, -1f, 0f, 2, 1, 2)
                .mirror(false).texOffs(146, 21).addBox(-8f, -1f, -4f, 2, 1, 2)
                .mirror(false).texOffs(18, 5).addBox(-8f, -1f, -2f, 2, 1, 2)
                .mirror(false).texOffs(200, 25).addBox(-8f, -1f, 0f, 2, 1, 2, new CubeDeformation(0.03f))
                .mirror(false).texOffs(146, 21).addBox(-6f, -1f, -6f, 2, 1, 2, new CubeDeformation(0.015f))
                .mirror(false).texOffs(248, 0).addBox(-6f, -2f, -4f, 2, 2, 2)
                .mirror(false).texOffs(248, 0).addBox(-6f, -2f, -2f, 2, 2, 2)
                .mirror(false).texOffs(18, 0).addBox(-6f, -3f, 0f, 2, 3, 2)
                .mirror(false).texOffs(18, 5).addBox(-6f, -1f, 2f, 2, 1, 2)
                .mirror(false).texOffs(18, 5).addBox(-4f, -1f, -6f, 2, 1, 2)
                .mirror(false).texOffs(160, 9).addBox(-4f, -3f, -4f, 2, 3, 2)
                .mirror(false).texOffs(18, 0).addBox(-4f, -3f, -2f, 2, 3, 2)
                .mirror(false).texOffs(18, 0).addBox(-4f, -3f, 0f, 2, 3, 2)
                .mirror(false).texOffs(42, 16).addBox(-4f, -2f, 2f, 2, 2, 2)
                .mirror(false).texOffs(42, 20).addBox(-2f, -2f, -6f, 2, 2, 2)
                .mirror(false).texOffs(42, 11).addBox(-2f, -3f, -4f, 2, 3, 2)
                .mirror(false).texOffs(0, 0).addBox(-2f, -4f, -2f, 2, 4, 2)
                .mirror(false).texOffs(0, 0).addBox(-2f, -4f, 0f, 2, 4, 2)
                .mirror(false).texOffs(42, 20).addBox(-2f, -2f, 2f, 2, 2, 2)
                .mirror(false).texOffs(146, 21).addBox(-2f, -1f, 4f, 2, 1, 2)
                .mirror(false).texOffs(200, 25).addBox(0f, -1f, -6f, 2, 1, 2)
                .mirror(false).texOffs(248, 0).addBox(0f, -2f, -4f, 2, 2, 2)
                .mirror(false).texOffs(42, 20).addBox(0f, -2f, -2f, 2, 2, 2)
                .mirror(false).texOffs(42, 16).addBox(0f, -2f, 0f, 2, 2, 2)
                .mirror(false).texOffs(248, 0).addBox(0f, -2f, 2f, 2, 2, 2)
                .mirror(false).texOffs(208, 25).addBox(0f, -1f, 6f, 2, 1, 2)
                .mirror(false).texOffs(146, 21).addBox(2f, -1f, -6f, 2, 1, 2)
                .mirror(false).texOffs(200, 25).addBox(2f, -1f, -4f, 2, 1, 2)
                .mirror(false).texOffs(248, 0).addBox(2f, -2f, -2f, 2, 2, 2)
                .mirror(false).texOffs(216, 23).addBox(2f, -2f, 0f, 2, 2, 2)
                .mirror(false).texOffs(164, 14).addBox(2f, -3f, 2f, 2, 3, 2)
                .mirror(false).texOffs(248, 0).addBox(2f, -2f, 4f, 2, 2, 2)
                .mirror(false).texOffs(208, 25).addBox(4f, -1f, -4f, 2, 1, 2)
                .mirror(false).texOffs(146, 21).addBox(4f, -1f, -2f, 2, 1, 2)
                .mirror(false).texOffs(18, 5).addBox(4f, -1f, 0f, 2, 1, 2)
                .mirror(false).texOffs(160, 9).addBox(4f, -3f, 2f, 2, 3, 2)
                .mirror(false).texOffs(200, 25).addBox(4f, -1f, 4f, 2, 1, 2, new CubeDeformation(0.015f))
                .mirror(false).texOffs(208, 25).addBox(6f, -1f, 0f, 2, 1, 2, new CubeDeformation(0.03f))
                .mirror(false).texOffs(200, 25).addBox(6f, -1f, 2f, 2, 1, 2, new CubeDeformation(0.015f))
                .mirror(false).texOffs(146, 21).addBox(6f, -1f, 4f, 2, 1, 2, new CubeDeformation(0.015f))
                .mirror(false).texOffs(236, 2).addBox(-10f, -1f, -3f, 1, 1, 1)
                .mirror(false).texOffs(252, 4).addBox(-8f, -1f, 6f, 1, 1, 1)
                .mirror(false).texOffs(0, 6).addBox(-2f, -1f, -10f, 1, 1, 1)
                .mirror(false).texOffs(236, 2).addBox(8f, -1f, -6f, 1, 1, 1)
                .mirror(false).texOffs(252, 4).addBox(10f, -1f, 3f, 1, 1, 1)
                .mirror(false).texOffs(0, 6).addBox(3f, -1f, 9f, 1, 1, 1)
                .mirror(false).texOffs(236, 2).addBox(-6f, -1f, -9f, 1, 1, 1)
                .mirror(false).texOffs(252, 4).addBox(9f, -1f, 8f, 1, 1, 1)
                .mirror(false).texOffs(0, 6).addBox(-11f, -1f, 2f, 1, 1, 1),
                PartPose.offsetAndRotation(0f, 24f, 0f, 0f, 0f, 0f));
        PartDefinition p79 = p78.addOrReplaceChild("twigA", CubeListBuilder.create()
                .mirror(false).texOffs(102, 28).addBox(-4f, -0.5f, -0.5f, 8, 1, 1),
                PartPose.offsetAndRotation(-5f, -2.5f, 3f, 0f, 0.55f, -0.22f));
        PartDefinition p80 = p78.addOrReplaceChild("twigB", CubeListBuilder.create()
                .mirror(false).texOffs(236, 15).addBox(-3f, -0.5f, -0.5f, 6, 1, 1),
                PartPose.offsetAndRotation(4f, -2f, -3f, 0f, -0.75f, 0.3f));
        PartDefinition p81 = p78.addOrReplaceChild("lost", CubeListBuilder.create()
                .mirror(false).texOffs(151, 0).addBox(-2.5f, 0f, -2f, 5, 0, 9),
                PartPose.offsetAndRotation(3f, -4.8f, 1f, -0.62f, 0.7f, 0.18f));
    }
}
