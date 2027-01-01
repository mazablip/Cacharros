package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;

/**
 * Malla lisa y continua (la genera tools/shark.py) que se deforma vértice a vértice: nado en onda de la cabeza a la
 * cola y boca que pasa de cerrada a un aro abierto. Al no haber piezas sueltas, no quedan huecos.
 */
public class SharkModel extends EntityModel<Shark> {
    /** Rejilla de filas x columnas. Por vértice: posición cerrada (3), abierta (3), u, v y cuánto aletea. */
    private static final class Surface {
        final int rows, cols, side;
        final float[] data;
        final float[] pos, normal;

        Surface(int rows, int cols, int side) {
            this.rows = rows;
            this.cols = cols;
            this.side = side;
            data = new float[rows * cols * 9];
            pos = new float[rows * cols * 3];
            normal = new float[rows * cols * 3];
        }
    }

    private static final Surface[] SURFACES = load();

    private static Surface[] load() {
        try (InputStream stream = SharkModel.class.getResourceAsStream("/assets/voley/shark_mesh.bin")) {
            DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(stream));
            Surface[] surfaces = new Surface[in.readInt()];
            for (int s = 0; s < surfaces.length; s++) {
                Surface surface = new Surface(in.readInt(), in.readInt(), in.readByte());
                for (int i = 0; i < surface.data.length; i++) surface.data[i] = in.readFloat();
                surfaces[s] = surface;
            }
            return surfaces;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private float phase, sway, gape;

    @Override
    public void setupAnim(Shark shark, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float partial = age - shark.tickCount;
        phase = shark.phase(partial);
        sway = shark.sway(partial);
        gape = Mth.clamp(shark.gape(partial) * (1 + Mth.sin(age * 0.08f) * 0.04f), 0, 1);
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        PoseStack.Pose pose = stack.last();
        for (Surface surface : SURFACES) {
            deform(surface);
            normals(surface);
            for (int i = 0; i < surface.rows - 1; i++) {
                for (int j = 0; j < surface.cols - 1; j++) {
                    int a = i * surface.cols + j, b = a + surface.cols;
                    vertex(surface, a, pose, buffer, light, overlay, color);
                    vertex(surface, b, pose, buffer, light, overlay, color);
                    vertex(surface, b + 1, pose, buffer, light, overlay, color);
                    vertex(surface, a + 1, pose, buffer, light, overlay, color);
                }
            }
        }
    }

    private static void vertex(Surface s, int v, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay,
            int color) {
        buffer.addVertex(pose, s.pos[v * 3] / 16, s.pos[v * 3 + 1] / 16, s.pos[v * 3 + 2] / 16)
                .setColor(color)
                .setUv(s.data[v * 9 + 6], s.data[v * 9 + 7])
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, s.normal[v * 3], s.normal[v * 3 + 1], s.normal[v * 3 + 2]);
    }

    /** Igual que deform() en tools/shark.py. */
    private void deform(Surface s) {
        for (int v = 0; v < s.rows * s.cols; v++) {
            int d = v * 9;
            float x = Mth.lerp(gape, s.data[d], s.data[d + 3]);
            float y = Mth.lerp(gape, s.data[d + 1], s.data[d + 4]);
            float z = Mth.lerp(gape, s.data[d + 2], s.data[d + 5]);
            float k = Mth.clamp((z + 40) / 115, 0, 1);
            s.pos[v * 3] = x + sway * (0.8f - 3 * k + 13 * k * k) * Mth.sin(phase - z * 0.045f);
            s.pos[v * 3 + 1] = y + s.data[d + 8] * Mth.sin(phase * 0.5f) * 2.5f;
            s.pos[v * 3 + 2] = z;
        }
    }

    /** Normales suaves a partir de los vecinos de la rejilla. */
    private static void normals(Surface s) {
        int cols = s.cols;
        for (int i = 0; i < s.rows; i++) {
            for (int j = 0; j < cols; j++) {
                int up = (Math.max(i - 1, 0) * cols + j) * 3, down = (Math.min(i + 1, s.rows - 1) * cols + j) * 3;
                int left = (i * cols + Math.max(j - 1, 0)) * 3, right = (i * cols + Math.min(j + 1, cols - 1)) * 3;
                float ax = s.pos[down] - s.pos[up], ay = s.pos[down + 1] - s.pos[up + 1], az = s.pos[down + 2] - s.pos[up + 2];
                float bx = s.pos[right] - s.pos[left], by = s.pos[right + 1] - s.pos[left + 1],
                        bz = s.pos[right + 2] - s.pos[left + 2];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float length = Math.max(Mth.sqrt(nx * nx + ny * ny + nz * nz), 1e-6f) * s.side;
                int n = (i * cols + j) * 3;
                s.normal[n] = nx / length;
                s.normal[n + 1] = ny / length;
                s.normal[n + 2] = nz / length;
            }
        }
    }
}
