package com.voley;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Ficha de ADN del pegaso: vista previa, estadísticas en barras, tiempo de vuelo, colores y marcas. */
public class PegasusDnaScreen extends AbstractContainerScreen<PegasusDnaMenu> {
    private static final String[] STATS = {"speed", "jump", "flight", "stamina"};
    private static final String[] PARTS = {"coat", "mane", "wings"};

    public PegasusDnaScreen(PegasusDnaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 236;
        imageHeight = 178;
    }

    private Pegasus pegasus() {
        if (minecraft != null && minecraft.level != null && minecraft.level.getEntity(menu.value(PegasusEditorMenu.ENTITY)) instanceof Pegasus p) return p;
        return null;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        PegasusUi.panel(g, x, y, imageWidth, imageHeight, 0xFF3A2B54, 0xFF5A4580, 0xFF2B1F3F, 0xFF1A1228);
        g.drawString(font, title, x + 8, y + 7, PegasusUi.INK, false);
        Pegasus pegasus = pegasus();
        // Estado
        Component state = pegasus == null ? Component.empty()
                : Component.translatable(pegasus.isBaby() ? "gui.voley.dna.baby" : pegasus.isTamed() ? "gui.voley.dna.tamed" : "gui.voley.dna.wild");
        g.drawString(font, state, x + imageWidth - 8 - font.width(state), y + 7, PegasusUi.MUTED, false);

        // Vista previa
        PegasusUi.inset(g, x + 8, y + 20, 76, 96, 0xFF22183A, 0xFF1A1228);
        if (pegasus != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 21, x + 83, y + 115, 26, 0.0625f, mouseX, mouseY, pegasus);
            Component health = Component.translatable("gui.voley.dna.health", Math.round(pegasus.getHealth()), Math.round(pegasus.getMaxHealth()));
            g.drawString(font, health, x + 8 + (76 - font.width(health)) / 2, y + 120, 0xFFFF8FA3, false);
        }

        // Estadísticas
        for (int i = 0; i < 4; i++) {
            int row = y + 20 + i * 23;
            int value = menu.value(4 + i);
            g.drawString(font, Component.translatable("gui.voley.editor." + STATS[i]), x + 92, row, PegasusUi.INK, false);
            String text = value + "/" + PegasusGenes.MAX_STAT;
            g.drawString(font, text, x + imageWidth - 8 - font.width(text), row, PegasusUi.STAT_TOP[i], false);
            PegasusUi.inset(g, x + 91, row + 10, 138, 9, 0xFF22183A, 0xFF1A1228);
            PegasusUi.segments(g, x + 92, row + 11, 8, 7, 1, value, i);
        }
        int seconds = Math.round(PegasusGenes.flightTicks(menu.value(4 + PegasusGenes.STAMINA)) / 20f);
        g.drawString(font, Component.translatable("gui.voley.dna.flight_time", seconds), x + 92, y + 114, PegasusUi.MUTED, false);

        // Colores y marcas
        g.fill(x + 8, y + 132, x + imageWidth - 8, y + 133, 0xFF5A4580);
        for (int i = 0; i < 3; i++) {
            int cx = x + 8 + i * 74;
            int index = menu.value(i);
            g.drawString(font, Component.translatable("gui.voley.editor." + PARTS[i]), cx, y + 137, PegasusUi.MUTED, false);
            PegasusUi.inset(g, cx, y + 148, 12, 12, 0xFF000000 | PegasusGenes.color(index), 0xFF1A1228);
            g.drawString(font, Component.translatable("pegasus.color." + index), cx + 16, y + 150, PegasusUi.INK, false);
        }
        g.drawString(font, Component.translatable("gui.voley.editor.markings"), x + 8, y + 164, PegasusUi.MUTED, false);
        Component marking = Component.translatable("pegasus.marking." + menu.value(PegasusGenes.MARKINGS));
        g.drawString(font, marking, x + 8 + font.width(Component.translatable("gui.voley.editor.markings")) + 6, y + 164, PegasusUi.INK, false);
        if (menu.value(9) > 0) {
            Component shape = Component.translatable("gui.voley.dna.wing_shape", Component.translatable("pegasus.wing." + menu.value(9)));
            g.drawString(font, shape, x + imageWidth - 8 - font.width(shape), y + 164, 0xFFD9C4FF, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
