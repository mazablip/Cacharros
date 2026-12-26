package com.voley.mixin;

import com.voley.Pegasus;
import com.voley.Phoenix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Durante el acelerón del pegaso la vista se abre, para que se note la velocidad. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void voley$boostFov(CallbackInfoReturnable<Float> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (self.getVehicle() instanceof Pegasus pegasus && pegasus.boost(1f) > 0.01f) {
            float scale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
            cir.setReturnValue(cir.getReturnValue() * (1f + 0.3f * Mth.clamp(pegasus.boost(1f), 0f, 1f) * scale));
        }
    }

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void voley$phoenixFov(CallbackInfoReturnable<Float> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
        if (self.getVehicle() instanceof Phoenix phoenix && phoenix.rush(1f) > 0.01f) {
            float scale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
            cir.setReturnValue(cir.getReturnValue() * (1f + 0.28f * Mth.clamp(phoenix.rush(1f), 0f, 1f) * scale));
        }
    }
}
