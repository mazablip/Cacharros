package com.cacharros;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class DragonModel extends HierarchicalModel<Dragon> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart saddle;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart lids;
    private final ModelPart tongue;
    private final ModelPart[] neck = new ModelPart[3];
    private final ModelPart[] tail = new ModelPart[6];
    private final Wing[] wings = new Wing[2];
    private final Leg[] legs = new Leg[4];
    private float partial;

    private record Wing(int side, ModelPart arm, ModelPart forearm, ModelPart hand,
                        ModelPart finger1, ModelPart finger2) {
    }

    private record Leg(boolean front, int side, ModelPart thigh, ModelPart shin, ModelPart foot) {
    }

    public DragonModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        saddle = body.getChild("saddle");
        ModelPart last = body;
        for (int i = 0; i < 3; i++) last = neck[i] = last.getChild("neck" + (i + 1));
        head = neck[2].getChild("head");
        jaw = head.getChild("jaw");
        lids = head.getChild("lids");
        tongue = jaw.getChild("tongue");
        last = body;
        for (int i = 0; i < 6; i++) last = tail[i] = last.getChild("tail" + (i + 1));
        int n = 0;
        for (int s = 0; s < 2; s++) {
            String name = s == 0 ? "left" : "right";
            ModelPart arm = body.getChild(name + "_wing");
            ModelPart forearm = arm.getChild(name + "_forearm");
            ModelPart hand = forearm.getChild(name + "_hand");
            wings[s] = new Wing(s == 0 ? 1 : -1, arm, forearm, hand,
                    hand.getChild(name + "_finger1"), hand.getChild(name + "_finger2"));
            for (String pair : new String[] {"front", "hind"}) {
                ModelPart thigh = root.getChild(name + "_" + pair + "_leg");
                ModelPart shin = thigh.getChild(name + "_" + pair + "_shin");
                legs[n++] = new Leg(pair.equals("front"), s == 0 ? 1 : -1, thigh, shin,
                        shin.getChild(name + "_" + pair + "_foot"));
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(Dragon dragon, float swing, float amount, float partialTick) {
        partial = partialTick;
    }

    @Override
    public void setupAnim(Dragon dragon, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        DragonAnim a = dragon.anim;
        float fly = a.fly(partial);
        float ground = 1 - fly;
        float sit = a.sit(partial) * ground;
        float amp = a.amp(partial);
        float dive = a.dive(partial);
        float hover = a.hover(partial);
        float breath = a.breath(partial);
        float landing = a.landing(partial);
        float roll = a.roll(partial) * Mth.DEG_TO_RAD;
        float raw = a.phase(partial);
        float phase = raw + 0.35f * Mth.sin(raw); // bajada rápida, subida lenta
        float breathing = Mth.sin(age * 0.07f);

        saddle.visible = dragon.isTame();
        float open = Math.max(breath, dragon.getAmbientSoundInterval() > 0 && (age + dragon.getId() * 31) % 240 < 14
                ? Mth.sin((age + dragon.getId() * 31) % 240 / 14 * Mth.PI) * 0.6f : 0);
        jaw.xRot = 0.05f + open * 0.65f + Math.max(0, breathing) * 0.04f * ground;
        lids.visible = (age + dragon.getId() * 17) % 90 < 5;

        // ----- cuerpo -----
        body.y += -Mth.cos(phase) * 2.6f * amp * fly + breathing * 0.25f * ground + sit * 6.5f;
        body.xRot = -hover * 0.35f * fly - sit * 0.22f;

        // ----- cuello y cabeza: compensan el aleteo para que la mirada quede estable -----
        float look = headYaw * Mth.DEG_TO_RAD;
        float lookUp = headPitch * Mth.DEG_TO_RAD;
        float[] stand = {-0.55f, -0.38f, 0.12f};
        float[] cruise = {-0.12f, -0.06f, 0.06f};
        float straight = Math.max(dive, breath);
        for (int i = 0; i < 3; i++) {
            float rest = Mth.lerp(fly, stand[i], cruise[i]) * (1 - straight * 0.85f);
            neck[i].xRot = rest + Mth.sin(phase - 0.7f - i * 0.5f) * 0.09f * amp * fly
                    + breathing * 0.015f * ground + lookUp * 0.2f + hover * fly * 0.04f;
            neck[i].yRot = look * 0.22f + roll * 0.14f * fly + Mth.sin(age * 0.05f - i) * 0.04f * ground;
        }
        float neckSum = neck[0].xRot + neck[1].xRot + neck[2].xRot + body.xRot;
        head.xRot = -neckSum * 0.9f + lookUp * 0.4f + Mth.lerp(breath, 0.12f, 0) + sit * 0.3f;
        head.yRot = look * 0.3f;
        head.zRot = -roll * 0.4f;

        // ----- alas -----
        for (Wing w : wings) {
            int s = w.side;
            // Plegadas en el suelo.
            float armZ = -0.62f + sit * 0.55f + breathing * 0.025f;
            float armY = -1.12f;
            float armX = 0.05f;
            float foreY = -0.55f;
            float foreZ = 0.22f;
            float handY = -0.95f;
            float handZ = 0.3f;
            float spread = 0.15f;

            // En vuelo: onda de aleteo que recorre brazo, antebrazo y mano con retraso.
            float beat = Mth.sin(phase);
            float airArmZ = -0.1f + beat * 0.72f * amp - hover * 0.12f;
            float airForeZ = Mth.sin(phase - 0.75f) * 0.55f * amp - 0.04f;
            float airHandZ = Mth.sin(phase - 1.45f) * 0.6f * amp + 0.06f;
            // Al subir el ala se repliega para ofrecer menos resistencia.
            float up = Math.max(0, -Mth.cos(phase)) * Math.min(1, amp);
            float airArmY = 0.02f + Mth.cos(phase) * 0.12f * amp + hover * 0.12f;
            float airForeY = -up * 0.55f;
            float airHandY = -up * 0.75f;
            float airArmX = Mth.cos(phase) * 0.22f * amp - hover * 0.25f - landing * 0.35f;
            float airSpread = 1 - up * 0.45f;
            // Planeo: diedro suave y temblor de las puntas.
            float glide = Math.max(0, 1 - amp * 2);
            airArmZ -= glide * 0.08f;
            airHandZ -= glide * (0.14f - Mth.sin(age * 0.6f + s) * 0.025f);
            // Picado: alas hacia atrás y pegadas.
            airArmY = Mth.lerp(dive, airArmY, -0.72f);
            airForeY = Mth.lerp(dive, airForeY, -0.6f);
            airHandY = Mth.lerp(dive, airHandY, -0.5f);
            airArmZ = Mth.lerp(dive, airArmZ, -0.18f);
            airSpread = Mth.lerp(dive, airSpread, 0.4f);
            // En los giros el ala de fuera sube y la de dentro se recoge.
            airArmZ += roll * 0.18f * s;
            airForeY -= Math.max(0, roll * s) * 0.35f;

            w.arm.zRot = s * Mth.lerp(fly, armZ, airArmZ);
            w.arm.yRot = s * Mth.lerp(fly, armY, airArmY);
            w.arm.xRot = Mth.lerp(fly, armX, airArmX);
            w.forearm.yRot = s * Mth.lerp(fly, foreY, airForeY);
            w.forearm.zRot = s * Mth.lerp(fly, foreZ, airForeZ);
            w.hand.yRot = s * Mth.lerp(fly, handY, airHandY);
            w.hand.zRot = s * Mth.lerp(fly, handZ, airHandZ);
            float fingers = Mth.lerp(fly, spread, airSpread);
            w.finger1.yRot = -s * 0.42f * fingers;
            w.finger2.yRot = -s * 0.85f * fingers;
        }

        // ----- patas -----
        float tuck = fly * (1 - landing);
        for (Leg leg : legs) {
            // Andar: diagonales alternas.
            float gait = swing * 0.5f + (leg.front == leg.side > 0 ? 0 : Mth.PI);
            float step = Mth.cos(gait) * Math.min(amount, 1) * ground;
            float lift = Math.max(0, Mth.sin(gait)) * Math.min(amount, 1) * ground;
            float thigh = (leg.front ? 0.05f : -0.45f) + step * 0.7f;
            float shin = (leg.front ? -0.1f : 0.85f) + lift * 0.7f;
            float foot = (leg.front ? 0.05f : -0.4f) - lift * 0.4f;
            // Encogidas en el aire, y hacia delante al aterrizar.
            float dangle = Mth.sin(phase - 1.2f) * 0.12f * amp;
            thigh = Mth.lerp(tuck, thigh, leg.front ? 1.0f + dangle : 1.15f + dangle);
            shin = Mth.lerp(tuck, shin, leg.front ? -0.2f : 0.35f);
            foot = Mth.lerp(tuck, foot, 0.7f);
            thigh = Mth.lerp(landing, thigh, leg.front ? -0.55f : -0.8f);
            // Sentado.
            thigh = Mth.lerp(sit, thigh, leg.front ? -0.35f : -1.35f);
            shin = Mth.lerp(sit, shin, leg.front ? -0.5f : 2.2f);
            foot = Mth.lerp(sit, foot, leg.front ? 0.85f : -0.85f);
            leg.thigh.xRot = thigh;
            leg.shin.xRot = shin;
            leg.foot.xRot = foot;
            leg.thigh.zRot = -leg.side * tuck * 0.1f;
            leg.thigh.y += body.y - 6 - (leg.front ? sit * 4.5f : sit * 1.5f) - hover * fly * (leg.front ? 3 : -2);
        }

        // ----- cola: onda que se propaga hacia la punta -----
        for (int i = 0; i < 6; i++) {
            float k = i + 1;
            float wave = Mth.sin(phase - 1.1f - i * 0.65f) * 0.11f * amp * fly;
            float droop = ground * (i < 2 ? -0.2f - sit * 0.1f : i < 4 ? 0.02f : 0.12f);
            tail[i].xRot = droop + wave - dive * 0.02f + hover * fly * -0.1f + sit * (i < 2 ? 0 : 0.04f);
            tail[i].yRot = Mth.sin(age * 0.06f - i * 0.7f) * 0.09f * (ground + 0.3f)
                    + Mth.sin(swing * 0.5f - i * 0.6f) * 0.08f * Math.min(amount, 1) * ground
                    - roll * 0.11f * fly + sit * 0.22f * Math.min(k / 3, 1);
        }

        gestures(dragon, a, age, ground, sit, amount);
    }

    private void gestures(Dragon dragon, DragonAnim a, float age, float ground, float sit, float amount) {
        tongue.yRot = Mth.sin(age * 0.5f) * 0.08f;

        float roar = a.roaring(partial);
        if (roar > 0) {
            float k = Math.min(1, Mth.sin(roar * Mth.PI) * 1.8f);
            for (ModelPart n : neck) n.xRot = Mth.lerp(k, n.xRot, -0.42f);
            head.xRot = Mth.lerp(k, head.xRot, 0.35f);
            head.zRot += Mth.sin(age * 2.4f) * 0.12f * k;
            jaw.xRot = Mth.lerp(k, jaw.xRot, 0.95f);
            tongue.xRot = -0.25f * k + Mth.sin(age * 3) * 0.15f * k;
            body.xRot -= 0.18f * k * ground;
            for (Wing w : wings) {
                w.arm.zRot = Mth.lerp(k, w.arm.zRot, -w.side * 0.55f);
                w.arm.yRot = Mth.lerp(k, w.arm.yRot, -w.side * 0.15f);
                w.forearm.yRot = Mth.lerp(k, w.forearm.yRot, 0);
                w.forearm.zRot = Mth.lerp(k, w.forearm.zRot, -w.side * 0.2f);
                w.hand.yRot = Mth.lerp(k, w.hand.yRot, 0);
                w.hand.zRot = Mth.lerp(k, w.hand.zRot, w.side * 0.1f);
                w.finger1.yRot = Mth.lerp(k, w.finger1.yRot, -w.side * 0.42f);
                w.finger2.yRot = Mth.lerp(k, w.finger2.yRot, -w.side * 0.85f);
            }
        }

        float impact = a.impact(partial);
        if (impact > 0) {
            float k = Mth.sin(impact * Mth.PI);
            body.y += 4 * k;
            for (ModelPart n : neck) n.xRot += 0.18f * k;
            for (Leg leg : legs) {
                leg.thigh.xRot += (leg.front ? -0.35f : -0.45f) * k;
                leg.shin.xRot += (leg.front ? 0.5f : 0.7f) * k;
                leg.foot.xRot -= 0.2f * k;
            }
            for (Wing w : wings) {
                w.arm.zRot -= w.side * 0.5f * k;
                w.arm.yRot = Mth.lerp(k, w.arm.yRot, -w.side * 0.3f);
            }
        }

        float sleep = a.sleep(partial);
        if (sleep > 0.01f) {
            float snore = Mth.sin(age * 0.06f);
            body.y += (2.5f + snore * 0.4f) * sleep;
            neck[0].xRot = Mth.lerp(sleep, neck[0].xRot, 0.55f);
            neck[1].xRot = Mth.lerp(sleep, neck[1].xRot, 0.3f);
            neck[2].xRot = Mth.lerp(sleep, neck[2].xRot, -0.35f);
            for (ModelPart n : neck) n.yRot = Mth.lerp(sleep, n.yRot, 0.45f);
            head.xRot = Mth.lerp(sleep, head.xRot, -0.2f);
            head.yRot = Mth.lerp(sleep, head.yRot, 0.35f);
            head.zRot = Mth.lerp(sleep, head.zRot, -0.15f);
            jaw.xRot = Mth.lerp(sleep, jaw.xRot, 0.08f + Math.max(0, snore) * 0.1f);
            if (sleep > 0.5f) lids.visible = true;
            for (ModelPart t : tail) t.yRot = Mth.lerp(sleep, t.yRot, 0.45f);
        }

        boolean resting = ground > 0.99f && amount < 0.05f && sleep < 0.01f && roar == 0 && !dragon.isVehicle();
        int gesture = resting ? a.idleGesture(dragon, age) : -1;
        if (gesture < 0) return;
        float k = a.idleAmount(dragon, age);
        switch (gesture) {
            case 0 -> {
                for (Wing w : wings) {
                    w.arm.zRot = Mth.lerp(k, w.arm.zRot, -w.side * 0.85f);
                    w.arm.yRot = Mth.lerp(k, w.arm.yRot, -w.side * 0.1f);
                    w.forearm.yRot = Mth.lerp(k, w.forearm.yRot, 0);
                    w.hand.yRot = Mth.lerp(k, w.hand.yRot, 0);
                    w.finger1.yRot = Mth.lerp(k, w.finger1.yRot, -w.side * 0.42f);
                    w.finger2.yRot = Mth.lerp(k, w.finger2.yRot, -w.side * 0.85f);
                }
                jaw.xRot += 0.4f * k;
                tongue.xRot = -0.3f * k;
            }
            case 1 -> {
                for (Leg leg : legs) {
                    if (leg.front || leg.side < 0 || sit > 0.5f) continue;
                    leg.thigh.xRot = Mth.lerp(k, leg.thigh.xRot, -1.5f + Mth.sin(age * 1.6f) * 0.25f);
                    leg.shin.xRot = Mth.lerp(k, leg.shin.xRot, 1.5f);
                }
                head.zRot += 0.4f * k;
                neck[1].yRot += 0.3f * k;
                neck[2].yRot += 0.3f * k;
            }
            case 2 -> {
                neck[0].xRot = Mth.lerp(k, neck[0].xRot, 0.35f);
                neck[1].xRot = Mth.lerp(k, neck[1].xRot, 0.35f);
                neck[2].xRot = Mth.lerp(k, neck[2].xRot, 0.2f);
                head.xRot = Mth.lerp(k, head.xRot, -0.25f + Mth.sin(age * 1.3f) * 0.07f);
                head.yRot += Mth.sin(age * 0.25f) * 0.5f * k;
            }
            default -> {
                float shake = Mth.sin(age * 1.9f) * k;
                head.zRot += shake * 0.45f;
                for (ModelPart n : neck) n.zRot += shake * 0.14f;
                body.zRot += shake * 0.06f;
                for (ModelPart t : tail) t.yRot += shake * 0.15f;
            }
        }
    }
}
