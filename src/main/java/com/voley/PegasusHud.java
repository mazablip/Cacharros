package com.voley;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Estamina de vuelo como las burbujas de buceo: diez alitas sobre los corazones de la montura. Al gastarse,
 * cada una revienta y queda un punto, para ver cuántas había.
 */
public class PegasusHud {
    public static final int ICONS = 10;
    private static final String[] WING = {
            ".......oo",
            ".....oowo",
            "...oowwwo",
            ".oowwwwwo",
            "owwwsswo.",
            "owssssoo.",
            ".owswso..",
            "..oooo...",
            "...o.....",
    };
    private static final String[] POP = {
            ".........",
            "..o...o..",
            "...w.w...",
            ".o.....o.",
            "...w.w...",
            ".o.....o.",
            "...w.w...",
            "..o...o..",
            ".........",
    };
    private static final String[] DOT = {
            ".........",
            ".........",
            ".........",
            "...oo....",
            "..owwo...",
            "..owwo...",
            "...oo....",
            ".........",
            ".........",
    };

    public static void register() {
        HudRenderCallback.EVENT.register(PegasusHud::render);
    }

    static boolean visible(Pegasus pegasus) {
        return pegasus.isFlying() || pegasus.staminaNow() < pegasus.maxFlight();
    }

    /** Alitas llenas (enteras) para una estamina dada. */
    public static int full(int now, int max) {
        return Mth.clamp(Mth.ceil((now - max * 0.02f) * ICONS / max), 0, ICONS);
    }

    /** 1 si la siguiente alita está reventando. */
    public static int popping(int now, int max) {
        return Mth.clamp(Mth.ceil(now * (float) ICONS / max), 0, ICONS) - full(now, max);
    }

    private static void render(GuiGraphics g, DeltaTracker tracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof Pegasus pegasus)) return;
        if (!visible(pegasus)) return;
        int max = Math.max(1, pegasus.maxFlight());
        int now = Mth.clamp(pegasus.staminaNow(), 0, max);
        int full = full(now, max);
        int popping = popping(now, max);
        boolean rush = pegasus.sprintLeft() > 0;
        boolean low = now < max / 5;
        boolean blink = low && (pegasus.tickCount / 4) % 2 == 0;
        int wing = rush ? 0xFFFFD35E : (blink ? 0xFFFF6B6B : 0xFFF4FBFF);
        int shade = rush ? 0xFFE09A2E : (blink ? 0xFFC03A3A : 0xFF9FC8EA);

        // Encima de las filas de corazones de la montura (y de las burbujas, si las hay).
        int hearts = Math.min(30, (int) (pegasus.getMaxHealth() + 0.5f) / 2);
        int y = g.guiHeight() - 39 - Math.max(1, Mth.ceil(hearts / 10f)) * 10;
        if (mc.player.getAirSupply() < mc.player.getMaxAirSupply()) y -= 10;
        int right = g.guiWidth() / 2 + 91;
        for (int i = 0; i < ICONS; i++) {
            // i = 0 es la de la derecha; se gastan por la izquierda, como las burbujas.
            String[] icon = i < full ? WING : (i < full + popping ? POP : DOT);
            sprite(g, icon, right - i * 8 - 9, y, wing, shade);
        }
    }

    private static void sprite(GuiGraphics g, String[] icon, int x, int y, int wing, int shade) {
        for (int row = 0; row < icon.length; row++) {
            for (int col = 0; col < icon[row].length(); col++) {
                char c = icon[row].charAt(col);
                if (c == '.') continue;
                int color = c == 'o' ? 0xFF1B2433 : (c == 's' ? shade : wing);
                g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }
}
