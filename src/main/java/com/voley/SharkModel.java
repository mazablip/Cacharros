package com.voley;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Nado en onda de la cabeza a la cola, aletas que acompañan y boca que se abre al filtrar. */
public class SharkModel extends HierarchicalModel<Shark> {
    private final ModelPart root, body, gills, head, jaw, cheekL, cheekR, dorsal, finL, finR, rear, tail1, tail2, caudal;

    public SharkModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        gills = body.getChild("gills");
        head = gills.getChild("head");
        jaw = gills.getChild("jaw");
        cheekL = gills.getChild("cheekL");
        cheekR = gills.getChild("cheekR");
        dorsal = body.getChild("dorsal");
        finL = body.getChild("finL");
        finR = body.getChild("finR");
        rear = body.getChild("rear");
        tail1 = rear.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        caudal = tail2.getChild("caudal");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Shark shark, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = age - shark.tickCount;
        float phase = shark.phase(partial);
        float amount = shark.sway(partial);
        float gape = shark.gape(partial);
        // La onda crece hacia la cola; tools/shark.py (swim_pose) repite estos números.
        body.yRot += wave(phase, 0, 0.05f, amount);
        gills.yRot -= wave(phase, -0.6f, 0.06f, amount);
        rear.yRot += wave(phase, 1.0f, 0.14f, amount);
        tail1.yRot += wave(phase, 1.9f, 0.22f, amount);
        tail2.yRot += wave(phase, 2.7f, 0.26f, amount);
        caudal.yRot += wave(phase, 3.5f, 0.36f, amount);
        dorsal.zRot += wave(phase, 1.2f, 0.04f, amount);
        finL.zRot += Mth.sin(phase * 0.5f) * 0.09f;
        finR.zRot -= Mth.sin(phase * 0.5f) * 0.09f;
        float open = gape * (0.55f + Mth.sin(age * 0.08f) * 0.03f);
        head.xRot -= gape * 0.13f;
        jaw.xRot += open;
        float gap = Math.max(0.02f, Mth.sin(open) * 20 / 13);
        cheekL.yScale = cheekR.yScale = gap;
        cheekL.visible = cheekR.visible = gape > 0.03f;
        // Las branquias se hinchan al filtrar.
        gills.xScale = 1 + gape * (0.03f + Mth.sin(age * 0.15f) * 0.025f);
    }

    private static float wave(float phase, float lag, float size, float amount) {
        return Mth.sin(phase - lag) * size * amount;
    }
}
