package com.voley;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Patrones de la pelota básica. 0 = rayas de siempre; 10 + id de tinte = peculiar (un solo tinte). */
public final class BallPatterns {
    public static final int NONE = 0;
    public static final int BEACH = 1;
    public static final int PECULIAR = 2;
    public static final int DOTS = 3;
    public static final int SPIRAL = 4;
    public static final int PECULIAR_BASE = 10;
    /** Cabeza de un jugador: patrón peculiar más una etiqueta con su nombre. */
    public static final int HEAD = 30;

    private BallPatterns() {
    }

    public static boolean isPeculiar(int pattern) {
        return pattern >= PECULIAR_BASE && pattern < PECULIAR_BASE + 16;
    }

    public static int peculiar(DyeColor dye) {
        return PECULIAR_BASE + dye.getId();
    }

    public static String dyeName(int pattern) {
        return DyeColor.byId(pattern - PECULIAR_BASE).getName();
    }

    /** Nombre de la máscara de franjas del patrón, o null si no usa máscara propia. */
    public static String mask(int pattern) {
        return switch (pattern) {
            case BEACH -> "beach";
            case DOTS -> "dots";
            case SPIRAL -> "spiral";
            default -> null;
        };
    }

    /** Forma: el huevo (tinte amarillo) es alargado; el resto, la pelota normal. */
    public static float[] scale(int pattern) {
        if (pattern == peculiar(DyeColor.YELLOW)) return new float[]{0.84f, 1.2f, 0.84f};
        return new float[]{1f, 1f, 1f};
    }

    /** Guarda el patrón y el modelo del icono (custom_model_data = patrón). */
    public static ItemStack set(ItemStack stack, int pattern) {
        if (pattern > 0) {
            stack.set(Voley.PATTERN, pattern);
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(pattern));
        } else {
            stack.remove(Voley.PATTERN);
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        }
        if (pattern != HEAD) stack.remove(DataComponents.PROFILE);
        return stack;
    }
}
