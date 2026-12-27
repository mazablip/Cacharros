package com.voley;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría del pichoncito. GENERADO por tools/pigeon.py: no editar a mano. */
public final class PigeonChickMesh {
    private PigeonChickMesh() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        body(root);
        legL(root);
        legR(root);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void body(PartDefinition root) {
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .mirror(false).texOffs(82, 0).addBox(-5f, -4f, -4.5f, 10, 8, 9)
                .mirror(false).texOffs(75, 17).addBox(-4f, -5f, -3.5f, 8, 10, 7)
                .mirror(false).texOffs(44, 0).addBox(-4f, -3f, -5.5f, 8, 7, 11),
                PartPose.offsetAndRotation(0f, 17f, 0.5f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-6f, -8f, -5f, 12, 8, 10)
                .mirror(false).texOffs(0, 18).addBox(-5f, -9f, -4f, 10, 1, 8)
                .mirror(false).texOffs(28, 18).addBox(-3f, -10f, -3f, 6, 1, 6)
                .mirror(false).texOffs(52, 18).addBox(-5f, -7f, 5f, 10, 6, 1)
                .mirror(false).texOffs(71, 0).addBox(-1f, -3f, -6.5f, 2, 1, 2)
                .mirror(false).texOffs(111, 0).addBox(-1f, -4f, -5.6f, 2, 1, 1),
                PartPose.offsetAndRotation(0f, -4f, -1.5f, 0f, 0f, 0f));
        PartDefinition p3 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(117, 0).addBox(-1f, 0f, -1f, 2, 1, 1),
                PartPose.offsetAndRotation(0f, -2f, -5f, 0f, 0f, 0f));
        PartDefinition p4 = p2.addOrReplaceChild("lids", CubeListBuilder.create()
                .mirror(false).texOffs(79, 0).addBox(-5f, -6f, -5.1f, 3, 3, 0)
                .mirror(false).texOffs(79, 0).addBox(2f, -6f, -5.1f, 3, 3, 0),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p5 = p2.addOrReplaceChild("tuft", CubeListBuilder.create()
                .mirror(false).texOffs(6, 0).addBox(-0.5f, -3f, -0.5f, 1, 3, 1),
                PartPose.offsetAndRotation(0f, -10f, -1f, -0.15f, 0f, 0.12f));
        PartDefinition p6 = p5.addOrReplaceChild("curl", CubeListBuilder.create()
                .mirror(false).texOffs(34, 0).addBox(-0.5f, -2f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(0f, -3f, 0f, 0f, 0f, 0.9f));
        PartDefinition p7 = p2.addOrReplaceChild("wisp", CubeListBuilder.create()
                .mirror(false).texOffs(85, 0).addBox(-0.5f, -2f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(1.5f, -10f, 0.5f, -0.3f, 0f, 0.7f));
        PartDefinition p8 = p1.addOrReplaceChild("wingL", CubeListBuilder.create()
                .mirror(false).texOffs(105, 17).addBox(0f, 0f, -3f, 1, 6, 7)
                .mirror(false).texOffs(0, 0).addBox(0f, 1f, 4f, 1, 3, 2),
                PartPose.offsetAndRotation(5f, -2.5f, -0.5f, 0f, 0f, -0.12f));
        PartDefinition p9 = p1.addOrReplaceChild("wingR", CubeListBuilder.create()
                .mirror(true).texOffs(105, 17).addBox(-1f, 0f, -3f, 1, 6, 7)
                .mirror(true).texOffs(0, 0).addBox(-1f, 1f, 4f, 1, 3, 2),
                PartPose.offsetAndRotation(-5f, -2.5f, -0.5f, 0f, 0f, 0.12f));
        PartDefinition p10 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .mirror(false).texOffs(31, 25).addBox(-3f, -1f, 0f, 6, 1, 5),
                PartPose.offsetAndRotation(0f, 0.5f, 4.5f, 0.4f, 0f, 0f));
    }

    private static void legL(PartDefinition root) {
        PartDefinition p11 = root.addOrReplaceChild("legL", CubeListBuilder.create()
                .mirror(false).texOffs(44, 0).addBox(-1f, 0f, -1f, 2, 2, 2),
                PartPose.offsetAndRotation(2.5f, 21f, 0f, 0f, 0f, 0f));
        PartDefinition p12 = p11.addOrReplaceChild("footL", CubeListBuilder.create()
                .mirror(false).texOffs(34, 0).addBox(-1.5f, 0f, -3f, 3, 1, 4),
                PartPose.offsetAndRotation(0f, 2f, 0f, 0f, 0f, 0f));
    }

    private static void legR(PartDefinition root) {
        PartDefinition p13 = root.addOrReplaceChild("legR", CubeListBuilder.create()
                .mirror(true).texOffs(44, 0).addBox(-1f, 0f, -1f, 2, 2, 2),
                PartPose.offsetAndRotation(-2.5f, 21f, 0f, 0f, 0f, 0f));
        PartDefinition p14 = p13.addOrReplaceChild("footR", CubeListBuilder.create()
                .mirror(true).texOffs(34, 0).addBox(-1.5f, 0f, -3f, 3, 1, 4),
                PartPose.offsetAndRotation(0f, 2f, 0f, 0f, 0f, 0f));
    }
}
