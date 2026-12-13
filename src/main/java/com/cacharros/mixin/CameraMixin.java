package com.cacharros.mixin;

import com.cacharros.Dragon;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Aleja la cámara en tercera persona al montar el dragón, para que quepa entero. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void move(float forward, float up, float left);

    /** Sube la cámara para que el lomo no tape hacia dónde vas. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void cacharros$dragonHeight(CallbackInfo info) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof Dragon && !mc.options.getCameraType().isFirstPerson()) {
            move(0, 1.5f, 0);
        }
    }

    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float cacharros$dragonZoom(float distance) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Dragon ? distance * 2.3f : distance;
    }
}
