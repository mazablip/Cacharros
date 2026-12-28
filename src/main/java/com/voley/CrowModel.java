package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Cuervo. Coordenadas de modelo: y hacia abajo (suelo en 24), frente hacia -z, +x es su izquierda.
 * Posado enseña las alas plegadas pegadas al cuerpo; en el aire, las alas abiertas en dos tramos.
 * La textura (64x32) la genera tools/crow.py con esta misma disposición.
 */
public class CrowModel extends HierarchicalModel<Crow> {
    private final ModelPart root;
    private final ModelPart body, head, tail, legL, legR, wingL, wingR, tipL, tipR, foldL, foldR;

    public CrowModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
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
                .addBox(-2.5f, -2.5f, -3.5f, 5, 5, 7), PartPose.offset(0, 18.5f, 0));
        body.addOrReplaceChild("foldL", CubeListBuilder.create().texOffs(20, 12).addBox(2.5f, -2f, -2.5f, 1, 4, 8), PartPose.ZERO);
        body.addOrReplaceChild("foldR", CubeListBuilder.create().mirror().texOffs(20, 12).addBox(-3.5f, -2f, -2.5f, 1, 4, 8), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-2f, -3f, -2.5f, 4, 4, 4), PartPose.offset(0, 16.5f, -2.8f));
        // Pico rectangular, igual de ancho hasta la punta.
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(40, 12).addBox(-1f, -1.5f, -5.5f, 2, 1, 3)
                .texOffs(40, 18).addBox(-1f, -0.5f, -4.5f, 2, 1, 2), PartPose.ZERO);
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 12).addBox(-2f, -0.5f, 0, 4, 1, 6),
                PartPose.offset(0, 19.2f, 3f));
        for (int side = 0; side < 2; side++) {
            boolean right = side == 1;
            float s = right ? -1 : 1;
            String n = right ? "R" : "L";
            root.addOrReplaceChild("leg" + n, CubeListBuilder.create().mirror(right).texOffs(52, 0).addBox(-0.5f, 0, -0.5f, 1, 3, 1)
                    .texOffs(48, 8).addBox(-1.5f, 2f, -2f, 3, 1, 3), PartPose.offset(s * 1.7f, 21f, 0.5f));
            PartDefinition wing = root.addOrReplaceChild("wing" + n, CubeListBuilder.create().mirror(right).texOffs(0, 24)
                    .addBox(right ? -4 : 0, -0.5f, -1f, 4, 1, 5), PartPose.offset(s * 2.2f, 17f, -1.5f));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(right).texOffs(20, 24)
                    .addBox(right ? -6 : 0, -0.5f, -1f, 6, 1, 5), PartPose.offset(s * 4, 0, 0));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Lleva la matriz hasta donde muerde el pico (para dibujar lo que lleve). */
    public void toBeak(PoseStack pose) {
        root.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0f, -0.5f / 16f, -5.2f / 16f);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Crow crow, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        legL.visible = legR.visible = true;
        boolean air = crow.airborne();
        wingL.visible = wingR.visible = air;
        foldL.visible = foldR.visible = !air;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (!air) {
            ground(crow, limbSwing, limbSwingAmount, age);
            return;
        }
        float partial = age - crow.tickCount;
        float phase = crow.flapPhase(partial);
        float amp = crow.flapAmp(partial);
        boolean landing = crow.state() == Crow.LANDING;
        // Ángulo positivo = ala arriba. Planeando quedan abiertas con un poco de diedro.
        float flap = Mth.sin(phase) * 0.95f * amp + 0.14f * Math.max(0, 1 - amp);
        float tip = Mth.sin(phase - 0.9f) * 0.75f * amp - 0.06f;
        wingL.zRot = -flap;
        wingR.zRot = flap;
        tipL.zRot = -tip;
        tipR.zRot = tip;
        head.z -= 0.8f;
        head.y += 0.8f;
        if (landing) {
            // Frenada: cuerpo erguido, patas por delante y cola abierta hacia abajo.
            body.xRot = -0.6f;
            tail.xRot = -0.8f;
            legL.xRot = legR.xRot = -0.45f;
        } else {
            tail.y = 18.3f;
            tail.xRot = Mth.sin(phase - 1.4f) * 0.12f * amp;
            legL.xRot = legR.xRot = 1.4f;
            legL.y -= 0.8f;
            legR.y -= 0.8f;
        }
        // El cuerpo sube y baja al compás de las alas.
        root.y = Mth.sin(phase - 1.2f) * 0.6f * amp;
    }

    private void ground(Crow crow, float limbSwing, float limbSwingAmount, float age) {
        body.xRot = -0.35f;
        tail.xRot = -0.45f;
        // Camina a saltitos con las dos patas a la vez.
        float walk = Math.min(1, limbSwingAmount * 3);
        float hop = Math.abs(Mth.sin(limbSwing * 1.6f)) * walk;
        root.y = -hop * 2f;
        legL.xRot = legR.xRot = Mth.sin(limbSwing * 3.2f) * 0.5f * walk;
        // De vez en cuando picotea dos veces el suelo.
        float t = (age + crow.getId() * 29) % 110;
        boolean eating = crow.isEating();
        float sit = crow.sit(age - crow.tickCount);
        if (eating || (walk < 0.05f && t < 24 && sit < 0.1f && !crow.perched())) {
            // Comiendo mastica con la cabeza a media altura, para que se vea la semilla en el pico.
            float peck = eating ? 0.25f + 0.35f * Math.abs(Mth.sin(age * 0.4f)) : Math.abs(Mth.sin(t / 24f * Mth.TWO_PI));
            head.xRot = head.xRot * (1 - peck) + 1.1f * peck;
            head.y += 3.2f * peck;
            head.z -= 1.2f * peck;
            body.xRot += 0.5f * peck;
            tail.xRot -= 0.2f * peck;
        }
        tail.yRot = Mth.sin(age * 0.11f) * 0.08f;
        if (sit > 0.01f) {
            // Echado: la tripa en el suelo, las patas recogidas, ahuecado y con la cabeza metida.
            float breath = Mth.sin(age * 0.07f);
            root.y = 3f * sit;
            legL.visible = legR.visible = sit < 0.5f;
            body.xRot = Mth.lerp(sit, body.xRot, -0.08f);
            body.xScale = 1f + sit * (0.22f + breath * 0.03f);
            body.yScale = 1f + sit * breath * 0.04f;
            head.y += sit * (1.2f - breath * 0.2f);
            head.z += sit * 1.1f;
            tail.xRot = Mth.lerp(sit, tail.xRot, -0.06f);
            tail.yRot *= 1 - sit;
        }
    }
}
