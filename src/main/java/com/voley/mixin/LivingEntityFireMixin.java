package com.voley.mixin;

import com.voley.PhoenixFire;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mantiene el fuego del fénix sobre quien lo lleve. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFireMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void voley$phoenixFire(CallbackInfo ci) {
        PhoenixFire.burnTick((LivingEntity) (Object) this);
    }
}
