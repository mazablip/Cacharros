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
        return LayerDefinition.create(mesh, 512, 256);
    }

    private static void body(PartDefinition root) {
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .mirror(false).texOffs(96, 0).addBox(-14f, -12f, -12f, 28, 23, 26)
                .mirror(false).texOffs(0, 0).addBox(-11f, -15f, -12f, 22, 29, 26, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 10f, -6f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("gills", CubeListBuilder.create()
                .mirror(false).texOffs(428, 0).addBox(-13f, -13f, -14f, 26, 25, 14)
                .mirror(false).texOffs(276, 0).addBox(-10f, -15f, -14f, 20, 30, 14, new CubeDeformation(0.015f))
                .mirror(false).texOffs(90, 79).addBox(-11f, -4f, -14.2f, 22, 15, 2),
                PartPose.offsetAndRotation(0f, 0f, -12f, 0f, 0f, 0f));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(75, 49).addBox(-12f, -8f, -21f, 24, 9, 21)
                .mirror(false).texOffs(150, 76).addBox(-9f, -10f, -15f, 18, 2, 15)
                .mirror(false).texOffs(280, 91).addBox(-9f, -7f, -27f, 18, 7, 6)
                .mirror(false).texOffs(230, 96).addBox(-6f, -6f, -32f, 12, 5, 5)
                .mirror(false).texOffs(179, 49).addBox(-3f, -5f, -36f, 6, 3, 4),
                PartPose.offsetAndRotation(0f, -4f, -13f, 0f, 0f, 0f));
        PartDefinition p4 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(0, 58).addBox(-12f, 1f, -21f, 24, 5, 21)
                .mirror(false).texOffs(284, 72).addBox(-9f, 6f, -17f, 18, 2, 17)
                .mirror(false).texOffs(423, 39).addBox(10f, -10f, -21f, 2, 11, 21)
                .mirror(false).texOffs(255, 44).addBox(-12f, -10f, -21f, 2, 11, 21)
                .mirror(false).texOffs(102, 99).addBox(-10f, 2f, -23f, 20, 3, 2),
                PartPose.offsetAndRotation(0f, 7f, -13f, 0f, 0f, 0f));
        PartDefinition p5 = p2.addOrReplaceChild("cheekL", CubeListBuilder.create()
                .mirror(false).texOffs(364, 19).addBox(0.015f, 0f, -20f, 0, 13, 20),
                PartPose.offsetAndRotation(11f, -3f, -13f, 0f, 0f, 0f));
        PartDefinition p6 = p2.addOrReplaceChild("cheekR", CubeListBuilder.create()
                .mirror(false).texOffs(404, 19).addBox(0.015f, 0f, -20f, 0, 13, 20),
                PartPose.offsetAndRotation(-11f, -3f, -13f, 0f, 0f, 0f));
        PartDefinition p7 = p1.addOrReplaceChild("dorsal", CubeListBuilder.create()
                .mirror(false).texOffs(70, 0).addBox(-1.5f, -2f, 1f, 3, 2, 22)
                .mirror(false).texOffs(449, 51).addBox(-1.5f, -4f, 3f, 3, 2, 20)
                .mirror(false).texOffs(280, 44).addBox(-1.5f, -6f, 5f, 3, 2, 19)
                .mirror(false).texOffs(165, 57).addBox(-1.5f, -8f, 7f, 3, 2, 17)
                .mirror(false).texOffs(354, 72).addBox(-1.5f, -10f, 9f, 3, 2, 16)
                .mirror(false).texOffs(201, 74).addBox(-1f, -12f, 10f, 2, 2, 15)
                .mirror(false).texOffs(337, 72).addBox(-1f, -14f, 12f, 2, 2, 14)
                .mirror(false).texOffs(408, 0).addBox(-1f, -16f, 14f, 2, 2, 12)
                .mirror(false).texOffs(0, 0).addBox(-1f, -18f, 16f, 2, 2, 11)
                .mirror(false).texOffs(178, 0).addBox(-1f, -20f, 18f, 2, 2, 6),
                PartPose.offsetAndRotation(0f, -15f, 4f, 0f, 0f, 0f));
        PartDefinition p8 = p1.addOrReplaceChild("finL", CubeListBuilder.create()
                .mirror(false).texOffs(178, 0).addBox(0f, -1f, -2f, 2, 3, 17)
                .mirror(false).texOffs(232, 60).addBox(2f, -1f, 0f, 2, 3, 16)
                .mirror(false).texOffs(444, 73).addBox(4f, -1f, 1f, 2, 3, 15)
                .mirror(false).texOffs(254, 77).addBox(6f, -1f, 3f, 2, 3, 14)
                .mirror(false).texOffs(221, 79).addBox(8f, -1f, 4f, 2, 3, 14)
                .mirror(false).texOffs(428, 71).addBox(10f, -1f, 6f, 2, 3, 13)
                .mirror(false).texOffs(463, 73).addBox(12f, -0.5f, 8f, 2, 2, 12)
                .mirror(false).texOffs(0, 13).addBox(14f, -0.5f, 9f, 2, 2, 11)
                .mirror(false).texOffs(98, 0).addBox(16f, -0.5f, 11f, 2, 2, 10)
                .mirror(false).texOffs(199, 0).addBox(18f, -0.5f, 12f, 2, 2, 10)
                .mirror(false).texOffs(464, 39).addBox(20f, -0.5f, 14f, 2, 2, 8)
                .mirror(false).texOffs(494, 0).addBox(22f, -0.5f, 16f, 2, 2, 7),
                PartPose.offsetAndRotation(13f, 8f, -8f, 0f, -0.12f, 0.42f));
        PartDefinition p9 = p1.addOrReplaceChild("finR", CubeListBuilder.create()
                .mirror(false).texOffs(144, 49).addBox(-2f, -1f, -2f, 2, 3, 17)
                .mirror(false).texOffs(408, 71).addBox(-4f, -1f, 0f, 2, 3, 16)
                .mirror(false).texOffs(478, 73).addBox(-6f, -1f, 1f, 2, 3, 15)
                .mirror(false).texOffs(378, 80).addBox(-8f, -1f, 3f, 2, 3, 14)
                .mirror(false).texOffs(124, 82).addBox(-10f, -1f, 4f, 2, 3, 14)
                .mirror(false).texOffs(56, 84).addBox(-12f, -1f, 6f, 2, 3, 13)
                .mirror(false).texOffs(74, 88).addBox(-14f, -0.5f, 8f, 2, 2, 12)
                .mirror(false).texOffs(69, 55).addBox(-16f, -0.5f, 9f, 2, 2, 11)
                .mirror(false).texOffs(251, 45).addBox(-18f, -0.5f, 11f, 2, 2, 10)
                .mirror(false).texOffs(206, 91).addBox(-20f, -0.5f, 12f, 2, 2, 10)
                .mirror(false).texOffs(0, 55).addBox(-22f, -0.5f, 14f, 2, 2, 8)
                .mirror(false).texOffs(493, 39).addBox(-24f, -0.5f, 16f, 2, 2, 7),
                PartPose.offsetAndRotation(-13f, 8f, -8f, 0f, 0.12f, -0.42f));
        PartDefinition p10 = p1.addOrReplaceChild("rear", CubeListBuilder.create()
                .mirror(false).texOffs(344, 0).addBox(-11f, -10f, 0f, 22, 19, 20)
                .mirror(false).texOffs(204, 0).addBox(-8f, -13f, 0f, 16, 25, 20, new CubeDeformation(0.015f)),
                PartPose.offsetAndRotation(0f, 0f, 14f, 0f, 0f, 0f));
        PartDefinition p11 = p10.addOrReplaceChild("pelvicL", CubeListBuilder.create()
                .mirror(false).texOffs(448, 39).addBox(0f, -1f, -3f, 3, 2, 10)
                .mirror(false).texOffs(305, 44).addBox(3f, -1f, -1f, 3, 2, 9)
                .mirror(false).texOffs(70, 12).addBox(6f, -1f, 1f, 3, 2, 8),
                PartPose.offsetAndRotation(7f, 11f, 8f, 0f, 0f, 0.6f));
        PartDefinition p12 = p10.addOrReplaceChild("pelvicR", CubeListBuilder.create()
                .mirror(false).texOffs(239, 79).addBox(-3f, -1f, -3f, 3, 2, 10)
                .mirror(false).texOffs(475, 60).addBox(-6f, -1f, -1f, 3, 2, 9)
                .mirror(false).texOffs(98, 12).addBox(-9f, -1f, 1f, 3, 2, 8),
                PartPose.offsetAndRotation(-7f, 11f, 8f, 0f, 0f, -0.6f));
        PartDefinition p13 = p10.addOrReplaceChild("tail1", CubeListBuilder.create()
                .mirror(false).texOffs(188, 45).addBox(-7f, -7f, 0f, 14, 13, 16)
                .mirror(false).texOffs(328, 39).addBox(-5f, -9f, 0f, 10, 17, 16, new CubeDeformation(0.015f))
                .mirror(false).texOffs(70, 0).addBox(-1f, -12f, 4f, 2, 3, 9)
                .mirror(false).texOffs(0, 65).addBox(-1f, 8f, 5f, 2, 2, 8)
                .mirror(false).texOffs(424, 0).addBox(-1f, -14f, 7f, 2, 3, 7, new CubeDeformation(0.015f))
                .mirror(false).texOffs(274, 0).addBox(-1f, 10f, 8f, 2, 2, 6)
                .mirror(false).texOffs(165, 49).addBox(-1f, -16f, 10f, 2, 3, 5)
                .mirror(false).texOffs(256, 0).addBox(-1f, 12f, 11f, 2, 2, 4),
                PartPose.offsetAndRotation(0f, 0f, 20f, 0f, 0f, 0f));
        PartDefinition p14 = p13.addOrReplaceChild("tail2", CubeListBuilder.create()
                .mirror(false).texOffs(380, 57).addBox(-4f, -5f, 0f, 8, 9, 14)
                .mirror(false).texOffs(0, 84).addBox(-7f, -1.5f, 2f, 14, 2, 14),
                PartPose.offsetAndRotation(0f, 0f, 16f, 0f, 0f, 0f));
        PartDefinition p15 = p14.addOrReplaceChild("caudal", CubeListBuilder.create()
                .mirror(false).texOffs(475, 39).addBox(-2f, -5f, -2f, 4, 11, 10)
                .mirror(false).texOffs(232, 45).addBox(-1.5f, -6f, -1f, 3, 2, 13)
                .mirror(false).texOffs(256, 0).addBox(-1.5f, -8f, 1f, 3, 2, 12)
                .mirror(false).texOffs(272, 76).addBox(-1.5f, -10f, 3f, 3, 2, 11)
                .mirror(false).texOffs(330, 0).addBox(-1.5f, -12f, 4f, 3, 2, 12)
                .mirror(false).texOffs(343, 90).addBox(-1.5f, -14f, 6f, 3, 2, 11)
                .mirror(false).texOffs(42, 84).addBox(-1.5f, -16f, 8f, 3, 2, 10)
                .mirror(false).texOffs(399, 90).addBox(-1.5f, -18f, 9f, 3, 2, 11)
                .mirror(false).texOffs(455, 91).addBox(-1.5f, -20f, 11f, 3, 2, 10)
                .mirror(false).texOffs(142, 79).addBox(-1f, -22f, 13f, 2, 2, 9)
                .mirror(false).texOffs(416, 90).addBox(-1f, -24f, 15f, 2, 2, 8)
                .mirror(false).texOffs(280, 44).addBox(-1f, -26f, 17f, 2, 2, 7)
                .mirror(false).texOffs(328, 91).addBox(-1f, -28f, 18f, 2, 2, 8)
                .mirror(false).texOffs(320, 44).addBox(-1f, -30f, 20f, 2, 2, 7)
                .mirror(false).texOffs(348, 0).addBox(-1f, -32f, 22f, 2, 2, 6)
                .mirror(false).texOffs(448, 51).addBox(-1f, -34f, 23f, 2, 2, 7)
                .mirror(false).texOffs(427, 90).addBox(-1.5f, 5f, -1f, 3, 2, 11)
                .mirror(false).texOffs(481, 91).addBox(-1.5f, 7f, 1f, 3, 2, 10)
                .mirror(false).texOffs(146, 93).addBox(-1.5f, 9f, 2f, 3, 2, 10)
                .mirror(false).texOffs(360, 90).addBox(-1.5f, 11f, 4f, 3, 2, 9)
                .mirror(false).texOffs(172, 93).addBox(-1.5f, 13f, 5f, 3, 2, 9)
                .mirror(false).texOffs(280, 53).addBox(-1f, 15f, 7f, 2, 2, 7)
                .mirror(false).texOffs(178, 8).addBox(-1f, 17f, 9f, 2, 2, 6)
                .mirror(false).texOffs(144, 49).addBox(-1f, 19f, 10f, 2, 2, 6)
                .mirror(false).texOffs(380, 52).addBox(-1f, 21f, 12f, 2, 2, 5)
                .mirror(false).texOffs(410, 52).addBox(-1f, 23f, 13f, 2, 2, 5),
                PartPose.offsetAndRotation(0f, -1f, 12f, 0f, 0f, 0f));
    }
}
