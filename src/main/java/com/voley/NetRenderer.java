package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

public class NetRenderer extends EntityRenderer<NetEntity> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[16];

    static {
        for (DyeColor color : DyeColor.values()) {
            TEXTURES[color.getId()] = Voley.id("textures/entity/net_" + color.getName() + ".png");
        }
    }

    public NetRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(NetEntity net) {
        return TEXTURES[net.color().getId()];
    }

    @Override
    public void render(NetEntity net, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(net)));
        PoseStack.Pose last = pose.last();
        float half = net.half();
        boolean alongX = net.alongX();
        int segments = Math.max(1, (int) Math.ceil(half * 2));
        float step = half * 2 / segments;
        float time = (net.tickCount + partial) * 0.07f;
        float top = 1.0f;
        float bottom = 0.06f;
        for (int i = 0; i < segments; i++) {
            float s0 = -half + i * step;
            float s1 = s0 + step;
            // La parte baja se mece con un poco de viento.
            float sway0 = Mth.sin(time + s0 * 1.1f) * 0.018f;
            float sway1 = Mth.sin(time + s1 * 1.1f) * 0.018f;
            float nx = alongX ? 0 : 1;
            float nz = alongX ? 1 : 0;
            vertex(consumer, last, alongX, s0, top, 0, 0, 0, light, nx, nz);
            vertex(consumer, last, alongX, s0, bottom, sway0, 0, 1, light, nx, nz);
            vertex(consumer, last, alongX, s1, bottom, sway1, step, 1, light, nx, nz);
            vertex(consumer, last, alongX, s1, top, 0, step, 0, light, nx, nz);
        }
        super.render(net, yaw, partial, pose, buffers, light);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, boolean alongX, float along, float y,
                               float perpendicular, float u, float v, int light, float nx, float nz) {
        float x = alongX ? along : perpendicular;
        float z = alongX ? perpendicular : along;
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, 0, nz);
    }
}
