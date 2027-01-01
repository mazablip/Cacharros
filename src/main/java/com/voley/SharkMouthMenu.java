package com.voley;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** La boca del tiburón: 27 huecos de los que solo se puede sacar. */
public class SharkMouthMenu extends AbstractContainerMenu {
    private final Shark shark;

    public SharkMouthMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(Shark.MOUTH_SIZE), null);
    }

    public SharkMouthMenu(int id, Inventory inventory, Shark shark) {
        this(id, inventory, shark.mouth, shark);
    }

    private SharkMouthMenu(int id, Inventory inventory, Container mouth, Shark shark) {
        super(Voley.SHARK_MENU, id);
        this.shark = shark;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(mouth, col + row * 9, 8 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    /** Con shift se saca de la boca; hacia ella no entra nada. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= Shark.MOUTH_SIZE || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, Shark.MOUTH_SIZE, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return shark == null || (shark.isAlive() && player.distanceToSqr(shark) <= 64);
    }
}
