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
                .mirror(false).texOffs(0, 0).addBox(-2.5f, -2f, -3f, 5, 4, 6),
                PartPose.offsetAndRotation(0f, 20f, 0f, 0f, 0f, 0f));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .mirror(false).texOffs(22, 0).addBox(-2.5f, -3.5f, -2.5f, 5, 4, 4),
                PartPose.offsetAndRotation(0f, -1.5f, -2.5f, 0f, 0f, 0f));
        PartDefinition p3 = p2.addOrReplaceChild("beak", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-0.5f, 0f, -2f, 1, 1, 2),
                PartPose.offsetAndRotation(0f, -1.5f, -2.5f, 0f, 0f, 0f));
        PartDefinition p4 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .mirror(false).texOffs(40, 0).addBox(-0.5f, 0f, -1f, 1, 1, 1),
                PartPose.offsetAndRotation(0f, -0.5f, -2.5f, 0f, 0f, 0f));
        PartDefinition p5 = p2.addOrReplaceChild("lids", CubeListBuilder.create()
                .mirror(false).texOffs(0, 0).addBox(-2.5f, -2.5f, -2.52f, 1, 1, 0)
                .mirror(false).texOffs(0, 0).addBox(1.5f, -2.5f, -2.52f, 1, 1, 0)
                .mirror(false).texOffs(0, 0).addBox(-2.52f, -2.5f, -2.5f, 0, 1, 1)
                .mirror(true).texOffs(0, 0).addBox(2.52f, -2.5f, -2.5f, 0, 1, 1),
                PartPose.offsetAndRotation(0f, 0f, 0f, 0f, 0f, 0f));
        PartDefinition p6 = p1.addOrReplaceChild("wingL", CubeListBuilder.create()
                .mirror(false).texOffs(40, 0).addBox(0f, 0f, 0f, 1, 3, 5)
                .mirror(false).texOffs(16, 0).addBox(0f, 0.5f, 5f, 1, 1, 2),
                PartPose.offsetAndRotation(2.5f, -1.5f, -2f, 0f, 0f, 0f));
        PartDefinition p7 = p1.addOrReplaceChild("wingR", CubeListBuilder.create()
                .mirror(true).texOffs(40, 0).addBox(-1f, 0f, 0f, 1, 3, 5)
                .mirror(true).texOffs(16, 0).addBox(-1f, 0.5f, 5f, 1, 1, 2),
                PartPose.offsetAndRotation(-2.5f, -1.5f, -2f, 0f, 0f, 0f));
        PartDefinition p8 = p1.addOrReplaceChild("spreadL", CubeListBuilder.create()
                .mirror(false).texOffs(18, 8).addBox(0f, 0f, 0f, 6, 0, 4),
                PartPose.offsetAndRotation(2.5f, -1f, -1.5f, 0f, 0f, 0f));
        PartDefinition p9 = p1.addOrReplaceChild("spreadR", CubeListBuilder.create()
                .mirror(true).texOffs(18, 8).addBox(-6f, 0f, 0f, 6, 0, 4),
                PartPose.offsetAndRotation(-2.5f, -1f, -1.5f, 0f, 0f, 0f));
        PartDefinition p10 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .mirror(false).texOffs(47, 0).addBox(-1.5f, 0f, 0f, 3, 1, 4),
                PartPose.offsetAndRotation(0f, -1f, 3f, 0.3f, 0f, 0f));
    }

    private static void legL(PartDefinition root) {
        PartDefinition p11 = root.addOrReplaceChild("legL", CubeListBuilder.create()
                .mirror(false).texOffs(22, 0).addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(1.5f, 22f, 0.5f, 0f, 0f, 0f));
        PartDefinition p12 = p11.addOrReplaceChild("footL", CubeListBuilder.create()
                .mirror(false).texOffs(34, 0).addBox(-0.5f, 0f, -2f, 2, 0, 2),
                PartPose.offsetAndRotation(0f, 1.98f, 0f, 0f, 0f, 0f));
    }

    private static void legR(PartDefinition root) {
        PartDefinition p13 = root.addOrReplaceChild("legR", CubeListBuilder.create()
                .mirror(true).texOffs(22, 0).addBox(-0.5f, 0f, -0.5f, 1, 2, 1),
                PartPose.offsetAndRotation(-1.5f, 22f, 0.5f, 0f, 0f, 0f));
        PartDefinition p14 = p13.addOrReplaceChild("footR", CubeListBuilder.create()
                .mirror(true).texOffs(34, 0).addBox(-1.5f, 0f, -2f, 2, 0, 2),
                PartPose.offsetAndRotation(0f, 1.98f, 0f, 0f, 0f, 0f));
    }
}
