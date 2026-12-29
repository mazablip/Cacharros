package com.voley;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Animación del ave fénix. La geometría ({@link PhoenixMesh}) y la textura salen de tools/phoenix.py.
 * Coordenadas de modelo: y hacia abajo (suelo en 24), frente hacia -z, +x es su izquierda.
 */
public class PhoenixModel extends HierarchicalModel<Phoenix> {
    private static final int PRIMARIES = 8;
    private static final int TAILS = 5;
    // Cola posada (giro, ladeo, caída de cada tramo) y en vuelo (giro, ladeo).
    private static final float[][] TAIL_GROUND = {{0, 0, -0.13f, 0.1f, 0.22f}, {0.2f, -0.75f, -0.03f, 0.08f, 0.16f},
            {-0.2f, 0.75f, -0.03f, 0.08f, 0.16f}, {0.36f, -1.05f, 0.11f, 0.04f, 0.1f}, {-0.36f, 1.05f, 0.11f, 0.04f, 0.1f}};
    private static final float[][] TAIL_AIR = {{0, 0}, {0.17f, -0.1f}, {-0.17f, 0.1f}, {0.34f, -0.2f}, {-0.34f, 0.2f}};
    /** Cuánto baja (píxeles) al echarse. */
    private static final float SIT_DROP = 15f;
    private static final float[] CREST_PITCH = {0.52f, 0.28f, 0.28f, 0.02f, 0.02f};

    private final ModelPart root, body, neck1, neck2, neck3, head, jaw, ashes;
    private final ModelPart[] crest = new ModelPart[5];
    private final ModelPart[][] wing = new ModelPart[2][3];
    private final ModelPart[][] primary = new ModelPart[2][PRIMARIES];
    private final ModelPart[] fold = new ModelPart[2];
    private final ModelPart[][] tail = new ModelPart[TAILS][3];
    private final ModelPart[][] leg = new ModelPart[2][3];
    private final ModelPart[] shoulder = new ModelPart[2];

    public PhoenixModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        ashes = root.getChild("ashes");
        neck1 = body.getChild("neck1");
        neck2 = neck1.getChild("neck2");
        neck3 = neck2.getChild("neck3");
        head = neck3.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < crest.length; i++) crest[i] = head.getChild("crest" + i);
        for (int side = 0; side < 2; side++) {
            String n = side == 0 ? "L" : "R";
            wing[side][0] = body.getChild("wing" + n);
            wing[side][1] = wing[side][0].getChild("fore");
            wing[side][2] = wing[side][1].getChild("hand");
            for (int i = 0; i < PRIMARIES; i++) primary[side][i] = wing[side][2].getChild("p" + i);
            fold[side] = body.getChild("fold" + n);
            shoulder[side] = body.getChild("shoulder" + n);
            leg[side][0] = root.getChild("leg" + n);
            leg[side][1] = leg[side][0].getChild("shank");
            leg[side][2] = leg[side][1].getChild("foot");
        }
        for (int i = 0; i < TAILS; i++) {
            tail[i][0] = body.getChild("tail" + i);
            tail[i][1] = tail[i][0].getChild("t1");
            tail[i][2] = tail[i][1].getChild("t2");
        }
    }

    /** La punta del pico en las coordenadas de dibujo de {@code pose}, con la postura actual. */
    public org.joml.Vector3f mouth(com.mojang.blaze3d.vertex.PoseStack pose) {
        pose.pushPose();
        for (ModelPart part : new ModelPart[]{root, body, neck1, neck2, neck3, head}) part.translateAndRotate(pose);
        org.joml.Vector3f tip = pose.last().pose().transformPosition(new org.joml.Vector3f(0, -0.5f / 16f, -13f / 16f));
        pose.popPose();
        return tip;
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
        body.visible = !burnt;
        leg[0][0].visible = leg[1][0].visible = !burnt && phoenix.sit(age - phoenix.tickCount) < 0.5f;
        if (burnt) return;
        float partial = age - phoenix.tickCount;
        boolean air = phoenix.airborne();
        float spread = phoenix.spread(partial);
        boolean open = air || spread > 0.12f;
        for (int side = 0; side < 2; side++) {
            wing[side][0].visible = open;
            fold[side].visible = !open;
            shoulder[side].visible = true;
        }
        if (air) {
            flight(phoenix, partial, age, headYaw, headPitch);
        } else {
            ground(phoenix, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        }
        if (open) wings(phoenix, partial, spread, air ? phoenix.flapPhase(partial) : age * 0.12f,
                air ? phoenix.flapAmp(partial) : 0.35f * spread);
        crest(phoenix, partial, age);
        if (phoenix.shaking() > 0) {
            // Sacudida para quitarse de encima a quien no es su dueño.
            float force = Math.min(1f, (phoenix.shaking() - partial) / (Phoenix.SHAKE_TICKS * 0.5f));
            root.zRot += Mth.sin(age * 1.9f) * 0.16f * force;
            root.yRot += Mth.sin(age * 1.3f) * 0.08f * force;
        }
        if (riderEyes(phoenix)) {
            // Para quien lo monta en primera persona: sin penacho y con el cuello más bajo, que no tape el camino.
            for (ModelPart plume : crest) plume.visible = false;
            neck1.xRot += 0.45f;
            head.xRot -= 0.4f;
        } else {
            for (ModelPart plume : crest) plume.visible = true;
        }
    }

    private static boolean riderEyes(Phoenix phoenix) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && phoenix.getFirstPassenger() == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    /** Alas abiertas. «fold» (0..1) las recoge contra el costado para que no salten al posarse o despegar. */
    private void wings(Phoenix phoenix, float partial, float spread, float phase, float amp) {
        float sweep = phoenix.sweep(partial);
        float folded = 1 - spread;
        // Ángulo positivo = ala arriba. Cada tramo va un poco por detrás del anterior.
        float up = Mth.sin(phase) * 0.62f * amp + 0.08f + 0.1f * sweep;
        float mid = Mth.sin(phase - 0.8f) * 0.45f * amp + 0.05f;
        float tip = Mth.sin(phase - 1.5f) * 0.5f * amp + 0.06f;
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1 : -1;
            ModelPart arm = wing[side][0];
            arm.zRot = -s * up * spread;
            arm.yRot = -s * (0.05f + 0.5f * sweep + 1.35f * folded);
            arm.xRot = -1.15f * folded;
            wing[side][1].zRot = -s * mid * spread;
            wing[side][1].yRot = s * (0.16f - 0.55f * sweep) * spread;
            wing[side][2].zRot = -s * tip * spread;
            wing[side][2].yRot = -s * (0.05f + 0.45f * sweep) * spread;
            for (int i = 0; i < PRIMARIES; i++) {
                float fan = (-1.45f + i * 0.2f) * (1 - 0.35f * sweep) - 0.1f * sweep;
                primary[side][i].yRot = s * Mth.lerp(folded, fan, -1.45f);
                primary[side][i].zRot = -s * Mth.sin(phase - 2.2f) * 0.02f * i * amp;
            }
        }
    }

    private void crest(Phoenix phoenix, float partial, float age) {
        float rush = phoenix.rush(partial);
        boolean angry = phoenix.isAngry();
        boolean air = phoenix.airborne();
        for (int i = 0; i < crest.length; i++) {
            float wave = Mth.sin(age * (air ? 0.45f : 0.12f) - i * 1.3f) * (air ? 0.07f : 0.05f);
            crest[i].xRot = CREST_PITCH[i] * (air ? 0.55f : 1f) - 0.12f * rush + (angry ? 0.28f : 0) + wave;
        }
        // Graznido: enfadado o en pleno acelerón.
        float cry = angry || phoenix.breathing() ? 0.45f + Mth.sin(age * 0.5f) * 0.1f : 0.4f * rush;
        jaw.xRot = cry;
    }

    /** Reparte el giro de la cabeza a lo largo del cuello. */
    private void look(float yaw, float pitch) {
        float y = Mth.clamp(yaw, -100f, 100f) * Mth.DEG_TO_RAD;
        neck1.yRot = y * 0.18f;
        neck2.yRot = y * 0.22f;
        neck3.yRot = y * 0.22f;
        head.yRot = y * 0.38f;
        float x = Mth.clamp(pitch, -40f, 40f) * Mth.DEG_TO_RAD;
        neck3.xRot += x * 0.3f;
        head.xRot += x * 0.5f;
    }

    private void flight(Phoenix phoenix, float partial, float age, float headYaw, float headPitch) {
        float phase = phoenix.flapPhase(partial);
        float amp = phoenix.flapAmp(partial);
        float rush = phoenix.rush(partial);
        neck1.xRot = 1.25f + 0.08f * rush;
        neck2.xRot = 0.22f;
        neck3.xRot = -0.12f - Mth.sin(phase - 0.6f) * 0.06f * amp;
        head.xRot = -1.28f;
        look(headYaw, headPitch * 0.5f);
        // Con jinete el cuerpo no sube ni baja al aletear: se quedarían cada uno por su lado.
        root.y = phoenix.isVehicle() ? 0 : Mth.sin(phase - 1.2f) * 2.5f * amp;
        for (int side = 0; side < 2; side++) {
            leg[side][0].xRot = 1.35f;
            leg[side][0].y = 4f;
            leg[side][1].xRot = 0.25f;
            leg[side][2].xRot = 0.5f;
        }
        // La cola ondea y sigue las curvas con retraso, cada tramo un poco más que el anterior.
        float bendYaw = phoenix.tailYaw(partial);
        float bendPitch = phoenix.tailPitch(partial);
        float calm = 1 - 0.6f * rush;
        for (int i = 0; i < TAILS; i++) {
            float lag = age * 0.22f - i * 0.6f;
            tail[i][0].yRot = TAIL_AIR[i][0] * (1 - 0.45f * rush) + bendYaw * 0.3f;
            tail[i][0].zRot = TAIL_AIR[i][1];
            tail[i][0].xRot = 0.04f + Mth.sin(lag) * 0.07f * calm + bendPitch * 0.35f;
            tail[i][1].yRot = bendYaw * 0.4f;
            tail[i][1].xRot = Mth.sin(lag - 1.1f) * 0.13f * calm + bendPitch * 0.3f;
            tail[i][2].yRot = bendYaw * 0.45f;
            tail[i][2].xRot = Mth.sin(lag - 2.2f) * 0.18f * calm + bendPitch * 0.3f;
        }
        if (phoenix.state() == FlyingBird.LANDING) {
            body.xRot = -0.5f;
            neck1.xRot = 0.7f;
            head.xRot = -0.5f;
            for (int side = 0; side < 2; side++) {
                leg[side][0].xRot = -0.35f;
                leg[side][0].y = 7f;
                leg[side][1].xRot = 0;
                leg[side][2].xRot = 0;
            }
            for (ModelPart[] feather : tail) feather[0].xRot += 0.2f;
        }
    }

    private void ground(Phoenix phoenix, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float walk = Math.min(1, limbSwingAmount * 2.2f);
        float step = Mth.cos(limbSwing * 0.55f);
        float breathe = Mth.sin(age * 0.05f);
        body.xRot = -0.32f + breathe * 0.015f;
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? 1 : -1;
            float swing = step * s * walk;
            leg[side][0].xRot = swing * 0.6f;
            leg[side][1].xRot = Math.max(0, -swing) * 0.5f;
            leg[side][2].xRot = -leg[side][0].xRot - leg[side][1].xRot;
        }
        root.y = phoenix.isVehicle() ? 0 : Math.abs(Mth.sin(limbSwing * 0.55f)) * -1.6f * walk;
        float bob = Mth.sin(limbSwing * 1.1f) * 0.1f * walk;
        if (phoenix.isVehicle()) {
            // Con jinete baja el cuello para no taparle la vista.
            neck1.xRot = 1.0f + bob;
            neck2.xRot = 0f;
            neck3.xRot = -0.2f - bob;
            head.xRot = -0.5f + breathe * 0.02f;
        } else {
            neck1.xRot = 0.75f + breathe * 0.03f + bob;
            neck2.xRot = -0.3f - breathe * 0.03f;
            neck3.xRot = -0.35f - bob;
            head.xRot = 0.22f;
        }
        look(headYaw, headPitch);
        float sway = Mth.sin(age * 0.04f);
        for (int i = 0; i < TAILS; i++) {
            float[] pose = TAIL_GROUND[i];
            tail[i][0].yRot = pose[0] + sway * 0.03f;
            tail[i][0].zRot = pose[1];
            tail[i][0].xRot = pose[2] + Mth.sin(age * 0.05f - i) * 0.02f;
            tail[i][1].xRot = pose[3];
            tail[i][2].xRot = pose[4] - Mth.sin(age * 0.05f - i - 1) * 0.04f;
        }
        float sit = phoenix.sit(age - phoenix.tickCount);
        if (sit > 0.01f) sit(sit, breathe);
    }

    /** Echado: el pecho en el suelo, las patas debajo, el cuello recogido en S y la cola tendida. */
    private void sit(float k, float breathe) {
        root.y = SIT_DROP * k;
        body.xRot = Mth.lerp(k, body.xRot, -0.1f);
        body.xScale = 1f + k * (0.08f + breathe * 0.015f);
        neck1.xRot = Mth.lerp(k, neck1.xRot, 0.3f + breathe * 0.04f);
        neck2.xRot = Mth.lerp(k, neck2.xRot, -0.35f);
        neck3.xRot += k * 0.25f;
        head.xRot = Mth.lerp(k, head.xRot, 0.3f);
        for (int side = 0; side < 2; side++) leg[side][0].xRot = Mth.lerp(k, leg[side][0].xRot, -0.9f);
        for (int i = 0; i < TAILS; i++) {
            tail[i][0].xRot = Mth.lerp(k, tail[i][0].xRot, 0.12f);
            tail[i][0].zRot *= 1 - 0.5f * k;
            tail[i][1].xRot = Mth.lerp(k, tail[i][1].xRot, 0.03f);
            tail[i][2].xRot = Mth.lerp(k, tail[i][2].xRot, 0.04f);
        }
    }
}
