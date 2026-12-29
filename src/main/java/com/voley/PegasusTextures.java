package com.voley;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Texturas del pegaso. El cuerpo parte de la textura del caballo blanco de siempre y la tiñe por zonas
 * (pelo, crin y cola); lo que ya trae color (silla, cascos, bridas) se queda como está.
 * Las alas parten de una textura de plumas en grises y se tiñen enteras.
 */
public final class PegasusTextures {
    private static final ResourceLocation HORSE = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_white.png");

    private static final Map<Long, ResourceLocation> BODIES = new HashMap<>();
    private static final Map<Integer, ResourceLocation> WINGS = new HashMap<>();
    private static final NativeImage[] WING_BASES = new NativeImage[WingStyle.ALL.length];
    private static NativeImage horse;

    private PegasusTextures() {
    }

    private static NativeImage read(ResourceLocation path) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(path).open()) {
            return NativeImage.read(in);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + path, e);
        }
    }

    private static int tint(int abgr, int rgb, int reference) {
        int alpha = abgr >>> 24;
        int gray = ((abgr & 255) + ((abgr >> 8) & 255) + ((abgr >> 16) & 255)) / 3;
        // Un poco más de contraste para que los colores oscuros no queden planos.
        float g = Math.max(40f, reference + (gray - reference) * 1.35f);
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * g / reference));
        int gr = Math.min(255, (int) (((rgb >> 8) & 255) * g / reference));
        int b = Math.min(255, (int) ((rgb & 255) * g / reference));
        return (alpha << 24) | (b << 16) | (gr << 8) | r;
    }

    /** Ojos y fosas nasales conservan siempre su color, sea cual sea el del cuerpo. */
    private static boolean isEyeOrNostril(int x, int y) {
        if (y == 21) return x == 3 || x == 4 || x == 15 || x == 16;
        return (y == 30 || y == 31) && (x == 5 || x == 8);
    }

    /** Las cuatro patas comparten la zona x 48-63, y 21-36 de la textura del caballo. */
    private static boolean isLeg(int x, int y) {
        return x >= 48 && y >= 21 && y <= 36;
    }

    /**
     * Patas: el ruido claro/oscuro de la textura original se rebaja (si no, al teñir se ven puntos de otro color)
     * y los cascos, que en el original son marrones, toman un tono oscuro del propio color del pelo.
     */
    private static int legPixel(int abgr, int rgb, int y) {
        int alpha = abgr >>> 24;
        int gray = ((abgr & 255) + ((abgr >> 8) & 255) + ((abgr >> 16) & 255)) / 3;
        if (y == 34 || y == 35) {
            float k = (y == 34 ? 0.34f : 0.46f) + (gray / 255f - 0.3f) * 0.1f;
            int r = Math.min(255, (int) (((rgb >> 16) & 255) * k));
            int g = Math.min(255, (int) (((rgb >> 8) & 255) * k));
            int b = Math.min(255, (int) ((rgb & 255) * k));
            return (alpha << 24) | (b << 16) | (g << 8) | r;
        }
        // Los tonos claros se aplanan hacia el medio; los oscuros (juntas) se dejan.
        int flat = gray >= 120 ? 190 + (int) ((gray - 190) * 0.4f) : gray;
        return tint((alpha << 24) | (flat << 16) | (flat << 8) | flat, rgb, 200);
    }

    private static boolean saturated(int abgr) {
        int r = abgr & 255;
        int g = (abgr >> 8) & 255;
        int b = (abgr >> 16) & 255;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max > 0 && (max - min) * 100 / max > 14;
    }

    // ---- aspectos especiales: fuego azul y alma condenada ----

    private static final Map<Integer, ResourceLocation> SKINS = new HashMap<>();

    private static int abgr(int rgb) {
        return 0xFF000000 | ((rgb & 255) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 255);
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 1023) / 1023f;
    }

    /** Ruido suave entre 0 y 1. */
    private static float noise(float x, float y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        float fx = x - ix, fy = y - iy;
        float top = hash(ix, iy) * (1 - fx) + hash(ix + 1, iy) * fx;
        float bottom = hash(ix, iy + 1) * (1 - fx) + hash(ix + 1, iy + 1) * fx;
        return top * (1 - fy) + bottom * fy;
    }

    private static int gray(int abgr) {
        return ((abgr & 255) + ((abgr >> 8) & 255) + ((abgr >> 16) & 255)) / 3;
    }

    /** Color de un píxel del cuerpo y, en glow[0], el que brilla en la oscuridad (0: no brilla). */
    private static int skinPixel(int skin, int x, int y, float shade, int[] glow) {
        boolean fire = skin == PegasusGenes.SKIN_FIRE;
        boolean mane = x >= 42 && (x < 48 ? y >= 36 : y >= 37) && y <= 53;
        boolean bodySide = y >= 54 && (x < 22 || (x >= 32 && x < 54));
        glow[0] = 0;
        // Ojos encendidos; en el alma, hundidos en una cuenca negra.
        if (isEyeOrNostril(x, y)) {
            if (y != 21) return 0x05070C;
            int eye = fire ? 0xE8FFFF : 0xC6FF6A;
            glow[0] = eye;
            return eye;
        }
        if (!fire && y >= 20 && y <= 22 && ((x >= 2 && x <= 5) || (x >= 14 && x <= 17))) return 0x07100A;
        if (isLeg(x, y)) {
            if (fire) {
                // Llamas que suben desde los cascos.
                float t = (y - 25) / 10f + (noise(x * 0.9f, y * 0.35f) - 0.5f) * 0.8f;
                if (y >= 34 && y <= 35) t = 1f;
                int rgb = t < 0.5f ? mix(0x0A1238, 0x1E6BFF, t * 2) : mix(0x1E6BFF, 0xB8F6FF, (t - 0.5f) * 2);
                if (t > 0.5f) glow[0] = rgb;
                return rgb;
            }
            // Patas negras, fundidas arriba con el verde.
            int black = mix(0x050706, 0x16211A, noise(x * 0.8f, y * 0.5f));
            return y <= 24 ? black : y <= 27 ? mix(black, 0x1F4A30, (27 - y) / 3f) : black;
        }
        if (fire) {
            float n = noise(x * 0.55f, y * 0.2f) * 0.75f + noise(x * 1.3f, y * 0.7f) * 0.25f;
            if (bodySide) n += ((y - 54) / 9f - 0.5f) * 0.55f;
            if (mane) {
                int rgb = mix(0x1E7BFF, 0xE8FFFF, noise(x * 0.9f, y * 0.45f) * 1.4f - 0.2f);
                glow[0] = rgb;
                return rgb;
            }
            int rgb = n < 0.45f ? mix(0x070D2C, 0x102A7A, n / 0.45f)
                    : n < 0.65f ? mix(0x102A7A, 0x1E7BFF, (n - 0.45f) * 5) : mix(0x1E7BFF, 0x9BF2FF, (n - 0.65f) * 4);
            if (n > 0.55f) glow[0] = rgb;
            return mix(0, rgb, 0.45f + 0.55f * shade);
        }
        if (mane) {
            float n = noise(x * 0.8f, y * 0.35f);
            int rgb = mix(0x08140E, 0x1F5A3A, n);
            if (n > 0.66f) glow[0] = rgb = 0x86FFB0;
            return rgb;
        }
        float n = noise(x * 0.3f, y * 0.3f) * 0.7f + noise(x * 0.9f, y * 0.9f) * 0.3f;
        int rgb = mix(0x24493A, 0x6FC48A, n * 1.5f - 0.25f);
        // Costillas marcadas en los costados.
        if (bodySide && y >= 55 && y <= 61 && x % 3 == 0 && x != 0) return 0x0D1F15;
        // Grietas por las que se escapa la luz.
        float crack = noise(x * 0.45f + 40, y * 0.45f);
        if (Math.abs(crack - 0.5f) < 0.022f) {
            glow[0] = 0x9CFFB0;
            return 0xB8FFC8;
        }
        return mix(0, rgb, 0.4f + 0.6f * shade);
    }

    private static ResourceLocation register(String name, NativeImage img) {
        ResourceLocation id = Voley.id("dyn/" + name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        return id;
    }

    /** Cuerpo de un aspecto especial (glow: solo lo que brilla). */
    public static ResourceLocation skinBody(int skin, boolean glow) {
        int key = skin * 2 + (glow ? 1 : 0);
        ResourceLocation found = SKINS.get(key);
        if (found != null) return found;
        if (horse == null) horse = read(HORSE);
        NativeImage img = new NativeImage(horse.getWidth(), horse.getHeight(), true);
        int[] shine = new int[1];
        for (int y = 0; y < horse.getHeight(); y++) {
            for (int x = 0; x < horse.getWidth(); x++) {
                int p = horse.getPixelRGBA(x, y);
                boolean tack = !isLeg(x, y) && !isEyeOrNostril(x, y) && (saturated(p) || (y < 22 && x >= 26));
                if ((p >>> 24) == 0 || tack) {
                    img.setPixelRGBA(x, y, glow ? 0 : p);
                    continue;
                }
                int rgb = skinPixel(skin, x, y, Math.min(1f, gray(p) / 225f), shine);
                img.setPixelRGBA(x, y, glow ? (shine[0] == 0 ? 0 : abgr(shine[0])) : abgr(rgb));
            }
        }
        found = register("pegasus_skin_" + key, img);
        SKINS.put(key, found);
        return found;
    }

    /** Alas de un aspecto especial, sobre la forma que tenga. */
    public static ResourceLocation skinWing(int type, int skin) {
        int key = 100 + type * 8 + skin;
        ResourceLocation found = SKINS.get(key);
        if (found != null) return found;
        if (WING_BASES[type] == null) WING_BASES[type] = read(Voley.id(WingStyle.ALL[type].texture));
        NativeImage wing = WING_BASES[type];
        NativeImage img = new NativeImage(wing.getWidth(), wing.getHeight(), true);
        boolean fire = skin == PegasusGenes.SKIN_FIRE;
        for (int y = 0; y < wing.getHeight(); y++) {
            for (int x = 0; x < wing.getWidth(); x++) {
                int p = wing.getPixelRGBA(x, y);
                // Las del alma van rotas, con jirones.
                if ((p >>> 24) == 0 || (!fire && noise(x * 0.45f, y * 0.45f) > 0.74f)) continue;
                float v = gray(p) / 255f + (noise(x * 0.35f, y * 0.35f) - 0.5f) * 0.6f;
                int rgb = fire
                        ? (v < 0.6f ? mix(0x081040, 0x1E6BFF, v / 0.6f) : mix(0x1E6BFF, 0xD8FCFF, (v - 0.6f) * 2.5f))
                        : (v < 0.6f ? mix(0x050A07, 0x2F7A4A, v / 0.6f) : mix(0x2F7A4A, 0xB4F8C6, (v - 0.6f) * 2.5f));
                img.setPixelRGBA(x, y, (p & 0xFF000000) | (abgr(rgb) & 0xFFFFFF));
            }
        }
        found = register("pegasus_skin_wing_" + type + "_" + skin, img);
        SKINS.put(key, found);
        return found;
    }

    public static ResourceLocation body(int coat, int mane) {
        long key = ((long) coat << 8) | mane;
        ResourceLocation found = BODIES.get(key);
        if (found != null) return found;
        if (horse == null) horse = read(HORSE);
        NativeImage img = new NativeImage(horse.getWidth(), horse.getHeight(), true);
        int coatRgb = PegasusGenes.color(coat);
        int maneRgb = PegasusGenes.color(mane);
        for (int y = 0; y < horse.getHeight(); y++) {
            for (int x = 0; x < horse.getWidth(); x++) {
                int p = horse.getPixelRGBA(x, y);
                if ((p >>> 24) != 0 && isLeg(x, y)) {
                    img.setPixelRGBA(x, y, legPixel(p, coatRgb, y));
                    continue;
                }
                if ((p >>> 24) == 0 || saturated(p) || (y < 22 && x >= 26) || isEyeOrNostril(x, y)) {
                    img.setPixelRGBA(x, y, p);
                    continue;
                }
                int rgb = coatRgb;
                boolean maneArea = x >= 42 && (x < 48 ? y >= 36 : y >= 37) && y <= 53;
                if (maneArea) rgb = maneRgb;
                img.setPixelRGBA(x, y, tint(p, rgb, 200));
            }
        }
        ResourceLocation id = Voley.id("dyn/pegasus_body_" + coat + "_" + mane);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        BODIES.put(key, id);
        return id;
    }

    /** Textura de las alas de una forma (0 plumas, 1 murciélago...) teñida con un color de la paleta. */
    public static ResourceLocation wing(int type, int color) {
        int key = type * 64 + color;
        ResourceLocation found = WINGS.get(key);
        if (found != null) return found;
        if (WING_BASES[type] == null) WING_BASES[type] = read(Voley.id(WingStyle.ALL[type].texture));
        NativeImage wing = WING_BASES[type];
        NativeImage img = new NativeImage(wing.getWidth(), wing.getHeight(), true);
        int rgb = PegasusGenes.color(color);
        for (int y = 0; y < wing.getHeight(); y++) {
            for (int x = 0; x < wing.getWidth(); x++) {
                int p = wing.getPixelRGBA(x, y);
                img.setPixelRGBA(x, y, (p >>> 24) == 0 ? 0 : tint(p, rgb, 170));
            }
        }
        ResourceLocation id = Voley.id("dyn/pegasus_wing_" + type + "_" + color);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        WINGS.put(key, id);
        return id;
    }
}
