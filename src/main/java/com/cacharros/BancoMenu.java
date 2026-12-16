package com.cacharros;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BancoMenu extends AbstractContainerMenu {
    private static final int ITEM = 0;
    private static final int MATERIAL = 1;

    private final Container container = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ContainerLevelAccess access;

    public BancoMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public BancoMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Banco.MENU, id);
        this.access = access;
        addSlot(new Slot(container, ITEM, 35, 34) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.isDamageableItem();
            }
        });
        addSlot(new Slot(container, MATERIAL, 62, 34));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    /** Porcentaje de durabilidad que devolvería el material actual; 0 si no se puede reparar. */
    public int repairPercent() {
        ItemStack tool = container.getItem(ITEM);
        ItemStack material = container.getItem(MATERIAL);
        if (tool.isEmpty() || material.isEmpty() || !tool.isDamageableItem() || !tool.isDamaged()) return 0;
        if (material.is(Armors.ESENCIA)) return 100;
        if (material.is(Armors.CHISPA)) return 50;
        return tool.getItem().isValidRepairItem(tool, material) ? 25 : 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int percent = repairPercent();
        if (id != 0 || percent == 0) return false;
        ItemStack tool = container.getItem(ITEM);
        int restore = Mth.ceil(tool.getMaxDamage() * percent / 100f);
        tool.setDamageValue(Math.max(0, tool.getDamageValue() - restore));
        container.getItem(MATERIAL).shrink(1);
        container.setChanged();
        access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.4f);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
        });
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < 2) {
                if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
            } else if (stack.isDamageableItem() && !slots.get(ITEM).hasItem()) {
                if (!moveItemStackTo(stack, ITEM, ITEM + 1, false)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, MATERIAL, MATERIAL + 1, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, Banco.BLOCK);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, container));
    }
}
