package com.voley;

import net.minecraft.client.gui.GuiGraphics;

/** Piezas de dibujo compartidas por las pantallas del pegaso. */
final class PegasusUi {
    static final int INK = 0xFFEDE3F7;
    static final int MUTED = 0xFFB7A6D6;
    static final int ACCENT = 0xFFB57CFF;
    /** Color de cada estadística: velocidad, salto, vuelo, estamina. */
    static final int[] STAT_TOP = {0xFFFFD36E, 0xFF8CE67E, 0xFF86D4FF, 0xFFFF92B0};
    static final int[] STAT_BOTTOM = {0xFFE0962E, 0xFF3FAE4A, 0xFF3A86D8, 0xFFD64F78};

    private PegasusUi() {
    }

    /** Panel con relieve: borde oscuro, luz arriba a la izquierda y sombra abajo a la derecha. */
    static void panel(GuiGraphics g, int x, int y, int w, int h, int body, int light, int shade, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, light);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, light);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, shade);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, shade);
    }

    /** Hueco hundido. */
    static void inset(GuiGraphics g, int x, int y, int w, int h, int body, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
    }

    /** Barra de 15 segmentos (valor 0-15). */
    static void segments(GuiGraphics g, int x, int y, int segW, int segH, int gap, int value, int stat) {
        for (int i = 0; i < PegasusGenes.MAX_STAT; i++) {
            int sx = x + i * (segW + gap);
            if (i < value) {
                g.fillGradient(sx, y, sx + segW, y + segH, STAT_TOP[stat], STAT_BOTTOM[stat]);
            } else {
                g.fill(sx, y, sx + segW, y + segH, 0xFF2A2040);
            }
        }
    }
}
