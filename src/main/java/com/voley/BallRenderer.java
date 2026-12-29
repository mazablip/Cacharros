package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/** Pelota "de bloque": tres cajas cruzadas que dan un cubo de esquinas recortadas. */
public class BallRenderer extends EntityRenderer<BallEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("ball"), "main");
    private static final ResourceLocation[] TEXTURES = {
            Voley.id("textures/entity/ball_classic.png"),
            Voley.id("textures/entity/ball_tournament.png"),
            Voley.id("textures/entity/ball_beach.png"),
            Voley.id("textures/entity/ball_portal.png"),
            Voley.id("textures/entity/ball_sculk.png")};
    /** Diseños que brillan: textura de luz A y B que laten una contra otra. */
    private static final ResourceLocation[][] GLOW = {
            {Voley.id("textures/entity/ball_portal_glow_a.png"), Voley.id("textures/entity/ball_portal_glow_b.png")},
            {Voley.id("textures/entity/ball_sculk_glow_a.png"), Voley.id("textures/entity/ball_sculk_glow_b.png")}};

    private static final ResourceLocation[] PECULIAR = new ResourceLocation[16];

    static {
        for (DyeColor dye : DyeColor.values()) PECULIAR[dye.getId()] = Voley.id("textures/entity/ball_peculiar_" + dye.getName() + ".png");
    }

    private final ModelPart root;
    private final SkullModel head;

    public BallRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(LAYER);
        head = new SkullModel(context.bakeLayer(ModelLayers.PLAYER_HEAD));
        shadowRadius = 0.15f;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("a", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -3, -3, 8, 6, 6), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("b", CubeListBuilder.create().texOffs(28, 0).addBox(-3, -4, -3, 6, 8, 6), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 14).addBox(-3, -3, -4, 6, 6, 8), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ResourceLocation getTextureLocation(BallEntity ball) {
        if (ball.isCustom() && BallPatterns.isPeculiar(ball.pattern())) return PECULIAR[ball.pattern() - BallPatterns.PECULIAR_BASE];
        if (ball.isCustom()) return BallTextures.get(ball.pattern(), ball.stripe(0), ball.stripe(1), ball.stripe(2));
        return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, ball.design()))];
    }

    @Override
    protected int getBlockLightLevel(BallEntity ball, net.minecraft.core.BlockPos pos) {
        return ball.fire() > 0 ? 15 : super.getBlockLightLevel(ball, pos);
    }

    private static boolean isPortal(BallEntity ball) {
        return !ball.isCustom() && ball.design() == 3;
    }

    /** Las tres cajas de la pelota, solo con posición: es el formato del render del portal del End. */
    private static void portal(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vc) {
        org.joml.Matrix4f m = pose.last().pose();
        box(vc, m, -4, -3, -3, 4, 3, 3);
        box(vc, m, -3, -4, -3, 3, 4, 3);
        box(vc, m, -3, -3, -4, 3, 3, 4);
    }

    private static void box(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1) {
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        quad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
        quad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
    }

    /** Cada cara se emite con las dos orientaciones: se ve igual desde fuera aunque el render recorte caras traseras. */
    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float ax, float ay, float az, float bx, float by,
            float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vc.addVertex(m, ax, ay, az);
        vc.addVertex(m, bx, by, bz);
        vc.addVertex(m, cx, cy, cz);
        vc.addVertex(m, dx, dy, dz);
        vc.addVertex(m, dx, dy, dz);
        vc.addVertex(m, cx, cy, cz);
        vc.addVertex(m, bx, by, bz);
        vc.addVertex(m, ax, ay, az);
    }

    @Override
    public void render(BallEntity ball, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float diameter = ball.diameter();
        float k = diameter / 0.4f;
        shadowRadius = 0.15f * k;
        pose.translate(0, diameter / 2, 0);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, ball.spinXo, ball.spinX)));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, ball.spinZo, ball.spinZ)));
        float[] shape = BallPatterns.scale(ball.pattern());
        pose.scale(-0.8f * k * shape[0], -0.8f * k * shape[1], 0.8f * k * shape[2]);
        ResolvableProfile profile = ball.head();
        if (profile != null) {
            // La caja de una cabeza cuelga de su base: se baja media para que gire por el centro.
            pose.translate(0, 0.25, 0);
            head.setupAnim(0, 0, 0);
            head.renderToBuffer(pose, buffers.getBuffer(SkullBlockRenderer.getRenderType(SkullBlock.Types.PLAYER, profile)),
                    light, OverlayTexture.NO_OVERLAY, -1);
        } else if (isPortal(ball)) {
            // Textura real del portal del End: el fondo se desplaza con el punto de vista, como en el bloque.
            portal(pose, buffers.getBuffer(RenderType.endPortal()));
        } else {
            root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(ball))), light, OverlayTexture.NO_OVERLAY);
        }
        if (profile == null && !ball.isCustom() && ball.design() == 4) {
            // Luz que parpadea como los puntos del sculk: dos capas que se alternan.
            ResourceLocation[] glow = GLOW[ball.design() - 3];
            float t = (ball.level().getGameTime() + partial) * 0.13f + ball.getId() * 1.7f;
            float a = 0.5f + 0.5f * Mth.sin(t);
            float b = 0.5f + 0.5f * Mth.sin(t + 2.4f);
            root.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(glow[0])), light, OverlayTexture.NO_OVERLAY,
                    ((int) (255 * (0.15f + 0.85f * a)) << 24) | 0xFFFFFF);
            root.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(glow[1])), light, OverlayTexture.NO_OVERLAY,
                    ((int) (255 * (0.15f + 0.85f * b)) << 24) | 0xFFFFFF);
        }
        pose.popPose();
        super.render(ball, yaw, partial, pose, buffers, light);
    }
}
