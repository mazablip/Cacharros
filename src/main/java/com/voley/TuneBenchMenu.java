package com.voley;

import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;

/**
 * Mesa de pelotas. Ranuras: 0 pelota, 1-3 tintes (franjas), 4 resultado, 5+ inventario.
 * Seis valores (0-100): saque peso/suelo/aire y remate peso/suelo/aire.
 */
public class TuneBenchMenu extends AbstractContainerMenu {
    public static final int BALL = 0;
    public static final int OUT = 4;
    public static final int INV = 5;
    /** Botones: 100 + 2*i (+1 = subir) para pasos de 5; 200 + 101*i + valor para fijar un valor. */
    public static final int STEP_BASE = 100;
    public static final int SET_BASE = 200;

    private final Player player;
    private final ContainerLevelAccess access;
    private final ContainerData data = new SimpleContainerData(BallTune.N);
    private final Container input = new SimpleContainer(4) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final Container result = new ResultContainer();
    private boolean hadBall;

    public TuneBenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public TuneBenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Voley.BENCH_MENU, id);
        this.player = inventory.player;
        this.access = access;
        for (int i = 0; i < BallTune.N; i++) data.set(i, 50);
        addDataSlots(data);
        addSlot(new Slot(input, 0, 9, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof BallItem;
            }
        });
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(input, 1 + i, 35 + i * 18, 110) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof DyeItem;
                }
            });
        }
        addSlot(new Slot(result, 0, 97, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player taker, ItemStack stack) {
                consume();
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 37 + col * 18, 147 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 37 + col * 18, 205));
    }

    public int value(int i) {
        return data.get(i);
    }

    public ItemStack output() {
        return result.getItem(0);
    }

    /** Lo que se dibuja en grande: el resultado, la pelota puesta, o una pelota de ejemplo con los tintes. */
    public ItemStack previewStack() {
        ItemStack out = output();
        if (!out.isEmpty()) return out;
        ItemStack ball = input.getItem(0);
        if (!ball.isEmpty()) return ball;
        ItemStack sample = new ItemStack(Voley.BALL_BASIC);
        boolean any = false;
        int[] rgb = {0xFAFAFA, 0xFAFAFA, 0xFAFAFA};
        for (int i = 0; i < 3; i++) {
            if (input.getItem(1 + i).getItem() instanceof DyeItem dye) {
                rgb[i] = Voley.rgb(dye.getDyeColor());
                any = true;
            }
        }
        if (any) sample.set(Voley.STRIPES, new BallStripes(rgb[0], rgb[1], rgb[2]));
        return sample;
    }

    private void set(int i, int value) {
        data.set(i, Mth.clamp(value, 0, 100));
        updateOutput();
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id >= SET_BASE) {
            int k = id - SET_BASE;
            int index = k / 101;
            if (index >= BallTune.N) return false;
            set(index, k % 101);
            return true;
        }
        if (id >= STEP_BASE) {
            int k = id - STEP_BASE;
            int index = k / 2;
            if (index >= BallTune.N) return false;
            set(index, data.get(index) + (k % 2 == 1 ? 5 : -5));
            return true;
        }
        return false;
    }

    @Override
    public void slotsChanged(Container container) {
        if (container != input || player.level().isClientSide) return;
        ItemStack ball = input.getItem(0);
        boolean has = ball.getItem() instanceof BallItem;
        if (has && !hadBall) {
            // Al poner una pelota, los ajustes que ya tiene pasan a las barras.
            BallTune tune = ball.getOrDefault(Voley.TUNE, ((BallItem) ball.getItem()).baseTune());
            for (int i = 0; i < BallTune.N; i++) data.set(i, tune.v().get(i));
        }
        hadBall = has;
        updateOutput();
    }

    private int[] values() {
        int[] v = new int[BallTune.N];
        for (int i = 0; i < v.length; i++) v[i] = data.get(i);
        return v;
    }

    private void updateOutput() {
        if (player.level().isClientSide) return;
        result.setItem(0, compute());
    }

    /** Tintes puestos y si la pelota de la ranura los admite (solo la básica se tiñe). */
    public boolean dyeRejected() {
        ItemStack ball = input.getItem(0);
        if (!(ball.getItem() instanceof BallItem item) || item.isBasic()) return false;
        for (int i = 1; i <= 3; i++) {
            if (input.getItem(i).getItem() instanceof DyeItem) return true;
        }
        return false;
    }

    public int ballSize() {
        return input.getItem(0).getOrDefault(Voley.SIZE, 0);
    }

    /**
     * La misma pelota con los ajustes de las barras. Si es la básica y hay tintes, además lleva las franjas
     * en el orden de las ranuras (la que falte, blanca). Las pelotas de diseño fijo no se tiñen.
     */
    private ItemStack compute() {
        ItemStack ball = input.getItem(0);
        if (!(ball.getItem() instanceof BallItem item)) return ItemStack.EMPTY;
        int dyes = 0;
        int[] rgb = {0xFAFAFA, 0xFAFAFA, 0xFAFAFA};
        for (int i = 0; i < 3; i++) {
            if (input.getItem(1 + i).getItem() instanceof DyeItem dye) {
                dyes++;
                rgb[i] = Voley.rgb(dye.getDyeColor());
            }
        }
        if (dyes > 0 && !item.isBasic()) return ItemStack.EMPTY;
        ItemStack out = ball.copyWithCount(1);
        if (dyes > 0) out.set(Voley.STRIPES, new BallStripes(rgb[0], rgb[1], rgb[2]));
        out.set(Voley.TUNE, BallTune.of(values()));
        return ItemStack.isSameItemSameComponents(out, ball) ? ItemStack.EMPTY : out;
    }

    private void consume() {
        input.getItem(0).shrink(1);
        for (int i = 1; i <= 3; i++) {
            if (input.getItem(i).getItem() instanceof DyeItem) input.getItem(i).shrink(1);
        }
        input.setChanged();
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == OUT) {
            if (!moveItemStackTo(stack, INV, INV + 36, true)) return ItemStack.EMPTY;
        } else if (index < OUT) {
            if (!moveItemStackTo(stack, INV, INV + 36, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof DyeItem) {
            if (!moveItemStackTo(stack, 1, 4, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BallItem) {
            if (!moveItemStackTo(stack, BALL, BALL + 1, false)) return ItemStack.EMPTY;
        } else if (index < INV + 27) {
            if (!moveItemStackTo(stack, INV + 27, INV + 36, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, INV, INV + 27, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player p) {
        return stillValid(access, p, Voley.BENCH);
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) clearContainer(p, input);
    }
}
