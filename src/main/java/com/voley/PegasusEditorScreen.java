package com.voley;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;

/**
 * Editor de genes: pestañas de parte (pelo, crin, alas, marcas), cuadrícula de colores o lista de marcas,
 * estadísticas que se fijan pulsando el segmento, y botones de azar y máximo. Todo se elige con un clic.
 */
public class PegasusEditorScreen extends AbstractContainerScreen<PegasusEditorMenu> {
    private static final String[] PARTS = {"coat", "mane", "wings", "markings", "shape", "skin"};
    private static final int[] TAB_X = {0, 29, 56, 83, 121, 155};
    private static final int[] TAB_W = {28, 26, 26, 37, 33, 29};
    private static final String[] STATS = {"speed", "jump", "flight", "stamina"};

    /** Zona pulsable: rectángulo, botón del menú que dispara y texto emergente. */
    private record Cell(int x, int y, int w, int h, int id, Component tip) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Cell> cells = new ArrayList<>();

    public PegasusEditorScreen(PegasusEditorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 300;
        imageHeight = 236;
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Cell c : cells) {
                if (c.hit(mx, my)) {
                    press(c.id);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, Component label, int id, int mx, int my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        PegasusUi.panel(g, x, y, w, h, hover ? 0xFF6A5293 : 0xFF54407A, 0xFF8168B0, 0xFF3A2B54, 0xFF1A1228);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, PegasusUi.INK, false);
        cells.add(new Cell(x, y, w, h, id, null));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        cells.clear();
        int x = leftPos;
        int y = topPos;
        PegasusUi.panel(g, x, y, imageWidth, imageHeight, 0xFF3A2B54, 0xFF5A4580, 0xFF2B1F3F, 0xFF1A1228);
        g.drawString(font, title, x + 8, y + 7, PegasusUi.INK, false);

        // Vista previa
        PegasusUi.inset(g, x + 8, y + 20, 92, 96, 0xFF22183A, 0xFF1A1228);
        if (minecraft.level != null && minecraft.level.getEntity(menu.value(PegasusEditorMenu.ENTITY)) instanceof LivingEntity pegasus) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 21, x + 99, y + 115, 30, 0.0625f, mouseX, mouseY, pegasus);
        }
        button(g, x + 8, y + 120, 92, 17, Component.translatable("gui.voley.editor.random"), PegasusEditorMenu.RANDOM, mouseX, mouseY);
        button(g, x + 8, y + 140, 92, 17, Component.translatable("gui.voley.editor.max"), PegasusEditorMenu.MAX, mouseX, mouseY);

        // Pestañas de parte
        int selected = menu.selectedPart();
        for (int i = 0; i < 6; i++) {
            int tx = x + 108 + TAB_X[i];
            int tw = TAB_W[i];
            boolean on = i == selected;
            boolean hover = mouseX >= tx && mouseX < tx + tw && mouseY >= y + 20 && mouseY < y + 38;
            PegasusUi.panel(g, tx, y + 20, tw, 18, on ? 0xFF7C5CB8 : hover ? 0xFF54407A : 0xFF45346A,
                    on ? 0xFFA588E0 : 0xFF6A5293, 0xFF2B1F3F, on ? 0xFFD9C4FF : 0xFF1A1228);
            Component name = Component.translatable("gui.voley.editor.tab." + PARTS[i]);
            g.drawString(font, name, tx + (tw - font.width(name)) / 2, y + 25, on ? 0xFFFFFFFF : PegasusUi.MUTED, false);
            cells.add(new Cell(tx, y + 20, tw, 18, PegasusEditorMenu.selectButton(i), null));
        }

        // Cuadrícula de colores o lista de marcas
        int current = selected == PegasusEditorMenu.SKIN ? menu.value(10)
                : selected == PegasusEditorMenu.SHAPE ? menu.value(9) : menu.value(selected);
        PegasusUi.inset(g, x + 108, y + 42, 184, 115, 0xFF22183A, 0xFF1A1228);
        if (selected >= PegasusGenes.MARKINGS) {
            boolean shapes = selected == PegasusEditorMenu.SHAPE;
            boolean skins = selected == PegasusEditorMenu.SKIN;
            String key = skins ? "pegasus.skin." : shapes ? "pegasus.wing." : "pegasus.marking.";
            int count = skins ? PegasusGenes.SKIN_COUNT : shapes ? WingStyle.ALL.length : PegasusGenes.MARKING_COUNT;
            for (int i = 0; i < count; i++) {
                int ry = y + 45 + i * 22;
                boolean on = i == current;
                boolean hover = mouseX >= x + 111 && mouseX < x + 289 && mouseY >= ry && mouseY < ry + 20;
                g.fill(x + 111, ry, x + 289, ry + 20, on ? 0xFF7C5CB8 : hover ? 0xFF45346A : 0xFF2E2442);
                if (on) g.renderOutline(x + 111, ry, 178, 20, 0xFFD9C4FF);
                g.drawString(font, Integer.toString(i), x + 119, ry + 6, on ? 0xFFFFFFFF : PegasusUi.MUTED, false);
                g.drawString(font, Component.translatable(key + i), x + 138, ry + 6, on ? 0xFFFFFFFF : PegasusUi.INK, false);
                cells.add(new Cell(x + 111, ry, 178, 20, PegasusEditorMenu.valueButton(i), Component.translatable(key + i)));
            }
        } else {
            for (int i = 0; i < PegasusGenes.CHOOSABLE; i++) {
                int cx = x + 111 + (i % 5) * 36;
                int cy = y + 45 + (i / 5) * 27;
                boolean on = i == current;
                g.fill(cx, cy, cx + 34, cy + 25, on ? 0xFFFFFFFF : 0xFF1A1228);
                g.fill(cx + 1, cy + 1, cx + 33, cy + 24, 0xFF000000 | PegasusGenes.color(i));
                if (on) g.renderOutline(cx - 1, cy - 1, 36, 27, 0xFFD9C4FF);
                cells.add(new Cell(cx, cy, 34, 25, PegasusEditorMenu.valueButton(i), Component.translatable("pegasus.color." + i)));
            }
        }

        // Estadísticas: pulsa un segmento para fijar el valor; el hueco de la izquierda es el 0.
        g.fill(x + 8, y + 162, x + imageWidth - 8, y + 163, 0xFF5A4580);
        for (int i = 0; i < 4; i++) {
            int row = y + 168 + i * 16;
            int value = menu.value(4 + i);
            g.drawString(font, Component.translatable("gui.voley.editor." + STATS[i]), x + 8, row + 2, PegasusUi.INK, false);
            boolean zeroHover = mouseX >= x + 88 && mouseX < x + 98 && mouseY >= row && mouseY < row + 12;
            g.fill(x + 88, row, x + 98, row + 12, value == 0 ? 0xFF7C5CB8 : zeroHover ? 0xFF54407A : 0xFF2E2442);
            g.drawString(font, "0", x + 91, row + 2, value == 0 ? 0xFFFFFFFF : PegasusUi.MUTED, false);
            cells.add(new Cell(x + 88, row, 10, 12, PegasusEditorMenu.statSet(i, 0), Component.literal("0")));
            for (int v = 1; v <= PegasusGenes.MAX_STAT; v++) {
                int sx = x + 100 + (v - 1) * 10;
                boolean hover = mouseX >= sx && mouseX < sx + 9 && mouseY >= row && mouseY < row + 12;
                if (v <= value) {
                    g.fillGradient(sx, row, sx + 9, row + 12, PegasusUi.STAT_TOP[i], PegasusUi.STAT_BOTTOM[i]);
                } else {
                    g.fill(sx, row, sx + 9, row + 12, hover ? 0xFF54407A : 0xFF2A2040);
                }
                cells.add(new Cell(sx, row, 9, 12, PegasusEditorMenu.statSet(i, v), Component.literal(v + "/" + PegasusGenes.MAX_STAT)));
            }
            String text = value + "/" + PegasusGenes.MAX_STAT;
            g.drawString(font, text, x + imageWidth - 8 - font.width(text), row + 2, PegasusUi.STAT_TOP[i], false);
        }
    }


    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        for (Cell c : cells) {
            if (c.tip != null && c.hit(mouseX, mouseY)) {
                g.renderTooltip(font, c.tip, mouseX, mouseY);
                break;
            }
        }
        renderTooltip(g, mouseX, mouseY);
    }
}
