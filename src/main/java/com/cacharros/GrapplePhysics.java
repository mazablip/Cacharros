package com.cacharros;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** El movimiento del jugador lo manda el cliente, así que el balanceo se calcula aquí. */
final class GrapplePhysics {
    private static int hookId = -1;
    private static double ropeLength;

    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            hookId = -1;
            return;
        }
        if (mc.isPaused()) return;

        HookEntity hook = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof HookEntity h && h.getOwnerId() == player.getId() && h.isAttached()) hook = h;
        }
        if (hook == null) {
            // Pequeño impulso al soltarse en el aire.
            if (hookId != -1 && !player.onGround() && !player.isInWater()) {
                player.setDeltaMovement(player.getDeltaMovement().add(0, 0.35, 0));
            }
            hookId = -1;
            return;
        }
        if (player.isPassenger() || player.getAbilities().flying) return;

        Vec3 toAnchor = hook.anchor().subtract(player.position().add(0, player.getBbHeight() * 0.6, 0));
        double distance = toAnchor.length();
        if (distance < 0.01) return;
        Vec3 dir = toAnchor.scale(1 / distance);
        if (hookId != hook.getId()) {
            hookId = hook.getId();
            ropeLength = distance;
        }

        Vec3 velocity = player.getDeltaMovement();
        if (mc.options.keyJump.isDown()) {
            ropeLength = Math.max(1.5, ropeLength - 0.9);
            if (distance > 1.8) velocity = velocity.add(dir.scale(0.16));
            if (player.tickCount % 5 == 0 && ropeLength > 1.5) player.playSound(SoundEvents.CHAIN_STEP, 0.6f, 1.6f);
        }
        if (mc.options.keyShift.isDown()) ropeLength = Math.min(40, ropeLength + 0.45);

        if (distance > ropeLength) {
            double radial = velocity.dot(dir);
            if (radial < 0) velocity = velocity.subtract(dir.scale(radial));
            velocity = velocity.add(dir.scale(Math.min((distance - ropeLength) * 0.2, 0.5)));
        }
        if (!player.onGround()) {
            // Compensa el rozamiento del aire y deja bombear el péndulo con W.
            velocity = velocity.multiply(1.06, 1, 1.06);
            if (mc.options.keyUp.isDown()) {
                Vec3 look = player.getLookAngle();
                velocity = velocity.add(look.x * 0.045, 0, look.z * 0.045);
            }
        }
        if (velocity.length() > 2.2) velocity = velocity.normalize().scale(2.2);
        player.setDeltaMovement(velocity);
    }
}
