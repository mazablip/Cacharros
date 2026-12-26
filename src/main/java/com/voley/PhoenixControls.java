package com.voley;

import java.util.function.Function;
import net.minecraft.world.entity.player.Player;

/** Las teclas del jinete del fénix. El cliente sustituye el lector al arrancar (el vuelo lo calcula él). */
public final class PhoenixControls {
    public record Keys(boolean jump, boolean descend, boolean boost, float forward, float strafe) {
    }

    public static Function<Player, Keys> read = rider -> new Keys(false, false, false, rider.zza, rider.xxa);

    private PhoenixControls() {
    }
}
