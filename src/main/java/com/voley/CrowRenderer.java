package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el cuervo y lo inclina en las curvas, al subir y al bajar. */
public class CrowRenderer extends MobRenderer<Crow, CrowModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("crow"), "main");
    private static final ResourceLocation TEXTURE = Voley.id("textures/entity/crow.png");
    private static final float SCALE = 0.75f;
    private static final float CENTER = 0.26f;

    public CrowRenderer(EntityRendererProvider.Context context) {
        super(context, new CrowModel(context.bakeLayer(LAYER)), 0.2f);
        ItemRenderer items = context.getItemRenderer();
        // En el pico: la semilla que está comiendo o, si no, lo brillante que lleve.
        addLayer(new RenderLayer<Crow, CrowModel>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, Crow crow, float limbSwing,
                    float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                ItemStack seed = crow.getMainHandItem().isEmpty() ? crow.loot() : crow.getMainHandItem();
                if (seed.isEmpty()) return;
                pose.pushPose();
                getParentModel().toBeak(pose);
                // Tumbado y cruzado en el pico, algo ladeado para que se vea también de perfil.
                float size = crow.getMainHandItem().isEmpty() ? 0.5f : 0.4f;
                pose.mulPose(Axis.ZP.rotationDegrees(25));
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(size, size, size);
                // La vista de objeto en el suelo lo sube 2/16: se deshace para que quede justo en el pico.
                pose.translate(0f, -2f / 16f, 0f);
                items.renderStatic(seed, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        crow.level(), crow.getId());
                pose.popPose();
            }
        });
    }

    private static final ResourceLocation WHITE = Voley.id("textures/entity/crow_white.png");

    @Override
    public Vec3 getRenderOffset(Crow crow, float partialTick) {
        // Posado en un jugador se dibuja donde esté él en este fotograma, sin ir un tick por detrás.
        if (crow.perched() && crow.level().getEntity(crow.perchedOn()) instanceof Player host) {
            return crow.perchPoint(host, partialTick).subtract(crow.getPosition(partialTick));
        }
        return super.getRenderOffset(crow, partialTick);
    }

    @Override
    public boolean shouldRender(Crow crow, Frustum frustum, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        // En primera persona los propios no tapan la vista.
        if (crow.perched() && mc.player != null && crow.perchedOn() == mc.player.getId() && mc.getCameraEntity() == mc.player
                && mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        return super.shouldRender(crow, frustum, x, y, z);
    }

    @Override
    protected float getShadowRadius(Crow crow) {
        return crow.perched() ? 0f : super.getShadowRadius(crow);
    }

    @Override
    public ResourceLocation getTextureLocation(Crow crow) {
        return crow.isWhite() ? WHITE : TEXTURE;
    }

    @Override
    protected void scale(Crow crow, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected void setupRotations(Crow crow, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(crow, pose, bob, yBodyRot, partialTick, scale);
        if (!crow.airborne()) return;
        pose.translate(0f, CENTER, 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-crow.bank(partialTick)));
        pose.mulPose(Axis.XP.rotationDegrees(crow.climb(partialTick)));
        pose.translate(0f, -CENTER, 0f);
    }
}
