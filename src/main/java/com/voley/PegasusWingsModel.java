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
    private static final int COVERTS = 9;
    private static final float STEP = 1.65f;

    private final WingStyle style;
    private final ModelPart root;
    private final ModelPart[] arm = new ModelPart[2];
    private final ModelPart[] fore = new ModelPart[2];
    private final ModelPart[][] feather;
    private final ModelPart[][] hind;
    private final ModelPart[][] covert = new ModelPart[2][COVERTS];

    public PegasusWingsModel(ModelPart root, WingStyle style) {
        super(net.minecraft.client.renderer.RenderType::entityCutoutNoCull);
        this.root = root;
        this.style = style;
        feather = new ModelPart[2][style.count];
        hind = new ModelPart[2][style.count];
        for (int side = 0; side < 2; side++) {
            String n = side == 0 ? "R" : "L";
            arm[side] = root.getChild("arm" + n);
            fore[side] = arm[side].getChild("fore" + n);
            for (int i = 0; i < style.count; i++) {
                feather[side][i] = (i < style.split ? arm[side] : fore[side]).getChild("f" + n + i);
                if (style.len2[i] > 0) hind[side][i] = feather[side][i].getChild("g" + n + i);
            }
            if (style.coverts) {
                for (int i = 0; i < COVERTS; i++) covert[side][i] = (i < 4 ? arm[side] : fore[side]).getChild("c" + n + i);
            }
        }
    }

    public static LayerDefinition createLayer(WingStyle style) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        float bt = style.boneThick;
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? -1 : 1;
            String n = side == 0 ? "R" : "L";
            float bx = side == 0 ? -8 : 0;
            CubeListBuilder armCubes = CubeListBuilder.create();
            CubeListBuilder foreCubes = CubeListBuilder.create();
            if (style.hasBone()) {
                armCubes.texOffs(style.boneU, style.boneV).addBox(bx, -bt / 2, -bt / 2, 8, bt, bt);
                foreCubes.texOffs(style.foreU, style.foreV).addBox(bx, -bt / 2, -bt / 2, 8, bt, bt);
            }
            PartDefinition arm = root.addOrReplaceChild("arm" + n, armCubes, PartPose.offset(s * 5.2f, 5.0f, -6.0f));
            PartDefinition fore = arm.addOrReplaceChild("fore" + n, foreCubes, PartPose.offset(s * 8, 0, 0));
            for (int i = 0; i < style.count; i++) {
                boolean onArm = i < style.split;
                float x = s * (style.x0 + style.step * i);
                if (!onArm) x -= s * 8;
                PartDefinition parent = onArm ? arm : fore;
                PartDefinition col = parent.addOrReplaceChild("f" + n + i, CubeListBuilder.create().texOffs(style.u[i], 0)
                        .addBox(-style.width / 2, -style.thick / 2, style.z0[i], style.width, style.thick, style.len[i]),
                        PartPose.offset(x, (i % 2) * style.stagger, 1.0f));
                if (style.len2[i] > 0) {
                    col.addOrReplaceChild("g" + n + i, CubeListBuilder.create().texOffs(0, 32)
                            .addBox(-style.width / 2, style.y2 - style.thick / 2, style.z02[i], style.width, style.thick, style.len2[i]),
                            PartPose.ZERO);
                }
            }
            if (style.coverts) {
                for (int i = 0; i < COVERTS; i++) {
                    float x = s * (1.4f + STEP * i);
                    PartDefinition parent = i < 4 ? arm : fore;
                    if (i >= 4) x -= s * 8;
                    parent.addOrReplaceChild("c" + n + i, CubeListBuilder.create().texOffs(110, 0)
                            .addBox(-1.5f, -0.5f, 0, 3, 1, 5), PartPose.offset(x, -0.75f - (i % 2) * 0.16f, 0.2f));
                }
            }
        }
        return LayerDefinition.create(mesh, 128, style.texH);
    }

    @Override
    public void setupAnim(Horse horse, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float spread = horse instanceof Pegasus p ? p.wingSpread() : 0f;
        // En reposo y al caer apenas baten; el aleteo completo es solo en vuelo.
        float amp = Mth.clamp((spread - 0.55f) / 0.45f, 0f, 1f);
        float flap = Mth.sin(age * 0.55f) * amp;
        float lag = Mth.sin(age * 0.55f - 0.9f) * amp;
        WingStyle st = style;
        boolean folded = spread < 0.35f;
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
            fore[side].visible = !folded;
            for (int i = 0; i < st.count; i++) {
                float open = s * (st.openBase + st.openStep * i);
                float foldedFan = st.foldFan * s * (i - (st.count - 1) / 2f);
                float parentYaw = i < st.split ? armYaw : armYaw + foreYaw;
                feather[side][i].yRot = Mth.lerp(spread, -parentYaw + foldedFan, open);
                if (hind[side][i] != null) hind[side][i].visible = !folded;
                if (i < st.split) {
                    // Plegadas, las columnas del brazo se apilan en niveles distintos (sin compartir plano).
                    feather[side][i].x = Mth.lerp(spread, s * 0.8f, s * (st.x0 + st.step * i));
                    feather[side][i].z = Mth.lerp(spread, -1.5f + i * 0.9f, 1.0f);
                    feather[side][i].y = Mth.lerp(spread, i * st.stack, (i % 2) * st.stagger);
                }
            }
            if (!st.coverts) continue;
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
