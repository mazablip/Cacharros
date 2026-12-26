package com.voley.mixin;

import com.voley.Phoenix;
import com.voley.Vulture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En pleno aire (rescate del buitre o a lomos del fénix), agacharse no suelta al jugador. */
@Mixin(Player.class)
public abstract class PlayerRescueMixin {
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void voley$holdOn(CallbackInfoReturnable<Boolean> cir) {
        Entity vehicle = ((Player) (Object) this).getVehicle();
        if (vehicle instanceof Vulture vulture && vulture.carrying()) cir.setReturnValue(false);
        // En el aire, agacharse hace bajar al fénix.
        if (vehicle instanceof Phoenix phoenix && phoenix.holdsRider()) cir.setReturnValue(false);
    }
}
