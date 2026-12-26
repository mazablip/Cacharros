package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Sienta al jinete sobre la silla al dibujarlo: su cuerpo mira hacia donde mira el pegaso y se inclina con él
 * (al girar y al subir o bajar). Solo cambia el dibujo; la cámara y la puntería no se tocan.
 */
public final class PegasusSeat {
    /** Altura (bloques) del centro alrededor del que se inclina el pegaso. */
    public static final float PIVOT = 0.9f;
    /** Cuánto puede volver la cabeza el jinete respecto al pegaso (grados). */
    private static final float HEAD_LIMIT = 40f;

    private static LivingEntity active;
    private static float head;
    private static float headO;
    /** Veces que se ha aplicado y último desvío entre cuerpo y pegaso (para las pruebas). */
    public static int applied;

    private PegasusSeat() {
    }

    public static void begin(LivingEntity rider, float partialTick, PoseStack pose) {
        // partialTick == 1 es la vista previa del inventario: ahí no se toca nada.
        if (partialTick == 1.0f || !(rider.getVehicle() instanceof TiltedMount mount)) return;
        LivingEntity pegasus = (LivingEntity) rider.getVehicle();
        active = rider;
        applied++;
        float yaw = Mth.rotLerp(partialTick, pegasus.yBodyRotO, pegasus.yBodyRot);
        head = rider.yHeadRot;
        headO = rider.yHeadRotO;
        float now = Mth.rotLerp(partialTick, headO, head);
        float limited = yaw + Mth.clamp(Mth.wrapDegrees(now - yaw), -HEAD_LIMIT, HEAD_LIMIT);
        rider.yHeadRot = limited;
        rider.yHeadRotO = limited;

        Vec3 offset = pegasus.getPosition(partialTick).add(0, mount.pivot(), 0).subtract(rider.getPosition(partialTick));
        Quaternionf turn = Axis.YP.rotationDegrees(180f - yaw)
                .mul(Axis.ZP.rotationDegrees(-mount.bank(partialTick)))
                .mul(Axis.XP.rotationDegrees(mount.tilt(partialTick)))
                .mul(Axis.YP.rotationDegrees(yaw - 180f));
        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(turn);
        pose.translate(-offset.x, -offset.y, -offset.z);
    }

    public static void end(LivingEntity rider, PoseStack pose) {
        if (active != rider) return;
        active = null;
        pose.popPose();
        rider.yHeadRot = head;
        rider.yHeadRotO = headO;
    }
}
