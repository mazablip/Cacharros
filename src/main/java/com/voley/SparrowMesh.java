package com.voley;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Geometría del gorrión. GENERADO por tools/sparrow.py: no editar a mano. */
public final class SparrowMesh {
    private SparrowMesh() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        body(root);
        legL(root);
        legR(root);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void body(PartDefinition root) {
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .mirror(false).texOffs(22, 0).addBox(-3f, -2f, -2.5f, 6, 4, 5),
                PartPose.offsetAndRotation(0f, 20f, 0f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-3f, -4f, -3f, 6, 5, 5),
                PartPose.offsetAndRotation(0f, -1.5f, -2f, 0f, 0f, 0f));
        PartDefinition p3 = p2.addOrReplaceChild("beak", CubeListBuilder.create()
                .mirror(false).texOffs(39, 0).addBox(-1f, 0f, -1f, 2, 1, 1),
                PartPose.offsetAndRotation(0f, -2f, -3f, 0f, 0f, 0f));
        PartDefinition p4 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(23, 0).addBox(-0.5f, 0f, -1f, 1, 1, 1),
                PartPose.offsetAndRotation(0f, -1f, -3f, 0f, 0f, 0f));
        PartDefinition p5 = p2.addOrReplaceChild("tuft", CubeListBuilder.create()
                .mirror(false).texOffs(44, 0).addBox(-1f, -1f, 0f, 2, 1, 0),
                PartPose.offsetAndRotation(0f, -4f, -0.5f, -0.2f, 0.3f, 0f));
        PartDefinition p6 = p2.addOrReplaceChild("lids", CubeListBuilder.create()
                .mirror(false).texOffs(59, 0).addBox(-3f, -3f, -3.02f, 2, 2, 0)
                .mirror(true).texOffs(59, 0).addBox(1f, -3f, -3.02f, 2, 2, 0)
                .mirror(false).texOffs(17, 0).addBox(-3.02f, -3f, -3f, 0, 2, 1)
                .mirror(true).texOffs(17, 0).addBox(3.02f, -3f, -3f, 0, 2, 1),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p7 = p1.addOrReplaceChild("wingL", CubeListBuilder.create()
                .mirror(false).texOffs(44, 0).addBox(0f, 0f, 0f, 1, 3, 4)
                .mirror(false).texOffs(44, 1).addBox(0f, 0.5f, 4f, 1, 1, 1),
                PartPose.offsetAndRotation(3f, -1.5f, -1.5f, 0f, 0f, 0f));
        PartDefinition p8 = p1.addOrReplaceChild("wingR", CubeListBuilder.create()
                .mirror(true).texOffs(44, 0).addBox(-1f, 0f, 0f, 1, 3, 4)
                .mirror(true).texOffs(44, 1).addBox(-1f, 0.5f, 4f, 1, 1, 1),
                PartPose.offsetAndRotation(-3f, -1.5f, -1.5f, 0f, 0f, 0f));
        PartDefinition p9 = p1.addOrReplaceChild("spreadL", CubeListBuilder.create()
                .mirror(false).texOffs(40, 7).addBox(0f, 0f, 0f, 6, 0, 4),
                PartPose.offsetAndRotation(3f, -1f, -1.5f, 0f, 0f, 0f));
        PartDefinition p10 = p1.addOrReplaceChild("spreadR", CubeListBuilder.create()
                .mirror(true).texOffs(40, 7).addBox(-6f, 0f, 0f, 6, 0, 4),
                PartPose.offsetAndRotation(-3f, -1f, -1.5f, 0f, 0f, 0f));
        PartDefinition p11 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .mirror(false).texOffs(50, 0).addBox(-1.5f, 0f, 0f, 3, 1, 3),
                PartPose.offsetAndRotation(0f, -1f, 2.5f, 0.45f, 0f, 0f));
    }

    private static void legL(PartDefinition root) {
        PartDefinition p12 = root.addOrReplaceChild("legL", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(1.5f, 22f, 0.5f, 0f, 0f, 0f));
        PartDefinition p13 = p12.addOrReplaceChild("footL", CubeListBuilder.create()
                .mirror(false).texOffs(17, 0).addBox(-0.5f, 0f, -2f, 2, 0, 2),
                PartPose.offsetAndRotation(0f, 1.98f, 0f, 0f, 0f, 0f));
    }

    private static void legR(PartDefinition root) {
        PartDefinition p14 = root.addOrReplaceChild("legR", CubeListBuilder.create()
                .mirror(true).texOffs(0, 0).addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(-1.5f, 22f, 0.5f, 0f, 0f, 0f));
        PartDefinition p15 = p14.addOrReplaceChild("footR", CubeListBuilder.create()
                .mirror(true).texOffs(17, 0).addBox(-1.5f, 0f, -2f, 2, 0, 2),
                PartPose.offsetAndRotation(0f, 1.98f, 0f, 0f, 0f, 0f));
    }
}
