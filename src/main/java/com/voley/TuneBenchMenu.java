package com.voley;

import com.mojang.authlib.properties.PropertyMap;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Mesa de pelotas. Ranuras: 0 pelota, 1-3 tintes (franjas), 4 resultado, 5 patrón, 6+ inventario.
 * Seis valores (0-100): saque peso/suelo/aire y remate peso/suelo/aire.
 */
public class TuneBenchMenu extends AbstractContainerMenu {
    public static final int BALL = 0;
    public static final int OUT = 4;
    public static final int PATTERN = 5;
    public static final int INV = 6;
    /** Botones: 100 + 2*i (+1 = subir) para pasos de 5; 200 + 101*i + valor para fijar un valor. */
    public static final int STEP_BASE = 100;
    public static final int SET_BASE = 200;

    private final Player player;
    private final ContainerLevelAccess access;
    private final ContainerData data = new SimpleContainerData(BallTune.N);
    private final Container input = new SimpleContainer(5) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final Container result = new ResultContainer();
    private boolean hadBall;
    private String headName;
    private ResolvableProfile head;

    public TuneBenchMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public TuneBenchMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(Voley.BENCH_MENU, id);
        this.player = inventory.player;
        this.access = access;
        for (int i = 0; i < BallTune.N; i++) data.set(i, 50);
        addDataSlots(data);
        addSlot(new Slot(input, 0, 8, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof BallItem;
            }
        });
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(input, 1 + i, 47 + i * 18, 110) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof DyeItem || playerName(stack) != null;
                }
            });
        }
        addSlot(new Slot(result, 0, 105, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player taker, ItemStack stack) {
                consume();
            }
        });
        addSlot(new Slot(input, 4, 27, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof PatternItem;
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
        BallPatterns.set(sample, patternId() == BallPatterns.HEAD ? 0 : Math.max(0, patternId()));
        return sample;
    }

    /** El nombre de jugador escrito en una etiqueta, o null si no es una etiqueta con un nombre válido. */
    public static String playerName(ItemStack stack) {
        if (!stack.is(Items.NAME_TAG)) return null;
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name == null) return null;
        String text = name.getString().trim();
        return text.matches("[A-Za-z0-9_]{1,16}") ? text : null;
    }

    /** Ranura de tinte que lleva la etiqueta, o -1. */
    private int tagSlot() {
        for (int i = 1; i <= 3; i++) {
            if (playerName(input.getItem(i)) != null) return i;
        }
        return -1;
    }

    private int tagCount() {
        int n = 0;
        for (int i = 1; i <= 3; i++) {
            if (playerName(input.getItem(i)) != null) n++;
        }
        return n;
    }

    /** El perfil del jugador de la etiqueta; el aspecto se pide una vez y, al llegar, se rehace el resultado. */
    private ResolvableProfile profile(String name) {
        if (name.equalsIgnoreCase(headName)) return head;
        headName = name;
        MinecraftServer server = player.getServer();
        ServerPlayer online = server == null ? null : server.getPlayerList().getPlayerByName(name);
        if (online != null) {
            head = new ResolvableProfile(online.getGameProfile());
            return head;
        }
        head = new ResolvableProfile(Optional.of(name), Optional.empty(), new PropertyMap());
        if (server != null) {
            head.resolve().thenAcceptAsync(found -> {
                if (!name.equalsIgnoreCase(headName)) return;
                head = found;
                updateOutput();
                broadcastChanges();
            }, server);
        }
        return head;
    }

    private int dyeCount() {
        int n = 0;
        for (int i = 1; i <= 3; i++) {
            if (input.getItem(i).getItem() instanceof DyeItem) n++;
        }
        return n;
    }

    /** Patrón que dan la ranura de patrón y los tintes: 0 = ninguno, -1 = peculiar sin exactamente un tinte. */
    public int patternId() {
        if (!(input.getItem(4).getItem() instanceof PatternItem pattern)) return 0;
        if (pattern.kind() != BallPatterns.PECULIAR) return pattern.kind();
        if (tagSlot() > 0) return dyeCount() == 0 && tagCount() == 1 ? BallPatterns.HEAD : -1;
        if (dyeCount() != 1) return -1;
        for (int i = 1; i <= 3; i++) {
            if (input.getItem(i).getItem() instanceof DyeItem dye) return BallPatterns.peculiar(dye.getDyeColor());
        }
        return -1;
    }

    /** Patrón peculiar puesto sin exactamente un tinte. */
    public boolean peculiarRejected() {
        return patternId() < 0;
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
        return dyeCount() > 0 || tagCount() > 0 || !input.getItem(4).isEmpty();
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
        int pattern = patternId();
        if ((dyes > 0 || tagCount() > 0 || !input.getItem(4).isEmpty()) && !item.isBasic()) return ItemStack.EMPTY;
        if (pattern < 0) return ItemStack.EMPTY;
        // Una etiqueta sin el patrón peculiar no hace nada (y así no se gasta).
        if (tagCount() > 0 && pattern != BallPatterns.HEAD) return ItemStack.EMPTY;
        ItemStack out = ball.copyWithCount(1);
        if (pattern > 0) BallPatterns.set(out, pattern);
        if (pattern == BallPatterns.HEAD) out.set(DataComponents.PROFILE, profile(playerName(input.getItem(tagSlot()))));
        if (dyes > 0 && !BallPatterns.isPeculiar(pattern)) out.set(Voley.STRIPES, new BallStripes(rgb[0], rgb[1], rgb[2]));
        out.set(Voley.TUNE, BallTune.of(values()));
        return ItemStack.isSameItemSameComponents(out, ball) ? ItemStack.EMPTY : out;
    }

    private void consume() {
        if (patternId() == BallPatterns.HEAD) input.getItem(tagSlot()).shrink(1);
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
        } else if (index < INV) {
            if (!moveItemStackTo(stack, INV, INV + 36, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof DyeItem || playerName(stack) != null) {
            if (!moveItemStackTo(stack, 1, 4, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof PatternItem) {
            if (!moveItemStackTo(stack, PATTERN, PATTERN + 1, false)) return ItemStack.EMPTY;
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
