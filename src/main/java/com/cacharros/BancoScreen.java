package com.cacharros;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class BancoScreen extends AbstractContainerScreen<BancoMenu> {
    private static final ResourceLocation TEXTURE = Cacharros.id("textures/gui/banco.png");
    private Button repair;

    public BancoScreen(BancoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        repair = addRenderableWidget(Button.builder(Component.translatable("gui.cacharros.banco.reparar"),
                        button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0))
                .bounds(leftPos + 88, topPos + 34, 72, 18).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        repair.active = menu.repairPercent() > 0;
        super.render(graphics, mouseX, mouseY, partial);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        int percent = menu.repairPercent();
        Component text = percent > 0
                ? Component.translatable("gui.cacharros.banco.preview", percent)
                : Component.translatable("gui.cacharros.banco.ayuda");
        graphics.drawString(font, text, 35, 56, percent > 0 ? 0x2e7d32 : 0x707070, false);
    }
}
