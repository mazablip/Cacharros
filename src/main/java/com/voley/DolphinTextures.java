package com.voley;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Cinta naranja del delfín de vóley: textura transparente salvo la franja de la aleta derecha. */
public final class DolphinTextures {
    private static ResourceLocation ribbon;

    private DolphinTextures() {
    }

    public static ResourceLocation ribbon() {
        if (ribbon != null) return ribbon;
        NativeImage img = new NativeImage(64, 64, true);
        int orange = 0xFF1E82F0;  // ABGR: naranja (240,130,30)
        int light = 0xFF46A5FF;   // ABGR: naranja claro
        int dark = 0xFF1464C8;    // ABGR: naranja oscuro
        // Aleta (caja 1x4x7 en 48,20). La cinta ocupa 2 de sus 7 píxeles de largo y da la vuelta entera.
        for (int y = 22; y <= 23; y++) {
            img.setPixelRGBA(55, y, light);            // canto de arriba
            img.setPixelRGBA(56, y, dark);             // canto de abajo
        }
        for (int y = 27; y <= 30; y++) {
            for (int x = 50; x <= 51; x++) img.setPixelRGBA(x, y, y == 27 ? light : orange);   // una cara
            for (int x = 59; x <= 60; x++) img.setPixelRGBA(x, y, y == 27 ? light : orange);   // la otra
        }
        ResourceLocation id = Voley.id("dyn/dolphin_ribbon");
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        ribbon = id;
        return id;
    }
}
