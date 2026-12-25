package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
                if (crow.getMainHandItem().isEmpty()) {
                    // Lo brillante cuelga de lado, para que se vea qué es.
                    pose.translate(0f, 1.2f / 16f, 0f);
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                    pose.mulPose(Axis.ZP.rotationDegrees(180));
                    pose.scale(0.55f, 0.55f, 0.55f);
                } else {
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    pose.scale(0.4f, 0.4f, 0.4f);
                }
                items.renderStatic(seed, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                        crow.level(), crow.getId());
                pose.popPose();
            }
        });
    }

    private static final ResourceLocation WHITE = Voley.id("textures/entity/crow_white.png");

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
