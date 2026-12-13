package com.cacharros;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Teclas, cámara y barras mientras montas el dragón. */
final class DragonControls {
    static final KeyMapping FIRE = new KeyMapping("key.cacharros.fuego", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, "key.categories.cacharros");

    private static CameraType previous;
    private static boolean firing;

    static void register() {
        KeyBindingHelper.registerKeyBinding(FIRE);
        HudRenderCallback.EVENT.register((graphics, delta) -> hud(graphics));
    }

    static void tick(Minecraft mc) {
        if (mc.player == null) {
            previous = null;
            firing = false;
            return;
        }
        if (mc.player.getVehicle() instanceof Dragon dragon) {
            if (previous == null) {
                previous = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                mc.player.displayClientMessage(Component.translatable("message.cacharros.controles",
                        FIRE.getTranslatedKeyMessage()), true);
            }
            dragon.inputJump = mc.options.keyJump.isDown();
            dragon.inputBoost = mc.options.keySprint.isDown();
            boolean now = FIRE.isDown() && mc.screen == null;
            if (now != firing) {
                firing = now;
                ClientPlayNetworking.send(new FirePayload(now));
            }
        } else if (previous != null) {
            mc.options.setCameraType(previous);
            previous = null;
            firing = false;
        }
    }

    private static void hud(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof Dragon dragon)) return;
        // A la derecha de la barra rápida: encima la tapan los corazones del dragón.
        int x = graphics.guiWidth() / 2 + 96;
        int y = graphics.guiHeight() - 18;
        bar(graphics, x, y, dragon.fuel(), 0xFFFF7A1A, 0xFFFFD27A);
        bar(graphics, x, y + 8, dragon.stamina() / 100f, 0xFF2FBFD0, 0xFFA8F6FF);
    }

    private static void bar(GuiGraphics graphics, int x, int y, float value, int color, int shine) {
        graphics.fill(x, y, x + 89, y + 6, 0xFF14100C);
        graphics.fill(x + 1, y + 1, x + 88, y + 5, 0xFF3A2E26);
        int width = Math.round(87 * Math.max(0, Math.min(1, value)));
        graphics.fill(x + 1, y + 1, x + 1 + width, y + 5, color);
        graphics.fill(x + 1, y + 1, x + 1 + width, y + 2, shine);
    }
}
