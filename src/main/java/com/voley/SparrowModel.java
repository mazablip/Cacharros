package com.voley;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Anima el gorrión: saltos a pies juntos, picoteo, coletazos, ladeo de cabeza, parpadeo, siesta y aleteo. */
public class SparrowModel extends HierarchicalModel<Sparrow> {
    private final ModelPart root, body, head, jaw, lids, wingL, wingR, spreadL, spreadR, tail, legL, legR;

    public SparrowModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        lids = head.getChild("lids");
        wingL = body.getChild("wingL");
        wingR = body.getChild("wingR");
        spreadL = body.getChild("spreadL");
        spreadR = body.getChild("spreadR");
        tail = body.getChild("tail");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Sparrow bird, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = age - bird.tickCount;
        boolean resting = bird.isResting();
        boolean falling = !bird.onGround() && !bird.perched() && bird.getY() - bird.yo < -0.05;
        boolean flying = !resting && (bird.airborne() || falling);
        // Cada uno a su ritmo, para que un grupo no se mueva a la vez.
        float own = age + bird.getId() * 37;
        legL.visible = !resting;
        legR.visible = !resting;
        wingL.visible = !flying;
        wingR.visible = !flying;
        spreadL.visible = flying;
        spreadR.visible = flying;
        lids.visible = resting || own % 70 < 3;
        jaw.xRot = bird.chirpOpen(partial) * 0.6f;
        body.xScale = 1f;

        if (resting) {
            float breath = Mth.sin(age * 0.07f);
            body.y = 22f - breath * 0.15f;
            body.xScale = 1.12f + breath * 0.02f;
            head.y = -1f;
            head.xRot = 0.15f;
            head.yRot = 0.45f;
            return;
        }

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (flying) {
            float flap = Mth.sin(age * 2.2f);
            spreadL.zRot = -flap * 1.0f - 0.1f;
            spreadR.zRot = -spreadL.zRot;
            body.y += flap * 0.3f;
            legL.xRot = 1.1f;
            legR.xRot = 1.1f;
            tail.xRot -= 0.15f;
            return;
        }

        float walk = Math.min(limbSwingAmount * 1.8f, 1f);
        float hop = Math.abs(Mth.sin(limbSwing * 2.2f)) * walk;
        root.y -= hop * 2.5f;
        legL.xRot = hop * 0.6f;
        legR.xRot = legL.xRot;
        body.xRot = -hop * 0.2f;

        float cycle = own % 160;
        if (walk < 0.1f && !bird.perched() && cycle >= 100 && cycle < 130) {
            // Dos picotazos al suelo.
            float peck = Math.abs(Mth.sin((cycle - 100) / 30f * Mth.TWO_PI));
            body.xRot = peck * 0.55f;
            body.y += peck * 0.3f;
            head.xRot = head.xRot * (1f - peck) + peck * 0.5f;
            tail.xRot += peck * 0.2f;
        } else if (walk < 0.1f && cycle >= 20 && cycle < 45) {
            // Cabeza ladeada, de golpe, como los pájaros.
            float tilt = Math.min(1f, Math.min(cycle - 20, 45 - cycle) / 3f) * 0.4f;
            head.zRot = (int) (own / 160) % 2 == 0 ? tilt : -tilt;
        }
        if (cycle >= 60 && cycle < 70) tail.xRot += Math.abs(Mth.sin((cycle - 60) * 0.95f)) * 0.45f;
    }
}
