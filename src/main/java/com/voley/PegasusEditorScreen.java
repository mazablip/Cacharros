package com.voley;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;

/** Editor de genes: color de cada parte con < >, estadísticas con - +, y una vista previa del pegaso. */
public class PegasusEditorScreen extends AbstractContainerScreen<PegasusEditorMenu> {
    private static final String[] PARTS = {"coat", "mane", "wings", "markings"};
    private static final String[] STATS = {"speed", "jump", "flight", "stamina"};

    public PegasusEditorScreen(PegasusEditorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 276;
        imageHeight = 208;
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void add(int x, int y, int w, String text, int id) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> press(id)).bounds(leftPos + x, topPos + y, w, 18).build());
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 4; i++) {
            int y = 34 + i * 22;
            add(74, y, 16, "<", PegasusEditorMenu.colorButton(i, false));
            add(118, y, 16, ">", PegasusEditorMenu.colorButton(i, true));
        }
        for (int i = 0; i < 4; i++) {
            int y = 134 + i * 16;
            add(74, y, 16, "-", PegasusEditorMenu.statButton(i, false));
            add(170, y, 16, "+", PegasusEditorMenu.statButton(i, true));
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        int ink = 0xFFEDE3F7;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1F1530);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFF4B3770);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 3, 0xFF6A5293);
        g.fill(x + 1, y + imageHeight - 3, x + imageWidth - 1, y + imageHeight - 1, 0xFF352650);
        g.drawString(font, title, x + 10, y + 8, ink, false);
        g.drawString(font, Component.translatable("gui.voley.editor.colors"), x + 10, y + 22, 0xFFC9B6E8, false);
        for (int i = 0; i < 4; i++) {
            int row = y + 34 + i * 22;
            int index = menu.value(i);
            g.drawString(font, Component.translatable("gui.voley.editor." + PARTS[i]), x + 10, row + 5, ink, false);
            g.fill(x + 92, row - 1, x + 116, row + 19, 0xFF1F1530);
            if (i == PegasusGenes.MARKINGS) {
                g.fill(x + 93, row, x + 115, row + 18, 0xFFEDE3F7);
                g.drawString(font, Integer.toString(index), x + 102, row + 5, 0xFF1F1530, false);
                g.drawString(font, Component.translatable("pegasus.marking." + index), x + 140, row + 5, ink, false);
            } else {
                g.fill(x + 93, row, x + 115, row + 18, 0xFF000000 | PegasusGenes.color(index));
                g.drawString(font, Component.translatable("pegasus.color." + index), x + 140, row + 5, ink, false);
            }
        }
        g.drawString(font, Component.translatable("gui.voley.editor.stats"), x + 10, y + 122, 0xFFC9B6E8, false);
        for (int i = 0; i < 4; i++) {
            int row = y + 134 + i * 16;
            int value = menu.value(4 + i);
            g.drawString(font, Component.translatable("gui.voley.editor." + STATS[i]), x + 10, row + 5, ink, false);
            g.fill(x + 92, row + 3, x + 168, row + 15, 0xFF1F1530);
            g.fill(x + 93, row + 4, x + 93 + value * 5, row + 14, 0xFFB57CFF);
            g.drawString(font, value + "/" + PegasusGenes.MAX_STAT, x + 192, row + 5, ink, false);
        }
        // Vista previa del pegaso que se está editando.
        g.fill(x + 200, y + 22, x + 268, y + 120, 0xFF2A1D42);
        if (minecraft.level != null && minecraft.level.getEntity(menu.value(PegasusEditorMenu.ENTITY)) instanceof LivingEntity pegasus) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 200, y + 22, x + 268, y + 120, 24, 0.0625f, mouseX, mouseY, pegasus);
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
