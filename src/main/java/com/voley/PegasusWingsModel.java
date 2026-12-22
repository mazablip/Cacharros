package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.Horse;

/**
 * Alas del pegaso: hueso en dos tramos con un abanico de plumas largas y otra fila de plumas cortas encima.
 * Se dibujan sobre el modelo de caballo de siempre (mismas coordenadas).
 */
public class PegasusWingsModel extends EntityModel<Horse> {
    private static final int FEATHERS = 10;
    private static final int COVERTS = 9;
    /** Largo de cada pluma larga, de dentro hacia fuera; y el desplazamiento de su textura. */
    private static final int[] LEN = {8, 8, 10, 10, 12, 12, 13, 13, 12, 10};
    private static final int[] LEN_U = {0, 0, 22, 22, 48, 48, 78, 78, 48, 22};
    private static final float STEP = 1.65f;

    private final ModelPart root;
    private final ModelPart[] arm = new ModelPart[2];
    private final ModelPart[] fore = new ModelPart[2];
    private final ModelPart[][] feather = new ModelPart[2][FEATHERS];
    private final ModelPart[][] covert = new ModelPart[2][COVERTS];

    public PegasusWingsModel(ModelPart root) {
        super(net.minecraft.client.renderer.RenderType::entityCutoutNoCull);
        this.root = root;
        for (int side = 0; side < 2; side++) {
            String n = side == 0 ? "R" : "L";
            arm[side] = root.getChild("arm" + n);
            fore[side] = arm[side].getChild("fore" + n);
            for (int i = 0; i < FEATHERS; i++) feather[side][i] = (i < 5 ? arm[side] : fore[side]).getChild("f" + n + i);
            for (int i = 0; i < COVERTS; i++) covert[side][i] = (i < 4 ? arm[side] : fore[side]).getChild("c" + n + i);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? -1 : 1;
            String n = side == 0 ? "R" : "L";
            float bx = side == 0 ? -8 : 0;
            PartDefinition arm = root.addOrReplaceChild("arm" + n, CubeListBuilder.create().texOffs(0, 16).addBox(bx, -1, -1, 8, 2, 2),
                    PartPose.offset(s * 5.2f, 5.0f, -6.0f));
            PartDefinition fore = arm.addOrReplaceChild("fore" + n, CubeListBuilder.create().texOffs(20, 16).addBox(bx, -1, -1, 8, 2, 2),
                    PartPose.offset(s * 8, 0, 0));
            for (int i = 0; i < FEATHERS; i++) {
                float x = s * (0.6f + STEP * i);
                PartDefinition parent = i < 5 ? arm : fore;
                if (i >= 5) x -= s * 8;
                parent.addOrReplaceChild("f" + n + i, CubeListBuilder.create().texOffs(LEN_U[i], 0)
                        .addBox(-1.5f, -0.5f, 0, 3, 1, LEN[i]), PartPose.offset(x, (i % 2) * 0.16f, 1.0f));
            }
            for (int i = 0; i < COVERTS; i++) {
                float x = s * (1.4f + STEP * i);
                PartDefinition parent = i < 4 ? arm : fore;
                if (i >= 4) x -= s * 8;
                parent.addOrReplaceChild("c" + n + i, CubeListBuilder.create().texOffs(110, 0)
                        .addBox(-1.5f, -0.5f, 0, 3, 1, 5), PartPose.offset(x, -0.75f - (i % 2) * 0.16f, 0.2f));
            }
        }
        return LayerDefinition.create(mesh, 128, 32);
    }

    @Override
    public void setupAnim(Horse horse, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float spread = horse instanceof Pegasus p ? p.wingSpread() : 0f;
        float flap = Mth.sin(age * 0.55f) * spread;
        float lag = Mth.sin(age * 0.55f - 0.9f) * spread;
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? -1 : 1;
            // Plegada: el ala apunta hacia atrás sobre el lomo. Abierta: se barre un poco hacia atrás y bate.
            float armYaw = Mth.lerp(spread, -s * 1.5f, -s * 0.3f);
            // Plegada, el ala queda de canto pegada al costado; abierta, sube y bate.
            float armRoll = Mth.lerp(spread, -s * 1.5f, -s * (0.25f + flap * 0.65f));
            // Plegada, el antebrazo se dobla hacia atrás sobre el brazo (y un poco más abajo para no solaparse).
            float foreYaw = Mth.lerp(spread, -s * 2.9f, -s * 0.12f);
            float foreRoll = Mth.lerp(spread, 0f, -s * (0.1f + lag * 0.5f));
            fore[side].y = Mth.lerp(spread, 1.2f, 0f);
            arm[side].yRot = armYaw;
            arm[side].zRot = armRoll;
            fore[side].yRot = foreYaw;
            fore[side].zRot = foreRoll;
            boolean folded = spread < 0.35f;
            fore[side].visible = !folded;
            for (int i = 0; i < FEATHERS; i++) {
                float open = s * (0.1f + 0.075f * i);
                float foldedFan = 0.03f * s * (i - 4.5f);
                float parentYaw = i < 5 ? armYaw : armYaw + foreYaw;
                feather[side][i].yRot = Mth.lerp(spread, -parentYaw + foldedFan, open);
                if (i < 5) {
                    // Plegadas, las plumas del brazo quedan una al lado de otra y escalonadas en altura (sin solaparse).
                    feather[side][i].x = Mth.lerp(spread, s * 0.8f, s * (0.6f + STEP * i));
                    feather[side][i].z = Mth.lerp(spread, -1.5f + i * 0.9f, 1.0f);
                    feather[side][i].y = Mth.lerp(spread, i * 0.35f, (i % 2) * 0.16f);
                }
            }
            for (int i = 0; i < COVERTS; i++) {
                float open = s * (0.08f + 0.08f * i);
                float parentYaw = i < 4 ? armYaw : armYaw + foreYaw;
                covert[side][i].yRot = Mth.lerp(spread, -parentYaw + 0.03f * s * (i - 4), open);
                if (i < 4) {
                    covert[side][i].x = Mth.lerp(spread, s * 1.2f, s * (1.4f + STEP * i));
                    covert[side][i].z = Mth.lerp(spread, -1.2f + i * 1.0f, 0.2f);
                    covert[side][i].y = Mth.lerp(spread, -1.1f - i * 0.35f, -0.75f - (i % 2) * 0.16f);
                }
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
        root.render(pose, consumer, light, overlay, color);
    }
}
