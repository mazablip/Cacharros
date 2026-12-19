package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Interfaz de la mesa de pelotas: la pelota a la izquierda y seis barras a la derecha. */
public class TuneBenchScreen extends AbstractContainerScreen<TuneBenchMenu> {
    private static final int[] GROUP_X = {124, 188};
    private static final int HEADER_Y = 17;
    private static final int VALUE_Y = 27;
    private static final int UP_Y = 36;
    private static final int TRACK_Y = 47;
    private static final int TRACK_H = 56;
    private static final int DOWN_Y = 105;
    private static final int LABEL_Y = 117;
    private static final int BAR_W = 12;
    private static final int[] GROUP_COLOR = {0xFF3F8EDB, 0xFFE0643A};
    private static final String[] PARAMS = {"weight", "slide", "air"};

    private int dragging = -1;

    public TuneBenchScreen(TuneBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 250;
        imageHeight = 228;
        titleLabelX = 9;
        titleLabelY = 6;
        inventoryLabelX = 37;
        inventoryLabelY = 136;
    }

    private int barX(int i) {
        return GROUP_X[i / 3] + (i % 3) * 18 + 3;
    }

    private boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }

    /** Barra cuya columna (flechas, valor y pista) está bajo el ratón, o -1. */
    private int column(double mx, double my) {
        for (int i = 0; i < BallTune.N; i++) {
            if (in(mx, my, barX(i) - 3, UP_Y, BAR_W + 6, DOWN_Y + 9 - UP_Y)) return i;
        }
        return -1;
    }

    private void send(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void setFromMouse(int i, double my) {
        double t = 1 - (my - topPos - TRACK_Y) / (TRACK_H - 1);
        int value = Math.max(0, Math.min(100, (int) Math.round(t * 100)));
        if (value != menu.value(i)) send(TuneBenchMenu.SET_BASE + i * 101 + value);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < BallTune.N; i++) {
                if (in(mx, my, barX(i), UP_Y, BAR_W, 9)) {
                    send(TuneBenchMenu.STEP_BASE + i * 2 + 1);
                    return true;
                }
                if (in(mx, my, barX(i), DOWN_Y, BAR_W, 9)) {
                    send(TuneBenchMenu.STEP_BASE + i * 2);
                    return true;
                }
                if (in(mx, my, barX(i) - 2, TRACK_Y - 2, BAR_W + 4, TRACK_H + 4)) {
                    dragging = i;
                    setFromMouse(i, my);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) {
            setFromMouse(dragging, my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int i = column(mx, my);
        if (i >= 0 && sy != 0) {
            send(TuneBenchMenu.STEP_BASE + i * 2 + (sy > 0 ? 1 : 0));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
        int i = -1;
        for (int k = 0; k < BallTune.N; k++) {
            if (in(mx, my, barX(k) - 3, LABEL_Y - 1, BAR_W + 6, 8)) i = k;
        }
        if (i >= 0) {
            String p = PARAMS[i % 3];
            g.renderComponentTooltip(font, List.of(
                    Component.translatable("gui.voley.bench." + (i < 3 ? "serve" : "spike")).append(": ")
                            .append(Component.translatable("gui.voley.bench." + p)).append(" " + menu.value(i)),
                    Component.translatable("gui.voley.bench." + p + ".hint").withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
            return;
        }
        for (int group = 0; group < 2; group++) {
            if (in(mx, my, GROUP_X[group], HEADER_Y - 3, 54, 12)) {
                g.renderComponentTooltip(font, List.of(
                        Component.translatable("gui.voley.bench." + (group == 0 ? "serve" : "spike") + ".hint")
                                .withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
            }
        }
    }

    // ---------- dibujo ----------

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int fill, int light, int dark) {
        g.fill(x, y, x + w, y + h, 0xFF2B1D12);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, light);
        g.fill(x + 1, y + 1, x + 3, y + h - 1, light);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, dark);
        g.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, dark);
    }

    private static void slotBox(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF5A4630);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD9C7A0);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFF3D6);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFF3D6);
    }

    private static void small(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int cx, int y, int color) {
        small(g, font, text, cx, y, color, 0.7f);
    }

    private static void small(GuiGraphics g, net.minecraft.client.gui.Font font, String text, int cx, int y, int color, float scale) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.scale(scale, scale, 1);
        int w = font.width(text);
        g.drawString(font, text, Math.round((cx - w * scale / 2) / scale), Math.round(y / scale), color, false);
        pose.popPose();
    }

    private static void triangle(GuiGraphics g, int cx, int y, boolean up, int color) {
        for (int k = 0; k < 4; k++) {
            int row = up ? y + k : y + 3 - k;
            g.fill(cx - k, row, cx + k + 1, row + 1, color);
        }
    }

    /** Golpe de prueba de saque (azul) y de remate (naranja) con la física actual, sobre la arena. */
    private void drawFlights(GuiGraphics g, int x, int y) {
        int[] values = new int[BallTune.N];
        for (int i = 0; i < values.length; i++) values[i] = menu.value(i);
        final int left = x + 11;
        final int ground = y + 94;
        final int top = y + 18;
        final int right = x + 106;
        final double px = 3.0;
        final double py = 4.0;
        g.fill(left, ground, right, ground + 1, 0xFF9C7B3F);
        for (int m = 0; m <= 30; m += 5) {
            int tx = left + (int) Math.round(m * px);
            if (tx < right) g.fill(tx, ground, tx + 1, ground + 2, 0xFF9C7B3F);
        }
        small(g, font, I18n.get("gui.voley.bench.prueba"), x + 82, y + 88, 0xFF7A5A28, 0.5f);
        for (int profile = 0; profile < 2; profile++) {
            int color = GROUP_COLOR[profile];
            int n = 0;
            for (double[] p : BallTune.flight(values, profile, menu.ballSize())) {
                int sx = left + (int) Math.round(p[0] * px);
                int sy = ground - (int) Math.round(p[1] * py);
                if (sx >= right) break;
                if (sy < top || (n++ % 3) != 0) continue;
                g.fill(sx, sy, sx + 2, sy + 2, color);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos;
        int y = topPos;
        panel(g, x, y, imageWidth, imageHeight, 0xFFE9D8B4, 0xFFFFF1CF, 0xFFC4AE82);

        // Escaparate de la pelota.
        g.fill(x + 8, y + 16, x + 108, y + 98, 0xFF2B1D12);
        g.fillGradient(x + 9, y + 17, x + 107, y + 70, 0xFF9AD3F0, 0xFFD9F1FB);
        g.fill(x + 9, y + 70, x + 107, y + 97, 0xFFE8C98A);
        g.fill(x + 9, y + 70, x + 107, y + 72, 0xFFC9A765);

        drawFlights(g, x, y);

        float bob = (float) Math.sin((minecraft.level != null ? minecraft.level.getGameTime() : 0) / 10.0 + partial / 10.0) * 2;
        ItemStack preview = menu.previewStack();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + 58 - 24, y + 42 - 24 + bob, 0);
        pose.scale(3f, 3f, 1);
        g.renderFakeItem(preview, 0, 0);
        pose.popPose();
        if (menu.peculiarRejected()) {
            small(g, font, I18n.get("gui.voley.bench.peculiar_un_tinte"), x + 58, y + 68, 0xFFB02E26, 0.6f);
        } else if (menu.dyeRejected()) {
            String text = I18n.get("gui.voley.bench.solo_basica");
            small(g, font, text, x + 58, y + 68, 0xFFB02E26, 0.6f);
        }

        // Ranuras.
        small(g, font, I18n.get("gui.voley.bench.ball"), x + 17, y + 101, 0xFF5A4630, 0.6f);
        small(g, font, I18n.get("gui.voley.bench.pattern"), x + 38, y + 101, 0xFF5A4630, 0.6f);
        small(g, font, I18n.get("gui.voley.bench.dyes"), x + 74, y + 101, 0xFF5A4630, 0.6f);
        small(g, font, I18n.get("gui.voley.bench.result"), x + 111, y + 101, 0xFF5A4630, 0.6f);
        for (Slot slot : menu.slots) slotBox(g, x + slot.x - 1, y + slot.y - 1);
        // Flecha hacia el resultado.
        for (int c = 0; c < 3; c++) g.fill(x + 101 + c, y + 119 - (2 - c), x + 102 + c, y + 120 + (2 - c), 0xFF5A4630);

        // Grupos de barras.
        for (int group = 0; group < 2; group++) {
            int gx = x + GROUP_X[group];
            panel(g, gx - 2, y + 12, 58, 114, 0xFFF4E8CB, 0xFFFFFAEB, 0xFFD9C79E);
            int color = GROUP_COLOR[group];
            String name = I18n.get("gui.voley.bench." + (group == 0 ? "serve" : "spike"));
            g.drawString(font, name, gx + 27 - font.width(name) / 2, y + HEADER_Y, color & 0xFFFFFF | 0xFF000000, false);
        }
        for (int i = 0; i < BallTune.N; i++) {
            int bx = x + barX(i);
            int color = GROUP_COLOR[i / 3];
            int value = menu.value(i);
            // pista
            g.fill(bx, y + TRACK_Y, bx + BAR_W, y + TRACK_Y + TRACK_H, 0xFF4A3A28);
            g.fill(bx + 1, y + TRACK_Y + 1, bx + BAR_W - 1, y + TRACK_Y + TRACK_H - 1, 0xFF7A6548);
            int fillH = Math.round((TRACK_H - 2) * value / 100f);
            g.fill(bx + 1, y + TRACK_Y + TRACK_H - 1 - fillH, bx + BAR_W - 1, y + TRACK_Y + TRACK_H - 1, color);
            g.fill(bx + 1, y + TRACK_Y + TRACK_H - 1 - fillH, bx + 3, y + TRACK_Y + TRACK_H - 1, 0x55FFFFFF);
            // marca del valor normal (50)
            g.fill(bx - 2, y + TRACK_Y + TRACK_H / 2, bx + BAR_W + 2, y + TRACK_Y + TRACK_H / 2 + 1, 0xAA2B1D12);
            // tirador
            int hy = y + TRACK_Y + TRACK_H - 3 - fillH;
            g.fill(bx - 2, hy, bx + BAR_W + 2, hy + 5, 0xFF2B1D12);
            g.fill(bx - 1, hy + 1, bx + BAR_W + 1, hy + 4, 0xFFFFF3D6);
            // flechas
            boolean upHover = in(mx, my, barX(i), UP_Y, BAR_W, 9);
            boolean downHover = in(mx, my, barX(i), DOWN_Y, BAR_W, 9);
            g.fill(bx, y + UP_Y, bx + BAR_W, y + UP_Y + 9, upHover ? 0xFFFFF3D6 : 0xFFD9C7A0);
            g.fill(bx, y + DOWN_Y, bx + BAR_W, y + DOWN_Y + 9, downHover ? 0xFFFFF3D6 : 0xFFD9C7A0);
            triangle(g, bx + BAR_W / 2, y + UP_Y + 2, true, 0xFF5A4630);
            triangle(g, bx + BAR_W / 2, y + DOWN_Y + 3, false, 0xFF5A4630);
            // número y nombre
            String number = Integer.toString(value);
            g.drawString(font, number, bx + BAR_W / 2 - font.width(number) / 2, y + VALUE_Y, 0xFF3A2A18, false);
            small(g, font, I18n.get("gui.voley.bench." + PARAMS[i % 3]), bx + BAR_W / 2, y + LABEL_Y + 1, 0xFF5A4630, 0.55f);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xFF3A2A18, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF3A2A18, false);
    }

    private static final class I18n {
        static String get(String key) {
            return net.minecraft.client.resources.language.I18n.get(key);
        }
    }
}
