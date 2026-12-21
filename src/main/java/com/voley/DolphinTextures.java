package com.voley;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Textura del delfín de vóley: la del delfín de siempre con un pequeño parche naranja en la cola. */
public final class DolphinTextures {
    private static final ResourceLocation VANILLA = ResourceLocation.withDefaultNamespace("textures/entity/dolphin.png");
    private static ResourceLocation patched;

    private DolphinTextures() {
    }

    public static ResourceLocation patched() {
        if (patched != null) return patched;
        NativeImage img;
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(VANILLA).open()) {
            img = NativeImage.read(in);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + VANILLA, e);
        }
        int orange = 0xFF3C78E6;  // ABGR: naranja (230,120,60)
        int light = 0xFF5AA0F5;   // ABGR: naranja claro
        // Cara superior de la cola y las dos caras laterales, hacia la mitad del largo.
        for (int x = 12; x <= 13; x++) for (int y = 22; y <= 23; y++) img.setPixelRGBA(x, y, orange);
        img.setPixelRGBA(12, 22, light);
        for (int x = 4; x <= 6; x++) for (int y = 31; y <= 32; y++) img.setPixelRGBA(x, y, orange);
        img.setPixelRGBA(4, 31, light);
        for (int x = 19; x <= 21; x++) for (int y = 31; y <= 32; y++) img.setPixelRGBA(x, y, orange);
        img.setPixelRGBA(21, 31, light);
        ResourceLocation id = Voley.id("dyn/dolphin_patched");
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        patched = id;
        return id;
    }
}
