package com.cacharros;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Tecla V, y la interfaz con el contador mientras el tiempo está detenido. */
final class SandevistanClient {
    static final KeyMapping KEY = new KeyMapping("key.cacharros.sandevistan", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, "key.categories.cacharros");

    private static int remaining;
    private static int total = 1;

    static void register() {
        KeyBindingHelper.registerKeyBinding(KEY);
        ClientPlayNetworking.registerGlobalReceiver(SandevistanStatePayload.TYPE, (payload, context) -> {
            remaining = payload.remaining();
            total = Math.max(1, payload.total());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (KEY.consumeClick()) {
                if (mc.player != null && ClientPlayNetworking.canSend(ActivatePayload.TYPE)) {
                    ClientPlayNetworking.send(new ActivatePayload());
                }
            }
            if (remaining > 0) remaining--;
        });
        HudRenderCallback.EVENT.register(SandevistanClient::hud);
    }

    private static void hud(GuiGraphics graphics, net.minecraft.client.DeltaTracker tracker) {
        if (remaining <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        float pulse = 0.65f + 0.35f * Mth.sin(mc.gui.getGuiTicks() * 0.25f);
        int a = (int) (110 * pulse);
        int cyan = (a << 24) | 0x00F0FF;
        int magenta = (a << 24) | 0xFF2D95;
        int band = h / 7;
        graphics.fillGradient(0, 0, w, band, cyan, 0x0000F0FF);
        graphics.fillGradient(0, h - band, w, h, 0x00FF2D95, magenta);
        // Barra de tiempo.
        int barW = 140;
        int x = (w - barW) / 2;
        int y = 22;
        float frac = Mth.clamp(remaining / (float) total, 0, 1);
        graphics.fill(x - 2, y - 2, x + barW + 2, y + 8, 0xAA000000);
        graphics.fill(x, y, x + (int) (barW * frac), y + 6, remaining < 100 ? 0xFFFF2D95 : 0xFF00F0FF);
        Component title = Component.translatable("gui.cacharros.sandevistan");
        graphics.drawCenteredString(mc.font, title, w / 2, 8, 0xFF00F0FF);
        graphics.drawCenteredString(mc.font, String.format("%.1f s", remaining / 20f), w / 2, y + 11, 0xFFFFFFFF);
    }
}
