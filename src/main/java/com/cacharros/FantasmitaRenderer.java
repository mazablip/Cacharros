package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

class FantasmitaRenderer extends MobRenderer<Fantasmita, FantasmitaModel> {
    private static final ResourceLocation TEXTURE = Cacharros.id("textures/entity/fantasmita.png");

    FantasmitaRenderer(EntityRendererProvider.Context context) {
        super(context, new FantasmitaModel(context.bakeLayer(MobRenderers.FANTASMITA)), 0.2f);
        addLayer(new Details(this));
    }

    @Override
    protected RenderType getRenderType(Fantasmita mob, boolean visible, boolean translucent, boolean glowing) {
        return visible ? RenderType.entityTranslucent(TEXTURE) : super.getRenderType(mob, false, translucent, glowing);
    }

    @Override
    protected int getBlockLightLevel(Fantasmita mob, BlockPos pos) {
        return 15; // brilla suavemente en la oscuridad
    }

    @Override
    public ResourceLocation getTextureLocation(Fantasmita mob) {
        return TEXTURE;
    }

    private static final class Details extends RenderLayer<Fantasmita, FantasmitaModel> {
        Details(RenderLayerParent<Fantasmita, FantasmitaModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Fantasmita mob, float swing,
                           float amount, float partial, float age, float headYaw, float headPitch) {
            if (mob.isInvisible()) return;
            getParentModel().renderDetails(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                    0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }
}
