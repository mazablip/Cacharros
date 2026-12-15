package com.cacharros.mixin;

import com.cacharros.Dragon;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** El campo de visión se abre al volar rápido. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Unique
    private double cacharros$extra;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cacharros$speed(Camera camera, float partial, boolean useSetting,
                                 CallbackInfoReturnable<Double> info) {
        if (!useSetting) return;
        Minecraft mc = Minecraft.getInstance();
        double speed = mc.player != null && mc.player.getVehicle() instanceof Dragon dragon ? dragon.flightSpeed() : 0;
        double wanted = Mth.clamp((speed - 0.8) * 16, 0, 20) * mc.options.fovEffectScale().get();
        cacharros$extra += (wanted - cacharros$extra) * 0.05;
        info.setReturnValue(info.getReturnValueD() + cacharros$extra);
    }
}
