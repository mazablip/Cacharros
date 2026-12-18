package com.voley;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class Voley implements ModInitializer {
    public static final String ID = "voley";
    public static final int MAX_LENGTH = 24;

    public static final EntityType<NetEntity> NET = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("net"),
            EntityType.Builder.<NetEntity>of(NetEntity::new, MobCategory.MISC).sized(0.2f, 1.5f)
                    .clientTrackingRange(16).updateInterval(Integer.MAX_VALUE).fireImmune().build("net"));

    public static final EntityType<BallEntity> BALL = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("ball"),
            EntityType.Builder.<BallEntity>of(BallEntity::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(10).updateInterval(1).fireImmune().build("ball"));

    public static final Map<DyeColor, NetItem> NETS = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, BallItem> BALLS = new EnumMap<>(DyeColor.class);

    /** Vallas elegidas como primer poste por cada jugador. */
    record Selection(ResourceKey<Level> level, BlockPos pos) {
    }

    static final Map<UUID, Selection> SELECTIONS = new HashMap<>();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    static {
        for (DyeColor color : DyeColor.values()) {
            NETS.put(color, Registry.register(BuiltInRegistries.ITEM, id("net_" + color.getName()), new NetItem(color)));
            BALLS.put(color, Registry.register(BuiltInRegistries.ITEM, id("ball_" + color.getName()), new BallItem(color)));
        }
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("voley"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.voley"))
                .icon(() -> new ItemStack(NETS.get(DyeColor.WHITE)))
                .displayItems((params, output) -> {
                    NETS.values().forEach(output::accept);
                    BALLS.values().forEach(output::accept);
                })
                .build());
        // Brillitos sobre la valla elegida, solo para quien la eligió.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 8 != 0) return;
            SELECTIONS.entrySet().removeIf(entry -> {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null) return true;
                Selection selection = entry.getValue();
                if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(selection.level())) return false;
                BlockPos pos = selection.pos();
                level.sendParticles(player, ParticleTypes.END_ROD, true, pos.getX() + 0.5, pos.getY() + 1.15,
                        pos.getZ() + 0.5, 3, 0.12, 0.05, 0.12, 0.01);
                return false;
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SELECTIONS.clear());
    }

    public static BallEntity spawnBall(Level level, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 motion, DyeColor color) {
        BallEntity ball = new BallEntity(BALL, level);
        ball.setVariant(color);
        ball.setPos(at.x, at.y, at.z);
        ball.setDeltaMovement(motion);
        level.addFreshEntity(ball);
        return ball;
    }

    /** Crea una red entre dos vallas ya validadas. */
    public static NetEntity createNet(ServerLevel level, BlockPos a, BlockPos b, DyeColor color) {
        NetEntity net = new NetEntity(NET, level);
        net.setup(a, b, color);
        level.addFreshEntity(net);
        return net;
    }
}
