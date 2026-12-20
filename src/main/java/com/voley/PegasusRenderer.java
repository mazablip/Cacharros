package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Pegaso: cuerpo teñido por sus genes, más capas de armadura y silla. */
public class PegasusRenderer extends MobRenderer<Pegasus, PegasusModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(Voley.id("pegasus"), "main");
    public static final ModelLayerLocation ARMOR_LAYER = new ModelLayerLocation(Voley.id("pegasus"), "armor");
    public static final ModelLayerLocation SADDLE_LAYER = new ModelLayerLocation(Voley.id("pegasus"), "saddle");
    private static final ResourceLocation SADDLE = Voley.id("textures/entity/pegasus_saddle.png");

    public PegasusRenderer(EntityRendererProvider.Context context) {
        super(context, new PegasusModel(context.bakeLayer(LAYER)), 0.8f);
        addLayer(new Gear(this, new PegasusModel(context.bakeLayer(ARMOR_LAYER)), true));
        addLayer(new Gear(this, new PegasusModel(context.bakeLayer(SADDLE_LAYER)), false));
    }

    @Override
    public ResourceLocation getTextureLocation(Pegasus pegasus) {
        return PegasusTextures.get(pegasus.color(PegasusGenes.COAT), pegasus.color(PegasusGenes.MANE),
                pegasus.color(PegasusGenes.WINGS), pegasus.color(PegasusGenes.SOCKS));
    }

    @Override
    protected void scale(Pegasus pegasus, PoseStack pose, float partialTick) {
        float s = pegasus.isBaby() ? 0.6f : 1.0f;
        pose.scale(s, s, s);
        shadowRadius = 0.8f * s;
    }

    private static ResourceLocation armorTexture(ItemStack stack) {
        String name;
        if (stack.is(Items.LEATHER_HORSE_ARMOR)) name = "leather";
        else if (stack.is(Items.IRON_HORSE_ARMOR)) name = "iron";
        else if (stack.is(Items.GOLDEN_HORSE_ARMOR)) name = "gold";
        else if (stack.is(Items.DIAMOND_HORSE_ARMOR)) name = "diamond";
        else return null;
        return Voley.id("textures/entity/pegasus_armor_" + name + ".png");
    }

    /** Capa que repite el modelo (algo inflado) con la textura de la armadura o la silla. */
    private static final class Gear extends RenderLayer<Pegasus, PegasusModel> {
        private final PegasusModel model;
        private final boolean armor;

        Gear(RenderLayerParent<Pegasus, PegasusModel> parent, PegasusModel model, boolean armor) {
            super(parent);
            this.model = model;
            this.armor = armor;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Pegasus pegasus, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ResourceLocation texture;
            if (armor) texture = armorTexture(pegasus.getItemBySlot(EquipmentSlot.BODY));
            else texture = pegasus.isSaddled() ? SADDLE : null;
            if (texture == null || pegasus.isInvisible()) return;
            model.setupAnim(pegasus, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light,
                    LivingEntityRenderer.getOverlayCoords(pegasus, 0f), -1);
        }
    }
}
