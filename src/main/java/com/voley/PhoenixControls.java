package com.voley;

import java.util.function.Function;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Lo que el fénix necesita del cliente: las teclas del jinete (el vuelo lo calcula él) y las llamas del chorro. */
public final class PhoenixControls {
    public record Keys(boolean jump, boolean descend, boolean boost, float forward, float strafe) {
    }

    /** Una llama del chorro: posición, velocidad y tamaño. El cliente la dibuja (en el servidor no hace nada). */
    @FunctionalInterface
    public interface Flame {
        void spawn(Vec3 at, Vec3 motion, float size);
    }

    public static Flame flame = (at, motion, size) -> {
    };

    /** Una partícula del aliento de un pegaso especial (según su aspecto). */
    @FunctionalInterface
    public interface Jet {
        void spawn(int skin, Vec3 at, Vec3 motion, float size);
    }

    public static Jet jet = (skin, at, motion, size) -> {
    };

    public static Function<Player, Keys> read = rider -> new Keys(false, false, false, rider.zza, rider.xxa);

    private PhoenixControls() {
    }
}
