package com.cacharros.test;

import com.cacharros.Bombucho;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Prueba automática: crea un mundo plano, usa cada cosa del mod y saca capturas. No va en el .jar. */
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
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer) {
                LOG.info("SHOTS DEBUG dano {} {} caida={}", source.getMsgId(), amount, entity.fallDistance);
            }
            return true;
        });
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

    private static void openTab(CreativeModeInventoryScreen screen) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(
                ResourceLocation.fromNamespaceAndPath("cacharros", "taller"));
        try {
            // La API de Fabric pone las pestañas de mods en otra página.
            for (Method m : screen.getClass().getMethods()) {
                if (m.getName().equals("switchToPage")) m.invoke(screen, 1);
            }
            Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
            select.setAccessible(true);
            select.invoke(screen, tab);
            LOG.info("SHOTS PASS pestana_abierta");
        } catch (ReflectiveOperationException e) {
            LOG.error("SHOTS FAIL pestana", e);
        }
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
    }

    private void then(int wait, Runnable action) {
        steps.add(new Step(wait, action));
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

    private void use(int wait) {
        then(wait, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        });
    }

    private static ServerPlayer serverPlayer() {
        return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0);
    }

    private static List<Entity> near(String type) {
        ServerPlayer p = serverPlayer();
        return p.level().getEntities(p, new AABB(p.blockPosition()).inflate(64),
                e -> e.getType().getDescriptionId().endsWith("." + type) && e.isAlive());
    }

    private void reset(String item, int pitch) {
        cmd(5, "kill @e[type=!player]", "effect clear @a", "effect give @a minecraft:instant_health 1 10",
                "tp @a 0.5 -60 0.5 0 " + pitch, "clear @a",
                "item replace entity @a weapon.mainhand with " + item);
        cmd(10, "kill @e[type=item]");
    }

    private void script(Minecraft mc) {
        cmd(1, "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false",
                "time set noon", "weather clear", "gamerule sendCommandFeedback false");

        // Aspecto de los mobs, de día y de noche.
        reset("cacharros:gancho", 12);
        cmd(5, "summon cacharros:bombucho -0.6 -60 3.2 {NoAI:1b,Rotation:[165f,0f]}",
                "summon cacharros:ladronzuelo 1.6 -60 3.2 {NoAI:1b,Rotation:[195f,0f]}");
        shot(30, "01_mobs_dia");
        cmd(1, "time set midnight");
        shot(30, "02_mobs_noche");
        cmd(1, "time set noon");

        for (String item : new String[] {"martillo", "guante"}) {
            reset("cacharros:" + item, 0);
            shot(30, "03_mano_" + item);
        }

        // Gancho.
        reset("cacharros:gancho", -30);
        cmd(5, "fill -3 -60 14 3 -46 14 stone_bricks");
        use(15);
        then(3, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        check(15, "gancho_enganchado", () -> !near("gancho").isEmpty());
        then(1, () -> look(mc, 55, -15));
        shot(3, "04_gancho_cuerda");
        then(1, () -> mc.options.keyJump.setDown(true));
        check(14, "gancho_recoge_cuerda", () -> mc.player.getY() > -58);
        shot(1, "05_gancho_subiendo");
        then(10, () -> mc.options.keyJump.setDown(false));
        use(5);
        check(5, "gancho_se_suelta", () -> near("gancho").isEmpty());
        then(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        cmd(30, "fill -3 -60 14 3 -46 14 air");

        // Martillo.
        reset("cacharros:martillo", 20);
        cmd(5, "summon husk 2.5 -60 4", "summon husk -1.5 -60 4",
                "effect give @e[type=husk] minecraft:weakness 100 9");
        then(10, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        use(2);
        check(9, "martillo_salta", () -> mc.player.getY() > -58);
        shot(1, "06_martillo_salto");
        use(1);
        then(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        shot(5, "07_martillo_impacto");
        check(20, "martillo_danya", () -> near("husk").stream()
                .anyMatch(e -> ((LivingEntity) e).getHealth() < 20) || near("husk").size() < 2);
        then(1, () -> LOG.info("SHOTS DEBUG vida={}", serverPlayer().getHealth()));
        check(1, "martillo_sin_danyo_caida", () -> serverPlayer().getHealth() >= 17);
        then(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));

        // Guante con un cerdo.
        reset("cacharros:guante", 15);
        cmd(5, "summon pig 0.5 -60 5 {Rotation:[90f,0f]}");
        use(5);
        check(20, "guante_levanta", () -> near("pig").stream().anyMatch(e -> e.getY() > -59.8));
        shot(1, "08_guante_sujeta");
        cmd(1, "tp @a 0.5 -60 0.5 0 0");
        use(10);
        check(20, "guante_lanza", () -> near("pig").isEmpty() || near("pig").get(0).getZ() > 9);

        // Guante con un bloque.
        reset("cacharros:guante", 18);
        cmd(5, "setblock 0 -60 4 gold_block");
        use(10);
        check(10, "guante_arranca_bloque", () -> serverPlayer().level()
                .getBlockState(new BlockPos(0, -60, 4)).is(Blocks.AIR));
        shot(1, "09_guante_bloque");
        use(5);
        cmd(40, "fill -5 -60 2 5 -55 40 air");

        // Ladronzuelo.
        reset("minecraft:diamond", 15);
        cmd(5, "summon cacharros:ladronzuelo 0.5 -60 6");
        shot(12, "10_ladron_acecha");
        check(60, "ladron_roba", () -> serverPlayer().getMainHandItem().isEmpty());
        shot(8, "11_ladron_huye");
        then(1, () -> {
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> near("ladronzuelo").forEach(e ->
                    e.hurt(e.damageSources().playerAttack(serverPlayer()), 1)));
        });
        check(10, "ladron_suelta", () -> near("ladronzuelo").stream()
                .allMatch(e -> ((LivingEntity) e).getMainHandItem().isEmpty()));

        // Bombucho.
        reset("cacharros:guante", 20);
        cmd(5, "effect give @a minecraft:resistance 30 4", "summon cacharros:bombucho 0.5 -60 3");
        for (int i = 0; i < 6; i++) {
            then(8, () -> near("bombucho").forEach(e -> {
                Bombucho b = (Bombucho) e;
                LOG.info("SHOTS DEBUG bombucho dist={} lit={} target={} pos={}", b.distanceTo(serverPlayer()),
                        b.litTicks(), b.getTarget(), b.position());
            }));
            if (i == 2) shot(1, "12_bombucho_mecha");
        }
        check(60, "bombucho_explota", () -> near("bombucho").isEmpty());
        check(1, "bombucho_no_rompe_bloques", () -> !serverPlayer().level()
                .getBlockState(new BlockPos(0, -61, 3)).is(Blocks.AIR));
        // Pestaña propia del inventario creativo.
        cmd(5, "gamemode creative @a", "clear @a");
        then(30, () -> {
            CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(mc.player,
                    mc.player.connection.enabledFeatures(), false);
            mc.setScreen(screen);
            openTab(screen);
        });
        shot(20, "13_pestana");
        then(5, () -> mc.setScreen(null));
        then(20, () -> LOG.info("SHOTS FIN"));
    }
}
