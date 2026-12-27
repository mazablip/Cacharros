package com.voley;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Anima el pichoncito: saltitos, cabeceo de paloma, parpadeo, cabeza ladeada de curiosidad y siesta. */
public class PigeonChickModel extends HierarchicalModel<PigeonChick> {
    private final ModelPart root, body, head, jaw, lids, tuft, wingL, wingR, tail, legL, legR;

    public PigeonChickModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        lids = head.getChild("lids");
        tuft = head.getChild("tuft");
        wingL = body.getChild("wingL");
        wingR = body.getChild("wingR");
        tail = body.getChild("tail");
        legL = root.getChild("legL");
        legR = root.getChild("legR");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PigeonChick chick, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = age - chick.tickCount;
        boolean resting = chick.isResting();
        // Cada uno a su ritmo, para que un grupo no se mueva a la vez.
        float own = age + chick.getId() * 37;
        legL.visible = !resting;
        legR.visible = !resting;
        lids.visible = resting || own % 70 < 3;
        jaw.xRot = chick.chirpOpen(partial) * 0.6f;

        if (resting) {
            float breath = Mth.sin(age * 0.07f);
            body.y = 19f - breath * 0.25f;
            head.y = -3f;
            head.xRot = 0.12f + breath * 0.04f;
            head.zRot = 0.18f;
            return;
        }

        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float walk = Math.min(limbSwingAmount * 1.8f, 1f);
        float step = limbSwing * 1.4f;
        float hop = Math.abs(Mth.sin(step)) * walk;
        body.y += -hop * 1.6f + Mth.sin(age * 0.12f) * 0.15f;
        body.zRot = Mth.sin(step) * 0.14f * walk;
        head.z += (hop - 0.5f * walk) * 2f;
        legL.xRot = Mth.sin(step) * 0.9f * walk;
        legR.xRot = -legL.xRot;

        // De vez en cuando ladea la cabeza, y en otro momento menea la cola.
        float cycle = own % 140;
        if (cycle < 30 && walk < 0.1f) {
            float tilt = Math.min(1f, Mth.sin(cycle / 30f * Mth.PI) * 2f) * 0.38f;
            head.zRot = (int) (own / 140) % 2 == 0 ? tilt : -tilt;
        }
        if (cycle >= 70 && cycle < 90) tail.yRot = Mth.sin(age * 0.9f) * 0.3f;
        tuft.xRot += Mth.sin(age * 0.2f) * 0.08f + hop * 0.2f;

        boolean falling = !chick.onGround() && !chick.perched() && chick.getY() - chick.yo < -0.05;
        if (chick.airborne() || falling) {
            float flap = 0.25f + 0.8f * (1f + Mth.sin(age * 1.7f));
            wingL.zRot = -flap;
            wingR.zRot = flap;
            legL.xRot = 0.6f;
            legR.xRot = 0.6f;
        } else {
            wingL.zRot -= hop * 0.35f;
            wingR.zRot += hop * 0.35f;
        }
    }
}
