package com.voley;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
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
