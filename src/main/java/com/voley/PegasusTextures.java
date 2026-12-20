package com.voley;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Texturas del pegaso: pinta la máscara (pelo, crin, alas, tobillos) con los colores de sus genes sobre el sombreado base. */
public final class PegasusTextures {
    private record Key(int coat, int mane, int wings, int socks) {
    }

    private static final Map<Key, ResourceLocation> CACHE = new HashMap<>();
    private static NativeImage base;
    private static NativeImage mask;

    private PegasusTextures() {
    }

    private static NativeImage read(String name) {
        ResourceLocation path = Voley.id("textures/entity/" + name + ".png");
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(path).open()) {
            return NativeImage.read(in);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + path, e);
        }
    }

    public static ResourceLocation get(int coat, int mane, int wings, int socks) {
        Key key = new Key(coat, mane, wings, socks);
        ResourceLocation found = CACHE.get(key);
        if (found != null) return found;
        if (base == null) {
            base = read("pegasus_base");
            mask = read("pegasus_mask");
        }
        int[] colors = {PegasusGenes.color(coat), PegasusGenes.color(mane), PegasusGenes.color(wings), PegasusGenes.color(socks)};
        NativeImage img = new NativeImage(base.getWidth(), base.getHeight(), true);
        for (int y = 0; y < base.getHeight(); y++) {
            for (int x = 0; x < base.getWidth(); x++) {
                int p = base.getPixelRGBA(x, y);
                int alpha = p >>> 24;
                if (alpha == 0) {
                    img.setPixelRGBA(x, y, 0);
                    continue;
                }
                int m = mask.getPixelRGBA(x, y);
                int mr = m & 255;
                int mg = (m >> 8) & 255;
                int mb = (m >> 16) & 255;
                int region = -1;
                if (mr > 200 && mg < 60 && mb < 60) region = 0;
                else if (mg > 200 && mr < 60 && mb < 60) region = 1;
                else if (mb > 200 && mr < 60 && mg < 60) region = 2;
                else if (mr > 200 && mg > 200 && mb < 60) region = 3;
                if (region < 0) {
                    img.setPixelRGBA(x, y, p);
                    continue;
                }
                int shade = p & 255;
                int c = colors[region];
                int r = Math.min(255, ((c >> 16) & 255) * shade / 175);
                int g = Math.min(255, ((c >> 8) & 255) * shade / 175);
                int b = Math.min(255, (c & 255) * shade / 175);
                img.setPixelRGBA(x, y, (alpha << 24) | (b << 16) | (g << 8) | r);
            }
        }
        ResourceLocation id = Voley.id("dyn/pegasus_" + coat + "_" + mane + "_" + wings + "_" + socks);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        CACHE.put(key, id);
        return id;
    }
}
