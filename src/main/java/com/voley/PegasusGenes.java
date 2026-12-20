package com.voley;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Paleta y reglas genéticas del pegaso. */
public final class PegasusGenes {
    /** Colores RGB. Los diez primeros son los naturales del pelaje. */
    public static final int[] PALETTE = {
            0xF4F4F2, 0xEADBB8, 0xC9CDD3, 0x8E949C, 0x4A4E57, 0x24262B, 0x8A4B2A, 0x6B3E26, 0xD9A84E, 0xB89A6A,
            0xF2B6C8, 0xB9A3E0, 0x8FCBEF, 0x66D9CF, 0xA6E3A1, 0xF2C230, 0xE8643A, 0xB8243B, 0x3F4AA8, 0x5A2E8C};
    public static final int NATURAL = 10;
    public static final int MAX_STAT = 15;

    /** Partes cuyo color se puede cambiar. */
    public static final int COAT = 0, MANE = 1, WINGS = 2, SOCKS = 3;
    /** Estadísticas. */
    public static final int SPEED = 0, JUMP = 1, FLIGHT = 2, STAMINA = 3;

    private PegasusGenes() {
    }

    public static int color(int index) {
        return PALETTE[Math.floorMod(index, PALETTE.length)];
    }

    public static int clampStat(int value) {
        return Mth.clamp(value, 0, MAX_STAT);
    }

    /** Estadística como media de tres tiradas: lo normal es lo mediano, lo extremo es raro. */
    public static int rollStat(RandomSource random) {
        return clampStat((random.nextInt(MAX_STAT + 1) + random.nextInt(MAX_STAT + 1) + random.nextInt(MAX_STAT + 1)) / 3);
    }

    /** Tira los cuatro colores de un pegaso salvaje: {pelo, crin, alas, tobillos}. */
    public static int[] rollColors(RandomSource random) {
        if (random.nextInt(20) == 0) {
            // Fantasía total: cualquier color en cualquier parte.
            return new int[]{random.nextInt(PALETTE.length), random.nextInt(PALETTE.length), random.nextInt(PALETTE.length), random.nextInt(PALETTE.length)};
        }
        int coat = random.nextInt(NATURAL);
        int mane = random.nextInt(3) == 0 ? coat : random.nextInt(PALETTE.length);
        int wings = random.nextInt(10) < 4 ? coat : random.nextInt(10) < 4 ? 0 : random.nextInt(PALETTE.length);
        int socks = switch (random.nextInt(4)) {
            case 0, 1 -> coat;
            case 2 -> mane;
            default -> random.nextInt(NATURAL);
        };
        return new int[]{coat, mane, wings, socks};
    }

    /** Color de la cría: de uno de los padres, con un 8 % de mutación. */
    public static int inheritColor(RandomSource random, int a, int b) {
        if (random.nextInt(100) < 8) return random.nextInt(PALETTE.length);
        return random.nextBoolean() ? a : b;
    }

    /** Estadística de la cría: media de los padres y una tirada nueva. */
    public static int inheritStat(RandomSource random, int a, int b) {
        return clampStat((a + b + random.nextInt(MAX_STAT + 1)) / 3);
    }

    /** Velocidad del vuelo a partir de la estadística (bloques por tic). */
    public static double flightSpeed(int stat) {
        return 0.3 + clampStat(stat) * 0.03;
    }

    /** Tics de vuelo disponibles a partir de la estamina. */
    public static int flightTicks(int stamina) {
        return 100 + clampStat(stamina) * 60;
    }

    public static double moveSpeed(int stat) {
        return 0.1125 + clampStat(stat) / 15.0 * 0.225;
    }

    public static double jumpStrength(int stat) {
        return 0.4 + clampStat(stat) / 15.0 * 0.6;
    }
}
