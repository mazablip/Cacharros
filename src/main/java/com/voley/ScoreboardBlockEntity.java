package com.voley;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** Datos del marcador: dos puntuaciones, puntos para ganar y opciones. */
public class ScoreboardBlockEntity extends BlockEntity {
    public static final int MAX_SCORE = 99;
    /** Índices de los valores sincronizados con la interfaz. */
    public static final int LEFT = 0, RIGHT = 1, TARGET = 2, WIN_BY_TWO = 3, CONFETTI = 4, LOCK = 5, COLOR_L = 6, COLOR_R = 7, WINNER = 8;
    public static final int COUNT = 9;

    public int left;
    public int right;
    /** Puntos para ganar; 0 = sin límite (nunca hay ganador). */
    public int target = 25;
    public boolean winByTwo;
    public boolean confetti = true;
    /** Con ganador, no se pueden sumar más puntos hasta reiniciar o restar. */
    public boolean lock = true;
    public int colorL = DyeColor.RED.getId();
    public int colorR = DyeColor.BLUE.getId();
    /** 0 = nadie, 1 = izquierda, 2 = derecha. */
    public int winner;
    private int celebrate;

    public ScoreboardBlockEntity(BlockPos pos, BlockState state) {
        super(Voley.SCORE_BE, pos, state);
    }

    public int get(int index) {
        return switch (index) {
            case LEFT -> left;
            case RIGHT -> right;
            case TARGET -> target;
            case WIN_BY_TWO -> winByTwo ? 1 : 0;
            case CONFETTI -> confetti ? 1 : 0;
            case LOCK -> lock ? 1 : 0;
            case COLOR_L -> colorL;
            case COLOR_R -> colorR;
            case WINNER -> winner;
            default -> 0;
        };
    }

    private int computeWinner() {
        if (target <= 0) return 0;
        int need = winByTwo ? 2 : 1;
        if (left >= target && left - right >= need) return 1;
        if (right >= target && right - left >= need) return 2;
        return 0;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Suma o resta puntos a un lado (1 = izquierda, 2 = derecha). Devuelve false si no se pudo. */
    public boolean add(int side, int delta) {
        if (delta > 0 && winner != 0 && lock) return false;
        int before = side == 1 ? left : right;
        int now = Mth.clamp(before + delta, 0, MAX_SCORE);
        if (now == before) return false;
        if (side == 1) left = now;
        else right = now;
        update();
        return true;
    }

    /** Recalcula el ganador; si aparece uno nuevo, celebra. */
    public void update() {
        int old = winner;
        winner = computeWinner();
        if (winner != 0 && old == 0 && level instanceof ServerLevel server) {
            if (confetti) celebrate = 70;
            server.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1f, 1f);
            server.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1f, 1f);
        }
        if (winner == 0) celebrate = 0;
        changed();
    }

    public void set(int index, int value) {
        switch (index) {
            case LEFT -> left = Mth.clamp(value, 0, MAX_SCORE);
            case RIGHT -> right = Mth.clamp(value, 0, MAX_SCORE);
            case TARGET -> target = Mth.clamp(value, 0, MAX_SCORE);
            case WIN_BY_TWO -> winByTwo = value != 0;
            case CONFETTI -> confetti = value != 0;
            case LOCK -> lock = value != 0;
            case COLOR_L -> colorL = Math.floorMod(value, 16);
            case COLOR_R -> colorR = Math.floorMod(value, 16);
            default -> {
                return;
            }
        }
        update();
    }

    public void reset() {
        left = 0;
        right = 0;
        update();
    }

    public int celebrating() {
        return celebrate;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ScoreboardBlockEntity be) {
        if (be.celebrate <= 0 || !(level instanceof ServerLevel server)) return;
        be.celebrate--;
        if (be.celebrate % 2 != 0) return;
        float[][] palette = {{1f, 0.2f, 0.2f}, {0.2f, 0.5f, 1f}, {1f, 0.85f, 0.1f}, {0.3f, 0.9f, 0.4f}, {0.9f, 0.3f, 0.9f}, {1f, 0.55f, 0.1f}};
        for (float[] c : palette) {
            server.sendParticles(new DustParticleOptions(new Vector3f(c[0], c[1], c[2]), 0.8f), pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5,
                    3, 0.7, 0.4, 0.7, 0.25);
        }
        // Los colores de los equipos, siempre presentes.
        for (int color : new int[]{be.colorL, be.colorR}) {
            int rgb = Voley.rgb(DyeColor.byId(color));
            server.sendParticles(new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 0.9f),
                    pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 4, 0.7, 0.4, 0.7, 0.3);
        }
        server.sendParticles(ParticleTypes.FIREWORK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 4, 0.5, 0.2, 0.5, 0.15);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        for (int i = 0; i < COUNT; i++) tag.putInt("v" + i, get(i));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        left = tag.getInt("v" + LEFT);
        right = tag.getInt("v" + RIGHT);
        target = tag.contains("v" + TARGET) ? tag.getInt("v" + TARGET) : 25;
        winByTwo = tag.getInt("v" + WIN_BY_TWO) != 0;
        confetti = !tag.contains("v" + CONFETTI) || tag.getInt("v" + CONFETTI) != 0;
        lock = !tag.contains("v" + LOCK) || tag.getInt("v" + LOCK) != 0;
        colorL = tag.contains("v" + COLOR_L) ? tag.getInt("v" + COLOR_L) : DyeColor.RED.getId();
        colorR = tag.contains("v" + COLOR_R) ? tag.getInt("v" + COLOR_R) : DyeColor.BLUE.getId();
        winner = tag.getInt("v" + WINNER);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
