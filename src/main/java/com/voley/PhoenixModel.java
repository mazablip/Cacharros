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
 * La textura (128x128) la genera tools/phoenix.py con esta misma disposición.
 */
public class PhoenixModel extends HierarchicalModel<Phoenix> {
    /** Plumas de la cola: la central larga (tres tramos) y dos laterales. */
    private static final int TAILS = 3;
    private final ModelPart root;
    private final ModelPart body, chest, neck, neck2, head, jaw, legL, legR, wingL, wingR, tipL, tipR, foldL, foldR, ashes;
    private final ModelPart[] crest = new ModelPart[3];
    private final ModelPart[] tail = new ModelPart[TAILS];
    private final ModelPart[] tailMid = new ModelPart[TAILS];
    private final ModelPart tailTip;
    private final ModelPart[] bird;

    public PhoenixModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        chest = root.getChild("chest");
        neck = root.getChild("neck");
        neck2 = neck.getChild("neck2");
        head = neck2.getChild("head");
        jaw = head.getChild("jaw");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
        wingL = root.getChild("wingL");
        wingR = root.getChild("wingR");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        foldL = body.getChild("foldL");
        foldR = body.getChild("foldR");
        ashes = root.getChild("ashes");
        for (int i = 0; i < 3; i++) crest[i] = head.getChild("crest" + i);
        for (int i = 0; i < TAILS; i++) {
            tail[i] = root.getChild("tail" + i);
            tailMid[i] = tail[i].getChild("mid");
        }
        tailTip = tailMid[0].getChild("tip");
        bird = new ModelPart[] {body, chest, neck, legL, legR, wingL, wingR, tail[0], tail[1], tail[2]};
    }

    private static CubeListBuilder plane(int u, int v, float x, float z, int width, int length) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, 0, z, width, 0, length);
    }

    /** Lámina vertical que acompaña a un tramo de la cola. */
    private static void fin(PartDefinition part) {
        part.addOrReplaceChild("fin", CubeListBuilder.create().texOffs(96, 10).addBox(0, -4f, 0, 0, 5, 10), PartPose.ZERO);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.5f, -3.5f, -5f, 7, 7, 10), PartPose.offset(0, 14.5f, 0.5f));
        body.addOrReplaceChild("foldL", CubeListBuilder.create().texOffs(0, 20).addBox(3.5f, -3.5f, -4f, 1, 7, 14), PartPose.ZERO);
        body.addOrReplaceChild("foldR", CubeListBuilder.create().mirror().texOffs(0, 20).addBox(-4.5f, -3.5f, -4f, 1, 7, 14),
                PartPose.ZERO);
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(34, 0).addBox(-3f, -3f, -2f, 6, 6, 4),
                PartPose.offset(0, 14.5f, -4.8f));
        // Cuello en dos tramos, en S.
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(54, 0)
                .addBox(-1.5f, -5f, -1.5f, 3, 5, 3), PartPose.offset(0, 12.5f, -4.5f));
        PartDefinition neck2 = neck.addOrReplaceChild("neck2", CubeListBuilder.create().texOffs(54, 0)
                .addBox(-1.5f, -4.5f, -1.5f, 3, 5, 3), PartPose.offset(0, -4.5f, 0));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create().texOffs(66, 0)
                .addBox(-2f, -3f, -3.5f, 4, 4, 5), PartPose.offset(0, -4f, 0));
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(84, 0).addBox(-1f, -1.5f, -6.5f, 2, 2, 3)
                .texOffs(94, 0).addBox(-0.5f, 0.5f, -6.5f, 1, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(98, 0).addBox(-1f, 0, -2f, 2, 1, 2),
                PartPose.offset(0, 0.4f, -3.4f));
        for (int i = 0; i < 3; i++) {
            float s = i == 0 ? 0 : i == 1 ? 1 : -1;
            head.addOrReplaceChild("crest" + i, CubeListBuilder.create().texOffs(76, 28).addBox(0, -4f, 0, 0, 5, 9),
                    PartPose.offset(s * 1.4f, -2.5f, -1.5f));
        }
        // Cola: la central en tres tramos con el ojo al final; las laterales, en dos.
        PartDefinition middle = root.addOrReplaceChild("tail0", plane(32, 16, -2.5f, 0, 5, 10), PartPose.offset(0, 13.5f, 5f));
        fin(middle);
        PartDefinition mid = middle.addOrReplaceChild("mid", plane(64, 16, -2.5f, 0, 5, 10), PartPose.offset(0, 0, 10f));
        fin(mid);
        mid.addOrReplaceChild("tip", plane(32, 28, -4.5f, -1f, 9, 12), PartPose.offset(0, 0, 10f));
        for (int i = 1; i < TAILS; i++) {
            float s = i == 1 ? 1 : -1;
            PartDefinition side = root.addOrReplaceChild("tail" + i, plane(64, 16, -2.5f, 0, 5, 10),
                    PartPose.offset(s * 2.5f, 14.5f, 4.5f));
            side.addOrReplaceChild("mid", plane(32, 28, -4.5f, -1f, 9, 12), PartPose.offset(0, 0, 10f));
        }
        for (int side = 0; side < 2; side++) {
            boolean right = side == 1;
            float s = right ? -1 : 1;
            String n = right ? "R" : "L";
            root.addOrReplaceChild("leg" + n, CubeListBuilder.create().mirror(right)
                    .texOffs(106, 0).addBox(-1.5f, -2f, -1.5f, 3, 3, 3)
                    .texOffs(120, 0).addBox(-0.5f, 0, -0.5f, 1, 5, 1)
                    .texOffs(84, 6).addBox(-1.5f, 5f, -2.5f, 3, 1, 4), PartPose.offset(s * 2f, 18f, 1f));
            PartDefinition wing = root.addOrReplaceChild("wing" + n, CubeListBuilder.create().mirror(right)
                    .texOffs(0, 42).addBox(right ? -11 : 0, -0.5f, -4f, 11, 1, 10), PartPose.offset(s * 3f, 12f, -1f));
            wing.addOrReplaceChild("coverts", CubeListBuilder.create().mirror(right).texOffs(44, 42)
                    .addBox(right ? -9 : 0, -1.2f, 1f - 5f, 9, 1, 5), PartPose.ZERO);
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(right).texOffs(0, 54)
                    .addBox(right ? -15 : 0, -0.5f, -4f, 15, 1, 11), PartPose.offset(s * 11, 0, 0));
        }
        root.addOrReplaceChild("ashes", CubeListBuilder.create().texOffs(0, 68).addBox(-6f, -2f, -6f, 12, 2, 12)
                .texOffs(48, 68).addBox(-3.5f, -4f, -3.5f, 7, 2, 7)
                .texOffs(76, 68).addBox(-1f, -5f, -1.5f, 2, 1, 2)
                .texOffs(76, 68).addBox(3f, -3f, 1f, 2, 1, 2), PartPose.offset(0, 24f, 0));
        return LayerDefinition.create(mesh, 128, 128);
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
        boolean angry = phoenix.isAngry();
        wingL.visible = wingR.visible = air;
        foldL.visible = foldR.visible = !air;
        // Las laterales se abren y se ladean para que se vean también de perfil.
        for (int i = 1; i < TAILS; i++) {
            float s = i == 1 ? 1 : -1;
            tail[i].yRot = s * 0.32f;
            tail[i].zRot = -s * 0.7f;
        }
        // Penacho: tres llamas en abanico que se mecen.
        for (int i = 0; i < 3; i++) {
            float s = i == 0 ? 0 : i == 1 ? 1 : -1;
            crest[i].xRot = (i == 0 ? 0.45f : 0.15f) + Mth.sin(age * 0.17f + i * 2f) * 0.1f + (angry ? 0.25f : 0);
            crest[i].yRot = s * 0.35f;
        }
        if (angry) jaw.xRot = 0.55f + Mth.sin(age * 0.5f) * 0.12f;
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
        // Cuello tendido hacia delante; la cabeza apunta a quien persigue.
        neck.xRot = 1.05f;
        neck2.xRot = 0.15f;
        head.xRot = -1.1f + (angry ? 0.2f : 0);
        head.yRot = Mth.clamp(headYaw, -75f, 75f) * Mth.DEG_TO_RAD;
        legL.y = legR.y = 17f;
        legL.xRot = legR.xRot = 1.35f;
        // La cola ondea detrás, cada tramo un poco después que el anterior.
        for (int i = 0; i < TAILS; i++) {
            float lag = age * 0.2f - i * 0.7f;
            tail[i].xRot = Mth.sin(lag) * 0.09f;
            tailMid[i].xRot = Mth.sin(lag - 1.3f) * 0.18f;
        }
        tailTip.xRot = Mth.sin(age * 0.2f - 2.6f) * 0.25f;
        if (landing) {
            body.xRot = -0.5f;
            neck.xRot = 0.35f;
            neck2.xRot = -0.1f;
            head.xRot = -0.2f;
            legL.xRot = legR.xRot = -0.3f;
            for (ModelPart feather : tail) feather.xRot -= 0.4f;
        }
        root.y = Mth.sin(phase - 1.2f) * 0.9f * amp;
    }

    private void ground(Phoenix phoenix, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        body.xRot = -0.25f;
        float walk = Math.min(1, limbSwingAmount * 3);
        legL.xRot = Mth.cos(limbSwing * 1.3f) * 0.7f * walk;
        legR.xRot = -legL.xRot;
        root.y = Math.abs(Mth.sin(limbSwing * 1.3f)) * -0.8f * walk;
        float breathe = Mth.sin(age * 0.06f) * 0.05f;
        neck.xRot = 0.55f + breathe;
        neck2.xRot = -0.6f;
        head.xRot = 0.05f - breathe + headPitch * Mth.DEG_TO_RAD * 0.5f;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        // La cola baja en curva y la punta descansa en el suelo.
        float sway = Mth.sin(age * 0.05f) * 0.03f;
        tail[0].xRot = -0.55f + sway;
        tailMid[0].xRot = -0.05f;
        tailTip.xRot = 0.6f - sway;
        for (int i = 1; i < TAILS; i++) {
            tail[i].xRot = -0.3f + sway;
            tailMid[i].xRot = -0.15f;
        }
    }
}
