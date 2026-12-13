package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HookRenderer extends EntityRenderer<HookEntity> {
    private static final int SEGMENTS = 24;
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Cacharros.id("gancho"), "main");
    private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/gancho.png");
    private final ModelPart model;

    public HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = context.bakeLayer(LAYER);
    }

    @Override
    public boolean shouldRender(HookEntity hook, Frustum frustum, double x, double y, double z) {
        return true; // la cuerda se ve aunque la punta quede fuera de pantalla
    }

    @Override
    public void render(HookEntity hook, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (hook.level().getEntity(hook.getOwnerId()) instanceof Player player) {
            Vec3 delta = handPosition(player, partialTick).subtract(hook.getPosition(partialTick));

            // La punta queda pegada al bloque, donde no hay luz: se mide un poco hacia fuera.
            light = LevelRenderer.getLightColor(hook.level(),
                    BlockPos.containing(hook.position().add(delta.normalize().scale(0.6))));

            // La punta mira en la dirección en la que salió disparada; gira mientras vuela.
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-delta.x, -delta.z)));
            pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(-delta.y, delta.horizontalDistance())));
            if (!hook.isAttached()) pose.mulPose(Axis.ZP.rotationDegrees((hook.tickCount + partialTick) * 45));
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                    OverlayTexture.NO_OVERLAY);
            pose.popPose();

            Vec3 side = delta.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1.0E-6 ? new Vec3(0.03, 0, 0) : side.normalize().scale(0.03);
            // Floja mientras vuela, tensa al engancharse.
            double sag = hook.isAttached() ? 0 : Math.min(0.6, delta.length() * 0.04);
            VertexConsumer vertices = buffers.getBuffer(RenderType.leash());
            Matrix4f matrix = pose.last().pose();
            for (int i = 0; i <= SEGMENTS; i++) rope(vertices, matrix, delta, side, sag, i, light);
            for (int i = SEGMENTS; i >= 0; i--) rope(vertices, matrix, delta, new Vec3(0, 0.03, 0), sag, i, light);
        }
        super.render(hook, yaw, partialTick, pose, buffers, light);
    }

    private static void rope(VertexConsumer vertices, Matrix4f matrix, Vec3 delta, Vec3 width,
                             double sag, int i, int light) {
        double t = i / (double) SEGMENTS;
        Vec3 p = delta.scale(t).add(0, -Math.sin(Math.PI * t) * sag, 0);
        float shade = i % 2 == 0 ? 1f : 0.7f;
        for (int s = -1; s <= 1; s += 2) {
            vertices.addVertex(matrix, (float) (p.x + width.x * s), (float) (p.y + width.y * s),
                            (float) (p.z + width.z * s))
                    .setColor(0.66f * shade, 0.5f * shade, 0.3f * shade, 1f)
                    .setLight(light);
        }
    }

    private static Vec3 handPosition(Player player, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || !mc.options.getCameraType().isFirstPerson()) {
            return player.getRopeHoldPosition(partialTick);
        }
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!player.getItemInHand(InteractionHand.MAIN_HAND).is(Cacharros.GANCHO)) side = -side;
        Vec3 look = player.getViewVector(partialTick);
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        return player.getEyePosition(partialTick)
                .add(look.scale(0.6)).add(right.scale(0.35 * side)).add(0, -0.25, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(HookEntity hook) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
