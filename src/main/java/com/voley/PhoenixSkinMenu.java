package com.voley;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** El editor de genes sobre un fénix: solo elige su aspecto. Cada botón es un aspecto. */
public class PhoenixSkinMenu extends AbstractContainerMenu {
    /** Aspecto e id del ave (en dos mitades: los datos del menú viajan de 16 en 16 bits). */
    private final ContainerData data;
    private final Phoenix phoenix;

    public PhoenixSkinMenu(int id, Inventory inventory) {
        this(id, new SimpleContainerData(3), null);
    }

    public PhoenixSkinMenu(int id, Inventory inventory, Phoenix phoenix) {
        this(id, new ContainerData() {
            @Override
            public int get(int index) {
                return index == 0 ? phoenix.skin() : index == 1 ? phoenix.getId() & 0xFFFF : phoenix.getId() >>> 16;
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        }, phoenix);
    }

    private PhoenixSkinMenu(int id, ContainerData data, Phoenix phoenix) {
        super(Voley.PHOENIX_MENU, id);
        this.data = data;
        this.phoenix = phoenix;
        addDataSlots(data);
    }

    public int skin() {
        return data.get(0);
    }

    public int entityId() {
        return (data.get(1) & 0xFFFF) | (data.get(2) << 16);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (phoenix == null || !phoenix.isAlive() || !player.getAbilities().instabuild) return false;
        if (id < 0 || id >= PegasusGenes.PHOENIX_SKINS) return false;
        phoenix.setSkin(id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return phoenix == null || (phoenix.isAlive() && player.distanceToSqr(phoenix) <= 144 && player.getAbilities().instabuild);
    }
}
