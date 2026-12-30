package com.voley;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Paleta y reglas genéticas del pegaso. */
public final class PegasusGenes {
    /** Colores RGB. Los diez primeros son los naturales del pelaje. */
    public static final int[] PALETTE = {
            0xF4F4F2, 0xEADBB8, 0xC9CDD3, 0x8E949C, 0x4A4E57, 0x24262B, 0x8A4B2A, 0x6B3E26, 0xD9A84E, 0xB89A6A,
            // Pasteles (los colores de fantasía)
            0xF6C8D8, 0xD0C2EE, 0xBFE0F5, 0xB5EDE6, 0xC8F0C4, 0xF7E3A0, 0xF7C4A5, 0xEFA9B6, 0xB7BEF0, 0xD9B8EC,
            // Pelo y crin exactos de cada caballo (blanco, crema, alazán, marrón, negro, gris y marrón oscuro):
            // solo los lleva un pegaso nacido del ritual de las runas (o sus crías).
            0xC9C9C9, 0xD2D2D2, 0x784E1E, 0x220A01, 0x6A2F14, 0xE2B782, 0x441D09, 0x220A01,
            0x191B20, 0x1C1E24, 0x4E4E4E, 0x515151, 0x23120A, 0x26140B};
    /** Colores que salen al azar y en el editor; los de detrás son los de caballo. */
    public static final int CHOOSABLE = 20;
    public static final int NATURAL = 10;
    public static final int MAX_STAT = 15;

    /** Partes cuyo color se puede cambiar. */
    public static final int COAT = 0, MANE = 1, WINGS = 2, MARKINGS = 3;
    /** Marcas de caballo: ninguna, calcetines, manto blanco, moteado blanco, moteado negro. */
    public static final int MARKING_COUNT = 5;
    /** Estadísticas. */
    public static final int SPEED = 0, JUMP = 1, FLIGHT = 2, STAMINA = 3;

    /** Aspectos especiales: solo se consiguen con el editor de genes. Tapan los colores y marcas. */
    public static final int SKIN_NONE = 0, SKIN_FIRE = 1, SKIN_SOUL = 2, SKIN_COUNT = 3;
    /** Aspectos solo del fénix: van detrás de los que comparte con el pegaso. */
    public static final int SKIN_FROST = 3, SKIN_VOID = 4, PHOENIX_SKINS = 5;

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

    /** Tira los genes de apariencia de un pegaso salvaje: {pelo, crin, alas, marcas}. */
    public static int[] rollColors(RandomSource random) {
        int marking = random.nextInt(5) < 2 ? 0 : 1 + random.nextInt(MARKING_COUNT - 1);
        if (random.nextInt(20) == 0) {
            // Fantasía total: cualquier color en cualquier parte.
            return new int[]{random.nextInt(CHOOSABLE), random.nextInt(CHOOSABLE), random.nextInt(CHOOSABLE), marking};
        }
        int coat = random.nextInt(NATURAL);
        int mane = random.nextInt(3) == 0 ? coat : random.nextInt(CHOOSABLE);
        int wings = random.nextInt(10) < 4 ? coat : random.nextInt(10) < 4 ? 0 : random.nextInt(CHOOSABLE);
        return new int[]{coat, mane, wings, marking};
    }

    /** Color de pelo de un caballo, según el número de su variante (0-6). */
    public static int horseCoat(int variant) {
        return CHOOSABLE + Mth.clamp(variant, 0, 6) * 2;
    }

    /** Color de crin y cola de un caballo, según el número de su variante. */
    public static int horseMane(int variant) {
        return horseCoat(variant) + 1;
    }

    /** Alas de un pegaso del ritual: a medias, del color del cuerpo o de uno al azar. */
    public static int ritualWings(RandomSource random, int coat) {
        return random.nextBoolean() ? coat : random.nextInt(CHOOSABLE);
    }

    /** Cuántos valores distintos tiene cada parte. */
    public static int range(int part) {
        return part == MARKINGS ? MARKING_COUNT : PALETTE.length;
    }

    /** Color de la cría: de uno de los padres, con un 8 % de mutación. */
    public static int inheritColor(RandomSource random, int part, int a, int b) {
        if (random.nextInt(100) < 8) return random.nextInt(part == MARKINGS ? MARKING_COUNT : CHOOSABLE);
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
