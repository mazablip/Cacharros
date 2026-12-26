package com.voley;

/** Montura que se inclina al volar: su jinete se dibuja girado con ella ({@link PegasusSeat}). */
public interface TiltedMount {
    /** Alabeo en grados (positivo = hacia la derecha). */
    float bank(float partialTick);

    /** Cabeceo en grados (positivo = morro arriba). */
    float tilt(float partialTick);

    /** Altura (bloques) del centro alrededor del que se inclina. */
    float pivot();
}
