package com.voley;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Menú del editor de genes. Sin ranuras: botones y valores sincronizados. */
public class PegasusEditorMenu extends AbstractContainerMenu {
    public static final int COUNT = 9;
    public static final int ENTITY = 8;

    /** Botón de color: 1 + parte * 2 + (0 anterior, 1 siguiente). */
    public static int colorButton(int part, boolean next) {
        return 1 + part * 2 + (next ? 1 : 0);
    }

    /** Botón de estadística: 20 + estadística * 2 + (0 menos, 1 más). */
    public static int statButton(int stat, boolean plus) {
        return 20 + stat * 2 + (plus ? 1 : 0);
    }

    private final ContainerData data;
    private final Pegasus pegasus;

    public PegasusEditorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainerData(COUNT), null);
    }

    public PegasusEditorMenu(int id, Inventory inventory, Pegasus pegasus) {
        this(id, inventory, GeneEditorItem.dataFor(pegasus), pegasus);
    }

    private PegasusEditorMenu(int id, Inventory inventory, ContainerData data, Pegasus pegasus) {
        super(Voley.EDITOR_MENU, id);
        this.data = data;
        this.pegasus = pegasus;
        addDataSlots(data);
    }

    public int value(int index) {
        return data.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (pegasus == null || !pegasus.isAlive() || !player.getAbilities().instabuild) return false;
        if (id >= 1 && id <= 8) {
            int part = (id - 1) / 2;
            int step = (id - 1) % 2 == 0 ? -1 : 1;
            pegasus.setColor(part, pegasus.color(part) + step);
            return true;
        }
        if (id >= 20 && id <= 27) {
            int stat = (id - 20) / 2;
            int step = (id - 20) % 2 == 0 ? -1 : 1;
            pegasus.setStat(stat, pegasus.stat(stat) + step);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return pegasus == null || (pegasus.isAlive() && player.distanceToSqr(pegasus) <= 64 && player.getAbilities().instabuild);
    }
}
