package com.voley;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Buitre. Coordenadas de modelo: y hacia abajo (suelo en 24), frente hacia -z, +x es su izquierda.
 * La textura (128x64) la genera tools/vulture.py con esta misma disposición.
 */
public class VultureModel extends HierarchicalModel<Vulture> {
    private final ModelPart root;
    private final ModelPart body, ruff, neck, head, tail, legL, legR, wingL, wingR, tipL, tipR, foldL, foldR;

    public VultureModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        ruff = root.getChild("ruff");
        neck = root.getChild("neck");
        head = neck.getChild("head");
        tail = root.getChild("tail");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
        wingL = root.getChild("wingL");
        wingR = root.getChild("wingR");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        foldL = body.getChild("foldL");
        foldR = body.getChild("foldR");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4f, -4f, -5.5f, 8, 8, 11), PartPose.offset(0, 14f, 1f));
        body.addOrReplaceChild("foldL", CubeListBuilder.create().texOffs(38, 0).addBox(4f, -4f, -4f, 1, 7, 14), PartPose.ZERO);
        body.addOrReplaceChild("foldR", CubeListBuilder.create().mirror().texOffs(38, 0).addBox(-5f, -4f, -4f, 1, 7, 14), PartPose.ZERO);
        // Golilla blanca en la base del cuello.
        root.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(102, 0).addBox(-3.5f, -2.5f, -2f, 7, 5, 4),
                PartPose.offset(0, 10.8f, -3.6f));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(84, 0)
                .addBox(-1.5f, -1.5f, -6f, 3, 3, 6), PartPose.offset(0, 11f, -4f));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(68, 0)
                .addBox(-2f, -2.5f, -3f, 4, 4, 4), PartPose.offset(0, 0, -6f));
        // Pico recio con la punta en gancho.
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(68, 9).addBox(-1f, -1f, -6f, 2, 2, 3)
                .texOffs(80, 9).addBox(-1f, 1f, -6f, 2, 1, 1)
                .texOffs(88, 9).addBox(-1f, 1f, -5f, 2, 1, 2), PartPose.ZERO);
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(68, 16).addBox(-3f, -0.5f, 0, 6, 1, 7),
                PartPose.offset(0, 16.4f, 6f));
        for (int side = 0; side < 2; side++) {
            boolean right = side == 1;
            float s = right ? -1 : 1;
            String n = right ? "R" : "L";
            root.addOrReplaceChild("leg" + n, CubeListBuilder.create().mirror(right).texOffs(98, 10).addBox(-1f, 0, -1f, 2, 6, 2)
                    .texOffs(106, 10).addBox(-2f, 5f, -3.5f, 4, 1, 5), PartPose.offset(s * 2.3f, 18f, 1.5f));
            PartDefinition wing = root.addOrReplaceChild("wing" + n, CubeListBuilder.create().mirror(right).texOffs(0, 24)
                    .addBox(right ? -11 : 0, -0.5f, -3f, 11, 1, 9), PartPose.offset(s * 3.5f, 11.5f, -1.5f));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(right).texOffs(0, 36)
                    .addBox(right ? -13 : 0, -0.5f, -3f, 13, 1, 9), PartPose.offset(s * 11, 0, 0));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Vulture bird, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        legL.visible = legR.visible = true;
        boolean air = bird.airborne();
        wingL.visible = wingR.visible = air;
        foldL.visible = foldR.visible = !air;
        if (!air) {
            ground(bird, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            return;
        }
        float partial = age - bird.tickCount;
        float phase = bird.flapPhase(partial);
        float amp = bird.flapAmp(partial);
        float glide = Math.max(0, 1 - amp);
        boolean landing = bird.state() == Vulture.LANDING;
        // Ángulo positivo = ala arriba. Planeando forman una V suave con las puntas algo levantadas.
        float flap = Mth.sin(phase) * 0.65f * amp + 0.16f * glide;
        float tip = Mth.sin(phase - 0.9f) * 0.5f * amp + 0.12f * glide;
        wingL.zRot = -flap;
        wingR.zRot = flap;
        tipL.zRot = -tip;
        tipR.zRot = tip;
        // Cuello estirado hacia delante y cabeza gacha, mirando al suelo.
        ruff.y = neck.y = 13f;
        ruff.z = neck.z = -5f;
        neck.xRot = -0.1f;
        head.xRot = 0.35f;
        head.yRot = Mth.sin(age * 0.05f) * 0.35f;
        legL.y = legR.y = 16f;
        if (landing) {
            body.xRot = -0.6f;
            tail.y = 17f;
            tail.xRot = -0.8f;
            legL.xRot = legR.xRot = -0.35f;
            neck.xRot = -0.5f;
            neck.y = ruff.y = 10.5f;
        } else {
            tail.y = 13.5f;
            tail.xRot = Mth.sin(age * 0.09f) * 0.06f;
            legL.xRot = legR.xRot = 1.45f;
        }
        root.y = Mth.sin(phase - 1.2f) * 0.9f * amp;
        if (bird.carrying()) {
            // Las patas colgando, sujetando a quien lleva.
            legL.xRot = legR.xRot = 0;
            legL.y = legR.y = 18f;
            root.y = 0;
        }
    }

    private void ground(Vulture bird, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        body.xRot = -0.45f;
        tail.xRot = -0.6f;
        float walk = Math.min(1, limbSwingAmount * 3);
        legL.xRot = Mth.cos(limbSwing * 1.3f) * 0.7f * walk;
        legR.xRot = -legL.xRot;
        root.y = Math.abs(Mth.sin(limbSwing * 1.3f)) * -0.8f * walk;
        neck.xRot = -0.55f + Mth.sin(age * 0.05f) * 0.05f;
        neck.z += Mth.sin(limbSwing * 2.6f) * 0.7f * walk;
        head.xRot = 0.65f + headPitch * Mth.DEG_TO_RAD * 0.5f;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        // De vez en cuando baja el cuello a escarbar el suelo.
        float t = (age + bird.getId() * 37) % 220;
        float sit = bird.sit(age - bird.tickCount);
        if (bird.isEating()) {
            float bite = 0.6f + 0.4f * Math.abs(Mth.sin(age * 0.35f));
            neck.xRot += 1.5f * bite;
            body.xRot += 0.35f * bite;
            head.xRot -= 0.2f * bite;
        } else if (walk < 0.05f && t < 40 && !bird.perched() && sit < 0.1f) {
            float peck = Mth.sin(t / 40f * Mth.PI);
            neck.xRot += 1.5f * peck;
            body.xRot += 0.35f * peck;
            head.xRot -= 0.2f * peck;
        }
        tail.yRot = Mth.sin(age * 0.07f) * 0.06f;
        if (sit > 0.01f) {
            // Echado: en el suelo, sin patas a la vista, encorvado y con el cuello escondido en la golilla.
            float breath = Mth.sin(age * 0.06f);
            root.y = 4.8f * sit;
            legL.visible = legR.visible = sit < 0.5f;
            body.xRot = Mth.lerp(sit, body.xRot, -0.14f);
            body.xScale = 1f + sit * (0.14f + breath * 0.025f);
            ruff.y += sit * 0.8f;
            neck.y += sit * 0.8f;
            neck.z += sit * 3f;
            neck.xRot = Mth.lerp(sit, neck.xRot, -0.3f + breath * 0.04f);
            head.xRot = Mth.lerp(sit, head.xRot, 0.45f);
            tail.xRot = Mth.lerp(sit, tail.xRot, -0.08f);
            tail.yRot *= 1 - sit;
        }
    }
}
