package com.voley.mixin;

import com.voley.Phoenix;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Montado en el fénix, la cámara en tercera persona se aleja para que quepa; más aún en el acelerón. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    private Entity entity;

    @Shadow
    protected abstract void move(float forward, float up, float left);

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float voley$phoenixDistance(float distance) {
        return entity != null && entity.getVehicle() instanceof Phoenix phoenix
                ? distance * (3.1f + 0.6f * phoenix.rush(1f)) : distance;
    }

    /** En el aire sube un poco, para ver las alas desde arriba y que la cola no tape al ave. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void voley$phoenixHeight(BlockGetter level, Entity viewer, boolean detached, boolean mirrored, float partialTick,
            CallbackInfo ci) {
        if (detached && viewer.getVehicle() instanceof Phoenix phoenix && phoenix.airborne()) move(0f, 2.2f, 0f);
    }
}
