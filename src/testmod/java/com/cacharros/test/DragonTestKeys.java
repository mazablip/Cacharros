package com.cacharros.test;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Pulsa la tecla de fuego como lo haría el jugador. */
final class DragonTestKeys {
    static void fire(boolean down) {
        for (KeyMapping key : Minecraft.getInstance().options.keyMappings) {
            if (key.getName().equals("key.cacharros.fuego")) key.setDown(down);
        }
    }
}
