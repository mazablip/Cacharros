package com.cacharros.test;

import com.cacharros.Bombucho;
import com.cacharros.Dragon;
import com.cacharros.Fantasmita;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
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

    private static Dragon dragon() {
        List<Entity> found = near("dragon");
        return found.isEmpty() ? null : (Dragon) found.get(0);
    }

    /** El dragón tal como lo ve el cliente (es quien manda en el vuelo). */
    private static Dragon ridden() {
        return (Dragon) Minecraft.getInstance().player.getVehicle();
    }

    private void server(int wait, Runnable action) {
        then(wait, () -> Minecraft.getInstance().getSingleplayerServer().execute(action));
    }

    private void dragonScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "clear @a", "effect clear @a", "time set noon",
                "tp @a 0.5 -60 0.5 0 8", "summon cacharros:dragon 0.5 -60 8.5 {NoAI:1b,Rotation:[135f,0f]}");
        server(10, () -> dragon().tame(serverPlayer()));
        shot(20, "20_dragon_de_lado");
        cmd(1, "kill @e[type=cacharros:dragon]");
        cmd(5, "summon cacharros:dragon 0.5 -60 8.5 {NoAI:1b,Rotation:[180f,0f]}");
        server(5, () -> dragon().tame(serverPlayer()));
        shot(20, "21_dragon_de_frente");
        cmd(1, "kill @e[type=cacharros:dragon]", "kill @e[type=item]");

        cmd(10, "summon cacharros:dragon 0.5 -60 3.5 {Rotation:[0f,0f]}");
        server(5, () -> {
            dragon().tame(serverPlayer());
            serverPlayer().startRiding(dragon());
        });
        check(10, "dragon_montado", () -> mc.player.getVehicle() instanceof Dragon);
        then(1, () -> look(mc, 35, 12));
        shot(30, "22_montado_en_suelo");
        then(1, () -> {
            look(mc, 0, -5);
            mc.options.keyJump.setDown(true);
        });
        shot(8, "23_despegue");
        shot(5, "24_despegue_b");
        check(25, "dragon_despega", () -> ridden().getY() > -52);
        then(1, () -> {
            mc.options.keyJump.setDown(false);
            mc.options.keyUp.setDown(true);
            look(mc, 0, 0);
        });
        check(40, "dragon_crucero", () -> ridden().flightSpeed() > 0.7);
        then(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        shot(4, "25_vuelo_frente");
        shot(6, "26_vuelo_frente_b");
        then(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        then(1, () -> look(mc, 0, 8));
        shot(8, "27_vuelo_detras");
        then(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        shot(5, "27b_primera_persona");
        then(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        then(1, () -> look(mc, 90, 0));
        shot(10, "28_giro");
        shot(4, "28_giro_b");
        then(20, () -> look(mc, 0, 45));
        check(12, "dragon_picado_acelera", () -> ridden().flightSpeed() > 1.1);
        shot(1, "29_picado");
        then(1, () -> {
            look(mc, 0, 0);
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(true);
        });
        check(50, "dragon_frena", () -> ridden().flightSpeed() < 0.15);
        then(1, () -> look(mc, 40, 5));
        shot(10, "30_suspendido");

        // Fuego contra un zombi.
        then(1, () -> {
            mc.options.keyDown.setDown(false);
            look(mc, 0, 30);
        });
        server(20, () -> {
            Vec3 at = dragon().mouthPosition().add(serverPlayer().getLookAngle().scale(7));
            MinecraftServer server = serverPlayer().server;
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                    "summon husk " + at.x + " " + (at.y - 1) + " " + at.z + " {NoAI:1b,NoGravity:1b}");
        });
        then(10, () -> DragonTestKeys.fire(true));
        shot(15, "31_fuego");
        then(1, () -> look(mc, 50, 25));
        shot(8, "32_fuego_lado");
        check(10, "dragon_quema", () -> near("husk").stream()
                .allMatch(e -> ((LivingEntity) e).getHealth() < 20));
        check(1, "dragon_gasta_fuego", () -> ridden().fuel() < 0.95);
        then(1, () -> DragonTestKeys.fire(false));

        // Aterrizaje.
        then(10, () -> {
            look(mc, 0, 35);
            mc.options.keyUp.setDown(true);
        });
        then(14, () -> {
            look(mc, 30, 30);
            mc.options.keyUp.setDown(false);
        });
        shot(14, "33_aterrizando");
        check(120, "dragon_aterriza", () -> ridden().onGround());
        shot(20, "34_en_tierra");

        // Desmontar en el aire.
        then(1, () -> mc.options.keyJump.setDown(true));
        then(40, () -> mc.options.keyJump.setDown(false));
        server(5, () -> serverPlayer().stopRiding());
        check(10, "dragon_desmontar_caida_lenta",
                () -> serverPlayer().hasEffect(MobEffects.SLOW_FALLING));
        check(100, "dragon_baja_solo", () -> dragon() != null && dragon().onGround());
    }

    private void dragonExtras(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "clear @a", "effect clear @a", "time set noon", "tp @a 0.5 -60 0.5 0 8");
        cmd(5, "summon cacharros:dragon 0.5 -60 9.5 {NoAI:1b,Rotation:[120f,0f]}");
        server(10, () -> dragon().tame(serverPlayer()));
        server(20, () -> dragon().perform(Dragon.ROAR));
        shot(18, "40_rugido");
        server(40, () -> {
            dragon().setOrderedToSit(true);
            dragon().setInSittingPose(true);
        });
        cmd(1, "time set midnight");
        shot(80, "41_dormido");
        cmd(1, "time set noon", "kill @e[type=cacharros:dragon]");
        cmd(10, "summon cacharros:dragon 0.5 -60 3.5", "summon husk 6 -60 3.5 {NoAI:1b}");
        server(5, () -> {
            dragon().tame(serverPlayer());
            serverPlayer().startRiding(dragon());
        });
        server(60, () -> dragon().perform(Dragon.ROAR));
        check(10, "dragon_ruge_y_debilita", () -> near("husk").stream()
                .anyMatch(e -> ((LivingEntity) e).hasEffect(MobEffects.WEAKNESS)));
        then(1, () -> {
            look(mc, 0, -10);
            mc.options.keyJump.setDown(true);
        });
        then(40, () -> {
            mc.options.keyJump.setDown(false);
            mc.options.keyUp.setDown(true);
            look(mc, 0, 0);
        });
        server(20, () -> dragon().perform(Dragon.ROLL_LEFT));
        check(8, "dragon_tonel", () -> Math.abs(ridden().anim.barrel(1)) > 30);
        shot(1, "43_tonel");
        then(30, () -> mc.options.keyUp.setDown(false));
        server(5, () -> serverPlayer().stopRiding());
        cmd(5, "kill @e[type=!player]", "kill @e[type=item]");
    }

    private static void alienInteract(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof com.cacharros.Alienita) {
                mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND);
                return;
            }
        }
    }

    private void sandevistanScript(Minecraft mc) {
        cmd(10, "gamemode survival @a", "kill @e[type=!player]", "clear @a", "effect clear @a", "time set noon",
                "tp @a 0.5 -60 0.5 0 5", "item replace entity @a armor.chest with cacharros:sandevistan");
        cmd(5, "summon husk 0.5 -60 3 {NoAI:1b}");
        server(10, () -> com.cacharros.Sandevistan.activate(serverPlayer()));
        check(5, "sandevistan_congela", () -> serverPlayer().getServer().tickRateManager().isFrozen()
                && com.cacharros.Sandevistan.isActive());
        shot(15, "90_sandevistan");
        server(1, () -> {
            var husk = (LivingEntity) near("husk").get(0);
            serverPlayer().attack(husk);
            serverPlayer().attack(husk);
        });
        check(3, "sandevistan_acumula", () -> ((LivingEntity) near("husk").get(0)).getHealth() == 20f);
        server(1, () -> com.cacharros.Sandevistan.setRemaining(30));
        shot(10, "91_sandevistan_fin");
        check(40, "sandevistan_reanuda", () -> !serverPlayer().getServer().tickRateManager().isFrozen()
                && !com.cacharros.Sandevistan.isActive());
        check(5, "sandevistan_golpes_caen", () -> near("husk").isEmpty() || ((LivingEntity) near("husk").get(0)).getHealth() < 20f);
        cmd(1, "kill @e[type=!player]", "clear @a");
    }

    private void alienScript(Minecraft mc) {
        cmd(10, "gamemode survival @a", "kill @e[type=!player]", "clear @a", "time set noon", "setblock 0 -60 3 air", "tp @a 0.5 -60 0.5 0 5");
        cmd(5, "kill @e[type=cacharros:alienita]", "tp @a 0.5 -60 -1 0 4",
                "summon cacharros:alienita -2.4 -60 2 {NoAI:1b,Rotation:[165f,0f],Variant:0}",
                "summon cacharros:alienita -0.8 -60 2 {NoAI:1b,Rotation:[175f,0f],Variant:1}",
                "summon cacharros:alienita 0.8 -60 2 {NoAI:1b,Rotation:[185f,0f],Variant:2}",
                "summon cacharros:alienita 2.4 -60 2 {NoAI:1b,Rotation:[195f,0f],Variant:3}");
        then(1, () -> mc.options.hideGui = true);
        shot(25, "79_alienitas");
        then(1, () -> mc.options.hideGui = false);
        cmd(1, "kill @e[type=cacharros:alienita]", "tp @a 0.5 -60 0.5 0 5");
        cmd(5, "summon cacharros:alienita 0.5 -60 3.5 {NoAI:1b,Rotation:[180f,0f]}");
        then(1, () -> look(mc, 0, 5));
        shot(20, "80_alienita");
        cmd(1, "kill @e[type=cacharros:alienita]", "summon cacharros:alienita 0.5 -60 2.2 {NoAI:1b,Rotation:[180f,0f]}",
                "item replace entity @a weapon.mainhand with minecraft:cod 64");
        for (int i = 0; i < 24; i++) then(3, () -> alienInteract(mc));
        check(3, "alienita_domada", () -> near("alienita").stream().anyMatch(e -> ((com.cacharros.Alienita) e).isTame()));
        shot(10, "81_alienita_feliz");
        cmd(1, "clear @a");
        server(1, () -> {
            var a = (com.cacharros.Alienita) near("alienita").get(0);
            a.setOrderedToSit(true);
            a.setInSittingPose(true);
        });
        shot(20, "82_alienita_sentada");
        server(1, () -> {
            var a = (com.cacharros.Alienita) near("alienita").get(0);
            a.setOrderedToSit(false);
            a.setInSittingPose(false);
            a.setNoAi(false);
        });
        cmd(1, "summon husk 0.5 -60 6 {NoAI:1b}");
        check(80, "alienita_ataca", () -> near("husk").isEmpty() || ((LivingEntity) near("husk").get(0)).getHealth() < 20);
        cmd(1, "kill @e[type=!player]");
    }

    private void benchScript(Minecraft mc) {
        cmd(10, "kill @e[type=!player]", "clear @a", "time set noon", "tp @a 0.5 -60 0.5 0 0",
                "setblock 0 -60 3 cacharros:banco");
        server(5, () -> serverPlayer().openMenu(com.cacharros.Banco.provider(serverPlayer().level(), new net.minecraft.core.BlockPos(0, -60, 3))));
        server(10, () -> {
            var menu = (com.cacharros.BancoMenu) serverPlayer().containerMenu;
            net.minecraft.world.item.ItemStack pick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
            pick.setDamageValue(200);
            menu.getSlot(0).set(pick);
            menu.getSlot(1).set(new net.minecraft.world.item.ItemStack(com.cacharros.Armors.CHISPA, 2));
        });
        shot(15, "70_banco");
        server(1, () -> ((com.cacharros.BancoMenu) serverPlayer().containerMenu).clickMenuButton(serverPlayer(), 0));
        check(10, "banco_repara", () -> ((com.cacharros.BancoMenu) serverPlayer().containerMenu).getSlot(0).getItem().getDamageValue() < 200
                && ((com.cacharros.BancoMenu) serverPlayer().containerMenu).getSlot(1).getItem().getCount() == 1);
        shot(5, "71_banco_reparado");
        server(2, () -> serverPlayer().closeContainer());
        shot(10, "72_banco_bloque");
    }

    private void armorScript(Minecraft mc) {
        String[] slots = {"head", "chest", "legs", "feet"};
        String[] parts = {"casco", "peto", "pantalones", "botas"};
        cmd(10, "gamemode survival @a", "kill @e[type=!player]", "clear @a", "effect clear @a", "time set noon", "tp @a 0.5 -60 0.5 0 10");
        for (int i = 0; i < 4; i++) cmd(1, "item replace entity @a armor." + slots[i] + " with cacharros:tormenta_" + parts[i]);
        cmd(5, "summon husk 0.5 -60 3 {NoAI:1b}");
        server(25, () -> {
            ServerPlayer p = serverPlayer();
            LivingEntity husk = (LivingEntity) near("husk").get(0);
            p.hurt(p.damageSources().mobAttack(husk), 1);
        });
        check(10, "tormenta_velocidad", () -> serverPlayer().hasEffect(MobEffects.MOVEMENT_SPEED));
        check(5, "tormenta_descarga", () -> ((LivingEntity) near("husk").get(0)).getHealth() < 20);
        shot(1, "60_tormenta");
        cmd(5, "kill @e[type=!player]");
        for (int i = 0; i < 4; i++) cmd(1, "item replace entity @a armor." + slots[i] + " with cacharros:espectral_" + parts[i]);
        check(30, "espectral_vision", () -> serverPlayer().hasEffect(MobEffects.NIGHT_VISION));
        shot(1, "61_espectral");
        cmd(1, "clear @a", "summon cacharros:chispin 0.5 -60 3 {NoAI:1b,Rotation:[180f,0f]}");
        then(1, () -> look(mc, 0, 10));
        shot(20, "62_chispin");
        server(1, () -> near("chispin").get(0).hurt(serverPlayer().damageSources().generic(), 1));
        check(8, "chispin_bola", () -> ((com.cacharros.Chispin) near("chispin").get(0)).isCurled());
        shot(12, "63_chispin_bola");
        cmd(1, "kill @e[type=!player]");
    }

    private static List<Fantasmita> ghosts() {
        return near("fantasmita").stream().map(e -> (Fantasmita) e).toList();
    }

    private void ghostScript(Minecraft mc) {
        cmd(20, "kill @e[type=!player]", "clear @a", "time set noon", "tp @a 0.5 -60 0.5 0 15");
        cmd(5, "summon cacharros:fantasmita -0.7 -59.6 3 {NoAI:1b,Rotation:[180f,0f]}",
                "summon cacharros:fantasmita 0.5 -59.6 3.4 {NoAI:1b,Rotation:[180f,0f],Color:14}",
                "summon cacharros:fantasmita 1.7 -59.6 3 {NoAI:1b,Rotation:[180f,0f],Color:3}");
        then(1, () -> look(mc, 45, 15));
        shot(30, "50_fantasmas");
        cmd(1, "kill @e[type=cacharros:fantasmita]");
        cmd(20, "summon cacharros:fantasmita 0.5 -59.6 2.5 {NoAI:1b,Rotation:[180f,0f]}",
                "item replace entity @a weapon.mainhand with minecraft:candle 16");
        for (int i = 0; i < 12; i++) {
            then(4, () -> ghosts().stream().filter(g -> !g.isTame()).findFirst().ifPresent(g -> interact(mc)));
        }
        check(5, "fantasma_domado", () -> ghosts().stream().anyMatch(Fantasmita::isTame));
        cmd(1, "item replace entity @a weapon.mainhand with minecraft:pink_dye 4");
        then(8, () -> interact(mc));
        check(5, "fantasma_tenido", () -> ghosts().stream().anyMatch(g -> g.color() == DyeColor.PINK));
        cmd(1, "clear @a");
        shot(30, "53_fantasma_domado");
    }

    private static void interact(Minecraft mc) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Fantasmita) {
                mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND);
                return;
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
        dragonScript(mc);

        dragonExtras(mc);
        armorScript(mc);
        benchScript(mc);
        alienScript(mc);
        sandevistanScript(mc);
        ghostScript(mc);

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
