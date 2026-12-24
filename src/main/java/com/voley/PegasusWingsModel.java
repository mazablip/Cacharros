package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
    private static final int STRETCH_EVERY = 140;
    private static final int STRETCH_TICKS = 36;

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
                if (style != WingStyle.FEATHERS) {
                    sheetColumn(parent, style, i, "f" + n + i, "g" + n + i, side == 0,
                            PartPose.offset(x, (i % 2) * style.stagger, 1.0f));
                    continue;
                }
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

    /**
     * Columna de las alas dibujadas como lámina (todas menos las de plumas): cada una tiene su celda de 32x16
     * en la textura (ver tools/wings_thin.py). La caja mide 3 texeles y se estrecha hasta el ancho de la columna;
     * el ala derecha va en espejo para que el dibujo sea simétrico.
     */
    private static void sheetColumn(PartDefinition parent, WingStyle style, int i, String name, String hindName,
            boolean mirror, PartPose pose) {
        CubeDeformation narrow = new CubeDeformation((style.width - 3) / 2, 0, 0);
        PartDefinition col = parent.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                .texOffs((i % 4) * 32, (i / 4) * 16)
                .addBox(-1.5f, -style.thick / 2, style.z0[i], 3, style.thick, style.len[i], narrow), pose);
        if (style.len2[i] > 0) {
            col.addOrReplaceChild(hindName, CubeListBuilder.create().mirror(mirror)
                    .texOffs((i % 4) * 32, 32 + (i / 4) * 16)
                    .addBox(-1.5f, style.y2 - style.thick / 2, style.z02[i], 3, style.thick, style.len2[i], narrow),
                    PartPose.ZERO);
        }
    }

    /**
     * Dos posturas: en reposo (suelo) el ala va medio levantada hacia atrás, con las plumas rectas, sin tocar el
     * cuerpo (igual con o sin jinete); en vuelo se abre del todo y bate. Entre medias se interpola.
     */
    @Override
    public void setupAnim(Horse horse, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float spread = horse instanceof Pegasus p ? p.wingSpread() : Pegasus.REST_SPREAD;
        float rush = horse instanceof Pegasus p ? p.boost(age - horse.tickCount) : 0f;
        float open = Mth.clamp((spread - Pegasus.REST_SPREAD) / (1f - Pegasus.REST_SPREAD), 0f, 1f);
        float amp = Mth.clamp((open - 0.1f) / 0.9f, 0f, 1f);
        float flap = Mth.sin(age * 0.55f) * amp * (1f - rush * 0.7f);
        float lag = Mth.sin(age * 0.55f - 0.9f) * amp * (1f - rush * 0.7f);
        WingStyle st = style;
        // En reposo no se quedan quietas: respiran despacio y cada pocos segundos se estiran y dan un par de aleteos.
        float breath = Mth.sin(age * 0.07f);
        float t = (age + horse.getId() * 37) % STRETCH_EVERY;
        float stretch = t < STRETCH_TICKS ? Mth.sin(Mth.PI * t / STRETCH_TICKS) : 0f;
        float restYaw = 1.14f + breath * 0.03f - stretch * 0.55f;
        float restRoll = 1.03f + breath * 0.04f + stretch * (0.2f + 0.16f * Mth.sin(t * 0.9f));
        float restFold = 0.4f * (1f - stretch) - breath * 0.03f;
        for (int side = 0; side < 2; side++) {
            float s = side == 0 ? -1 : 1;
            // Abierta: barrida un poco hacia atrás; en el acelerón, mucho más (en flecha).
            float armYaw = Mth.lerp(open, -s * restYaw, -s * (0.3f + rush * 0.5f));
            float armRoll = Mth.lerp(open, -s * restRoll, -s * (0.25f + flap * 0.65f));
            float foreYaw = Mth.lerp(open, -s * restFold, -s * (0.12f + rush * 0.35f));
            float foreRoll = Mth.lerp(open, 0f, -s * (0.1f + lag * 0.5f));
            arm[side].x = s * Mth.lerp(open, 6.4f, 5.2f);
            arm[side].y = Mth.lerp(open, 6f, 5f);
            arm[side].z = Mth.lerp(open, -7f, -6f);
            arm[side].yRot = armYaw;
            arm[side].zRot = armRoll;
            fore[side].yRot = foreYaw;
            fore[side].zRot = foreRoll;
            for (int i = 0; i < st.count; i++) {
                float parentYaw = i < st.split ? armYaw : armYaw + foreYaw;
                // En reposo cada columna apunta recta hacia atrás y va en su propio nivel de altura.
                feather[side][i].yRot = Mth.lerp(open, -parentYaw + 0.02f * s * i, s * (st.openBase + st.openStep * i));
                feather[side][i].y = Mth.lerp(open, i * 0.35f, (i % 2) * st.stagger);
            }
            if (!st.coverts) continue;
            for (int i = 0; i < COVERTS; i++) {
                float parentYaw = i < 4 ? armYaw : armYaw + foreYaw;
                covert[side][i].yRot = Mth.lerp(open, -parentYaw + 0.02f * s * i, s * (0.08f + 0.08f * i));
                covert[side][i].y = Mth.lerp(open, i * 0.35f - 0.75f, -0.75f - (i % 2) * 0.16f);
            }
        }
    }

    /** Raíz del modelo (las pruebas la recorren para comprobar que las alas no atraviesan el cuerpo). */
    public ModelPart root() {
        return root;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
        root.render(pose, consumer, light, overlay, color);
    }
}
