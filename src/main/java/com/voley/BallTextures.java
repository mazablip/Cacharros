package com.voley;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.platform.NativeImage;

/** Texturas de pelotas personalizadas: pinta la máscara con los tres colores y la guarda. */
public final class BallTextures {
    private record Key(int pattern, int a, int b, int c) {
    }

    private static final Map<Key, ResourceLocation> CACHE = new HashMap<>();
    private static final Map<Integer, NativeImage> MASKS = new HashMap<>();

    private BallTextures() {
    }

    public static ResourceLocation get(int pattern, int a, int b, int c) {
        Key key = new Key(pattern, a, b, c);
        ResourceLocation found = CACHE.get(key);
        if (found != null) return found;
        NativeImage src = mask(pattern);
        NativeImage img = new NativeImage(src.getWidth(), src.getHeight(), true);
        int[] col = {a, b, c};
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getPixelRGBA(x, y);
                int alpha = p >>> 24;
                if (alpha == 0) {
                    img.setPixelRGBA(x, y, 0);
                    continue;
                }
                int[] w = {p & 255, (p >> 8) & 255, (p >> 16) & 255};
                int r = 0;
                int g = 0;
                int bl = 0;
                for (int k = 0; k < 3; k++) {
                    r += ((col[k] >> 16) & 255) * w[k] / 255;
                    g += ((col[k] >> 8) & 255) * w[k] / 255;
                    bl += (col[k] & 255) * w[k] / 255;
                }
                r = Math.min(255, r);
                g = Math.min(255, g);
                bl = Math.min(255, bl);
                img.setPixelRGBA(x, y, (255 << 24) | (bl << 16) | (g << 8) | r);
            }
        }
        ResourceLocation id = Voley.id("dyn/ball_p" + pattern + "_" + Integer.toHexString(a) + "_" + Integer.toHexString(b) + "_" + Integer.toHexString(c));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        CACHE.put(key, id);
        return id;
    }

    private static NativeImage mask(int pattern) {
        NativeImage found = MASKS.get(pattern);
        if (found != null) return found;
        String name = BallPatterns.mask(pattern);
        ResourceLocation path = Voley.id("textures/entity/ball_mask" + (name == null ? "" : "_" + name) + ".png");
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(path).open()) {
            NativeImage image = NativeImage.read(in);
            MASKS.put(pattern, image);
            return image;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + path, e);
        }
    }
}
