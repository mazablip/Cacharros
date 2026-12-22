package com.voley;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Menú de solo lectura del analizador de ADN: sin ranuras ni botones, solo valores sincronizados. */
public class PegasusDnaMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final Pegasus pegasus;

    public PegasusDnaMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainerData(PegasusEditorMenu.COUNT), null);
    }

    public PegasusDnaMenu(int id, Inventory inventory, Pegasus pegasus) {
        this(id, inventory, GeneEditorItem.dataFor(pegasus), pegasus);
    }

    private PegasusDnaMenu(int id, Inventory inventory, ContainerData data, Pegasus pegasus) {
        super(Voley.DNA_MENU, id);
        this.data = data;
        this.pegasus = pegasus;
        addDataSlots(data);
    }

    /** 0-3 colores y marcas, 4-7 estadísticas, 8 id de la entidad. */
    public int value(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return pegasus == null || (pegasus.isAlive() && player.distanceToSqr(pegasus) <= 64);
    }
}
