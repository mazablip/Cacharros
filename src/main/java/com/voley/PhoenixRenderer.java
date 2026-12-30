package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Dibuja el ave fénix, que brilla con luz propia mientras no sea ceniza. */
public class PhoenixRenderer extends FlyingBirdRenderer<Phoenix, PhoenixModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("phoenix"), "main");
    /** Por aspecto: el de siempre, fuego azul y alma condenada. */
    private static final ResourceLocation[] TEXTURES = textures("");
    private static final ResourceLocation[] GLOWS = textures("_glow");
    private static final float SCALE = 1.1f;

    private static ResourceLocation[] textures(String suffix) {
        return new ResourceLocation[] {Voley.id("textures/entity/phoenix" + suffix + ".png"),
                Voley.id("textures/entity/phoenix_fire" + suffix + ".png"), Voley.id("textures/entity/phoenix_soul" + suffix + ".png"),
                Voley.id("textures/entity/phoenix_frost" + suffix + ".png"), Voley.id("textures/entity/phoenix_void" + suffix + ".png")};
    }

    public PhoenixRenderer(EntityRendererProvider.Context context) {
        super(context, new PhoenixModel(context.bakeLayer(LAYER)), 1.5f);
        addLayer(new Glow(this));
        addLayer(new Mouth(this));
    }

    @Override
    protected void scale(Phoenix phoenix, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** Las cenizas son un montoncito: su sombra también. */
    @Override
    protected float getShadowRadius(Phoenix phoenix) {
        return phoenix.inAshes() ? 0.5f : super.getShadowRadius(phoenix);
    }

    @Override
    public ResourceLocation getTextureLocation(Phoenix phoenix) {
        return TEXTURES[phoenix.skin()];
    }

    @Override
    protected int getBlockLightLevel(Phoenix phoenix, BlockPos pos) {
        return phoenix.inAshes() ? super.getBlockLightLevel(phoenix, pos) : 15;
    }

    @Override
    protected void setupRotations(Phoenix phoenix, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(phoenix, pose, bob, yBodyRot, partialTick, scale);
        float bank = phoenix.bank(partialTick);
        float climb = phoenix.climb(partialTick);
        if (Math.abs(bank) < 0.1f && Math.abs(climb) < 0.1f) return;
        pose.translate(0f, phoenix.pivot(), 0f);
        pose.mulPose(Axis.ZP.rotationDegrees(-bank));
        pose.mulPose(Axis.XP.rotationDegrees(climb));
        pose.translate(0f, -phoenix.pivot(), 0f);
    }

    /** No dibuja nada: apunta dónde ha quedado el pico, para que de ahí salga la llamarada. */
    private static final class Mouth extends RenderLayer<Phoenix, PhoenixModel> {
        Mouth(RenderLayerParent<Phoenix, PhoenixModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Phoenix phoenix, float limbSwing,
                float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            org.joml.Vector3f tip = getParentModel().mouth(pose);
            var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            net.minecraft.world.phys.Vec3 offset = new net.minecraft.world.phys.Vec3(tip.x, tip.y, tip.z)
                    .add(camera).subtract(phoenix.getPosition(partialTick));
            // Dibujado en una pantalla las coordenadas no son del mundo: se descarta.
            if (offset.lengthSqr() > 64) return;
            phoenix.mouthOffset = offset;
            phoenix.mouthSeen = phoenix.tickCount;
        }
    }

    /** Ojos, ojos de la cola y filos encendidos, que brillan en la oscuridad. */
    private static final class Glow extends RenderLayer<Phoenix, PhoenixModel> {
        Glow(RenderLayerParent<Phoenix, PhoenixModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Phoenix phoenix, float limbSwing,
                float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
            if (phoenix.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOWS[phoenix.skin()])), 0xF00000, OverlayTexture.NO_OVERLAY, -1);
        }
    }
}
