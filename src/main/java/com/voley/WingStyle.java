package com.voley;

/**
 * Forma de las alas del pegaso. La 0 (plumas) es la natural; las otras solo se eligen con el editor de genes.
 * Cada ala es una fila de columnas planas colgadas del brazo; las finas se solapan un poco para no dejar
 * rendijas, pero cada columna va en su propio nivel de altura para que nunca compartan plano.
 */
public final class WingStyle {
    public static final WingStyle FEATHERS = new WingStyle("feathers", "textures/entity/pegasus_wing.png", 32, 10, 3f, 1.65f, 0.6f, 1f,
            new float[]{8, 8, 10, 10, 12, 12, 13, 13, 12, 10}, new float[10],
            new int[]{0, 0, 22, 22, 48, 48, 78, 78, 48, 22}, null, null, 0, 0.16f, 0.35f, 0.1f, 0.075f, 0.03f, true, 2f, 0, 16, 20, 16);
    public static final WingStyle BAT = new WingStyle("bat", "textures/entity/pegasus_wing_bat.png", 80, 8, 2.4f, 2f, 1f, 0.6f,
            new float[]{12, 9, 13, 9, 13, 8, 12, 5}, new float[]{-1, -1, -1, -1, -1, -1, -1, -1},
            new int[8], null, null, 0, 0.7f, 0.8f, 0.04f, 0.05f, 0.02f, false, 1f, 0, 64, 20, 64);
    public static final WingStyle BUTTERFLY = new WingStyle("butterfly", "textures/entity/pegasus_wing_butterfly.png", 64, 8, 2.4f, 2f, 1f, 0.6f,
            new float[]{5, 6, 8, 9, 9, 8, 7, 4}, new float[]{0, -1, -2, -3, -4, -4, -4, -2},
            new int[8], new float[]{5, 7, 7, 5, 2, 0, 0, 0}, new float[]{5, 5, 6, 6, 5, 0, 0, 0}, 0, 0.7f, 0.8f, 0.05f, 0.045f, 0.02f, false, 0f, 0, 0, 0, 0);
    public static final WingStyle DRAGONFLY = new WingStyle("dragonfly", "textures/entity/pegasus_wing_dragonfly.png", 64, 6, 2.8f, 2.4f, 1.2f, 0.5f,
            new float[]{4, 5, 5, 5, 4, 3}, new float[]{0, 0, -1, -1, 0, 1},
            new int[6], new float[]{4, 5, 5, 5, 4, 3}, new float[]{6, 6, 7, 7, 8, 8}, 1.3f, 0.6f, 0.7f, 0.06f, 0.06f, 0.02f, false, 0f, 0, 0, 0, 0);
    public static final WingStyle[] ALL = {FEATHERS, BAT, BUTTERFLY, DRAGONFLY};

    public final String name;
    public final String texture;
    public final int texH;
    public final int count;
    /** Ancho de columna, separación entre columnas, centro de la primera columna y grosor. */
    public final float width, step, x0, thick;
    /** Largo y comienzo (en z) de la columna; segundo tramo opcional (largo, comienzo) y su altura. */
    public final float[] len, z0, len2, z02;
    public final int[] u;
    public final float y2;
    /** Escalonado en altura de columnas alternas al abrir, y apilado al plegar. */
    public final float stagger, stack;
    public final float openBase, openStep, foldFan;
    public final boolean coverts;
    public final float boneThick;
    public final int boneU, boneV, foreU, foreV;
    /** Número de columnas que cuelgan del brazo (el resto cuelga del antebrazo). */
    public final int split;

    private WingStyle(String name, String texture, int texH, int count, float width, float step, float x0, float thick,
            float[] len, float[] z0, int[] u, float[] len2, float[] z02, float y2, float stagger, float stack,
            float openBase, float openStep, float foldFan, boolean coverts, float boneThick, int boneU, int boneV, int foreU, int foreV) {
        this.name = name;
        this.texture = texture;
        this.texH = texH;
        this.count = count;
        this.width = width;
        this.step = step;
        this.x0 = x0;
        this.thick = thick;
        this.len = len;
        this.z0 = z0;
        this.u = u;
        this.len2 = len2 == null ? new float[count] : len2;
        this.z02 = z02 == null ? new float[count] : z02;
        this.y2 = y2;
        this.stagger = stagger;
        this.stack = stack;
        this.openBase = openBase;
        this.openStep = openStep;
        this.foldFan = foldFan;
        this.coverts = coverts;
        this.boneThick = boneThick;
        this.boneU = boneU;
        this.boneV = boneV;
        this.foreU = foreU;
        this.foreV = foreV;
        int n = 0;
        while (n < count && x0 + step * n < 8f) n++;
        this.split = n;
    }

    public boolean hasBone() {
        return boneThick > 0;
    }
}
