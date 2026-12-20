package com.voley;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

/** Ajustes del marcador: puntos para ganar, ganar por 2, confeti, colores y marcador manual. */
public class ScoreboardScreen extends AbstractContainerScreen<ScoreboardMenu> {
    private static final int[] ROW = {22, 44, 66, 88, 110, 132, 162};
    private Button winByTwo;
    private Button confetti;
    private Button lock;

    public ScoreboardScreen(ScoreboardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 220;
        imageHeight = 208;
    }

    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private Button add(int x, int y, int w, String text, int id) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> press(id)).bounds(leftPos + x, topPos + y, w, 18).build());
    }

    @Override
    protected void init() {
        super.init();
        add(104, ROW[0], 20, "-5", ScoreboardMenu.TARGET_M5);
        add(126, ROW[0], 20, "-1", ScoreboardMenu.TARGET_M1);
        add(180, ROW[0], 20, "+1", ScoreboardMenu.TARGET_P1);
        addRenderableWidget(Button.builder(Component.literal("+5"), b -> press(ScoreboardMenu.TARGET_P5)).bounds(leftPos + 202, topPos + ROW[0], 14, 18).build());
        winByTwo = add(104, ROW[1], 112, "", ScoreboardMenu.WIN_BY_TWO);
        confetti = add(104, ROW[2], 112, "", ScoreboardMenu.CONFETTI);
        lock = add(104, ROW[3], 112, "", ScoreboardMenu.LOCK);
        add(104, ROW[4], 20, "<", ScoreboardMenu.COLOR_L_PREV);
        add(196, ROW[4], 20, ">", ScoreboardMenu.COLOR_L_NEXT);
        add(104, ROW[5], 20, "<", ScoreboardMenu.COLOR_R_PREV);
        add(196, ROW[5], 20, ">", ScoreboardMenu.COLOR_R_NEXT);
        add(10, ROW[6], 20, "-", ScoreboardMenu.LEFT_M);
        add(66, ROW[6], 20, "+", ScoreboardMenu.LEFT_P);
        add(104, ROW[6], 20, "-", ScoreboardMenu.RIGHT_M);
        add(160, ROW[6], 20, "+", ScoreboardMenu.RIGHT_P);
        addRenderableWidget(Button.builder(Component.translatable("gui.voley.scoreboard.reset"), b -> press(ScoreboardMenu.RESET))
                .bounds(leftPos + 10, topPos + 184, 200, 18).build());
    }

    private static Component yesNo(boolean on) {
        return Component.translatable(on ? "gui.voley.scoreboard.yes" : "gui.voley.scoreboard.no");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        winByTwo.setMessage(yesNo(menu.value(ScoreboardBlockEntity.WIN_BY_TWO) != 0));
        confetti.setMessage(yesNo(menu.value(ScoreboardBlockEntity.CONFETTI) != 0));
        lock.setMessage(yesNo(menu.value(ScoreboardBlockEntity.LOCK) != 0));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2E2418);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC9BC9C);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + 3, 0xFFD8CCAF);
        g.fill(x + 1, y + imageHeight - 3, x + imageWidth - 1, y + imageHeight - 1, 0xFFA39574);
        int ink = 0xFF4A3B2A;
        g.drawString(font, title, x + 10, y + 8, ink, false);
        String[] labels = {"gui.voley.scoreboard.target", "gui.voley.scoreboard.win_by_two", "gui.voley.scoreboard.confetti",
                "gui.voley.scoreboard.lock", "gui.voley.scoreboard.color_left", "gui.voley.scoreboard.color_right", "gui.voley.scoreboard.score"};
        for (int i = 0; i < labels.length - 1; i++) {
            g.drawString(font, Component.translatable(labels[i]), x + 10, y + ROW[i] + 5, ink, false);
        }
        g.drawString(font, Component.translatable(labels[6]), x + 10, y + ROW[6] - 11 + 0, ink, false);
        g.drawCenteredString(font, String.valueOf(menu.value(ScoreboardBlockEntity.TARGET) == 0
                ? "-" : String.valueOf(menu.value(ScoreboardBlockEntity.TARGET))), x + 163, y + ROW[0] + 5, 0xFF2E2418);
        drawColor(g, x + 128, y + ROW[4], menu.value(ScoreboardBlockEntity.COLOR_L));
        drawColor(g, x + 128, y + ROW[5], menu.value(ScoreboardBlockEntity.COLOR_R));
        g.drawCenteredString(font, String.valueOf(menu.value(ScoreboardBlockEntity.LEFT)), x + 48, y + ROW[6] + 5,
                0xFF000000 | Voley.rgb(DyeColor.byId(menu.value(ScoreboardBlockEntity.COLOR_L))));
        g.drawCenteredString(font, String.valueOf(menu.value(ScoreboardBlockEntity.RIGHT)), x + 142, y + ROW[6] + 5,
                0xFF000000 | Voley.rgb(DyeColor.byId(menu.value(ScoreboardBlockEntity.COLOR_R))));
    }

    private void drawColor(GuiGraphics g, int x, int y, int color) {
        DyeColor dye = DyeColor.byId(color);
        g.fill(x - 1, y - 1, x + 67, y + 19, 0xFF4A3B2A);
        g.fill(x, y, x + 66, y + 18, 0xFF000000 | Voley.rgb(dye));
        Component name = Component.translatable("color.minecraft." + dye.getName());
        int rgb = Voley.rgb(dye);
        int light = (rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255);
        g.drawCenteredString(font, name, x + 33, y + 5, light > 390 ? 0xFF1E1E1E : 0xFFFFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
}
