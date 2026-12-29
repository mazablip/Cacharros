package com.voley.mixin;

import com.voley.LinkHighlight;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Brillo de lo asociado al silbato que se lleva en la mano (solo lo ve quien lo lleva). */
@Mixin(Minecraft.class)
public class GlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void voley$linked(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (LinkHighlight.glows(entity)) info.setReturnValue(true);
    }
}
