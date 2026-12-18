package com.voley.test;

import com.voley.BallEntity;
import com.voley.NetEntity;
import com.voley.Voley;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Prueba automática: crea un mundo plano, tiende redes y saca capturas. No va en el .jar. */
public class Shots implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("shots");

    private record Step(int delay, Runnable action) {
    }

    private final ArrayDeque<Step> steps = new ArrayDeque<>();
    private int ticks;
    private boolean created;
    private boolean scripted;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (!created) {
            if (mc.screen instanceof TitleScreen && ++ticks > 40) {
                created = true;
                ticks = 0;
                mc.createWorldOpenFlows().createFreshLevel("shots",
                        new LevelSettings("shots", GameType.SURVIVAL, false, Difficulty.NORMAL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1L, false, false),
                        access -> access.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        if (!scripted && mc.screen != null) return;
        if (!scripted) {
            if (++ticks < 120) return;
            scripted = true;
            ticks = 0;
            script(mc);
        }
        Step step = steps.peek();
        if (step == null) {
            mc.stop();
        } else if (++ticks >= step.delay) {
            ticks = 0;
            steps.poll();
            try {
                step.action.run();
            } catch (Exception e) {
                LOG.error("SHOTS FAIL excepcion", e);
            }
        }
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
    }

    private void then(int wait, Runnable action) {
        steps.add(new Step(wait, action));
    }

    private void server(int wait, Runnable action) {
        then(wait, () -> Minecraft.getInstance().getSingleplayerServer().execute(action));
    }

    private void cmd(int wait, String... commands) {
        then(wait, () -> {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            server.execute(() -> {
                for (String c : commands) {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
                }
            });
        });
    }

    private void shot(int wait, String name) {
        then(wait, () -> Screenshot.grab(Minecraft.getInstance().gameDirectory, name + ".png",
                Minecraft.getInstance().getMainRenderTarget(), message -> {
                }));
    }

    private void check(int wait, String name, BooleanSupplier condition) {
        then(wait, () -> LOG.info("SHOTS {} {}", condition.getAsBoolean() ? "PASS" : "FAIL", name));
    }

    private static ServerPlayer serverPlayer() {
        return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    private static List<Entity> nets() {
        ServerPlayer p = serverPlayer();
        return p.level().getEntities(p, new AABB(p.blockPosition()).inflate(96), e -> e instanceof NetEntity && e.isAlive());
    }

    private static void click(Minecraft mc, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private void script(Minecraft mc) {
        cmd(1, "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false",
                "time set noon", "weather clear", "gamerule sendCommandFeedback false");

        // 1) Tender la red con el objeto: clic en valla, clic en otra.
        cmd(5, "kill @e[type=!player]", "clear @a", "tp @a 2.5 -60 0.5 0 8",
                "setblock 0 -60 4 minecraft:oak_fence", "setblock 5 -60 4 minecraft:oak_fence",
                "item replace entity @a weapon.mainhand with voley:net_red 4");
        then(1, () -> look(mc, 0, 8));
        then(10, () -> click(mc, 0, -60, 4));
        shot(10, "01_primera_valla");
        check(1, "una_seleccion_no_crea_red", () -> nets().isEmpty());
        then(2, () -> click(mc, 5, -60, 4));
        check(10, "red_creada", () -> nets().size() == 1);
        check(1, "red_consume_item", () -> serverPlayer().getMainHandItem().getCount() == 3);
        shot(15, "02_red_tendida");
        server(1, () -> {
            NetEntity net = (NetEntity) nets().get(0);
            LOG.info("SHOTS INFO red half={} alongX={} box={}", net.half(), net.alongX(), net.getBoundingBox());
        });
        check(1, "red_tiene_colision", () -> {
            ServerPlayer p = serverPlayer();
            AABB through = p.getBoundingBox().move(0, 0, 3.8);
            return !p.level().noCollision(p, through);
        });

        // 2) Validaciones: no en línea.
        cmd(3, "setblock 8 -60 7 minecraft:birch_fence", "setblock 8 -60 2 minecraft:birch_fence");
        then(2, () -> click(mc, 8, -60, 7));
        then(2, () -> click(mc, 5, -60, 4));
        check(5, "no_alineadas_no_crea", () -> nets().size() == 1);
        then(2, () -> click(mc, 8, -60, 7));  // cancela la seleccion al repetir
        then(2, () -> click(mc, 8, -60, 7));

        // 3) Teñir con un tinte.
        server(3, () -> {
            serverPlayer().setItemInHand(InteractionHand.MAIN_HAND,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLUE_DYE, 2));
            ((NetEntity) nets().get(0)).interact(serverPlayer(), InteractionHand.MAIN_HAND);
        });
        check(3, "red_se_tiñe", () -> ((NetEntity) nets().get(0)).color() == DyeColor.BLUE);
        shot(5, "03_red_azul");

        // 4) Romper: suelta el objeto.
        server(3, () -> nets().get(0).hurt(serverPlayer().damageSources().playerAttack(serverPlayer()), 1));
        check(5, "red_se_rompe", () -> nets().isEmpty());
        check(1, "red_suelta_objeto", () -> serverPlayer().level().getEntitiesOfClass(ItemEntity.class,
                new AABB(serverPlayer().blockPosition()).inflate(96)).stream().anyMatch(i -> i.getItem().getItem() instanceof com.voley.NetItem));

        // 5) Si se quita una valla, la red cae.
        cmd(2, "kill @e[type=item]", "setblock 0 -60 4 minecraft:oak_fence", "setblock 5 -60 4 minecraft:oak_fence");
        server(3, () -> Voley.createNet(serverPlayer().serverLevel(), new BlockPos(0, -60, 4), new BlockPos(5, -60, 4), DyeColor.GREEN));
        check(3, "red_creada_por_codigo", () -> nets().size() == 1);
        cmd(1, "setblock 5 -60 4 minecraft:air");
        check(30, "red_cae_sin_valla", () -> nets().isEmpty());

        // 6) Los 16 colores.
        cmd(2, "kill @e[type=!player]", "setblock 0 -60 4 minecraft:air");
        server(2, () -> {
            ServerLevel level = serverPlayer().serverLevel();
            DyeColor[] colors = DyeColor.values();
            for (int i = 0; i < 16; i++) {
                int column = i % 4;
                int row = i / 4;
                int x0 = -9 + column * 5;
                int z = 6 + row * 3;
                BlockPos a = new BlockPos(x0, -60, z);
                BlockPos b = new BlockPos(x0 + 4, -60, z);
                level.setBlockAndUpdate(a, Blocks.OAK_FENCE.defaultBlockState());
                level.setBlockAndUpdate(b, Blocks.OAK_FENCE.defaultBlockState());
                Voley.createNet(level, a, b, colors[i]);
            }
        });
        cmd(2, "tp @a 0.5 -58 -3 0 25");
        then(1, () -> look(mc, 0, 22));
        shot(30, "10_todos_los_colores");
        cmd(1, "tp @a -8 -60 2 -35 6");
        then(1, () -> look(mc, -35, 6));
        shot(25, "11_colores_de_cerca");
        check(1, "dieciseis_redes", () -> nets().size() == 16);
        ballScript(mc);
    }

    private static List<Entity> balls() {
        ServerPlayer p = serverPlayer();
        return p.level().getEntities(p, new AABB(p.blockPosition()).inflate(96), e -> e instanceof BallEntity && e.isAlive());
    }

    private static BallEntity ball() {
        return (BallEntity) balls().get(0);
    }

    private double maxY = -100;

    private void ballScript(Minecraft mc) {
        // Escaparate: 16 pelotas flotando.
        cmd(3, "kill @e[type=!player]", "fill -12 -60 3 12 -60 20 minecraft:air", "tp @a 0.5 -60 -0.5 0 -2");
        server(2, () -> {
            ServerLevel level = serverPlayer().serverLevel();
            DyeColor[] colors = DyeColor.values();
            for (int i = 0; i < 16; i++) {
                BallEntity b = Voley.spawnBall(level, new Vec3(-0.95 + (i % 4) * 0.63, -59.1 + (i / 4) * 0.55, 2.2), Vec3.ZERO, colors[i]);
                b.setNoGravity(true);
            }
        });
        then(1, () -> look(mc, 0, -6));
        shot(20, "20_pelotas_16");
        // Desde abajo, por si algún dibujo no casa en las caras inferiores.
        cmd(1, "kill @e[type=cacharros:none]");
        server(1, () -> {
            for (Entity e : balls()) e.discard();
            ServerLevel level = serverPlayer().serverLevel();
            DyeColor[] show = {DyeColor.WHITE, DyeColor.BLUE, DyeColor.RED, DyeColor.BLACK};
            for (int i = 0; i < 4; i++) {
                BallEntity b = Voley.spawnBall(level, new Vec3(-0.8 + i * 0.55, -57.2, 1.5), Vec3.ZERO, show[i]);
                b.setNoGravity(true);
            }
        });
        then(1, () -> look(mc, 0, -40));
        shot(20, "21_pelotas_desde_abajo");

        // Física: cae y rebota.
        cmd(2, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 8");
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -56, 2), Vec3.ZERO, DyeColor.WHITE));
        for (int i = 0; i < 14; i++) then(2, () -> { if (!balls().isEmpty()) maxY = Math.max(maxY, ball().getY()); });
        then(0, () -> maxY = -100);
        for (int i = 0; i < 12; i++) then(2, () -> { if (!balls().isEmpty() && ball().getY() > maxY) maxY = ball().getY(); });
        check(1, "pelota_rebota", () -> maxY > -59.2);
        check(60, "pelota_se_para", () -> {
            BallEntity b = ball();
            return b.onGround() && b.getDeltaMovement().length() < 0.05 && b.getY() < -59.9;
        });

        // Golpe normal.
        server(2, () -> {
            serverPlayer().setShiftKeyDown(false);
            ServerPlayer p = serverPlayer();
            ball().hurt(p.damageSources().playerAttack(p), 1);
        });
        check(2, "golpe_lanza_hacia_delante", () -> ball().getDeltaMovement().z > 0.3 && ball().getDeltaMovement().y > 0.05);

        // Con Shift: la sube a la altura de la cabeza.
        cmd(40, "kill @e[type=!player]");
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.8, 1.8), Vec3.ZERO, DyeColor.RED));
        server(15, () -> {
            ServerPlayer p = serverPlayer();
            p.setShiftKeyDown(true);
            ball().hurt(p.damageSources().playerAttack(p), 1);
        });
        check(1, "shift_sube_a_la_cabeza", () -> ball().getY() > serverPlayer().getEyeY() - 0.2);
        then(1, () -> look(mc, 0, -35));
        shot(6, "22_pelota_a_la_cabeza");
        server(1, () -> serverPlayer().setShiftKeyDown(false));

        // Toque de dedos.
        cmd(30, "kill @e[type=!player]");
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.8, 1.2), Vec3.ZERO, DyeColor.BLUE));
        server(10, () -> ball().interact(serverPlayer(), InteractionHand.MAIN_HAND));
        check(1, "toque_de_dedos_sube", () -> ball().getDeltaMovement().y > 0.4);

        // Recoger con Shift + clic derecho.
        cmd(40, "clear @a");
        server(2, () -> {
            serverPlayer().setShiftKeyDown(true);
            ball().interact(serverPlayer(), InteractionHand.MAIN_HAND);
            serverPlayer().setShiftKeyDown(false);
        });
        check(3, "recoger_pelota", () -> balls().isEmpty() && serverPlayer().getInventory().countItem(Voley.BALLS.get(DyeColor.BLUE)) == 1);

        // Colocar con el objeto.
        cmd(1, "item replace entity @a weapon.mainhand with voley:ball_green 3", "setblock 3 -61 -1 minecraft:stone", "setblock 3 -61 -1 minecraft:air");
        then(1, () -> {
            BlockPos pos = new BlockPos(3, -61, 0);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(new Vec3(3.5, -60, 0.5), Direction.UP, pos, false));
        });
        check(5, "objeto_coloca_pelota", () -> balls().size() == 1 && serverPlayer().getMainHandItem().getCount() == 2);
        cmd(1, "kill @e[type=!player]");

        // La red frena la pelota.
        cmd(2, "setblock -3 -60 6 minecraft:oak_fence", "setblock 4 -60 6 minecraft:oak_fence", "tp @a 0.5 -60 3 0 0");
        server(3, () -> Voley.createNet(serverPlayer().serverLevel(), new BlockPos(-3, -60, 6), new BlockPos(4, -60, 6), DyeColor.WHITE));
        server(3, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.7, 4.2), new Vec3(0, 0.0, 0.7), DyeColor.ORANGE));
        check(25, "red_rebota_la_pelota", () -> ball().getZ() < 5.9 && ball().getDeltaMovement().z < 0.05);
        // Una pelota alta pasa por encima.
        server(2, () -> {
            ball().discard();
            Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -58.2, 4.2), new Vec3(0, 0.15, 0.5), DyeColor.YELLOW);
        });
        shot(8, "23_pelota_junto_a_la_red");
        check(30, "pelota_alta_cruza_la_red", () -> ball().getZ() > 6.3);
        cmd(1, "kill @e[type=!player]");
    }
}
