package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.layers.HorseMarkingLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.entity.animal.horse.Horse;

/** Pegaso: el modelo de caballo de siempre (con su silla y armadura) teñido por sus genes, más unas alas con plumas. */
public class PegasusRenderer extends AbstractHorseRenderer<Horse, HorseModel<Horse>> {
    /** Una capa de modelo por forma de ala. */
    public static final ModelLayerLocation[] WINGS_LAYERS = new ModelLayerLocation[WingStyle.ALL.length];

    static {
        for (int i = 0; i < WINGS_LAYERS.length; i++) {
            WINGS_LAYERS[i] = new ModelLayerLocation(Voley.id("pegasus"), i == 0 ? "wings" : "wings_" + WingStyle.ALL[i].name);
        }
    }

    public PegasusRenderer(EntityRendererProvider.Context context) {
        super(context, new PegasusBodyModel(context.bakeLayer(ModelLayers.HORSE)), 1.1f);
        addLayer(new HorseMarkingLayer(this));
        addLayer(new GlowLayer(this));
        addLayer(new ArmorLayer(this, new PegasusBodyModel(context.bakeLayer(ModelLayers.HORSE_ARMOR))));
        PegasusWingsModel[] wings = new PegasusWingsModel[WingStyle.ALL.length];
        for (int i = 0; i < wings.length; i++) wings[i] = new PegasusWingsModel(context.bakeLayer(WINGS_LAYERS[i]), WingStyle.ALL[i]);
        addLayer(new WingsLayer(this, wings));
    }

    /** En vuelo el cuerpo entero se inclina: hacia la curva y con el morro arriba o abajo. */
    @Override
    protected void setupRotations(Horse horse, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(horse, pose, bob, yBodyRot, partialTick, scale);
        if (!(horse instanceof Pegasus pegasus)) return;
        float bank = pegasus.bank(partialTick);
        float tilt = pegasus.tilt(partialTick);
        if (Math.abs(bank) < 0.1f && Math.abs(tilt) < 0.1f) return;
        pose.translate(0f, PegasusSeat.PIVOT, 0f);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-bank));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(tilt));
        pose.translate(0f, -PegasusSeat.PIVOT, 0f);
    }

    @Override
    public ResourceLocation getTextureLocation(Horse horse) {
        if (horse instanceof Pegasus pegasus) {
            if (pegasus.skin() != PegasusGenes.SKIN_NONE) return PegasusTextures.skinBody(pegasus.skin(), false);
            return PegasusTextures.body(pegasus.color(PegasusGenes.COAT), pegasus.color(PegasusGenes.MANE));
        }
        return ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_white.png");
    }

    /** Lo que brilla en la oscuridad de los aspectos especiales: ojos, llamas y grietas. */
    private static final class GlowLayer extends RenderLayer<Horse, HorseModel<Horse>> {
        GlowLayer(RenderLayerParent<Horse, HorseModel<Horse>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(horse instanceof Pegasus pegasus) || pegasus.skin() == PegasusGenes.SKIN_NONE || horse.isInvisible()) return;
            var texture = PegasusTextures.skinBody(pegasus.skin(), true);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(texture)),
                    net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, -1);
        }
    }

    /** Armadura de caballo sobre el mismo modelo que el cuerpo, para que siga a las patas recogidas. */
    private static final class ArmorLayer extends RenderLayer<Horse, HorseModel<Horse>> {
        private final HorseModel<Horse> model;

        ArmorLayer(RenderLayerParent<Horse, HorseModel<Horse>> parent, HorseModel<Horse> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack stack = horse.getBodyArmorItem();
            if (!(stack.getItem() instanceof AnimalArmorItem armor) || armor.getBodyType() != AnimalArmorItem.BodyType.EQUESTRIAN) return;
            getParentModel().copyPropertiesTo(model);
            model.prepareMobModel(horse, limbSwing, limbSwingAmount, partialTick);
            model.setupAnim(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            int color = stack.is(ItemTags.DYEABLE) ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, -6265536)) : -1;
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(armor.getTexture())), light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, color);
        }
    }

    private static final class WingsLayer extends RenderLayer<Horse, HorseModel<Horse>> {
        private final PegasusWingsModel[] models;

        WingsLayer(RenderLayerParent<Horse, HorseModel<Horse>> parent, PegasusWingsModel[] models) {
            super(parent);
            this.models = models;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!(horse instanceof Pegasus pegasus) || horse.isBaby() || horse.isInvisible()) return;
            // Más grandes, escaladas desde el hombro.
            pose.pushPose();
            // Al encabritarse (por ejemplo al recibir un golpe) el cuerpo se inclina: las alas lo siguen.
            float stand = horse.getStandAnim(partialTick);
            if (stand > 0f) {
                pose.translate(0f, 11f / 16f, 5f / 16f);
                pose.mulPose(com.mojang.math.Axis.XP.rotation(-(float) Math.PI / 4f * stand));
                pose.translate(0f, -11f / 16f, -5f / 16f);
            }
            pose.translate(0f, 5f / 16f, -6f / 16f);
            float k = net.minecraft.util.Mth.lerp(pegasus.wingSpread(), 0.8f, 1.3f);
            pose.scale(k, k, k);
            pose.translate(0f, -5f / 16f, 6f / 16f);
            int type = net.minecraft.util.Mth.clamp(pegasus.wingType(), 0, models.length - 1);
            PegasusWingsModel model = models[type];
            model.setupAnim(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            int skin = pegasus.skin();
            var texture = skin == PegasusGenes.SKIN_NONE ? PegasusTextures.wing(type, pegasus.color(PegasusGenes.WINGS))
                    : PegasusTextures.skinWing(type, skin);
            // Las de libélula dejan ver a través de la membrana.
            RenderType render = WingStyle.ALL[type] == WingStyle.DRAGONFLY
                    ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture);
            model.renderToBuffer(pose, buffers.getBuffer(render),
                    skin == PegasusGenes.SKIN_NONE ? light : net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                    LivingEntityRenderer.getOverlayCoords(horse, 0f), -1);
            pose.popPose();
        }
    }
}
