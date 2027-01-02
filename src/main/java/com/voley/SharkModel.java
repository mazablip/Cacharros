package com.voley;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Nado en onda del cuerpo a la cola y boca que se abre al filtrar. La boca no deja huecos: la tapa de arriba sube
 * y la de abajo baja en línea recta, y las paredes se estiran justo lo mismo (ver tools/shark.py, pose()).
 */
public class SharkModel extends HierarchicalModel<Shark> {
    /** Píxeles que se mueve cada tapa; las paredes miden el doble, así que a boca abierta miden 2 veces más. */
    private static final float DROP = 5;

    private final ModelPart root, head, jaw, lip, wallL, wallR, finL, finR, rear, tail1, tail2, caudal;

    public SharkModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        jaw = body.getChild("jaw");
        lip = jaw.getChild("lip");
        wallL = body.getChild("wallL");
        wallR = body.getChild("wallR");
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
        float gape = Mth.clamp(shark.gape(partial), 0, 1);
        rear.yRot += wave(phase, 1.0f, 0.12f, amount);
        tail1.yRot += wave(phase, 1.9f, 0.18f, amount);
        tail2.yRot += wave(phase, 2.7f, 0.2f, amount);
        caudal.yRot += wave(phase, 3.5f, 0.28f, amount);
        finL.zRot += Mth.sin(phase * 0.5f) * 0.07f;
        finR.zRot -= Mth.sin(phase * 0.5f) * 0.07f;
        head.y -= DROP * gape;
        jaw.y += DROP * gape;
        lip.yScale = 1 - 0.9f * gape;
        wallL.yScale = wallR.yScale = 1 + gape;
    }

    private static float wave(float phase, float lag, float size, float amount) {
        return Mth.sin(phase - lag) * size * amount;
    }
}
