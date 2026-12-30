package com.voley;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;

/** Aspectos del fénix: el ave a la izquierda y un botón por aspecto. */
public class PhoenixSkinScreen extends AbstractContainerScreen<PhoenixSkinMenu> {
    private static final int[] SWATCH = {0xFFF2720A, 0xFF22A8FF, 0xFF3E9A5A, 0xFFC8F0FF, 0xFF7A24B0};

    public PhoenixSkinScreen(PhoenixSkinMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 280;
        imageHeight = 176;
    }

    private boolean over(double mx, double my, int row) {
        int x = leftPos + 146;
        int y = topPos + 22 + row * 30;
        return mx >= x && mx < x + 126 && my >= y && my < y + 26;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; button == 0 && i < PegasusGenes.PHOENIX_SKINS; i++) {
            if (over(mx, my, i)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        PegasusUi.panel(g, x, y, imageWidth, imageHeight, 0xFF3A2B54, 0xFF5A4580, 0xFF2B1F3F, 0xFF1A1228);
        g.drawString(font, title, x + 8, y + 7, PegasusUi.INK, false);
        PegasusUi.inset(g, x + 8, y + 20, 132, 148, 0xFF22183A, 0xFF1A1228);
        if (minecraft.level != null && minecraft.level.getEntity(menu.entityId()) instanceof LivingEntity phoenix) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 9, y + 21, x + 139, y + 167, 22, 0.0625f, mouseX, mouseY, phoenix);
        }
        for (int i = 0; i < PegasusGenes.PHOENIX_SKINS; i++) {
            int by = y + 22 + i * 30;
            boolean on = i == menu.skin();
            PegasusUi.panel(g, x + 146, by, 126, 26, on ? 0xFF7C5CB8 : over(mouseX, mouseY, i) ? 0xFF54407A : 0xFF45346A,
                    on ? 0xFFA588E0 : 0xFF6A5293, 0xFF2B1F3F, on ? 0xFFD9C4FF : 0xFF1A1228);
            g.fill(x + 153, by + 7, x + 165, by + 19, SWATCH[i]);
            g.drawString(font, Component.translatable("pegasus.skin." + i), x + 172, by + 9, on ? 0xFFFFFFFF : PegasusUi.INK, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
}
