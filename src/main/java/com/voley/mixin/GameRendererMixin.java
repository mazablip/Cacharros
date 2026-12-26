package com.voley.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.voley.Phoenix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** En las curvas del fénix la vista se inclina un poco (se quita con el ajuste de efectos de distorsión). */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void voley$roll(PoseStack pose, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof Phoenix phoenix) || mc.options.getCameraType().isMirrored()) return;
        float roll = phoenix.bank(partialTick) * 0.18f * mc.options.screenEffectScale().get().floatValue();
        if (Math.abs(roll) > 0.05f) pose.mulPose(Axis.ZP.rotationDegrees(roll));
    }
}
