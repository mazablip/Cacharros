package com.voley.mixin;

import com.voley.TabSections;
import com.voley.Voley;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Barras de sección de la pestaña de vóley: se dibujan sobre su fila y sus huecos no responden. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeSectionsMixin {
    @Inject(method = "renderLabels", at = @At("TAIL"))
    private void voley$bars(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        var slots = ((AbstractContainerScreen<?>) (Object) this).getMenu().slots;
        var font = Minecraft.getInstance().font;
        for (int i = 0; i < 45 && i < slots.size(); i += 9) {
            Slot slot = slots.get(i);
            String id = TabSections.sectionOf(slot.getItem());
            if (id == null) continue;
            int x = slot.x - 1;
            int y = slot.y - 1;
            graphics.blit(Voley.id("textures/gui/section/" + id + ".png"), x, y, 0, 0, 162, 18, 162, 18);
            Component title = Component.translatable("itemGroup.voley.section." + id);
            graphics.drawString(font, title, x + 81 - font.width(title) / 2, y + 5, 0xFFF4D8, true);
        }
    }

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void voley$noPick(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
        if (slot != null && slot.getItem().is(Voley.TAB_SPACER)) ci.cancel();
    }

    @Inject(method = "getTooltipFromContainerItem", at = @At("HEAD"), cancellable = true)
    private void voley$noTooltip(ItemStack stack, CallbackInfoReturnable<List<Component>> cir) {
        if (stack.is(Voley.TAB_SPACER)) cir.setReturnValue(List.of());
    }
}
