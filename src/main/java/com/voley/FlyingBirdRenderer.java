package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lo común al dibujar las aves que pueden ir posadas en un jugador. */
public abstract class FlyingBirdRenderer<T extends FlyingBird, M extends EntityModel<T>> extends MobRenderer<T, M> {
    protected FlyingBirdRenderer(EntityRendererProvider.Context context, M model, float shadow) {
        super(context, model, shadow);
    }

    /** Dentro de la caseta no se dibuja nada suyo (ni lo que lleve en el pico). */
    @Override
    public boolean shouldRender(T bird, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return !bird.housed() && super.shouldRender(bird, frustum, x, y, z);
    }

    /** ¿Posada se dibuja como parte del jugador ({@link PerchedBirdsLayer}) en vez de por su cuenta? */
    protected boolean onPlayerModel() {
        return false;
    }

    /** Dibuja el ave con las patas en el origen de la matriz, mirando hacia donde mira el modelo que la lleva. */
    @SuppressWarnings("unchecked")
    void renderPerched(FlyingBird perched, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        T bird = (T) perched;
        float age = bird.tickCount + partialTick;
        // De vez en cuando gira la cabeza a un lado y a otro.
        float yaw = Mth.sin((age + bird.getId() * 29) * 0.045f) * 22f;
        scale(bird, pose, partialTick);
        pose.translate(0f, -1.501f, 0f);
        model.prepareMobModel(bird, 0, 0, partialTick);
        model.setupAnim(bird, 0, 0, age, yaw, 0);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(getTextureLocation(bird))), light, OverlayTexture.NO_OVERLAY);
        for (RenderLayer<T, M> layer : layers) {
            layer.render(pose, buffers, light, bird, 0, 0, partialTick, age, yaw, 0);
        }
    }

    @Override
    public Vec3 getRenderOffset(T bird, float partialTick) {
        // Posada en un jugador se dibuja donde esté él en este fotograma, sin ir un tick por detrás.
        if (bird.perched() && bird.level().getEntity(bird.perchedOn()) instanceof Player host) {
            return bird.perchPoint(host, partialTick).subtract(bird.getPosition(partialTick));
        }
        return super.getRenderOffset(bird, partialTick);
    }

    @Override
    public boolean shouldRender(T bird, Frustum frustum, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (bird.perched() && onPlayerModel()) return false;
        // En primera persona las propias no tapan la vista.
        if (bird.perched() && mc.player != null && bird.perchedOn() == mc.player.getId() && mc.getCameraEntity() == mc.player
                && mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        return super.shouldRender(bird, frustum, x, y, z);
    }

    @Override
    protected float getShadowRadius(T bird) {
        return bird.perched() ? 0f : super.getShadowRadius(bird);
    }
}
