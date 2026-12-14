package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/** Cuerpo translúcido y teñible; la cara y la vela se dibujan aparte, opacas. */
public class FantasmitaModel extends HierarchicalModel<Fantasmita> {
    private final ModelPart root;
    private final ModelPart ghost;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart[] tail = new ModelPart[3];
    private final ModelPart[] drops = new ModelPart[4];
    private final ModelPart eyesOpen;
    private final ModelPart eyesHappy;
    private final ModelPart eyesShy;
    private final ModelPart candle;
    private final ModelPart[] bodyParts;
    private int tint = -1;
    private int face;
    private boolean holding;

    public FantasmitaModel(ModelPart root) {
        this.root = root;
        ghost = root.getChild("ghost");
        leftArm = ghost.getChild("left_arm");
        rightArm = ghost.getChild("right_arm");
        ModelPart last = ghost;
        for (int i = 0; i < 3; i++) last = tail[i] = last.getChild("tail" + i);
        for (int i = 0; i < 4; i++) drops[i] = ghost.getChild("drop" + i);
        eyesOpen = ghost.getChild("eyes_open");
        eyesHappy = ghost.getChild("eyes_happy");
        eyesShy = ghost.getChild("eyes_shy");
        candle = ghost.getChild("candle");
        bodyParts = new ModelPart[] {ghost, leftArm, rightArm, tail[0], tail[1], tail[2],
                drops[0], drops[1], drops[2], drops[3]};
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition ghost = mesh.getRoot().addOrReplaceChild("ghost", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4, -4, -4, 8, 8, 8)    // cabeza-cuerpo
                        .texOffs(32, 0).addBox(-3, -5, -3, 6, 1, 6),  // coronilla redondeada
                PartPose.offset(0, 16, 0));
        ghost.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 16).addBox(0, -1, -1, 2, 4, 2),
                PartPose.offset(4, 0, -1));
        ghost.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 16).addBox(-2, -1, -1, 2, 4, 2),
                PartPose.offset(-4, 0, -1));
        float[][] corners = {{-2.8f, -2.8f}, {2.8f, -2.8f}, {-2.8f, 2.8f}, {2.8f, 2.8f}};
        for (int i = 0; i < 4; i++) {
            ghost.addOrReplaceChild("drop" + i, CubeListBuilder.create().texOffs(8, 16).addBox(-1, 0, -1, 2, 2, 2),
                    PartPose.offset(corners[i][0], 4, corners[i][1]));
        }
        PartDefinition t0 = ghost.addOrReplaceChild("tail0",
                CubeListBuilder.create().texOffs(16, 16).addBox(-2.5f, 0, -2.5f, 5, 2, 5), PartPose.offset(0, 4, 0.5f));
        PartDefinition t1 = t0.addOrReplaceChild("tail1",
                CubeListBuilder.create().texOffs(36, 16).addBox(-1.5f, 0, -1.5f, 3, 2, 3), PartPose.offset(0, 2, 1));
        t1.addOrReplaceChild("tail2",
                CubeListBuilder.create().texOffs(48, 16).addBox(-1, 0, -1, 2, 2, 2), PartPose.offset(0, 2, 1));
        ghost.addOrReplaceChild("eyes_open",
                CubeListBuilder.create().texOffs(0, 24).addBox(-4, -4, -4.05f, 8, 8, 0), PartPose.ZERO);
        ghost.addOrReplaceChild("eyes_happy",
                CubeListBuilder.create().texOffs(16, 24).addBox(-4, -4, -4.05f, 8, 8, 0), PartPose.ZERO);
        ghost.addOrReplaceChild("eyes_shy",
                CubeListBuilder.create().texOffs(32, 24).addBox(-4, -4, -4.05f, 8, 8, 0), PartPose.ZERO);
        ghost.addOrReplaceChild("candle", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-1, 0, -1, 2, 4, 2)
                        .texOffs(8, 32).addBox(-0.5f, -2, -0.5f, 1, 2, 1),
                PartPose.offset(0, 0.5f, -5.5f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Fantasmita mob, float swing, float amount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = age - mob.tickCount;
        float happy = mob.happy(partial);
        float shy = mob.shy(partial);
        boolean sitting = mob.isInSittingPose();
        float offset = mob.getId() * 1.7f;
        float move = Math.min(1, amount * 1.5f);

        DyeColor dye = mob.color();
        tint = dye == null ? 0xFFEAF6FF : FastColor.ARGB32.lerp(0.25f, dye.getTextureDiffuseColor(), -1) | 0xFF000000;
        holding = mob.isTame();

        // Flota, se inclina al avanzar y se estira como una gelatina.
        ghost.y += Mth.sin(age * 0.09f + offset) * (sitting ? 0.4f : 1.3f) + (sitting ? 2.5f : 0);
        ghost.xRot = move * 0.35f + headPitch * Mth.DEG_TO_RAD * 0.4f;
        ghost.yRot = headYaw * Mth.DEG_TO_RAD * 0.5f;
        ghost.zRot = Mth.sin(age * 0.06f + offset) * 0.08f;
        float squash = Mth.sin(age * 0.18f + offset) * 0.035f;
        ghost.xScale = ghost.zScale = 1 + squash;
        ghost.yScale = 1 - squash;

        leftArm.zRot = -0.5f - Mth.sin(age * 0.15f) * 0.2f;
        rightArm.zRot = -leftArm.zRot;
        leftArm.xRot = rightArm.xRot = move * 0.8f;
        if (holding) { // sujeta la vela por delante
            leftArm.xRot = rightArm.xRot = -1.25f;
            leftArm.zRot = 0.45f;
            rightArm.zRot = -0.45f;
        }
        if (shy > 0.01f) { // manitas a la cara
            leftArm.xRot = Mth.lerp(shy, leftArm.xRot, -2.3f);
            rightArm.xRot = Mth.lerp(shy, rightArm.xRot, -2.3f);
            leftArm.zRot = Mth.lerp(shy, leftArm.zRot, 0.75f);
            rightArm.zRot = Mth.lerp(shy, rightArm.zRot, -0.75f);
            ghost.x += Mth.sin(age * 2.2f) * 0.25f * shy;
        }
        if (happy > 0) { // voltereta de alegría
            ghost.yRot += happy * Mth.TWO_PI;
            ghost.y -= Mth.sin(happy * Mth.PI) * 4;
            if (!holding) {
                leftArm.zRot = -2.3f;
                rightArm.zRot = 2.3f;
            }
        }

        for (int i = 0; i < 3; i++) {
            tail[i].zRot = Mth.sin(age * 0.2f - i * 1.1f + offset) * 0.25f;
            tail[i].xRot = move * 0.5f + Mth.cos(age * 0.16f - i) * 0.12f + (sitting ? 0.5f : 0.12f);
        }
        for (int i = 0; i < 4; i++) {
            drops[i].y += Mth.sin(age * 0.22f + i * 1.7f + offset) * 0.55f;
        }

        boolean blink = (age + offset * 20) % 75 < 4;
        boolean sleepy = sitting && !mob.level().isDay();
        face = shy > 0.5f ? 2 : happy > 0 || blink || sleepy ? 1 : 0;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, int color) {
        eyesOpen.visible = eyesHappy.visible = eyesShy.visible = candle.visible = false;
        super.renderToBuffer(pose, vertices, light, overlay, FastColor.ARGB32.multiply(color, tint));
    }

    /** Segunda pasada: solo la cara y la vela, con sus colores originales. */
    void renderDetails(PoseStack pose, VertexConsumer vertices, int light, int overlay) {
        for (ModelPart part : bodyParts) part.skipDraw = true;
        eyesOpen.visible = face == 0;
        eyesHappy.visible = face == 1;
        eyesShy.visible = face == 2;
        candle.visible = holding;
        root.render(pose, vertices, light, overlay);
        for (ModelPart part : bodyParts) part.skipDraw = false;
    }
}
