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
