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
 * Ave fénix. Coordenadas de modelo: y hacia abajo (suelo en 24), frente hacia -z, +x es su izquierda.
 * La textura (128x64) la genera tools/phoenix.py con esta misma disposición.
 */
public class PhoenixModel extends HierarchicalModel<Phoenix> {
    private final ModelPart root;
    private final ModelPart body, ruff, neck, head, crest, legL, legR, wingL, wingR, tipL, tipR, foldL, foldR, ashes;
    /** Las tres plumas de la cola (centro, izquierda, derecha) y sus remates. */
    private final ModelPart[] tail = new ModelPart[3];
    private final ModelPart[] tailEnd = new ModelPart[3];
    private final ModelPart[] bird;

    public PhoenixModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        ruff = root.getChild("ruff");
        neck = root.getChild("neck");
        head = neck.getChild("head");
        crest = head.getChild("crest");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
        wingL = root.getChild("wingL");
        wingR = root.getChild("wingR");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        foldL = body.getChild("foldL");
        foldR = body.getChild("foldR");
        ashes = root.getChild("ashes");
        for (int i = 0; i < 3; i++) {
            tail[i] = root.getChild("tail" + i);
            tailEnd[i] = tail[i].getChild("end");
        }
        bird = new ModelPart[] {body, ruff, neck, legL, legR, wingL, wingR, tail[0], tail[1], tail[2]};
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3f, -3f, -4.5f, 6, 6, 9), PartPose.offset(0, 15f, 0));
        body.addOrReplaceChild("foldL", CubeListBuilder.create().texOffs(0, 16).addBox(3f, -3f, -3.5f, 1, 6, 12), PartPose.ZERO);
        body.addOrReplaceChild("foldR", CubeListBuilder.create().mirror().texOffs(0, 16).addBox(-4f, -3f, -3.5f, 1, 6, 12),
                PartPose.ZERO);
        // Pechera dorada.
        root.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(30, 0).addBox(-2.5f, -2.5f, -1.5f, 5, 5, 3),
                PartPose.offset(0, 14f, -4f));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(46, 0)
                .addBox(-1f, -5f, -1f, 2, 6, 2), PartPose.offset(0, 12.5f, -4f));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(54, 0)
                .addBox(-2f, -3f, -2.5f, 4, 4, 4), PartPose.offset(0, -5f, 0));
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(70, 0).addBox(-1f, -1.5f, -5.5f, 2, 2, 3)
                .texOffs(80, 0).addBox(-0.5f, 0.5f, -5.5f, 1, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(84, 0).addBox(-0.5f, -3f, 0, 1, 3, 7),
                PartPose.offset(0, -2f, -1f));
        root.addOrReplaceChild("tail0", CubeListBuilder.create().texOffs(40, 16).addBox(-1.5f, -0.5f, 0, 3, 1, 9),
                PartPose.offset(0, 15f, 4f))
                .addOrReplaceChild("end", CubeListBuilder.create().texOffs(64, 16).addBox(-2.5f, -0.5f, 0, 5, 1, 10),
                        PartPose.offset(0, 0, 9f));
        for (int i = 1; i < 3; i++) {
            float s = i == 1 ? 1 : -1;
            root.addOrReplaceChild("tail" + i, CubeListBuilder.create().texOffs(40, 16).addBox(-1.5f, -0.5f, 0, 3, 1, 9),
                    PartPose.offset(s * 1.8f, 15.3f, 3.5f))
                    .addOrReplaceChild("end", CubeListBuilder.create().texOffs(64, 16).addBox(-2.5f, -0.5f, -2f, 5, 1, 10),
                            PartPose.offset(0, 0, 9f));
        }
        for (int side = 0; side < 2; side++) {
            boolean right = side == 1;
            float s = right ? -1 : 1;
            String n = right ? "R" : "L";
            root.addOrReplaceChild("leg" + n, CubeListBuilder.create().mirror(right).texOffs(100, 0)
                    .addBox(-0.5f, 0, -0.5f, 1, 5, 1).texOffs(104, 0).addBox(-1.5f, 5f, -2.5f, 3, 1, 4),
                    PartPose.offset(s * 1.7f, 18f, 0.5f));
            PartDefinition wing = root.addOrReplaceChild("wing" + n, CubeListBuilder.create().mirror(right).texOffs(0, 34)
                    .addBox(right ? -10 : 0, -0.5f, -4f, 10, 1, 9), PartPose.offset(s * 2.5f, 13f, -0.5f));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(right).texOffs(0, 44)
                    .addBox(right ? -12 : 0, -0.5f, -4f, 12, 1, 10), PartPose.offset(s * 10, 0, 0));
        }
        root.addOrReplaceChild("ashes", CubeListBuilder.create().texOffs(48, 34).addBox(-5f, -2f, -5f, 10, 2, 10)
                .texOffs(88, 34).addBox(-3f, -4f, -3f, 6, 2, 6)
                .texOffs(88, 44).addBox(-1f, -5f, -1.5f, 2, 1, 2)
                .texOffs(88, 44).addBox(2.5f, -3f, 1f, 2, 1, 2), PartPose.offset(0, 24f, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Phoenix phoenix, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean burnt = phoenix.inAshes();
        ashes.visible = burnt;
        for (ModelPart part : bird) part.visible = !burnt;
        if (burnt) return;
        boolean air = phoenix.airborne();
        wingL.visible = wingR.visible = air;
        foldL.visible = foldR.visible = !air;
        // Las plumas laterales de la cola se abren en abanico.
        tail[1].yRot = 0.28f;
        tail[2].yRot = -0.28f;
        if (!air) {
            ground(phoenix, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            return;
        }
        float partial = age - phoenix.tickCount;
        float phase = phoenix.flapPhase(partial);
        float amp = phoenix.flapAmp(partial);
        float glide = Math.max(0, 1 - amp);
        boolean landing = phoenix.state() == FlyingBird.LANDING;
        // Ángulo positivo = ala arriba.
        float flap = Mth.sin(phase) * 0.75f * amp + 0.2f * glide;
        float tip = Mth.sin(phase - 0.9f) * 0.6f * amp + 0.16f * glide;
        wingL.zRot = -flap;
        wingR.zRot = flap;
        tipL.zRot = -tip;
        tipR.zRot = tip;
        // Cuello tendido hacia delante.
        neck.xRot = 1.15f;
        head.xRot = -0.95f;
        legL.y = legR.y = 16.5f;
        legL.xRot = legR.xRot = 1.35f;
        // La cola ondea detrás, cada tramo un poco después que el anterior.
        for (int i = 0; i < 3; i++) {
            float lag = age * 0.22f - i * 0.6f;
            tail[i].xRot = Mth.sin(lag) * 0.1f;
            tailEnd[i].xRot = Mth.sin(lag - 1.3f) * 0.22f;
        }
        if (landing) {
            body.xRot = -0.5f;
            neck.xRot = 0.35f;
            head.xRot = -0.2f;
            legL.xRot = legR.xRot = -0.3f;
            for (ModelPart feather : tail) feather.xRot -= 0.5f;
        }
        root.y = Mth.sin(phase - 1.2f) * 0.9f * amp;
    }

    private void ground(Phoenix phoenix, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        body.xRot = -0.3f;
        float walk = Math.min(1, limbSwingAmount * 3);
        legL.xRot = Mth.cos(limbSwing * 1.3f) * 0.7f * walk;
        legR.xRot = -legL.xRot;
        root.y = Math.abs(Mth.sin(limbSwing * 1.3f)) * -0.8f * walk;
        neck.xRot = 0.2f + Mth.sin(age * 0.06f) * 0.05f;
        head.xRot = -0.2f + headPitch * Mth.DEG_TO_RAD * 0.5f;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        crest.xRot = 0.35f + Mth.sin(age * 0.11f) * 0.1f;
        // La cola cae hasta rozar el suelo y la punta se apoya plana.
        for (int i = 0; i < 3; i++) {
            tail[i].xRot = -0.45f + Mth.sin(age * 0.05f + i) * 0.03f;
            tailEnd[i].xRot = 0.35f;
        }
    }
}
