package com.voley;

import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.Horse;

/** El modelo de caballo de siempre, con las patas recogidas y la cabeza compensada cuando vuela. */
public class PegasusBodyModel extends HorseModel<Horse> {
    private final ModelPart head;
    private final ModelPart rightHind;
    private final ModelPart leftHind;
    private final ModelPart rightFront;
    private final ModelPart leftFront;

    public PegasusBodyModel(ModelPart root) {
        super(root);
        head = root.getChild("head_parts");
        rightHind = root.getChild("right_hind_leg");
        leftHind = root.getChild("left_hind_leg");
        rightFront = root.getChild("right_front_leg");
        leftFront = root.getChild("left_front_leg");
    }

    @Override
    public void setupAnim(Horse horse, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(horse, limbSwing, limbSwingAmount, age, headYaw, headPitch);
        if (!(horse instanceof Pegasus pegasus)) return;
        float partial = age - horse.tickCount;
        // El cuerpo entero ya se inclina (ver el renderizador), así que la cabeza no debe inclinarse dos veces.
        head.xRot += pegasus.tilt(partial) * Mth.DEG_TO_RAD;
        float air = Mth.clamp((pegasus.wingSpread() - 0.6f) / 0.4f, 0f, 1f);
        if (air <= 0f) return;
        // En el aire las patas se recogen y se mecen al compás del aleteo.
        float sway = Mth.sin(age * 0.55f - 1.3f) * 0.14f;
        rightFront.xRot = Mth.lerp(air, rightFront.xRot, 0.6f + sway);
        leftFront.xRot = Mth.lerp(air, leftFront.xRot, 0.5f + sway);
        rightHind.xRot = Mth.lerp(air, rightHind.xRot, 0.75f - sway * 0.6f);
        leftHind.xRot = Mth.lerp(air, leftHind.xRot, 0.85f - sway * 0.6f);
    }
}
