package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Las aves pequeñas posadas se dibujan como parte del jugador (igual que los loros de Minecraft): van pegadas a la
 * cabeza y a los hombros en cada fotograma, giran con ellos y no tiemblan.
 */
public class PerchedBirdsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** El jugador se dibuja a este tamaño; las aves lo compensan para no encoger encima de él. */
    private static final float PLAYER_SCALE = 0.9375f;
    /** Cuántas aves se han dibujado encima de alguien (para las pruebas). */
    public static int drawn;

    public PerchedBirdsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
            float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) return;
        for (FlyingBird bird : FlyingBird.riding(player)) {
            Object renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(bird);
            if (!(renderer instanceof FlyingBirdRenderer<?, ?> perchable) || !perchable.onPlayerModel()) continue;
            PlayerModel<AbstractClientPlayer> model = getParentModel();
            pose.pushPose();
            if (bird.perchSlot() == 2) {
                model.head.translateAndRotate(pose);
                // Encima del gorro de la piel o del casco.
                float top = player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 8.55f : 9.1f;
                pose.translate(0f, -top / 16f, 0f);
            } else {
                model.body.translateAndRotate(pose);
                float side = player.getSkin().model() == PlayerSkin.Model.SLIM ? 5.6f : 6f;
                float top = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.3f : 1.1f;
                pose.translate((bird.perchSlot() == 0 ? side : -side) / 16f, -top / 16f, 0f);
            }
            pose.scale(1 / PLAYER_SCALE, 1 / PLAYER_SCALE, 1 / PLAYER_SCALE);
            perchable.renderPerched(bird, pose, buffers, light, partialTick);
            pose.popPose();
            drawn++;
        }
    }
}
