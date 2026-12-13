package com.cacharros.mixin;

import com.cacharros.Dragon;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Aleja la cámara en tercera persona al montar el dragón, para que quepa entero. */
@Mixin(Camera.class)
public class CameraMixin {
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float cacharros$dragonZoom(float distance) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Dragon ? distance * 2.3f : distance;
    }
}
