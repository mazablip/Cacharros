package com.voley;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Recuerda qué ave vive en la caseta y se lo hace saber. */
public class BirdHouseBlockEntity extends BlockEntity {
    private CompoundTag data = new CompoundTag();
    /** Recién puesta: el ave aún no sabe que esta es su casa. */
    private boolean pending;

    public BirdHouseBlockEntity(BlockPos pos, BlockState state) {
        super(Voley.BIRDHOUSE_BE, pos, state);
    }

    public CompoundTag data() {
        return data.copy();
    }

    void link(CompoundTag link) {
        data = link.copy();
        if (data.contains(BirdHouseItem.STORED) && release(data.getCompound(BirdHouseItem.STORED))) {
            data.remove(BirdHouseItem.STORED);
            pending = false;
        } else {
            pending = data.hasUUID(BirdHouseItem.BIRD);
        }
        setChanged();
    }

    /** Si el ave está dentro, la guarda en los datos de la caseta (y de ahí al objeto) y la quita del mundo. */
    void capture() {
        FlyingBird bird = bird();
        if (bird == null || !bird.housed() || !worldPosition.equals(bird.house())) return;
        CompoundTag saved = new CompoundTag();
        if (!bird.save(saved)) return;
        // La caseta vieja no viaja con el ave.
        saved.remove("House");
        saved.remove("HouseWorld");
        saved.remove("Housed");
        data.put(BirdHouseItem.STORED, saved);
        bird.discard();
        setChanged();
    }

    /** Devuelve al mundo, dentro de esta caseta, al ave que venía en el objeto. */
    private boolean release(CompoundTag saved) {
        if (!(level instanceof ServerLevel server) || !saved.hasUUID("UUID")
                || server.getEntity(saved.getUUID("UUID")) != null) {
            return false;
        }
        if (!(EntityType.create(saved, server).orElse(null) instanceof FlyingBird bird)) return false;
        bird.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5, bird.getYRot(), 0);
        if (!server.addFreshEntity(bird)) return false;
        bird.moveIn(worldPosition, getBlockState());
        return true;
    }

    private FlyingBird bird() {
        return level instanceof ServerLevel server && data.hasUUID(BirdHouseItem.BIRD)
                && server.getEntity(data.getUUID(BirdHouseItem.BIRD)) instanceof FlyingBird found && found.isAlive() ? found : null;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, BirdHouseBlockEntity house) {
        if (!house.pending && level.getGameTime() % 20 != 0) return;
        FlyingBird bird = house.bird();
        if (bird != null && (house.pending || bird.house() == null)) {
            bird.setHouse(pos);
            house.pending = false;
            house.setChanged();
        }
    }

    /** Clic en la caseta: si el ave está dentro y es tuya (o de nadie), sale. */
    void knock(Player player) {
        FlyingBird bird = bird();
        if (!data.hasUUID(BirdHouseItem.BIRD)) {
            player.displayClientMessage(Component.translatable("message.voley.birdhouse.vacia"), true);
        } else if (bird != null && bird.housed() && worldPosition.equals(bird.house())) {
            if (bird.owner() != null && !bird.owner().equals(player.getUUID())) {
                player.displayClientMessage(Component.translatable("message.voley.birdhouse.ajeno"), true);
                return;
            }
            bird.callOut();
        } else {
            player.displayClientMessage(Component.translatable("message.voley.birdhouse.fuera"), true);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Link", data.copy());
        tag.putBoolean("Pending", pending);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        data = tag.getCompound("Link");
        pending = tag.getBoolean("Pending");
    }
}
