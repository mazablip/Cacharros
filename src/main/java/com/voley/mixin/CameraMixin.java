package com.voley.mixin;

import com.voley.Phoenix;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Montado en el fénix, la cámara en tercera persona se aleja para que quepa; más aún en el acelerón. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private Entity entity;

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float voley$phoenixDistance(float distance) {
        return entity != null && entity.getVehicle() instanceof Phoenix phoenix
                ? distance * (2.3f + 0.5f * phoenix.rush(1f)) : distance;
    }
}
