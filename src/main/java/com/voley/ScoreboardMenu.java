package com.voley;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Ajustes del marcador. Sin ranuras: todo son botones y valores sincronizados. */
public class ScoreboardMenu extends AbstractContainerMenu {
    /** Botones. */
    public static final int TARGET_M5 = 1, TARGET_M1 = 2, TARGET_P1 = 3, TARGET_P5 = 4, WIN_BY_TWO = 5, CONFETTI = 6, LOCK = 7,
            COLOR_L_PREV = 8, COLOR_L_NEXT = 9, COLOR_R_PREV = 10, COLOR_R_NEXT = 11, RESET = 12, LEFT_M = 13, LEFT_P = 14, RIGHT_M = 15, RIGHT_P = 16;

    private final ContainerData data;
    private final ContainerLevelAccess access;

    public ScoreboardMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainerData(ScoreboardBlockEntity.COUNT), ContainerLevelAccess.NULL);
    }

    public ScoreboardMenu(int id, Inventory inventory, ContainerData data, ContainerLevelAccess access) {
        super(Voley.SCORE_MENU, id);
        this.data = data;
        this.access = access;
        addDataSlots(data);
    }

    public int value(int index) {
        return data.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        access.execute((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof ScoreboardBlockEntity be)) return;
            switch (id) {
                case TARGET_M5 -> be.set(ScoreboardBlockEntity.TARGET, be.target - 5);
                case TARGET_M1 -> be.set(ScoreboardBlockEntity.TARGET, be.target - 1);
                case TARGET_P1 -> be.set(ScoreboardBlockEntity.TARGET, be.target + 1);
                case TARGET_P5 -> be.set(ScoreboardBlockEntity.TARGET, be.target + 5);
                case WIN_BY_TWO -> be.set(ScoreboardBlockEntity.WIN_BY_TWO, be.winByTwo ? 0 : 1);
                case CONFETTI -> be.set(ScoreboardBlockEntity.CONFETTI, be.confetti ? 0 : 1);
                case LOCK -> be.set(ScoreboardBlockEntity.LOCK, be.lock ? 0 : 1);
                case COLOR_L_PREV -> be.set(ScoreboardBlockEntity.COLOR_L, be.colorL - 1);
                case COLOR_L_NEXT -> be.set(ScoreboardBlockEntity.COLOR_L, be.colorL + 1);
                case COLOR_R_PREV -> be.set(ScoreboardBlockEntity.COLOR_R, be.colorR - 1);
                case COLOR_R_NEXT -> be.set(ScoreboardBlockEntity.COLOR_R, be.colorR + 1);
                case RESET -> be.reset();
                case LEFT_M -> be.add(1, -1);
                case LEFT_P -> be.add(1, 1);
                case RIGHT_M -> be.add(2, -1);
                case RIGHT_P -> be.add(2, 1);
                default -> {
                }
            }
        });
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).is(Voley.SCOREBOARD)
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64, true);
    }
}
