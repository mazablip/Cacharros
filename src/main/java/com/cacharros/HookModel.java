package com.cacharros;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Punta del gancho: vástago a lo largo de +Z y cuatro garras hacia atrás. */
final class HookModel {
    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hook", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1, -1, -7, 2, 2, 8)
                        .texOffs(0, 20).addBox(-2, -2, 0, 4, 4, 2)
                        .texOffs(0, 12).addBox(-0.5f, -7, -2, 1, 5, 2)
                        .texOffs(0, 12).addBox(-0.5f, 2, -2, 1, 5, 2)
                        .texOffs(8, 12).addBox(-7, -0.5f, -2, 5, 1, 2)
                        .texOffs(8, 12).addBox(2, -0.5f, -2, 5, 1, 2),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 32);
    }
}
