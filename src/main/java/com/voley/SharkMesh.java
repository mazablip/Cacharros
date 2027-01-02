package com.voley;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría del tiburón peregrino. GENERADO por tools/shark.py: no editar a mano. */
public final class SharkMesh {
    private SharkMesh() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        body(root);
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void body(PartDefinition root) {
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-10f, -10f, -16f, 20, 20, 34)
                .mirror(false).texOffs(174, 5).addBox(-7f, -12f, -10f, 14, 2, 24),
                PartPose.offsetAndRotation(0f, 12f, -4f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(92, 53).addBox(-10f, -10f, -16f, 20, 5, 16)
                .mirror(false).texOffs(130, 110).addBox(-7f, -9f, -22f, 14, 4, 6)
                .mirror(false).texOffs(22, 112).addBox(-4f, -9f, -27f, 8, 3, 5),
                PartPose.offsetAndRotation(0f, 0f, -16f, 0f, 0f, 0f));
        PartDefinition p3 = p1.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(0, 54).addBox(-10f, 5f, -14f, 20, 5, 14),
                PartPose.offsetAndRotation(0f, 0f, -16f, 0f, 0f, 0f));
        PartDefinition p4 = p3.addOrReplaceChild("lip", CubeListBuilder.create()
                .mirror(false).texOffs(0, 87).addBox(-8f, -10f, 0f, 16, 10, 2),
                PartPose.offsetAndRotation(0f, 5f, -14f, 0f, 0f, 0f));
        PartDefinition p5 = p1.addOrReplaceChild("wallL", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-1f, -5f, -14f, 2, 10, 14),
                PartPose.offsetAndRotation(9f, 0f, -16f, 0f, 0f, 0f));
        PartDefinition p6 = p1.addOrReplaceChild("wallR", CubeListBuilder.create()
                .mirror(false).texOffs(128, 29).addBox(-1f, -5f, -14f, 2, 10, 14),
                PartPose.offsetAndRotation(-9f, 0f, -16f, 0f, 0f, 0f));
        PartDefinition p7 = p1.addOrReplaceChild("dorsal", CubeListBuilder.create()
                .mirror(false).texOffs(190, 0).addBox(-1f, -23f, 3f, 2, 1, 4)
                .mirror(false).texOffs(0, 8).addBox(-1f, -22f, 2f, 2, 1, 5)
                .mirror(false).texOffs(124, 9).addBox(-1f, -21f, 1f, 2, 1, 6)
                .mirror(false).texOffs(144, 9).addBox(-1f, -20f, 0f, 2, 1, 6)
                .mirror(false).texOffs(185, 41).addBox(-1f, -19f, -1f, 2, 2, 7)
                .mirror(false).texOffs(147, 99).addBox(-1f, -17f, -2f, 2, 2, 8)
                .mirror(false).texOffs(0, 24).addBox(-1f, -15f, -3f, 2, 1, 9)
                .mirror(false).texOffs(36, 88).addBox(-1f, -14f, -4f, 2, 2, 10)
                .mirror(false).texOffs(226, 16).addBox(-1f, -12f, -5f, 2, 2, 11)
                .mirror(false).texOffs(146, 29).addBox(-1f, -10f, -6f, 2, 2, 12)
                .mirror(false).texOffs(225, 68).addBox(-1f, -8f, -7f, 2, 2, 13)
                .mirror(false).texOffs(223, 53).addBox(-1f, -6f, -7f, 2, 1, 14)
                .mirror(false).texOffs(124, 0).addBox(-1f, -5f, -8f, 2, 2, 16)
                .mirror(false).texOffs(209, 33).addBox(-1f, -3f, -9f, 2, 2, 18)
                .mirror(false).texOffs(185, 31).addBox(-1f, -1f, -9f, 2, 1, 19)
                .mirror(false).texOffs(160, 31).addBox(-1f, 0f, -10f, 2, 1, 21, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, -12f, 10f, 0f, 0f, 0f));
        PartDefinition p8 = p1.addOrReplaceChild("finL", CubeListBuilder.create()
                .mirror(false).texOffs(204, 53).addBox(0f, -1f, -6f, 2, 2, 15)
                .mirror(false).texOffs(72, 54).addBox(2f, -1f, -5f, 4, 2, 13)
                .mirror(false).texOffs(148, 53).addBox(6f, -1f, -4f, 2, 2, 12)
                .mirror(false).texOffs(74, 69).addBox(8f, -1f, -4f, 1, 2, 13)
                .mirror(false).texOffs(152, 73).addBox(9f, -1f, -3f, 1, 2, 12)
                .mirror(false).texOffs(116, 74).addBox(10f, -1f, -2f, 2, 2, 11)
                .mirror(false).texOffs(231, 31).addBox(12f, -1f, -1f, 1, 2, 11)
                .mirror(false).texOffs(36, 73).addBox(13f, -1f, 0f, 1, 2, 10)
                .mirror(false).texOffs(178, 74).addBox(14f, -1f, 0f, 1, 2, 11)
                .mirror(false).texOffs(166, 73).addBox(15f, -1f, 1f, 1, 2, 10)
                .mirror(false).texOffs(77, 87).addBox(16f, -1f, 2f, 1, 2, 10)
                .mirror(false).texOffs(108, 34).addBox(17f, -1f, 3f, 1, 2, 9)
                .mirror(false).texOffs(104, 74).addBox(18f, -1f, 4f, 1, 2, 9)
                .mirror(false).texOffs(74, 0).addBox(19f, -1f, 5f, 1, 2, 8)
                .mirror(false).texOffs(180, 0).addBox(20f, -1f, 6f, 1, 2, 8)
                .mirror(false).texOffs(18, 0).addBox(21f, -1f, 7f, 1, 2, 7)
                .mirror(false).texOffs(124, 0).addBox(22f, -1f, 8f, 1, 2, 7)
                .mirror(false).texOffs(0, 0).addBox(23f, -1f, 9f, 1, 2, 6)
                .mirror(false).texOffs(74, 0).addBox(24f, -1f, 12f, 1, 2, 3)
                .mirror(false).texOffs(8, 0).addBox(25f, -1f, 15f, 1, 2, 1),
                PartPose.offsetAndRotation(10f, 7f, -6f, 0f, 0f, 0.45f));
        PartDefinition p9 = p1.addOrReplaceChild("finR", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-26f, -1f, 14f, 1, 2, 2)
                .mirror(false).texOffs(226, 16).addBox(-25f, -1f, 11f, 1, 2, 4)
                .mirror(false).texOffs(226, 0).addBox(-24f, -1f, 9f, 1, 2, 6)
                .mirror(false).texOffs(242, 0).addBox(-23f, -1f, 8f, 1, 2, 6)
                .mirror(false).texOffs(144, 0).addBox(-22f, -1f, 7f, 1, 2, 7)
                .mirror(false).texOffs(162, 29).addBox(-21f, -1f, 6f, 1, 2, 8)
                .mirror(false).texOffs(185, 31).addBox(-20f, -1f, 5f, 1, 2, 8)
                .mirror(false).texOffs(161, 87).addBox(-19f, -1f, 4f, 1, 2, 9)
                .mirror(false).texOffs(236, 98).addBox(-18f, -1f, 3f, 1, 2, 9)
                .mirror(false).texOffs(89, 89).addBox(-17f, -1f, 2f, 1, 2, 10)
                .mirror(false).texOffs(121, 89).addBox(-16f, -1f, 1f, 1, 2, 10)
                .mirror(false).texOffs(227, 83).addBox(-15f, -1f, 0f, 1, 2, 11)
                .mirror(false).texOffs(50, 90).addBox(-14f, -1f, 0f, 1, 2, 10)
                .mirror(false).texOffs(63, 84).addBox(-13f, -1f, -1f, 1, 2, 11)
                .mirror(false).texOffs(48, 75).addBox(-12f, -1f, -2f, 2, 2, 11)
                .mirror(false).texOffs(90, 74).addBox(-10f, -1f, -3f, 1, 2, 12)
                .mirror(false).texOffs(210, 72).addBox(-9f, -1f, -4f, 1, 2, 13)
                .mirror(false).texOffs(190, 53).addBox(-8f, -1f, -4f, 2, 2, 12)
                .mirror(false).texOffs(191, 70).addBox(-6f, -1f, -5f, 3, 2, 13)
                .mirror(false).texOffs(226, 0).addBox(-3f, -1f, -5f, 1, 2, 14)
                .mirror(false).texOffs(53, 58).addBox(-2f, -1f, -6f, 2, 2, 15),
                PartPose.offsetAndRotation(-10f, 7f, -6f, 0f, 0f, -0.45f));
        PartDefinition p10 = p1.addOrReplaceChild("rear", CubeListBuilder.create()
                .mirror(false).texOffs(74, 0).addBox(-8f, -8f, 0f, 16, 16, 18),
                PartPose.offsetAndRotation(0f, 0f, 18f, 0f, 0f, 0f));
        PartDefinition p11 = p10.addOrReplaceChild("dorsal2", CubeListBuilder.create()
                .mirror(false).texOffs(202, 0).addBox(-1f, -6f, 0f, 2, 1, 4)
                .mirror(false).texOffs(226, 8).addBox(-1f, -5f, -1f, 2, 1, 5)
                .mirror(false).texOffs(242, 8).addBox(-1f, -4f, -2f, 2, 1, 5)
                .mirror(false).texOffs(108, 45).addBox(-1f, -3f, -3f, 2, 2, 6)
                .mirror(false).texOffs(13, 24).addBox(-1f, -1f, -4f, 2, 1, 8)
                .mirror(false).texOffs(221, 96).addBox(-1f, 0f, -5f, 2, 1, 10, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, -8f, 10f, 0f, 0f, 0f));
        PartDefinition p12 = p10.addOrReplaceChild("pelvicL", CubeListBuilder.create()
                .mirror(false).texOffs(116, 101).addBox(0f, -1f, -3f, 1, 2, 9)
                .mirror(false).texOffs(208, 31).addBox(1f, -1f, -2f, 1, 2, 8)
                .mirror(false).texOffs(241, 16).addBox(2f, -1f, -1f, 1, 2, 6)
                .mirror(false).texOffs(164, 53).addBox(3f, -1f, 0f, 2, 2, 5)
                .mirror(false).texOffs(146, 29).addBox(5f, -1f, 1f, 1, 2, 5)
                .mirror(false).texOffs(231, 31).addBox(6f, -1f, 2f, 1, 2, 4)
                .mirror(false).texOffs(84, 0).addBox(7f, -1f, 3f, 1, 2, 3)
                .mirror(false).texOffs(18, 0).addBox(8f, -1f, 6f, 1, 2, 1),
                PartPose.offsetAndRotation(7f, 7f, 8f, 0f, 0f, 0.6f));
        PartDefinition p13 = p10.addOrReplaceChild("pelvicR", CubeListBuilder.create()
                .mirror(false).texOffs(27, 0).addBox(-9f, -1f, 6f, 1, 2, 1)
                .mirror(false).texOffs(180, 0).addBox(-8f, -1f, 3f, 1, 2, 3)
                .mirror(false).texOffs(131, 34).addBox(-7f, -1f, 2f, 1, 2, 4)
                .mirror(false).texOffs(244, 31).addBox(-6f, -1f, 1f, 1, 2, 5)
                .mirror(false).texOffs(244, 48).addBox(-5f, -1f, 0f, 1, 2, 5)
                .mirror(false).texOffs(240, 83).addBox(-4f, -1f, -1f, 2, 2, 6)
                .mirror(false).texOffs(146, 74).addBox(-2f, -1f, -2f, 1, 2, 8)
                .mirror(false).texOffs(43, 103).addBox(-1f, -1f, -3f, 1, 2, 9),
                PartPose.offsetAndRotation(-7f, 7f, 8f, 0f, 0f, -0.6f));
        PartDefinition p14 = p10.addOrReplaceChild("tail1", CubeListBuilder.create()
                .mirror(false).texOffs(142, 0).addBox(-5f, -5f, 0f, 10, 11, 18),
                PartPose.offsetAndRotation(0f, 0f, 18f, 0f, 0f, 0f));
        PartDefinition p15 = p14.addOrReplaceChild("anal", CubeListBuilder.create()
                .mirror(false).texOffs(217, 107).addBox(-1f, -1f, -4f, 2, 1, 9, new CubeDeformation(0.015f))
                .mirror(false).texOffs(74, 10).addBox(-1f, 0f, -3f, 2, 1, 7)
                .mirror(false).texOffs(223, 53).addBox(-1f, 1f, -2f, 2, 1, 5)
                .mirror(false).texOffs(231, 44).addBox(-1f, 2f, -2f, 2, 1, 6)
                .mirror(false).texOffs(0, 54).addBox(-1f, 3f, -1f, 2, 1, 5)
                .mirror(false).texOffs(214, 0).addBox(-1f, 4f, 0f, 2, 1, 4)
                .mirror(false).texOffs(18, 9).addBox(-1f, 5f, 1f, 2, 1, 4),
                PartPose.offsetAndRotation(0f, 6f, 6f, 0f, 0f, 0f));
        PartDefinition p16 = p14.addOrReplaceChild("tail2", CubeListBuilder.create()
                .mirror(false).texOffs(164, 53).addBox(-3f, -3f, 0f, 6, 6, 14)
                .mirror(false).texOffs(0, 73).addBox(-6f, -1f, 0f, 12, 2, 12, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, 18f, 0f, 0f, 0f));
        PartDefinition p17 = p16.addOrReplaceChild("caudal", CubeListBuilder.create()
                .mirror(false).texOffs(222, 0).addBox(-1f, -27f, 18f, 2, 1, 3)
                .mirror(false).texOffs(146, 36).addBox(-1f, -26f, 17f, 2, 1, 4)
                .mirror(false).texOffs(148, 53).addBox(-1f, -25f, 16f, 2, 1, 4)
                .mirror(false).texOffs(54, 54).addBox(-1f, -24f, 15f, 2, 1, 5)
                .mirror(false).texOffs(63, 75).addBox(-1f, -23f, 14f, 2, 1, 6)
                .mirror(false).texOffs(220, 87).addBox(-1f, -22f, 13f, 2, 1, 6)
                .mirror(false).texOffs(180, 10).addBox(-1f, -21f, 12f, 2, 1, 7)
                .mirror(false).texOffs(119, 34).addBox(-1f, -20f, 11f, 2, 1, 8)
                .mirror(false).texOffs(160, 43).addBox(-1f, -19f, 10f, 2, 1, 8)
                .mirror(false).texOffs(133, 89).addBox(-1f, -18f, 9f, 2, 1, 8)
                .mirror(false).texOffs(54, 108).addBox(-1f, -17f, 8f, 2, 1, 9)
                .mirror(false).texOffs(186, 109).addBox(-1f, -16f, 7f, 2, 1, 9)
                .mirror(false).texOffs(62, 97).addBox(-1f, -15f, 6f, 2, 1, 10)
                .mirror(false).texOffs(188, 98).addBox(-1f, -14f, 5f, 2, 1, 10)
                .mirror(false).texOffs(0, 99).addBox(-1f, -13f, 4f, 2, 1, 10)
                .mirror(false).texOffs(105, 87).addBox(-1f, -12f, 3f, 2, 1, 11)
                .mirror(false).texOffs(101, 99).addBox(-1f, -11f, 3f, 2, 1, 10)
                .mirror(false).texOffs(133, 99).addBox(-1f, -10f, 2f, 2, 1, 10)
                .mirror(false).texOffs(146, 87).addBox(-1f, -9f, 1f, 2, 1, 11)
                .mirror(false).texOffs(157, 99).addBox(-1f, -8f, 1f, 2, 1, 10)
                .mirror(false).texOffs(202, 99).addBox(-1f, -7f, 0f, 2, 1, 10)
                .mirror(false).texOffs(172, 87).addBox(-1f, -6f, -1f, 2, 1, 11)
                .mirror(false).texOffs(14, 100).addBox(-1f, -5f, -1f, 2, 1, 10)
                .mirror(false).texOffs(171, 100).addBox(-1f, -4f, -2f, 2, 1, 10)
                .mirror(false).texOffs(131, 76).addBox(-1f, -3f, -3f, 2, 2, 11, new CubeDeformation(0.015f))
                .mirror(false).texOffs(192, 85).addBox(-1f, -1f, -3f, 2, 3, 10)
                .mirror(false).texOffs(205, 87).addBox(-1f, 2f, -3f, 2, 1, 11, new CubeDeformation(0.015f))
                .mirror(false).texOffs(28, 101).addBox(-1f, 3f, -2f, 2, 1, 10)
                .mirror(false).texOffs(76, 101).addBox(-1f, 4f, -1f, 2, 1, 10)
                .mirror(false).texOffs(230, 109).addBox(-1f, 5f, 0f, 2, 1, 9)
                .mirror(false).texOffs(0, 110).addBox(-1f, 6f, 1f, 2, 1, 9)
                .mirror(false).texOffs(92, 110).addBox(-1f, 7f, 2f, 2, 1, 8)
                .mirror(false).texOffs(104, 111).addBox(-1f, 8f, 3f, 2, 1, 8)
                .mirror(false).texOffs(208, 41).addBox(-1f, 9f, 4f, 2, 1, 7)
                .mirror(false).texOffs(90, 101).addBox(-1f, 10f, 5f, 2, 1, 6)
                .mirror(false).texOffs(127, 101).addBox(-1f, 11f, 6f, 2, 1, 6)
                .mirror(false).texOffs(93, 54).addBox(-1f, 12f, 7f, 2, 1, 5)
                .mirror(false).texOffs(190, 53).addBox(-1f, 13f, 8f, 2, 1, 4)
                .mirror(false).texOffs(206, 53).addBox(-1f, 14f, 9f, 2, 1, 4)
                .mirror(false).texOffs(226, 22).addBox(-1f, 15f, 10f, 2, 1, 3)
                .mirror(false).texOffs(198, 0).addBox(-1f, 16f, 11f, 2, 1, 2)
                .mirror(false).texOffs(124, 0).addBox(-1f, 17f, 13f, 2, 1, 1),
                PartPose.offsetAndRotation(0f, 0f, 14f, 0f, 0f, 0f));
    }
}
