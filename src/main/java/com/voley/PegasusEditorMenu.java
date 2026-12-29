package com.voley;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Menú del editor de genes. Sin ranuras: botones y valores sincronizados. */
public class PegasusEditorMenu extends AbstractContainerMenu {
    public static final int COUNT = 11;
    public static final int ENTITY = 8;

    /** Botón de color: 1 + parte * 2 + (0 anterior, 1 siguiente). */
    public static int colorButton(int part, boolean next) {
        return 1 + part * 2 + (next ? 1 : 0);
    }

    /** Botón de estadística: 20 + estadística * 2 + (0 menos, 1 más). */
    public static int statButton(int stat, boolean plus) {
        return 20 + stat * 2 + (plus ? 1 : 0);
    }

    /** Selecciona la parte (0-3) cuyo valor se elige en la cuadrícula: 10 + parte. */
    public static int selectButton(int part) {
        return 10 + part;
    }

    /** Fija el valor de la parte seleccionada (color o marca): 30 + valor. */
    public static int valueButton(int value) {
        return 30 + value;
    }

    /** Fija una estadística directamente: 50 + estadística * 16 + valor (0-15). */
    public static int statSet(int stat, int value) {
        return 50 + stat * 16 + value;
    }

    /** Pestaña de la forma de las alas (se guarda como "parte" 4 en la selección). */
    public static final int SHAPE = 4;

    /** Pestaña de los aspectos especiales ("parte" 5). */
    public static final int SKIN = 5;

    /** Tira colores, marcas y estadísticas al azar. */
    public static final int RANDOM = 120;
    /** Todas las estadísticas al máximo. */
    public static final int MAX = 121;

    private final ContainerData data;
    private final SimpleContainerData selected = new SimpleContainerData(1);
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
        addDataSlots(selected);
    }

    /** Parte seleccionada en la cuadrícula (0 pelo, 1 crin, 2 alas, 3 marcas, 4 forma de las alas). */
    public int selectedPart() {
        return selected.get(0);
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
        if (id >= 10 && id <= 15) {
            selected.set(0, id - 10);
            return true;
        }
        if (id >= 30 && id < 50) {
            int part = selected.get(0);
            int value = id - 30;
            if (part == SHAPE) {
                if (value >= WingStyle.ALL.length) return false;
                pegasus.setWingType(value);
                return true;
            }
            if (part == SKIN) {
                if (value >= PegasusGenes.SKIN_COUNT) return false;
                pegasus.setSkin(value);
                return true;
            }
            if (value >= PegasusGenes.range(part)) return false;
            // Elegir un color quita el aspecto especial, que lo taparía.
            pegasus.setSkin(PegasusGenes.SKIN_NONE);
            pegasus.setColor(part, value);
            return true;
        }
        if (id >= 50 && id < 114) {
            pegasus.setStat((id - 50) / 16, (id - 50) % 16);
            return true;
        }
        if (id == RANDOM) {
            pegasus.setSkin(PegasusGenes.SKIN_NONE);
            int[] colors = PegasusGenes.rollColors(pegasus.getRandom());
            for (int i = 0; i < 4; i++) pegasus.setColor(i, colors[i]);
            for (int i = 0; i < 4; i++) pegasus.setStat(i, PegasusGenes.rollStat(pegasus.getRandom()));
            return true;
        }
        if (id == MAX) {
            for (int i = 0; i < 4; i++) pegasus.setStat(i, PegasusGenes.MAX_STAT);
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
