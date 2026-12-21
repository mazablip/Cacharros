package com.voley;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Piel de foca: la textura del delfín pasada a gris pardo con el vientre claro y manchas oscuras en el lomo. */
public final class SealTextures {
    private static final ResourceLocation VANILLA = ResourceLocation.withDefaultNamespace("textures/entity/dolphin.png");
    private static ResourceLocation skin;

    private SealTextures() {
    }

    private static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0xFFFF;
    }

    public static ResourceLocation skin() {
        if (skin != null) return skin;
        NativeImage img;
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(VANILLA).open()) {
            img = NativeImage.read(in);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + VANILLA, e);
        }
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getPixelRGBA(x, y);
                int alpha = p >>> 24;
                if (alpha == 0) continue;
                int r = p & 255;
                int g = (p >> 8) & 255;
                int b = (p >> 16) & 255;
                // Los ojos (negro y blanco puros) se quedan como están.
                if ((r == 0 && g == 0 && b == 0) || (r == 255 && g == 255 && b == 255)) continue;
                float t = Math.max(0f, Math.min(1f, ((r + g + b) / 3f - 120f) / 100f));
                float cr = 78 + (216 - 78) * t;
                float cg = 72 + (208 - 72) * t;
                float cb = 70 + (196 - 70) * t;
                // Manchas de 2x2 píxeles, solo donde el pelaje es oscuro (lomo).
                if (t < 0.6f && hash(x / 2, y / 2) % 6 == 0) {
                    cr *= 0.62f;
                    cg *= 0.62f;
                    cb *= 0.62f;
                }
                img.setPixelRGBA(x, y, (alpha << 24) | ((int) cb << 16) | ((int) cg << 8) | (int) cr);
            }
        }
        ResourceLocation id = Voley.id("dyn/seal");
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        skin = id;
        return id;
    }
}
