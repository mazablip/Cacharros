package com.voley;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Barra de estamina de vuelo que se dibuja sobre la barra de objetos mientras montas un pegaso. */
public class PegasusHud {
    private static final int WIDTH = 102;
    private static final int HEIGHT = 7;
    /** Pluma de 9x9: 'w' barba, 'q' raquis dorado. */
    private static final String[] FEATHER = {
            "......www",
            ".....wwww",
            "....wwqww",
            "...wwqww.",
            "..wwqww..",
            ".wwqww...",
            "wwqww....",
            ".qww.....",
            "q........",
    };

    public static void register() {
        HudRenderCallback.EVENT.register(PegasusHud::render);
    }

    static boolean visible(Pegasus pegasus) {
        return pegasus.isFlying() || pegasus.staminaNow() < pegasus.maxFlight();
    }

    private static void render(GuiGraphics g, DeltaTracker tracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof Pegasus pegasus)) return;
        if (!visible(pegasus)) return;
        draw(g, mc, pegasus, g.guiWidth() / 2 - WIDTH / 2 + 5, g.guiHeight() - 64);
    }

    static void draw(GuiGraphics g, Minecraft mc, Pegasus pegasus, int x, int y) {
        int max = Math.max(1, pegasus.maxFlight());
        int now = Mth.clamp(pegasus.staminaNow(), 0, max);
        float frac = now / (float) max;
        boolean sprint = pegasus.sprintLeft() > 0;
        boolean low = frac < 0.2f;
        float pulse = 0.5f + 0.5f * Mth.sin(pegasus.tickCount * 0.6f);

        // pluma
        for (int row = 0; row < FEATHER.length; row++) {
            for (int col = 0; col < FEATHER[row].length(); col++) {
                char c = FEATHER[row].charAt(col);
                if (c == '.') continue;
                int color = c == 'q' ? 0xFFFFD35E : (sprint ? 0xFFFFF1C4 : 0xFFE8F6FF);
                g.fill(x - 13 + col, y - 1 + row, x - 12 + col, y + row, color);
            }
        }
        // marco y fondo
        g.fill(x - 1, y - 1, x + WIDTH - 9 + 1, y + HEIGHT + 1, 0xFF140E20);
        g.fill(x, y, x + WIDTH - 9, y + HEIGHT, 0xFF2E2442);
        int inner = WIDTH - 9;
        int filled = Math.round(inner * frac);
        int top;
        int bottom;
        if (sprint) {
            top = pulse > 0.5f ? 0xFFFFE27A : 0xFFFFD04A;
            bottom = 0xFFFF9A2E;
        } else if (low) {
            top = pulse > 0.5f ? 0xFFFF7A7A : 0xFFE04848;
            bottom = 0xFFB02828;
        } else {
            top = 0xFF7CE8FF;
            bottom = 0xFF2F8CE6;
        }
        if (filled > 0) g.fillGradient(x, y, x + filled, y + HEIGHT, top, bottom);
        if (filled > 0) g.fill(x, y, x + filled, y + 1, 0x66FFFFFF);
        // marca del 20 %: carga mínima para despegar
        if (!pegasus.isFlying()) g.fill(x + inner / 5, y, x + inner / 5 + 1, y + HEIGHT, 0xAAFFFFFF);
        // segmentos
        for (int i = 1; i < 10; i++) g.fill(x + inner * i / 10, y, x + inner * i / 10 + 1, y + HEIGHT, 0x33000000);
        // segundos
        String text = Component.translatable("hud.voley.pegasus.seconds", Integer.toString(Math.round(now / 20f))).getString();
        g.drawString(mc.font, text, x + inner + 4, y - 1, sprint ? 0xFFFFD35E : (low ? 0xFFFF6B6B : 0xFFFFFFFF), true);
    }
}
