package com.voley.test;

import com.voley.BallEntity;
import com.voley.BallPatterns;
import com.voley.ScoreboardBlockEntity;
import com.voley.ScoreboardMenu;
import com.voley.BallStripes;
import com.voley.BallTune;
import com.voley.TuneBenchMenu;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.voley.NetEntity;
import com.voley.Pegasus;
import com.voley.PegasusDnaMenu;
import com.voley.PegasusEditorMenu;
import com.voley.PegasusGenes;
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

        // 4) Los golpes no la rompen; picar una valla sí, y suelta el objeto.
        server(3, () -> {
            ServerPlayer p = serverPlayer();
            nets().get(0).hurt(p.damageSources().playerAttack(p), 1);
            nets().get(0).hurt(p.damageSources().explosion(null, null), 1);
        });
        check(5, "red_ignora_golpes", () -> nets().size() == 1);
        server(2, () -> serverPlayer().gameMode.destroyBlock(new BlockPos(5, -60, 4)));
        check(3, "red_se_rompe", () -> nets().isEmpty());
        check(1, "red_suelta_objeto", () -> serverPlayer().level().getEntitiesOfClass(ItemEntity.class,
                new AABB(serverPlayer().blockPosition()).inflate(96)).stream().anyMatch(i -> i.getItem().getItem() instanceof com.voley.NetItem));

        // 4b) Efectos al elegir una valla y apuntar a otra.
        cmd(2, "kill @e[type=item]", "setblock 0 -60 4 minecraft:oak_fence", "setblock 5 -60 4 minecraft:oak_fence",
                "item replace entity @a weapon.mainhand with voley:net_red 4", "tp @a 2.5 -60 0.5 -35.5 15");
        server(1, () -> {
            Voley.SELECTIONS.clear();
            serverPlayer().setYRot(-35.5f);
            serverPlayer().setXRot(15f);
        });
        then(1, () -> look(mc, -35.5f, 15));
        then(5, () -> click(mc, 0, -60, 4));
        check(2, "seleccion_guardada", () -> Voley.SELECTIONS.containsKey(serverPlayer().getUUID()));
        shot(14, "04_seleccion_valida");
        server(1, () -> {
            serverPlayer().setYRot(-71.6f);
            serverPlayer().setXRot(11f);
        });
        then(1, () -> look(mc, -71.6f, 11f));
        shot(14, "05_seleccion_invalida");
        check(1, "apunta_a_valla_invalida", () -> {
            net.minecraft.world.phys.HitResult h = serverPlayer().pick(8.0, 0f, false);
            LOG.info("SHOTS INFO pick={} yaw={} pitch={} pos={}", h, serverPlayer().getYRot(), serverPlayer().getXRot(), serverPlayer().position());
            return h instanceof BlockHitResult b && b.getBlockPos().equals(new BlockPos(8, -60, 2))
                    && com.voley.NetItem.check(new BlockPos(0, -60, 4), b.getBlockPos()) == com.voley.NetItem.Check.ALIGN;
        });
        then(1, () -> click(mc, 0, -60, 4));
        check(3, "seleccion_cancelada", () -> !Voley.SELECTIONS.containsKey(serverPlayer().getUUID()));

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
        benchScript(mc);
        dolphinScript(mc);
        sizeScript(mc);
        strandedScript(mc);
        whistleScript(mc);
        patternScript(mc);
        rachaScript(mc);
        extraScript(mc);
        scoreScript(mc);
        pegasusScript(mc);
        chalkScript(mc);
        runeScript(mc);
        horseColorScript(mc);
        petCrowScript(mc);
        tameVultureScript(mc);
        phoenixScript(mc);
        angryPhoenixScript(mc);
        ridePhoenixScript(mc);
        rescueScript(mc);
        sparrowScript(mc);
        eggScript(mc);
        perchedScript(mc);
        sitScript(mc);
        creativeRescueScript(mc);
        guideScript(mc);
        bellScript(mc);
        tubeScript(mc);
        headScript(mc);
        twoRidersScript(mc);
        stepsScript(mc);
        nookScript(mc);
        linksScript(mc);
        leverScript(mc);
        shakeScript(mc);
        skinScript(mc);
        phoenixSkinScript(mc);
        birdHouseScript(mc);
        scoreDropScript(mc);
        sharkScript(mc);
    }

    // ---------- Campanilla y pelota elegida ----------

    private static com.voley.VoleyDolphin FRIEND;
    private static BallEntity CHOSEN;
    private static BallEntity SPARE;

    private void bellScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 600.5 -60 599.5 0 10");
        cmd(20, "fill 596 -63 608 604 -60 616 minecraft:stone", "fill 597 -62 609 603 -60 615 minecraft:water");
        server(10, () -> {
            ServerPlayer p = serverPlayer();
            FRIEND = Voley.DOLPHIN.create(p.serverLevel());
            FRIEND.moveTo(600.5, -61, 612.5, 0, 0);
            p.serverLevel().addFreshEntity(FRIEND);
            ItemStack bell = new ItemStack(Voley.HAND_BELL);
            p.setItemInHand(InteractionHand.MAIN_HAND, bell);
            Voley.HAND_BELL.interactLivingEntity(bell, p, FRIEND, InteractionHand.MAIN_HAND);
        });
        check(3, "campanilla_se_asocia", () -> com.voley.BellItem.carries(serverPlayer(), FRIEND.getUUID())
                && FRIEND.partner() == serverPlayer());
        server(3, () -> {
            ServerPlayer p = serverPlayer();
            ItemStack whistle = new ItemStack(Voley.WHISTLE);
            p.getInventory().setItem(1, p.getMainHandItem());
            p.setItemInHand(InteractionHand.MAIN_HAND, whistle);
            CHOSEN = Voley.spawnBall(p.level(), new Vec3(600.5, -59, 585.5), Vec3.ZERO, Voley.BALL_BASIC);
            Voley.WHISTLE.interactLivingEntity(whistle, p, FRIEND, InteractionHand.MAIN_HAND);
            CHOSEN.interact(p, InteractionHand.MAIN_HAND);
            FRIEND.hits = 0;
            // Otra pelota le cae encima: no es la suya.
            SPARE = Voley.spawnBall(p.level(), new Vec3(600.5, -58, 612.5), Vec3.ZERO, Voley.BALL_CLASSIC);
        });
        check(3, "silbato_une_delfin_y_pelota", () -> CHOSEN.mark() != null && CHOSEN.mark().equals(FRIEND.ballId()));
        check(60, "delfin_ignora_las_demas_pelotas", () -> FRIEND.hits == 0);
        server(1, () -> {
            ItemStack back = CHOSEN.toStack();
            SPARE.discard();
            CHOSEN.discard();
            CHOSEN = Voley.spawnBall(serverPlayer().level(), new Vec3(600.5, -58, 612.5), Vec3.ZERO, back);
        });
        for (int i = 0; i < 8; i++) then(10, () -> LOG.info("SHOTS INFO delfin elegido hits={} water={} pos={} ball={}",
                FRIEND.hits, FRIEND.isInWater(), FRIEND.position(), CHOSEN.position()));
        check(1, "delfin_juega_con_su_pelota_recogida_y_sacada", () -> FRIEND.hits >= 1 && CHOSEN.mark().equals(FRIEND.ballId()));
        cmd(1, "kill @e[type=!player]", "clear @a");
    }

    // ---------- Silbato con clics de verdad, nombres y brillo ----------

    private static NetEntity LINKNET;

    private static boolean glowing(Minecraft mc, Entity target) {
        Entity seen = mc.level.getEntity(target.getId());
        return seen != null && mc.shouldEntityAppearGlowing(seen);
    }

    private static void clickBlock(Minecraft mc, BlockPos pos) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    private void linksScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 720.5 -60 600.5 0 15",
                "setblock 718 -60 603 minecraft:oak_fence", "setblock 722 -60 603 minecraft:oak_fence");
        server(20, () -> {
            ServerLevel level = serverPlayer().serverLevel();
            LINKNET = Voley.createNet(level, new BlockPos(718, -60, 603), new BlockPos(722, -60, 603), DyeColor.WHITE);
            FRIEND = Voley.DOLPHIN.create(level);
            FRIEND.moveTo(721.5, -60, 602.0, 90, 0);
            FRIEND.setNoAi(true);
            FRIEND.setCustomName(net.minecraft.network.chat.Component.literal("Pepe"));
            level.addFreshEntity(FRIEND);
            CHOSEN = Voley.spawnBall(level, new Vec3(719.5, -60, 602.0), Vec3.ZERO, Voley.BALL_BASIC);
        });
        cmd(5, "item replace entity @a weapon.mainhand with voley:whistle");
        then(20, () -> interact(mc, FRIEND));
        then(10, () -> clickBlock(mc, new BlockPos(722, -60, 603)));
        then(10, () -> interact(mc, CHOSEN));
        check(10, "silbato_clic_delfin_red_y_pelota", () -> {
            ItemStack held = serverPlayer().getMainHandItem();
            LOG.info("SHOTS INFO silbato dolphin={} net={} ball={} mark={}", com.voley.WhistleItem.dolphinOf(held),
                    FRIEND.netId(), FRIEND.ballId(), CHOSEN.mark());
            return LINKNET.getUUID().equals(FRIEND.netId()) && CHOSEN.mark() != null && CHOSEN.mark().equals(FRIEND.ballId())
                    && FRIEND.getUUID().equals(com.voley.WhistleItem.dolphinOf(held));
        });
        check(1, "silbato_dice_el_nombre", () -> com.voley.Links.to(mc.player.getMainHandItem(), "delfin").getString().equals("a Pepe")
                || com.voley.Links.to(mc.player.getMainHandItem(), "delfin").getString().equals("to Pepe"));
        check(10, "delfin_red_y_pelota_brillan", () -> glowing(mc, FRIEND) && glowing(mc, LINKNET) && glowing(mc, CHOSEN));
        shot(5, "210_silbato_marcado");
        cmd(1, "item replace entity @a weapon.mainhand with minecraft:air");
        check(10, "sin_silbato_no_brillan", () -> !glowing(mc, FRIEND) && !glowing(mc, LINKNET) && !glowing(mc, CHOSEN));
        cmd(1, "kill @e[type=!player]", "clear @a", "setblock 718 -60 603 minecraft:air", "setblock 722 -60 603 minecraft:air");
    }

    // ---------- Gorrión y palanca ----------

    private static final BlockPos LEVER = new BlockPos(740, -59, 603);

    private static boolean leverOn() {
        var state = serverPlayer().serverLevel().getBlockState(LEVER);
        return state.is(Blocks.LEVER) && state.getValue(net.minecraft.world.level.block.LeverBlock.POWERED);
    }

    private void leverScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 740.5 -60 600.5 0 5");
        cmd(20, "setblock 740 -59 604 minecraft:stone", "setblock 741 -59 604 minecraft:redstone_lamp",
                "setblock 740 -59 603 minecraft:lever[face=wall,facing=north]");
        server(10, () -> {
            ServerPlayer p = serverPlayer();
            ERRAND = Voley.SPARROW.create(p.serverLevel());
            ERRAND.moveTo(736.5, -60, 601.5, 0, 0);
            ERRAND.setCustomName(net.minecraft.network.chat.Component.literal("Pipo"));
            p.serverLevel().addFreshEntity(ERRAND);
            ERRAND.tame(p.getUUID());
        });
        server(10, () -> ERRAND.teleportTo(738.0, -60, 601.5));
        then(10, () -> interact(mc, ERRAND));
        server(3, () -> ERRAND.teleportTo(736.5, -60, 601.5));
        cmd(3, "item replace entity @a weapon.mainhand with voley:tube_whistle");
        server(3, () -> ERRAND.teleportTo(738.5, -60, 602.0));
        then(10, () -> interact(mc, ERRAND));
        then(10, () -> clickBlock(mc, LEVER));
        check(10, "silbato_de_tubo_asocia_palanca", () -> LEVER.equals(com.voley.TubeWhistleItem.buttonOf(serverPlayer().getMainHandItem()))
                && !leverOn() && ERRAND.isSitting());
        check(5, "gorrion_y_palanca_marcados", () -> glowing(mc, ERRAND) && LEVER.equals(com.voley.LinkHighlight.marked()));
        shot(5, "211_gorrion_y_palanca_marcados");
        // Sentado y lejos: no hace nada.
        server(3, () -> ERRAND.teleportTo(736.5, -60, 600.5));
        then(10, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        check(60, "gorrion_sentado_lejos_no_va", () -> ERRAND.isSitting() && !ERRAND.onErrand() && !leverOn());
        // Sentado y cerca: la activa y vuelve.
        server(3, () -> ERRAND.teleportTo(739.5, -60, 602.0));
        then(10, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        check(100, "gorrion_activa_la_palanca", () -> leverOn() && ERRAND.isSitting() && !ERRAND.onErrand());
        shot(1, "212_palanca_activada");
        then(30, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        check(100, "gorrion_desactiva_la_palanca", () -> !leverOn() && ERRAND.isSitting());
        cmd(1, "kill @e[type=!player]", "clear @a", "setblock 740 -59 603 minecraft:air", "setblock 740 -59 604 minecraft:air",
                "setblock 741 -59 604 minecraft:air");
    }

    // ---------- El fénix sin su dueño ----------

    private void shakeScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 760.5 -60 600.5 0 10");
        server(30, () -> {
            PHOENIX = spawnPhoenix(760.5, -60, 603.5, 0);
            PHOENIX.tame(serverPlayer().getUUID());
        });
        then(10, () -> interact(mc, PHOENIX));
        server(10, () -> {
            SECOND = net.minecraft.world.entity.EntityType.PIG.create(serverPlayer().serverLevel());
            SECOND.moveTo(PHOENIX.getX(), PHOENIX.getY(), PHOENIX.getZ(), 0, 0);
            serverPlayer().serverLevel().addFreshEntity(SECOND);
            SECOND.startRiding(PHOENIX, true);
        });
        server(10, () -> serverPlayer().stopRiding());
        then(1, () -> sideCamera(mc, 769.0, -59.0, 603.5));
        shot(4, "213_fenix_se_sacude");
        check(30, "fenix_baja_al_otro_al_irse_el_dueno", () -> !SECOND.isPassenger() && PHOENIX.getPassengers().isEmpty());
        then(1, () -> ownCamera(mc, net.minecraft.client.CameraType.FIRST_PERSON));
        // Un jugador que no es el dueño, solo encima: no conduce y el fénix lo baja.
        server(5, () -> {
            SECOND.discard();
            PHOENIX.tame(java.util.UUID.randomUUID());
        });
        server(5, () -> serverPlayer().startRiding(PHOENIX, true));
        check(3, "segundo_jinete_no_conduce", () -> {
            var bird = (com.voley.Phoenix) mc.level.getEntity(PHOENIX.getId());
            return mc.player.getVehicle() == bird && bird.getControllingPassenger() == null && PHOENIX.getControllingPassenger() == null;
        });
        check(30, "el_extrano_acaba_en_el_suelo", () -> !serverPlayer().isPassenger() && !mc.player.isPassenger());
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Silbato de tubo ----------

    private static com.voley.Sparrow ERRAND;
    private static final BlockPos PUSH = new BlockPos(620, -59, 603);
    private static Vec3 PERCHED_AT;

    private static boolean pushed() {
        var state = serverPlayer().serverLevel().getBlockState(PUSH);
        return state.is(Blocks.OAK_BUTTON) && state.getValue(net.minecraft.world.level.block.ButtonBlock.POWERED);
    }

    private void tubeScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 620.5 -60 600.5 0 5");
        cmd(20, "setblock 620 -59 604 minecraft:stone", "setblock 621 -59 604 minecraft:redstone_lamp",
                "setblock 620 -59 603 minecraft:oak_button[face=wall,facing=north]");
        server(10, () -> {
            ServerPlayer p = serverPlayer();
            ERRAND = Voley.SPARROW.create(p.serverLevel());
            ERRAND.moveTo(618.5, -60, 602.5, 0, 0);
            p.serverLevel().addFreshEntity(ERRAND);
            ERRAND.tame(p.getUUID());
        });
        then(10, () -> interact(mc, ERRAND));
        check(5, "gorrion_quieto_para_el_recado", () -> ERRAND.isSitting());
        cmd(1, "item replace entity @a weapon.mainhand with voley:tube_whistle");
        then(10, () -> interact(mc, ERRAND));
        then(10, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(PUSH), Direction.NORTH, PUSH, false)));
        check(10, "silbato_de_tubo_asocia_gorrion_y_boton", () -> {
            ItemStack held = serverPlayer().getMainHandItem();
            return ERRAND.getUUID().equals(com.voley.TubeWhistleItem.sparrowOf(held))
                    && PUSH.equals(com.voley.TubeWhistleItem.buttonOf(held)) && !pushed() && ERRAND.isSitting();
        });
        then(1, () -> {
            OK_A = false;
            PERCHED_AT = ERRAND.position();
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        });
        shot(12, "200_gorrion_va_al_boton");
        for (int i = 0; i < 40; i++) server(2, () -> OK_A |= pushed());
        check(2, "gorrion_pulsa_el_boton", () -> OK_A && ERRAND.pressed == 1);
        shot(1, "201_boton_pulsado");
        check(120, "gorrion_vuelve_a_su_sitio", () -> {
            LOG.info("SHOTS INFO recado vuelta pos={} sat={} air={}", ERRAND.position(), ERRAND.isSitting(), ERRAND.airborne());
            return ERRAND.isSitting() && !ERRAND.airborne() && ERRAND.position().distanceTo(PERCHED_AT) < 0.5;
        });
        // Desde la cabeza: va, pulsa y vuelve a subirse.
        server(1, () -> {
            ServerPlayer p = serverPlayer();
            ItemStack whistle = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setShiftKeyDown(true);
            ERRAND.interact(p, InteractionHand.MAIN_HAND);
            p.setShiftKeyDown(false);
            p.setItemInHand(InteractionHand.MAIN_HAND, whistle);
        });
        check(5, "gorrion_en_la_cabeza_antes_del_recado", () -> ERRAND.perched());
        then(30, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        check(200, "gorrion_pulsa_y_vuelve_a_la_cabeza", () -> {
            LOG.info("SHOTS INFO recado cabeza pressed={} perched={} pos={}", ERRAND.pressed, ERRAND.perched(), ERRAND.position());
            return ERRAND.pressed == 2 && ERRAND.perched();
        });
        cmd(1, "kill @e[type=!player]", "clear @a", "setblock 620 -59 603 minecraft:air", "setblock 620 -59 604 minecraft:air",
                "setblock 621 -59 604 minecraft:air");
    }

    // ---------- Pelota con cabeza ----------

    private static BallEntity HEADBALL;

    private static String headName(ItemStack stack) {
        var profile = stack.get(net.minecraft.core.component.DataComponents.PROFILE);
        return profile == null ? "" : profile.name().orElse("");
    }

    private void headScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 640.5 -60 600.5 0 5");
        cmd(20, "setblock 640 -60 603 voley:ball_bench");
        server(10, () -> serverPlayer().openMenu(Voley.benchProvider(serverPlayer().level(), new BlockPos(640, -60, 603))));
        server(5, () -> {
            ItemStack tag = new ItemStack(Items.NAME_TAG);
            tag.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Notch"));
            menu().getSlot(0).set(new ItemStack(Voley.BALL_BASIC));
            menu().getSlot(TuneBenchMenu.PATTERN).set(new ItemStack(Voley.PATTERN_PECULIAR));
            menu().getSlot(1).set(tag);
        });
        check(5, "etiqueta_y_peculiar_dan_cabeza", () -> {
            ItemStack out = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return out.getOrDefault(Voley.PATTERN, 0) == BallPatterns.HEAD && headName(out).equalsIgnoreCase("Notch");
        });
        then(100, () -> LOG.info("SHOTS INFO perfil {}",
                menu().getSlot(TuneBenchMenu.OUT).getItem().get(net.minecraft.core.component.DataComponents.PROFILE)));
        shot(5, "202_mesa_cabeza");
        server(1, () -> menu().clicked(TuneBenchMenu.OUT, 0, ClickType.PICKUP, serverPlayer()));
        check(3, "la_etiqueta_se_gasta", () -> menu().getSlot(1).getItem().isEmpty() && menu().getSlot(0).getItem().isEmpty()
                && headName(menu().getCarried()).equalsIgnoreCase("Notch"));
        server(1, () -> {
            ServerPlayer p = serverPlayer();
            ItemStack mine = menu().getCarried().copy();
            menu().setCarried(ItemStack.EMPTY);
            p.closeContainer();
            p.getInventory().setItem(0, mine);
            ItemStack big = mine.copy();
            big.set(Voley.SIZE, 4);
            HEADBALL = Voley.spawnBall(p.level(), new Vec3(639.9, -59.2, 602.4), Vec3.ZERO, big);
            HEADBALL.setNoGravity(true);
            ItemStack other = mine.copy();
            other.set(net.minecraft.core.component.DataComponents.PROFILE,
                    new net.minecraft.world.item.component.ResolvableProfile(p.getGameProfile()));
            other.set(Voley.SIZE, 4);
            Voley.spawnBall(p.level(), new Vec3(641.3, -59.2, 602.4), Vec3.ZERO, other).setNoGravity(true);
        });
        check(5, "cabeza_ida_y_vuelta", () -> {
            CompoundTag saved = new CompoundTag();
            HEADBALL.save(saved);
            BallEntity copy = new BallEntity(Voley.BALL, serverPlayer().level());
            copy.load(saved);
            return copy.head() != null && headName(copy.toStack()).equalsIgnoreCase("Notch")
                    && ((BallEntity) Minecraft.getInstance().level.getEntity(HEADBALL.getId())).head() != null;
        });
        shot(30, "203_pelotas_cabeza");
        cmd(1, "kill @e[type=!player]", "clear @a", "setblock 640 -60 603 minecraft:air");
    }

    // ---------- Skins del pegaso ----------

    private static Pegasus SOULPEG;
    private static net.minecraft.world.entity.LivingEntity DUMMY;

    private static void dummy(double x, double z) {
        ServerLevel level = serverPlayer().serverLevel();
        var mob = net.minecraft.world.entity.EntityType.IRON_GOLEM.create(level);
        mob.setNoAi(true);
        mob.moveTo(x, -60, z, 180, 0);
        level.addFreshEntity(mob);
        DUMMY = mob;
    }

    private void skinScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "time set noon", "tp @a 780.5 -60 599.5 0 5");
        server(20, () -> {
            PEG = spawnPegasus(778.5, -60, 603.5, 120, 0, 0, 0, 1);
            PEG.setSkin(PegasusGenes.SKIN_FIRE);
            PEG.setNoAi(true);
            SOULPEG = spawnPegasus(782.5, -60, 603.5, 240, 0, 0, 0, 1);
            SOULPEG.setSkin(PegasusGenes.SKIN_SOUL);
            SOULPEG.setNoAi(true);
        });
        then(10, () -> mc.options.hideGui = true);
        shot(20, "220_skins_fuego_y_alma");
        cmd(1, "time set midnight");
        shot(30, "221_skins_de_noche");
        cmd(1, "time set noon");
        then(1, () -> mc.options.hideGui = false);
        server(5, () -> serverPlayer().openMenu(new net.minecraft.world.SimpleMenuProvider(
                (id, inv, p) -> new PegasusEditorMenu(id, inv, SOULPEG), net.minecraft.network.chat.Component.literal("Editor"))));
        then(10, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, PegasusEditorMenu.selectButton(PegasusEditorMenu.SKIN)));
        shot(10, "222_editor_skins");
        then(1, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, PegasusEditorMenu.valueButton(PegasusGenes.SKIN_FIRE)));
        check(10, "editor_cambia_la_skin", () -> SOULPEG.skin() == PegasusGenes.SKIN_FIRE);
        then(1, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, PegasusEditorMenu.valueButton(PegasusGenes.SKIN_SOUL)));
        then(10, () -> mc.player.closeContainer());
        // Montado: el aliento de cada uno.
        for (boolean fire : new boolean[] {true, false}) {
            cmd(5, "kill @e[type=!player]", "tp @a 780.5 -60 600.5 0 5");
            server(10, () -> {
                PEG = spawnPegasus(780.5, -60, 600.5, 0, 0, 0, 0, 0);
                PEG.setSkin(fire ? PegasusGenes.SKIN_FIRE : PegasusGenes.SKIN_SOUL);
                PEG.setTamed(true);
                PEG.equipSaddle(new ItemStack(Items.SADDLE), null);
                serverPlayer().startRiding(PEG, true);
                dummy(780.5, 607.5);
            });
            then(10, () -> {
                look(mc, 0, 8);
                sideCamera(mc, 789.0, -59.0, 604.0);
                breathKey(mc).setDown(true);
            });
            shot(20, fire ? "223_aliento_azul" : "224_aliento_verde");
            check(5, fire ? "fuego_azul_quema" : "aliento_de_alma_marchita", () -> DUMMY.getHealth() < DUMMY.getMaxHealth()
                    && (fire ? DUMMY.getRemainingFireTicks() > 0 : DUMMY.hasEffect(net.minecraft.world.effect.MobEffects.WITHER)));
            then(1, () -> {
                breathKey(mc).setDown(false);
                ownCamera(mc, net.minecraft.client.CameraType.FIRST_PERSON);
            });
            server(5, () -> serverPlayer().stopRiding());
        }
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Skins del fénix ----------

    private static com.voley.Phoenix SOULBIRD;
    private static com.voley.Phoenix ICEBIRD;
    private static com.voley.Phoenix VOIDBIRD;

    private void phoenixSkinScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "time set noon", "tp @a 800.5 -60 596.5 0 -5");
        server(20, () -> {
            PHOENIX = spawnPhoenix(795.5, -60, 608.5, -120);
            PHOENIX.setSkin(PegasusGenes.SKIN_FIRE);
            PHOENIX.setNoAi(true);
            SOULBIRD = spawnPhoenix(805.5, -60, 608.5, 120);
            SOULBIRD.setSkin(PegasusGenes.SKIN_SOUL);
            SOULBIRD.setNoAi(true);
        });
        then(10, () -> mc.options.hideGui = true);
        shot(30, "230_fenix_azul_y_condenado");
        cmd(1, "time set midnight");
        shot(30, "231_fenix_de_noche");
        cmd(1, "time set noon", "tp @a 805.5 -60 603.0 0 -12");
        shot(30, "232_fenix_condenado_de_cerca");
        cmd(1, "kill @e[type=!player]", "tp @a 850.5 -60 596.5 0 -5");
        server(20, () -> {
            ICEBIRD = spawnPhoenix(845.5, -60, 608.5, -120);
            ICEBIRD.setSkin(PegasusGenes.SKIN_FROST);
            ICEBIRD.setNoAi(true);
            VOIDBIRD = spawnPhoenix(855.5, -60, 608.5, 120);
            VOIDBIRD.setSkin(PegasusGenes.SKIN_VOID);
            VOIDBIRD.setNoAi(true);
        });
        shot(30, "236_fenix_escarcha_y_vacio");
        cmd(1, "time set midnight");
        shot(30, "237_fenix_escarcha_y_vacio_de_noche");
        cmd(1, "time set noon", "tp @a 845.5 -60 603.0 0 -12");
        shot(30, "238_fenix_escarcha_de_cerca");
        cmd(1, "tp @a 855.5 -60 603.0 0 -12");
        shot(30, "239_fenix_vacio_de_cerca");
        then(1, () -> mc.options.hideGui = false);
        cmd(1, "kill @e[type=!player]", "tp @a 800.5 -60 596.5 0 -5");
        server(20, () -> {
            SOULBIRD = spawnPhoenix(805.5, -60, 608.5, 120);
            SOULBIRD.setSkin(PegasusGenes.SKIN_SOUL);
            SOULBIRD.setNoAi(true);
        });
        // El editor de genes abre las skins con clic de verdad.
        cmd(1, "item replace entity @a weapon.mainhand with voley:gene_editor");
        server(5, () -> SOULBIRD.moveTo(800.5, -60, 599.5, 180, 0));
        cmd(1, "tp @a 800.5 -60 596.5 0 5");
        then(20, () -> interact(mc, SOULBIRD));
        check(10, "editor_abre_las_skins_del_fenix", () -> mc.player.containerMenu instanceof com.voley.PhoenixSkinMenu menu
                && menu.skin() == PegasusGenes.SKIN_SOUL && mc.level.getEntity(menu.entityId()) instanceof com.voley.Phoenix);
        shot(10, "233_editor_skins_fenix");
        then(1, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, PegasusGenes.SKIN_FIRE));
        check(10, "editor_cambia_la_skin_del_fenix", () -> SOULBIRD.skin() == PegasusGenes.SKIN_FIRE);
        then(1, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, PegasusGenes.SKIN_VOID));
        check(10, "editor_pone_la_skin_del_vacio", () -> SOULBIRD.skin() == PegasusGenes.SKIN_VOID);
        shot(10, "240_editor_skin_vacio");
        then(1, () -> mc.player.closeContainer());
        for (int skin : new int[] {PegasusGenes.SKIN_FIRE, PegasusGenes.SKIN_SOUL, PegasusGenes.SKIN_FROST, PegasusGenes.SKIN_VOID}) {
            cmd(10, "kill @e[type=!player]", "clear @a", "tp @a 800.5 -60 600.5 0 15");
            server(10, () -> {
                PHOENIX = spawnPhoenix(800.5, -60, 600.5, 0);
                PHOENIX.setSkin(skin);
                PHOENIX.tame(serverPlayer().getUUID());
                serverPlayer().startRiding(PHOENIX, true);
                dummy(800.5, 609.5);
            });
            then(20, () -> {
                look(mc, 0, 15);
                sideCamera(mc, 812.0, -58.0, 606.0);
                breathKey(mc).setDown(true);
            });
            String[] names = {"234_fenix_aliento_azul", "235_fenix_aliento_verde", "241_fenix_aliento_escarcha", "242_fenix_aliento_vacio"};
            String[] checks = {"fenix_azul_quema", "fenix_condenado_marchita", "fenix_escarcha_congela", "fenix_vacio_hace_levitar"};
            shot(20, names[skin - 1]);
            check(5, checks[skin - 1], () -> DUMMY.getHealth() < DUMMY.getMaxHealth() && switch (skin) {
                case PegasusGenes.SKIN_FIRE -> DUMMY.getRemainingFireTicks() > 0;
                case PegasusGenes.SKIN_SOUL -> DUMMY.hasEffect(net.minecraft.world.effect.MobEffects.WITHER)
                        && DUMMY.getRemainingFireTicks() <= 0;
                case PegasusGenes.SKIN_FROST -> DUMMY.getTicksFrozen() > 0
                        && DUMMY.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                default -> DUMMY.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            });
            then(1, () -> {
                breathKey(mc).setDown(false);
                ownCamera(mc, net.minecraft.client.CameraType.FIRST_PERSON);
            });
            server(5, () -> serverPlayer().stopRiding());
        }
        cmd(1, "kill @e[type=!player]", "clear @a", "gamemode survival @a");
        String[] icons = {"whistle", "tube_whistle", "hand_bell", "inflator", "gene_editor", "dna_scanner", "phoenix_feather"};
        for (int i = 0; i < icons.length; i++) cmd(1, "item replace entity @a hotbar." + i + " with voley:" + icons[i]);
        then(20, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(20, "243_iconos");
        then(1, () -> mc.player.closeContainer());
    }

    // ---------- Dos en el fénix y fuego por la boca ----------

    private static net.minecraft.world.entity.animal.Pig SECOND;

    private static void sideCamera(Minecraft mc, double x, double y, double z) {
        var eye = new net.minecraft.world.entity.decoration.ArmorStand(mc.level, x, y, z);
        eye.moveTo(x, y, z, 90, 4);
        eye.yHeadRot = eye.yHeadRotO = 90;
        eye.setOldPosAndRot();
        mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        mc.setCameraEntity(eye);
    }

    private static void ownCamera(Minecraft mc, net.minecraft.client.CameraType type) {
        mc.setCameraEntity(mc.player);
        mc.options.setCameraType(type);
    }

    private void twoRidersScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 660.5 -60 600.5 0 10");
        server(30, () -> {
            PHOENIX = spawnPhoenix(660.5, -60, 603.5, 0);
            PHOENIX.tame(serverPlayer().getUUID());
        });
        then(10, () -> interact(mc, PHOENIX));
        then(1, () -> {
            mc.player.input = new TestInput();
            TestInput.fwd = 0;
            TestInput.jump = false;
            TestInput.sneak = false;
            look(mc, 0, 0);
        });
        server(5, () -> {
            SECOND = net.minecraft.world.entity.EntityType.PIG.create(serverPlayer().serverLevel());
            SECOND.moveTo(PHOENIX.getX(), PHOENIX.getY(), PHOENIX.getZ(), 0, 0);
            serverPlayer().serverLevel().addFreshEntity(SECOND);
            // Un cerdo hace de segundo pasajero: la prueba solo tiene un jugador.
            SECOND.startRiding(PHOENIX, true);
        });
        check(10, "fenix_lleva_a_dos", () -> PHOENIX.getPassengers().size() == 2 && PHOENIX.getFirstPassenger() == serverPlayer()
                && SECOND.getZ() < serverPlayer().getZ() - 0.6);
        then(1, () -> {
            mc.options.hideGui = true;
            sideCamera(mc, 669.0, -59.0, 603.5);
        });
        shot(20, "204_fenix_dos_jinetes");
        then(1, () -> breathKey(mc).setDown(true));
        shot(20, "205_fenix_fuego_por_la_boca");
        check(1, "llamarada_sale_de_la_boca", () -> {
            var bird = (com.voley.Phoenix) mc.level.getEntity(PHOENIX.getId());
            Vec3 mouth = bird.mouthOffset;
            if (mouth == null) return false;
            float rad = bird.yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
            double ahead = -net.minecraft.util.Mth.sin(rad) * mouth.x + net.minecraft.util.Mth.cos(rad) * mouth.z;
            LOG.info("SHOTS INFO boca offset={} delante={}", mouth, ahead);
            return ahead > 1.8 && mouth.y > 1.5;
        });
        then(1, () -> {
            breathKey(mc).setDown(false);
            ownCamera(mc, net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        server(5, () -> {
            SECOND.stopRiding();
            SECOND.discard();
            serverPlayer().stopRiding();
        });
        then(5, () -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Pegaso subiendo escalones ----------

    private static double SEAT_BASE;
    private static double SEAT_ERROR;

    /** Un tick antes de cada foto pasa a la cámara lateral y justo después vuelve al jinete. */
    private static void sideShot(Minecraft mc, int tick, int[] wanted, String name, double x, double y) {
        for (int at : wanted) {
            if (tick == at - 1) sideCamera(mc, x, y, clientPeg().getZ());
            if (tick == at) {
                Screenshot.grab(mc.gameDirectory, name + at + ".png", mc.getMainRenderTarget(), message -> {
                });
                ownCamera(mc, net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            }
        }
    }

    private void stepsScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "tp @a 680.5 -60 598.5 0 0");
        cmd(30, "fill 676 -60 606 684 -60 609 minecraft:grass_block", "fill 676 -60 610 684 -59 619 minecraft:grass_block",
                "fill 676 -60 620 684 -57 640 minecraft:stone");
        server(10, () -> {
            PEG = spawnPegasus(680.5, -60, 600.5, 0, 8, 15, 15, 0);
            PEG.setTamed(true);
            PEG.setOwnerUUID(serverPlayer().getUUID());
            PEG.equipSaddle(new ItemStack(Items.SADDLE), net.minecraft.sounds.SoundSource.NEUTRAL);
            serverPlayer().startRiding(PEG, true);
        });
        then(10, () -> {
            mc.player.input = new TestInput();
            TestInput.fwd = 0;
            TestInput.jump = false;
            look(mc, 0, 5);
            mc.options.hideGui = true;
            SEAT_BASE = mc.player.getY() - clientPeg().getY();
            SEAT_ERROR = 0;
        });
        then(1, () -> TestInput.fwd = 0.5f);
        for (int i = 0; i < 60; i++) {
            int tick = i;
            then(1, () -> {
                Pegasus peg = clientPeg();
                SEAT_ERROR = Math.max(SEAT_ERROR, Math.abs(mc.player.getY() - peg.getY() - SEAT_BASE));
                if (tick % 2 == 0) {
                    LOG.info("SHOTS INFO escalon t={} z={} y={} suelo={} jinete={}", tick, String.format("%.2f", peg.getZ()),
                            String.format("%.2f", peg.getY()), peg.onGround(), String.format("%.2f", mc.player.getY() - peg.getY()));
                }
                if (peg.getZ() > 615) TestInput.fwd = 0;
                sideShot(mc, tick, new int[]{12, 20, 28, 40}, "206_escalones_", 690.0, -58.2);
            });
        }
        check(5, "pegaso_sube_dos_escalones", () -> Math.abs(clientPeg().getY() + 58) < 0.1);
        check(1, "jinete_no_se_adelanta_al_pegaso", () -> {
            LOG.info("SHOTS INFO escalon base={} error={}", SEAT_BASE, SEAT_ERROR);
            return SEAT_ERROR < 0.1;
        });
        // Salto de dos bloques con la barra a medias.
        then(1, () -> {
            TestInput.fwd = 0.5f;
            TestInput.jump = true;
        });
        then(5, () -> TestInput.jump = false);
        for (int i = 0; i < 30; i++) {
            int tick = i;
            then(1, () -> {
                Pegasus peg = clientPeg();
                if (tick % 2 == 0) {
                    LOG.info("SHOTS INFO salto t={} z={} y={} suelo={} vuela={}", tick, String.format("%.2f", peg.getZ()),
                            String.format("%.2f", peg.getY()), peg.onGround(), peg.isFlying());
                }
                if (peg.getZ() > 624) TestInput.fwd = 0;
                sideShot(mc, tick, new int[]{4, 9}, "207_salto_", 690.0, -56.5);
            });
        }
        then(1, () -> {
            TestInput.fwd = 0;
            ownCamera(mc, net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        server(5, () -> serverPlayer().stopRiding());
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "fill 676 -60 606 684 -57 640 minecraft:air");
    }

    // ---------- Aves en un rincón ----------

    private static final List<com.voley.FlyingBird> NOOK = new java.util.ArrayList<>();
    private static final java.util.Map<Integer, Vec3> NOOK_AT = new java.util.HashMap<>();
    private static final java.util.Map<Integer, Integer> NOOK_STILL = new java.util.HashMap<>();
    private static int NOOK_WORST;

    private void nookScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode spectator @a", "tp @a 712.5 -54 598.5 45 20");
        cmd(30, "fill 700 -60 610 707 -56 610 minecraft:stone", "fill 700 -60 603 700 -56 610 minecraft:stone",
                "fill 700 -55 603 707 -55 610 minecraft:stone");
        server(10, () -> {
            NOOK.clear();
            NOOK_AT.clear();
            NOOK_STILL.clear();
            NOOK_WORST = 0;
            NOOK.add(bird(Voley.CROW, 701.5, 609.5, 45));
            NOOK.add(bird(Voley.CROW, 701.5, 608.5, 90));
            NOOK.add(bird(Voley.SPARROW, 702.5, 609.5, 0));
            NOOK.add(bird(Voley.VULTURE, 702.5, 608.5, 45));
        });
        for (int i = 0; i < 600; i++) {
            int tick = i;
            server(1, () -> {
                for (com.voley.FlyingBird bird : NOOK) {
                    if (tick % 100 == 5 && !bird.airborne()) bird.takeOff();
                    Vec3 before = NOOK_AT.put(bird.getId(), bird.position());
                    int still = bird.airborne() && before != null && before.distanceTo(bird.position()) < 0.02
                            ? NOOK_STILL.getOrDefault(bird.getId(), 0) + 1 : 0;
                    NOOK_STILL.put(bird.getId(), still);
                    NOOK_WORST = Math.max(NOOK_WORST, still);
                }
            });
        }
        shot(1, "208_rincon");
        check(2, "las_aves_no_se_clavan_en_el_rincon", () -> {
            for (com.voley.FlyingBird bird : NOOK) {
                LOG.info("SHOTS INFO rincon {} pos={} air={} desatascos={}", bird.getType().toShortString(), bird.position(),
                        bird.airborne(), bird.unjammed);
            }
            LOG.info("SHOTS INFO rincon peor={}", NOOK_WORST);
            return NOOK_WORST < 60;
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a", "fill 700 -60 603 707 -55 610 minecraft:air");
    }

    // ---------- Aves encima, echadas y cenizas ----------

    private static final List<com.voley.FlyingBird> MINE = new java.util.ArrayList<>();
    private static com.voley.Phoenix OTHER;

    private static boolean allPerched() {
        return MINE.stream().allMatch(b -> b.perched() && b.perchedOn() == serverPlayer().getId());
    }

    private void perchedScript(Minecraft mc) {
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "weather clear", "time set noon",
                "tp @a 300.5 -60 270.5 0 10");
        then(30, () -> MINE.clear());
        server(5, () -> {
            MINE.add(spawnSparrow(300.5, -60, 272.0, 180));
            MINE.add(spawnCrow(299.7, -60, 272.0, 180));
            MINE.add(spawnCrow(301.3, -60, 272.0, 180));
            MINE.forEach(b -> {
                b.tame(serverPlayer().getUUID());
                b.setNoAi(true);
            });
        });
        then(10, () -> mc.options.keyShift.setDown(true));
        for (int i = 0; i < 3; i++) {
            int n = i;
            then(8, () -> interact(mc, MINE.get(n)));
        }
        then(8, () -> mc.options.keyShift.setDown(false));
        check(5, "aves_encima", () -> allPerched());
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(40);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            square(mc, 0, 0);
            com.voley.PerchedBirdsLayer.drawn = 0;
        });
        then(10, () -> square(mc, 0, 0));
        shot(15, "170_aves_encima");
        check(1, "aves_dibujadas_en_el_jugador", () -> com.voley.PerchedBirdsLayer.drawn >= 3);
        then(1, () -> square(mc, 35, 15));
        then(10, () -> square(mc, 35, 15));
        shot(10, "171_aves_de_lado");
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        then(1, () -> {
            look(mc, 0, 20);
            mc.options.keyUp.setDown(true);
        });
        // Andando, fotogramas seguidos para ver que no tiemblan.
        shot(10, "172_aves_andando_a");
        shot(1, "172_aves_andando_b");
        then(20, () -> mc.options.keyUp.setDown(false));
        check(10, "aves_siguen_encima", () -> allPerched());
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "kill @e[type=!player]");
    }

    private void sitScript(Minecraft mc) {
        // Un cuervo y un buitre echados junto a otros de pie, para compararlos.
        cmd(3, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 320.5 -60 300.5 0 20");
        then(30, () -> MINE.clear());
        server(5, () -> {
            MINE.add(spawnCrow(319.8, -60, 302.0, 90));
            MINE.add(spawnCrow(321.2, -60, 302.0, 90));
            MINE.add(spawnVulture(318.6, -60, 302.5, 90));
            MINE.add(spawnVulture(322.6, -60, 302.5, 90));
            MINE.forEach(b -> {
                b.tame(serverPlayer().getUUID());
                b.setNoAi(true);
            });
        });
        then(10, () -> interact(mc, MINE.get(0)));
        then(8, () -> interact(mc, MINE.get(2)));
        check(20, "cuervo_y_buitre_echados", () -> {
            var level = Minecraft.getInstance().level;
            var crow = (com.voley.FlyingBird) level.getEntity(MINE.get(0).getId());
            var vulture = (com.voley.FlyingBird) level.getEntity(MINE.get(2).getId());
            var standing = (com.voley.FlyingBird) level.getEntity(MINE.get(1).getId());
            return crow.sat() && crow.sit(1f) > 0.9f && vulture.sat() && vulture.sit(1f) > 0.9f && !standing.sat();
        });
        cmd(1, "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(45);
        });
        camera(mc, 320.5, -58.4, 297.6, 320.5, -59.7, 302.2);
        shot(30, "173_cuervo_y_buitre_echados");
        cmd(3, "gamemode creative @a", "tp @a 320.5 -60 300.5 0 20");
        then(10, () -> interact(mc, MINE.get(0)));
        check(20, "el_cuervo_se_levanta", () -> !MINE.get(0).sat() && !MINE.get(0).isSitting());

        // El fénix se sienta con shift + clic y no sigue al dueño.
        cmd(3, "kill @e[type=!player]", "tp @a 340.5 -60 300.5 0 10");
        server(30, () -> {
            PHOENIX = spawnPhoenix(338.0, -60, 304.0, 90);
            OTHER = spawnPhoenix(344.0, -60, 307.0, 90);
            PHOENIX.tame(serverPlayer().getUUID());
            OTHER.tame(serverPlayer().getUUID());
            OTHER.setNoAi(true);
        });
        then(10, () -> look(mc, 30, 10));
        then(5, () -> mc.options.keyShift.setDown(true));
        then(10, () -> interact(mc, PHOENIX));
        then(8, () -> mc.options.keyShift.setDown(false));
        check(30, "fenix_se_sienta", () -> PHOENIX.isSitting() && PHOENIX.sat() && !serverPlayer().isPassenger());
        cmd(1, "gamemode spectator @a");
        camera(mc, 341.0, -57.5, 295.0, 341.0, -59.0, 305.0);
        shot(30, "174_fenix_sentado_y_de_pie");
        then(1, () -> NUM2 = PHOENIX.getX());
        cmd(3, "gamemode creative @a", "tp @a 390.5 -60 300.5 0 0");
        check(60, "fenix_sentado_no_te_sigue", () -> Math.abs(PHOENIX.getX() - NUM2) < 0.5);

        // Las cenizas no miran a nadie.
        cmd(3, "kill @e[type=!player]", "tp @a 340.5 -60 300.5 0 10");
        server(30, () -> PHOENIX = spawnPhoenix(340.5, -60, 304.0, 90));
        server(10, () -> PHOENIX.hurt(serverPlayer().damageSources().generic(), 1000f));
        then(10, () -> NUM2 = clientPhoenix(mc).yBodyRot);
        cmd(1, "tp @a 340.5 -60 308.0 180 20");
        check(60, "las_cenizas_no_te_miran", () -> PHOENIX.inAshes()
                && Math.abs(clientPhoenix(mc).yBodyRot - NUM2) < 1f && Math.abs(clientPhoenix(mc).yHeadRot - NUM2) < 1f);
        cmd(1, "gamemode spectator @a");
        camera(mc, 338.6, -58.4, 302.0, 340.5, -59.8, 304.0);
        shot(20, "175_cenizas");
        then(1, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    private void creativeRescueScript(Minecraft mc) {
        // En creativo (sin volar) y con el buitre mandado a quedarse, también te salva.
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "gamemode creative @a", "clear @a",
                "tp @a 360.5 -60 270.5 -90 10");
        then(30, () -> {
        });
        server(5, () -> {
            VULTURE = spawnVulture(362.0, -60, 270.5, 90);
            VULTURE.tame(serverPlayer().getUUID());
        });
        then(10, () -> look(mc, -90, 30));
        then(5, () -> interact(mc, VULTURE));
        check(10, "buitre_echado_antes_de_caer", () -> VULTURE.isSitting());
        cmd(3, "fill 358 -46 268 362 -46 272 minecraft:stone", "tp @a 360.5 -45 270.5 -90 10");
        then(20, () -> OK_A = false);
        stepOff(mc);
        for (int i = 0; i < 80; i++) then(2, () -> OK_A |= serverPlayer().getVehicle() == VULTURE);
        check(1, "buitre_echado_te_salva_en_creativo", () -> OK_A);
        check(60, "buitre_te_deja_arriba", () -> !serverPlayer().isPassenger() && Math.abs(serverPlayer().getY() + 45) < 0.2);
        cmd(1, "fill 358 -46 268 362 -46 272 minecraft:air", "kill @e[type=!player]");
    }

    // ---------- La Caja de Pandora ----------

    private static Entity SHOWN;

    private static String card(Minecraft mc) {
        return mc.screen instanceof com.voley.GuideScreen guide ? guide.entry().id() : "";
    }

    /** Pone una criatura delante del jugador para pulsarla con la caja. */
    private void show(net.minecraft.world.entity.EntityType<?> type) {
        cmd(1, "kill @e[type=!player]");
        server(5, () -> {
            ServerPlayer p = serverPlayer();
            SHOWN = type.create(p.serverLevel());
            SHOWN.moveTo(482.0, -60, 480.5, 90, 0);
            p.serverLevel().addFreshEntity(SHOWN);
        });
    }

    private void guideScript(Minecraft mc) {
        cmd(3, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 480.5 -60 480.5 -90 20",
                "item replace entity @a weapon.mainhand with voley:pandora_box");
        // Las capturas en español: es el texto más largo y el que hay que comprobar que cabe.
        then(20, () -> {
            mc.getLanguageManager().setSelected("es_es");
            mc.reloadResourcePacks();
        });
        check(400, "guia_en_espanol", () -> mc.getOverlay() == null
                && net.minecraft.client.resources.language.I18n.get("item.voley.pandora_box").equals("Caja de Pandora"));
        check(1, "guia_todas_las_fichas_tienen_texto", () -> com.voley.Guide.SECTIONS.stream()
                .flatMap(s -> s.entries().stream())
                .allMatch(e -> net.minecraft.client.resources.language.I18n.exists("guide.voley." + e.id())
                        && net.minecraft.client.resources.language.I18n.exists("guide.voley." + e.id() + ".text")));
        then(5, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        check(10, "guia_se_abre", () -> mc.screen instanceof com.voley.GuideScreen);
        int[][] pages = {{0, 0}, {0, 4}, {0, 9}, {1, 0}, {1, 1}, {1, 2}, {2, 0}, {2, 1}};
        String[] names = {"pelotas", "tiza", "delfin", "cuervo", "gorrion", "buitre", "pegaso", "fenix"};
        for (int i = 0; i < pages.length; i++) {
            int[] page = pages[i];
            then(1, () -> {
                if (mc.screen instanceof com.voley.GuideScreen guide) guide.show(page[0], page[1]);
            });
            shot(15, "19" + i + "_guia_" + names[i]);
        }
        then(1, () -> mc.setScreen(null));
        // Pulsar una criatura con la caja abre su ficha, sin montarla ni enfadarla.
        show(Voley.CROW);
        then(10, () -> interact(mc, SHOWN));
        check(10, "guia_clic_en_cuervo", () -> card(mc).equals("crow"));
        then(1, () -> mc.setScreen(null));
        show(Voley.PEGASUS);
        then(10, () -> interact(mc, SHOWN));
        check(10, "guia_clic_en_pegaso", () -> card(mc).equals("pegasus") && !mc.player.isPassenger());
        then(1, () -> mc.setScreen(null));
        show(Voley.DOLPHIN);
        then(10, () -> interact(mc, SHOWN));
        check(10, "guia_clic_en_delfin", () -> card(mc).equals("dolphin"));
        then(1, () -> mc.setScreen(null));
        cmd(1, "kill @e[type=!player]", "clear @a");
    }

    // ---------- Huevos ----------

    private static net.minecraft.world.entity.LivingEntity TARGET;
    private static com.voley.FlyingBird CHICK;

    private static net.minecraft.client.KeyMapping breathKey(Minecraft mc) {
        return java.util.Arrays.stream(mc.options.keyMappings)
                .filter(k -> k.getName().equals("key.voley.phoenix_fire")).findFirst().orElseThrow();
    }

    private static List<Entity> around(java.util.function.Predicate<Entity> filter) {
        ServerPlayer p = serverPlayer();
        return p.level().getEntities(p, new AABB(p.blockPosition()).inflate(48), e -> e.isAlive() && filter.test(e));
    }

    private static long eggsOnGround(net.minecraft.world.item.Item egg) {
        return around(e -> e instanceof ItemEntity item && item.getItem().is(egg)).size();
    }

    private static List<Entity> chicks() {
        return around(e -> e instanceof com.voley.FlyingBird bird && bird.isBaby());
    }

    private static com.voley.FlyingBird bird(net.minecraft.world.entity.EntityType<? extends com.voley.FlyingBird> type,
            double x, double z, float yaw) {
        ServerPlayer p = serverPlayer();
        com.voley.FlyingBird bird = type.create(p.serverLevel());
        bird.moveTo(x, -60, z, yaw, 0);
        bird.yBodyRot = yaw;
        bird.yHeadRot = yaw;
        p.serverLevel().addFreshEntity(bird);
        return bird;
    }

    private void eggScript(Minecraft mc) {
        cmd(3, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "weather clear", "time set noon",
                "tp @a 240.5 -60 240.5 0 30");
        // Las aves ponen su huevo; el fénix no.
        server(40, () -> {
            var birds = java.util.stream.Stream.of(bird(Voley.CROW, 238.5, 245.5, 180), bird(Voley.VULTURE, 241.0, 245.5, 180),
                    bird(Voley.SPARROW, 243.5, 245.5, 180), bird(Voley.PHOENIX, 248.5, 250.5, 180));
            birds.forEach(b -> b.setEggTime(20));
        });
        check(60, "las_aves_ponen_huevos", () -> eggsOnGround(Voley.CROW_LAID_EGG) == 1
                && eggsOnGround(Voley.VULTURE_LAID_EGG) == 1 && eggsOnGround(Voley.SPARROW_LAID_EGG) == 1
                && around(e -> e instanceof ItemEntity && e.distanceToSqr(248.5, -60, 250.5) < 16).isEmpty());
        cmd(3, "kill @e[type=!player]", "item replace entity @a hotbar.0 with voley:crow_egg 16",
                "item replace entity @a hotbar.1 with voley:vulture_egg 16",
                "item replace entity @a hotbar.2 with voley:sparrow_egg 16");
        // Adultos y crías, lado a lado.
        server(10, () -> {
            var types = List.<net.minecraft.world.entity.EntityType<? extends com.voley.FlyingBird>>of(
                    Voley.CROW, Voley.VULTURE, Voley.SPARROW);
            for (int i = 0; i < 3; i++) {
                double x = 242.0 - i * 1.6;
                com.voley.FlyingBird adult = bird(types.get(i), x, 244.6, 180);
                com.voley.FlyingBird baby = bird(types.get(i), x, 243.4, 180);
                adult.setNoAi(true);
                baby.setNoAi(true);
                baby.setBaby(true);
            }
        });
        then(5, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(55);
            look(mc, 0, 25);
        });
        shot(40, "180_huevos_y_crias");
        check(1, "cria_es_mas_pequena", () -> chicks().size() == 3
                && chicks().stream().allMatch(c -> c.getBbHeight() < c.getType().getHeight() * 0.7f));
        // Se lanza como el de gallina.
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "clear @a",
                "item replace entity @a weapon.mainhand with voley:sparrow_egg 16", "tp @a 240.5 -60 240.5 0 -10");
        then(10, () -> look(mc, 0, -10));
        then(2, () -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        shot(3, "181_huevo_en_el_aire");
        check(40, "huevo_se_lanza", () -> serverPlayer().getMainHandItem().getCount() == 15
                && around(e -> e instanceof com.voley.BirdEgg).isEmpty());
        // De muchos huevos rotos, alguna cría (1 de cada 8).
        cmd(3, "kill @e[type=!player]", "clear @a", "gamemode creative @a");
        server(5, () -> {
            var level = serverPlayer().serverLevel();
            for (int i = 0; i < 96; i++) {
                var egg = new com.voley.BirdEgg(level, 236.5 + i % 8, -59.0, 244.5 + i / 8 % 6);
                egg.setItem(new ItemStack(Voley.CROW_LAID_EGG));
                egg.setDeltaMovement(0, -0.3, 0);
                level.addFreshEntity(egg);
            }
        });
        check(30, "huevos_rotos_dan_crias", () -> !chicks().isEmpty() && chicks().size() < 70
                && chicks().stream().allMatch(c -> c instanceof com.voley.Crow crow && crow.loot().isEmpty() && !crow.isTamed()));
        // Cada huevo da su especie.
        cmd(3, "kill @e[type=!player]");
        server(5, () -> {
            var level = serverPlayer().serverLevel();
            for (var item : new net.minecraft.world.item.Item[]{Voley.CROW_LAID_EGG, Voley.VULTURE_LAID_EGG, Voley.SPARROW_LAID_EGG}) {
                var egg = new com.voley.BirdEgg(level, 240.5, -60, 244.5);
                egg.setItem(new ItemStack(item));
                egg.hatch(1);
            }
        });
        check(10, "cada_huevo_su_cria", () -> java.util.stream.Stream.of(Voley.CROW, Voley.VULTURE, Voley.SPARROW)
                .allMatch(type -> chicks().stream().filter(c -> c.getType() == type).count() == 1));
        // La cría se guarda con lo que le falta y acaba creciendo.
        server(5, () -> {
            var chick = (com.voley.FlyingBird) chicks().get(0);
            var tag = new net.minecraft.nbt.CompoundTag();
            chick.saveWithoutId(tag);
            OK_B = tag.getInt("Growing") > 23000;
            tag.putInt("Growing", 5);
            chick.load(tag);
            CHICK = chick;
        });
        check(20, "la_cria_crece", () -> OK_B && !CHICK.isBaby() && CHICK.getBbHeight() > CHICK.getType().getHeight() * 0.9f);
        // También salen de un dispensador.
        cmd(3, "kill @e[type=!player]",
                "setblock 240 -60 246 minecraft:dispenser[facing=up]{Items:[{Slot:0b,id:\"voley:sparrow_egg\",count:1}]}");
        cmd(3, "setblock 241 -60 246 minecraft:redstone_block");
        // El bloque solo se puede mirar desde el hilo del servidor.
        server(60, () -> OK_B = serverPlayer().serverLevel().getBlockEntity(new BlockPos(240, -60, 246))
                instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity box && box.isEmpty());
        check(5, "huevo_sale_del_dispensador", () -> OK_B && eggsOnGround(Voley.SPARROW_LAID_EGG) == 0);
        cmd(1, "setblock 240 -60 246 minecraft:air", "setblock 241 -60 246 minecraft:air", "kill @e[type=!player]");
    }

    // ---------- Gorrión ----------

    private static com.voley.Sparrow BIRD;
    private static com.voley.Sparrow BIRD2;

    private static com.voley.Sparrow spawnSparrow(double x, double y, double z, float yaw) {
        ServerPlayer p = serverPlayer();
        com.voley.Sparrow bird = Voley.SPARROW.create(p.serverLevel());
        bird.moveTo(x, y, z, yaw, 0);
        bird.yBodyRot = yaw;
        bird.yHeadRot = yaw;
        p.serverLevel().addFreshEntity(bird);
        return bird;
    }

    private void sparrowScript(Minecraft mc) {
        double z = 70.5;
        check(1, "sonidos_del_gorrion", () -> java.util.stream.Stream.of("ambient", "hurt", "death")
                .allMatch(k -> mc.getSoundManager().getSoundEvent(Voley.id("entity.sparrow." + k)) != null));
        // De cerca: tres cuartos, perfil, en grupo y aleteando.
        cmd(3, "kill @e[type=!player]", "gamemode spectator @a", "clear @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
        });
        server(5, () -> {
            BIRD = spawnSparrow(60.5, -60, z, 20);
            BIRD.setNoAi(true);
        });
        camera(mc, 60.2, -59.45, z + 1.25, 60.5, -59.8, z);
        shot(40, "170_gorrion");
        camera(mc, 59.2, -59.65, z + 0.1, 60.5, -59.8, z);
        shot(10, "171_gorrion_perfil");
        // Picoteando: se adelanta su reloj hasta el momento del picotazo.
        then(3, () -> {
            var seen = (com.voley.Sparrow) mc.level.getEntity(BIRD.getId());
            seen.tickCount = 160 * 10 + 106 - (seen.getId() * 37) % 160;
        });
        shot(1, "171b_gorrion_picoteando");
        server(1, () -> {
            com.voley.Sparrow left = spawnSparrow(59.75, -60, z - 0.3, -15);
            com.voley.Sparrow right = spawnSparrow(61.25, -60, z - 0.2, 40);
            left.setFemale(true);
            left.setNoAi(true);
            right.setNoAi(true);
        });
        camera(mc, 60.5, -59.2, z + 2.3, 60.5, -59.8, z);
        // Todos en reposo (sin picotear ni parpadear) para que se les vea la cara.
        then(30, () -> {
            for (var seen : mc.level.entitiesForRendering()) {
                if (seen instanceof com.voley.Sparrow bird) bird.tickCount = 160 * 10 + 140 - (bird.getId() * 37) % 160;
            }
        });
        shot(1, "172_gorriones");
        cmd(3, "kill @e[type=!player]");
        server(5, () -> {
            BIRD = spawnSparrow(60.5, -59.6, z, 15);
            BIRD.setNoAi(true);
            BIRD.setNoGravity(true);
            BIRD.setState(com.voley.FlyingBird.FLYING);
        });
        camera(mc, 60.5, -59.0, z + 1.4, 60.5, -59.4, z);
        // Margen para que se disipe el humo de los anteriores.
        shot(80, "173_gorrion_aleteando");
        // Cae despacio, batiendo las alas.
        cmd(3, "kill @e[type=!player]");
        server(5, () -> BIRD = spawnSparrow(60.5, -50, z, 0));
        check(30, "gorrion_cae_despacio", () -> !BIRD.airborne() && BIRD.getY() > -57 && BIRD.getY() < -50.5);
        // Se acerca a quien lleve semillas y con una basta.
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "tp @a 60.5 -60 92.5 180 40",
                "item replace entity @a weapon.mainhand with minecraft:wheat_seeds 8");
        server(10, () -> BIRD = spawnSparrow(60.5, -60, 87.5, 0));
        then(1, () -> OK_A = false);
        for (int i = 0; i < 30; i++) then(10, () -> OK_A |= BIRD.distanceTo(serverPlayer()) < 2.3);
        check(1, "gorrion_se_acerca_a_las_semillas", () -> OK_A);
        server(1, () -> BIRD.moveTo(60.5, -60, 90.8, 0, 0));
        then(10, () -> interact(mc, BIRD));
        check(10, "gorrion_se_domestica", () -> BIRD.isTamed() && serverPlayer().getUUID().equals(BIRD.owner())
                && serverPlayer().getMainHandItem().getCount() == 7);
        // Va detrás de su dueño.
        cmd(3, "clear @a", "tp @a 60.5 -60 99.5 0 30");
        then(1, () -> OK_B = false);
        for (int i = 0; i < 30; i++) then(10, () -> OK_B |= !BIRD.airborne() && BIRD.distanceTo(serverPlayer()) < 3);
        check(1, "gorrion_te_sigue", () -> OK_B);
        cmd(3, "tp @a 60.5 -60 125.5 0 30");
        then(1, () -> OK_B = false);
        for (int i = 0; i < 40; i++) then(10, () -> OK_B |= !BIRD.airborne() && BIRD.distanceTo(serverPlayer()) < 4);
        check(1, "gorrion_te_alcanza_de_lejos", () -> OK_B);
        // Con la mano vacía se queda y se duerme.
        server(5, () -> BIRD.moveTo(60.5, -60, 127.3, 180, 0));
        then(10, () -> interact(mc, BIRD));
        check(10, "gorrion_se_duerme", () -> BIRD.isSitting() && BIRD.isResting()
                && ((com.voley.Sparrow) mc.level.getEntity(BIRD.getId())).isResting());
        cmd(3, "gamemode spectator @a");
        camera(mc, 60.2, -59.45, 126.0, 60.5, -59.82, 127.3);
        // De cara a la cámara (el cuerpo lo gira el cliente por su cuenta).
        then(25, () -> {
            var seen = (com.voley.Sparrow) mc.level.getEntity(BIRD.getId());
            seen.yBodyRot = seen.yBodyRotO = seen.yHeadRot = seen.yHeadRotO = 180;
            seen.setYRot(180);
        });
        shot(2, "174_gorrion_dormido");
        check(1, "gorrion_se_guarda", () -> {
            var tag = new net.minecraft.nbt.CompoundTag();
            BIRD.setFemale(true);
            BIRD.saveWithoutId(tag);
            com.voley.Sparrow copy = Voley.SPARROW.create(serverPlayer().serverLevel());
            copy.load(tag);
            return copy.isFemale() && copy.isTamed() && copy.isSitting() && serverPlayer().getUUID().equals(copy.owner());
        });
        // Agachado, el primero sube a la cabeza y el segundo a un hombro.
        cmd(3, "gamemode survival @a", "tp @a 60.5 -60 125.8 0 40");
        server(10, () -> {
            BIRD2 = spawnSparrow(61.3, -60, 127.3, 180);
            BIRD2.tame(serverPlayer().getUUID());
            BIRD2.setNoAi(true);
            BIRD.setNoAi(true);
        });
        then(5, () -> mc.options.keyShift.setDown(true));
        then(10, () -> interact(mc, BIRD));
        then(8, () -> interact(mc, BIRD2));
        then(8, () -> mc.options.keyShift.setDown(false));
        check(5, "gorrion_cabeza_y_hombro", () -> BIRD.perched() && BIRD.perchSlot() == 2
                && BIRD2.perched() && BIRD2.perchSlot() == 0);
        server(1, () -> {
            BIRD.setNoAi(false);
            BIRD2.setNoAi(false);
        });
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(40);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            square(mc, 0, 0);
        });
        then(10, () -> square(mc, 0, 0));
        shot(20, "175_gorrion_en_la_cabeza");
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            look(mc, 0, 60);
        });
        then(5, () -> mc.options.keyShift.setDown(true));
        then(8, () -> clickTop(mc, 60, -61, 126, 0.5, 0.5));
        check(10, "gorrion_baja_de_la_cabeza", () -> !BIRD.perched() && BIRD.getY() < -59.0 && BIRD2.perched());
        then(1, () -> {
            mc.options.keyShift.setDown(false);
            mc.options.hideGui = false;
        });
        // Un revoloteo suyo: despega y vuelve a posarse.
        cmd(3, "kill @e[type=!player]", "gamemode spectator @a", "tp @a 60.5 -52 150.5 0 40");
        server(10, () -> {
            BIRD = spawnSparrow(60.5, -60, 150.5, 0);
            BIRD.takeOff();
        });
        check(5, "gorrion_revolotea", () -> BIRD.airborne());
        then(1, () -> OK_C = false);
        for (int i = 0; i < 30; i++) then(10, () -> OK_C |= !BIRD.airborne());
        check(1, "gorrion_vuelve_a_posarse", () -> OK_C);
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    // ---------- Tiza ----------

    /** Clic con lo que se lleve en la mano sobre la cara de arriba, en el punto (fx, fz) del bloque. */
    private static void clickTop(Minecraft mc, int x, int y, int z, double fx, double fz) {
        BlockPos pos = new BlockPos(x, y, z);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(x + fx, y == -61 ? -60 : y + 0.06, z + fz), Direction.UP, pos, false));
    }

    private static boolean lineIs(int x, int z, Direction.Axis axis, com.voley.ChalkLineBlock.Side side) {
        var state = Minecraft.getInstance().level.getBlockState(new BlockPos(x, -60, z));
        return state.is(Voley.CHALK_LINE) && state.getValue(com.voley.ChalkLineBlock.AXIS) == axis
                && state.getValue(com.voley.ChalkLineBlock.SIDE) == side;
    }

    private static boolean isRune(int x, int z) {
        return Minecraft.getInstance().level.getBlockState(new BlockPos(x, -60, z)).is(Voley.CHALK_RUNE);
    }

    private static <T extends Entity> List<T> around(Class<T> type) {
        return serverPlayer().serverLevel().getEntitiesOfClass(type, new AABB(30, -62, 50, 52, -55, 72), Entity::isAlive);
    }

    /** Cerco de runas alrededor de un caballo: abierto no hace nada; al cerrarlo sale un pegaso. */
    private void runeScript(Minecraft mc) {
        String rune = " voley:chalk_rune[glyph=";
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 40.5 -60 64.5 180 45",
                "item replace entity @a weapon.mainhand with voley:chalk[minecraft:enchantments={levels:{\"voley:runico\":1}}]");
        then(10, () -> look(mc, 180, 45));
        then(5, () -> clickTop(mc, 37, -61, 63, 0.5, 0.5));
        check(5, "tiza_runica_pinta_runas", () -> isRune(37, 63));
        cmd(1, "setblock 37 -60 63 minecraft:air",
                "summon minecraft:horse 40.5 -60 60.5 {NoAI:1b,Tame:1b,Variant:258,SaddleItem:{id:\"minecraft:saddle\",count:1},CustomName:'\"Canela\"',Tags:[\"voley_checked\"]}");
        // Cerco de 3x3 de hueco, con una esquina de cada tipo y sin la runa de delante.
        cmd(5, "fill 39 -60 58 41 -60 58" + rune + "0]", "fill 38 -60 59 38 -60 61" + rune + "1]",
                "fill 42 -60 59 42 -60 61" + rune + "2]", "setblock 39 -60 62" + rune + "3]",
                "setblock 41 -60 62" + rune + "3]", "setblock 38 -60 58" + rune + "1]", "setblock 42 -60 58" + rune + "2]");
        check(40, "cerco_abierto_no_transforma", () -> around(net.minecraft.world.entity.animal.horse.Horse.class).stream()
                .anyMatch(h -> h.getType() == net.minecraft.world.entity.EntityType.HORSE));
        cmd(1, "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(60);
        });
        camera(mc, 40.5, -55.5, 66, 40.5, -60, 60.5);
        shot(20, "132_cerco_de_runas");
        cmd(1, "gamemode creative @a", "tp @a 40.5 -60 64.5 180 45");
        then(10, () -> look(mc, 180, 45));
        then(5, () -> clickTop(mc, 40, -61, 62, 0.5, 0.5));
        check(30, "caballo_rodeado_se_vuelve_pegaso", () -> around(Pegasus.class).size() == 1
                && around(net.minecraft.world.entity.animal.horse.Horse.class).stream()
                        .noneMatch(h -> h.getType() == net.minecraft.world.entity.EntityType.HORSE));
        check(1, "pegaso_conserva_doma_montura_y_nombre", () -> around(Pegasus.class).stream().allMatch(p -> p.isTamed()
                && p.isSaddled() && p.hasCustomName() && p.getCustomName().getString().equals("Canela")));
        check(1, "pegaso_conserva_los_colores", () -> around(Pegasus.class).stream().allMatch(p -> {
            int wings = p.color(PegasusGenes.WINGS);
            return p.color(PegasusGenes.COAT) == PegasusGenes.horseCoat(2) && p.color(PegasusGenes.MANE) == PegasusGenes.horseMane(2)
                    && p.color(PegasusGenes.MARKINGS) == 1 && (wings == PegasusGenes.horseCoat(2) || wings < PegasusGenes.CHOOSABLE);
        }));
        check(1, "las_runas_se_gastan", () -> !isRune(40, 62) && !isRune(39, 58) && !isRune(38, 58) && !isRune(42, 61));
        cmd(1, "gamemode spectator @a");
        camera(mc, 40.5, -56.5, 66, 40.5, -59, 60.5);
        shot(40, "133_pegaso_de_runas");
        then(2, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    /** Los siete caballos delante y sus pegasos detrás, para comparar los colores; y el reparto de las alas. */
    private void horseColorScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode spectator @a", "tp @a 40.5 -55 100.5");
        for (int v = 0; v < 7; v++) {
            cmd(1, "summon minecraft:horse " + (31.5 + v * 3) + " -60 90.5 {NoAI:1b,Variant:" + v
                    + ",Rotation:[60f,0f],Tags:[\"voley_checked\"]}");
        }
        server(5, () -> {
            var level = serverPlayer().serverLevel();
            for (int v = 0; v < 7; v++) {
                Pegasus pegasus = Voley.PEGASUS.create(level);
                pegasus.moveTo(31.5 + v * 3, -60, 85.5, 60, 0);
                pegasus.yBodyRot = 60;
                pegasus.yHeadRot = 60;
                pegasus.setNoAi(true);
                pegasus.setColor(PegasusGenes.COAT, PegasusGenes.horseCoat(v));
                pegasus.setColor(PegasusGenes.MANE, PegasusGenes.horseMane(v));
                pegasus.setColor(PegasusGenes.WINGS, PegasusGenes.horseCoat(v));
                level.addFreshEntity(pegasus);
            }
        });
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(70);
        });
        camera(mc, 40.5, -54.5, 101, 40.5, -60, 87);
        shot(30, "134_colores_de_caballo");
        then(1, () -> mc.options.hideGui = false);
        check(1, "alas_mitad_del_cuerpo", () -> {
            var random = net.minecraft.util.RandomSource.create(7);
            int same = 0;
            for (int i = 0; i < 10000; i++) {
                if (PegasusGenes.ritualWings(random, PegasusGenes.horseCoat(2)) == PegasusGenes.horseCoat(2)) same++;
            }
            LOG.info("SHOTS INFO alas iguales={}", same);
            return same > 4700 && same < 5300;
        });
    }

    private static com.voley.Crow PET;

    private static void useOnPet(Minecraft mc) {
        Entity seen = mc.level.getEntity(PET.getId());
        if (seen != null) mc.gameMode.interact(mc.player, seen, InteractionHand.MAIN_HAND);
    }

    private static final java.util.List<com.voley.Crow> CROWS = new java.util.ArrayList<>();

    /** Mira hacia ahí con el torso alineado, sin el retraso normal respecto a la cabeza. */
    private static void square(Minecraft mc, float yaw, float pitch) {
        look(mc, yaw, pitch);
        mc.player.yHeadRot = mc.player.yHeadRotO = yaw;
        mc.player.yBodyRot = mc.player.yBodyRotO = yaw;
    }

    private void petCrowScript(Minecraft mc) {
        check(1, "sonidos_de_las_aves", () -> java.util.stream.Stream.of("crow", "vulture", "phoenix")
                .allMatch(bird -> java.util.stream.Stream.of("ambient", "hurt", "death", "flap")
                        .allMatch(k -> mc.getSoundManager().getSoundEvent(Voley.id("entity." + bird + "." + k)) != null)));
        // Brillantes: solo los de la lista y cada vez más raros.
        check(1, "brillantes_por_rareza", () -> {
            var random = net.minecraft.util.RandomSource.create(3);
            var count = new java.util.HashMap<net.minecraft.world.item.Item, Integer>();
            for (int i = 0; i < 20000; i++) {
                count.merge(com.voley.Crow.rollLoot(random, serverPlayer().serverLevel().registryAccess()).getItem(), 1, Integer::sum);
            }
            LOG.info("SHOTS INFO brillantes {}", count);
            java.util.function.ToIntFunction<net.minecraft.world.item.Item> n = item -> count.getOrDefault(item, 0);
            return count.size() == 7 && n.applyAsInt(Items.GOLD_NUGGET) > n.applyAsInt(Items.GOLD_INGOT)
                    && n.applyAsInt(Items.COPPER_INGOT) > n.applyAsInt(Items.GOLD_INGOT)
                    && n.applyAsInt(Items.GOLD_INGOT) > n.applyAsInt(Items.EMERALD)
                    && n.applyAsInt(Items.EMERALD) > n.applyAsInt(Items.DIAMOND)
                    && n.applyAsInt(Items.ENCHANTED_BOOK) > 0 && n.applyAsInt(Items.ENCHANTED_BOOK) < n.applyAsInt(Items.EMERALD);
        });
        // Con pipas en la mano no huye; con la mano vacía, sí.
        cmd(5, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "tp @a 60.5 -60 92.5 180 35",
                "item replace entity @a weapon.mainhand with minecraft:pumpkin_seeds 64");
        server(10, () -> PET = spawnCrow(60.5, -60, 90.5, 0));
        check(30, "cuervo_no_huye_de_las_pipas", () -> !PET.airborne());
        // Quieto mientras se le dan las pipas: si echa a volar por su cuenta, se sale del alcance y la prueba falla al azar.
        server(1, () -> PET.setNoAi(true));
        then(1, () -> look(mc, 180, 35));
        for (int i = 0; i < 30; i++) then(3, () -> {
            if (!PET.isTamed()) useOnPet(mc);
        });
        check(5, "cuervo_se_domestica_con_pipas", () -> PET.isTamed() && serverPlayer().getUUID().equals(PET.owner())
                && serverPlayer().getMainHandItem().getCount() < 64);
        shot(5, "135_cuervo_manso");
        server(1, () -> PET.setNoAi(false));
        // Sigue a su dueño.
        cmd(1, "clear @a", "tp @a 60.5 -60 112.5 180 35");
        then(1, () -> OK_B = false);
        for (int i = 0; i < 30; i++) then(10, () -> OK_B |= !PET.airborne() && PET.distanceTo(serverPlayer()) < 9);
        check(1, "cuervo_manso_te_sigue", () -> OK_B);
        // Con la mano vacía se queda.
        server(1, () -> PET.moveTo(60.5, -60, 110.5, 0, 0));
        then(10, () -> useOnPet(mc));
        check(5, "cuervo_se_queda", () -> PET.isSitting());
        cmd(1, "tp @a 60.5 -60 130.5 180 35");
        // Si al pulsarlo aún volaba, acaba de posarse hasta a 3 bloques de donde estaba su dueño: a 15 o más de él.
        check(100, "cuervo_quieto_no_te_sigue", () -> PET.distanceTo(serverPlayer()) > 12 && !PET.airborne());
        check(1, "cuervo_manso_se_guarda", () -> {
            var tag = new net.minecraft.nbt.CompoundTag();
            PET.saveWithoutId(tag);
            com.voley.Crow copy = Voley.CROW.create(serverPlayer().serverLevel());
            copy.load(tag);
            return copy.isTamed() && copy.isSitting() && serverPlayer().getUUID().equals(copy.owner());
        });
        // Lleva una esmeralda y la suelta al coger una semilla.
        cmd(5, "kill @e[type=!player]", "gamemode spectator @a", "tp @a 60.5 -57 80.5");
        server(10, () -> {
            PET = spawnCrow(60.5, -60, 70.5, 90);
            PET.setNoAi(true);
            PET.setLoot(new ItemStack(Items.EMERALD));
        });
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
        });
        camera(mc, 60.5, -59.2, 73, 60.5, -59.8, 70.5);
        shot(30, "136_cuervo_con_esmeralda");
        server(5, () -> {
            PET.setNoAi(false);
            var level = serverPlayer().serverLevel();
            var seeds = new net.minecraft.world.entity.item.ItemEntity(level, 61.5, -59.9, 70.5, new ItemStack(Items.WHEAT_SEEDS));
            seeds.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(seeds);
        });
        then(1, () -> OK_C = false);
        for (int i = 0; i < 40; i++) {
            then(5, () -> OK_C |= PET.loot().isEmpty() && !serverPlayer().serverLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class, PET.getBoundingBox().inflate(12),
                    e -> e.getItem().is(Items.EMERALD)).isEmpty());
        }
        check(1, "cuervo_suelta_el_brillante", () -> OK_C);
        // De cerca, con un lingote cruzado en el pico.
        cmd(3, "kill @e[type=!player]");
        server(5, () -> {
            PET = spawnCrow(60.5, -60, 70.5, 40);
            PET.setNoAi(true);
            PET.setLoot(new ItemStack(Items.GOLD_INGOT));
        });
        camera(mc, 60.5, -58.9, 72.2, 60.5, -59.75, 70.5);
        shot(30, "137_cuervo_lingote_en_el_pico");
        // Recoge un brillante del suelo.
        cmd(3, "kill @e[type=!player]");
        // Al morir, el anterior suelta su lingote: se quita también.
        cmd(3, "kill @e[type=item]");
        server(5, () -> {
            PET = spawnCrow(60.5, -60, 70.5, -90);
            var level = serverPlayer().serverLevel();
            var diamond = new net.minecraft.world.entity.item.ItemEntity(level, 62.5, -59.9, 70.5, new ItemStack(Items.DIAMOND));
            diamond.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(diamond);
        });
        then(1, () -> OK_C = false);
        for (int i = 0; i < 40; i++) then(5, () -> OK_C |= PET.loot().is(Items.DIAMOND));
        then(1, () -> LOG.info("SHOTS INFO pico {}", PET.loot()));
        check(1, "cuervo_recoge_brillantes", () -> OK_C);
        // Agachado y con la mano vacía: dos a los hombros, el tercero a la cabeza y el cuarto se queda en el suelo.
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "tp @a 60.5 -60 92.5 0 40");
        server(10, () -> {
            CROWS.clear();
            for (int i = 0; i < 4; i++) {
                com.voley.Crow crow = spawnCrow(59.6 + i * 0.6, -60, 94.0, 180);
                crow.tame(serverPlayer().getUUID());
                crow.setNoAi(true);
                CROWS.add(crow);
            }
        });
        then(5, () -> mc.options.keyShift.setDown(true));
        for (int i = 0; i < 4; i++) {
            int n = i;
            then(8, () -> {
                PET = CROWS.get(n);
                useOnPet(mc);
            });
        }
        then(8, () -> mc.options.keyShift.setDown(false));
        check(5, "cuervos_hombros_y_cabeza", () -> CROWS.get(0).perchSlot() == 0 && CROWS.get(1).perchSlot() == 1
                && CROWS.get(2).perchSlot() == 2 && CROWS.get(0).perched() && CROWS.get(1).perched()
                && CROWS.get(2).perched() && !CROWS.get(3).perched());
        server(1, () -> {
            CROWS.forEach(c -> c.setNoAi(false));
            CROWS.get(3).discard();
        });
        cmd(5, "tp @a 60.5 -60 100.5 0 0");
        check(20, "cuervos_encima_te_acompanan", () -> CROWS.subList(0, 3).stream()
                .allMatch(c -> c.perched() && c.position().distanceTo(c.perchPoint(serverPlayer(), 1f)) < 0.2));
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(45);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            square(mc, 0, 0);
        });
        then(10, () -> {
            square(mc, 0, 0);
            LOG.info("SHOTS INFO giros jugador {} {}, cuervos {}", mc.player.yBodyRot, mc.player.yHeadRot, CROWS.subList(0, 3)
                    .stream().map(c -> ((com.voley.Crow) mc.level.getEntity(c.getId())).yBodyRot).toList());
        });
        shot(20, "138_cuervos_encima");
        then(1, () -> square(mc, 35, 10));
        shot(20, "139_cuervos_encima_de_lado");
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.options.fov().set(70);
            look(mc, 0, 60);
        });
        then(5, () -> mc.options.keyShift.setDown(true));
        then(8, () -> clickTop(mc, 60, -61, 101, 0.5, 0.5));
        check(10, "cuervo_baja_el_de_la_cabeza", () -> !CROWS.get(2).perched() && CROWS.get(0).perched()
                && CROWS.get(1).perched() && CROWS.get(2).getY() < -59.5);
        then(1, () -> mc.options.keyShift.setDown(false));
        then(2, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    // ---------- Casetas de pájaro ----------

    private static com.voley.Sparrow TENANT;
    private static com.voley.Crow LODGER;
    private static com.voley.Vulture ROOMER;

    private void birdHouseScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "time set noon", "tp @a 900.5 -60 896.5 0 20");
        cmd(20, "fill 897 -60 904 903 -57 904 minecraft:stone_bricks");
        server(10, () -> {
            java.util.UUID me = serverPlayer().getUUID();
            TENANT = spawnSparrow(898.5, -60, 899.0, 0);
            TENANT.tame(me);
            LODGER = spawnCrow(900.5, -60, 899.0, 0);
            LODGER.tame(me);
            ROOMER = spawnVulture(903.5, -60, 899.5, 0);
            ROOMER.tame(me);
        });
        // Gorrión: caseta en el suelo. Cuervo y buitre: en la pared.
        houseStep(mc, () -> TENANT, new BlockPos(897, -61, 901), Direction.UP);
        check(10, "caseta_en_el_suelo_con_su_gorrion", () -> new BlockPos(897, -60, 901).equals(TENANT.house()));
        houseStep(mc, () -> LODGER, new BlockPos(899, -59, 904), Direction.NORTH);
        check(10, "caseta_en_la_pared_con_su_cuervo", () -> new BlockPos(899, -59, 903).equals(LODGER.house()));
        houseStep(mc, () -> ROOMER, new BlockPos(902, -59, 904), Direction.NORTH);
        check(10, "caseta_del_buitre", () -> new BlockPos(902, -59, 903).equals(ROOMER.house()));
        cmd(3, "clear @a", "tp @a 900.0 -60 898.0 0 5");
        shot(20, "244_casetas_vacias");
        cmd(1, "time set midnight");
        check(300, "de_noche_entran_en_su_caseta", () -> TENANT.housed() && LODGER.housed() && ROOMER.housed());
        shot(10, "245_casetas_ocupadas_de_noche");
        cmd(1, "time set noon");
        check(40, "de_dia_salen", () -> !TENANT.housed() && !LODGER.housed() && !ROOMER.housed());
        // Mandado a quedarse cerca: va a su caseta aunque sea de día.
        then(20, () -> {
            look(mc, 0, 5);
        });
        server(5, () -> LODGER.moveTo(900.0, -60, 899.5, 0, 0));
        then(15, () -> interact(mc, LODGER));
        check(200, "sentado_cerca_va_a_su_caseta", () -> LODGER.housed());
        shot(5, "246_cuervo_sentado_en_casa");
        then(5, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(899.5, -58.5, 903.3), Direction.NORTH, new BlockPos(899, -59, 903), false)));
        check(10, "clic_en_la_caseta_sale", () -> !LODGER.housed() && !LODGER.isSitting());
        // Al romperla, el objeto recuerda a su ave.
        cmd(5, "setblock 899 -59 904 minecraft:air");
        check(10, "caseta_rota_recuerda_al_cuervo", () -> serverPlayer().serverLevel()
                .getEntitiesOfClass(ItemEntity.class, new AABB(896, -61, 900, 904, -56, 905),
                        e -> e.getItem().is(Voley.BIRDHOUSE_ITEM)).stream()
                .anyMatch(e -> LODGER.getUUID().equals(com.voley.Links.uuid(e.getItem(), "Bird"))));
        // Rota con el ave dentro: se va con el objeto. Gorrión: a mano. Buitre: quitándole la pared.
        cmd(3, "kill @e[type=item]", "time set midnight", "clear @a", "tp @a 897.5 -60 899.0 0 30");
        check(300, "vuelven_a_entrar", () -> TENANT.housed() && ROOMER.housed());
        then(5, () -> mc.gameMode.startDestroyBlock(new BlockPos(897, -60, 901), Direction.NORTH));
        check(10, "rota_a_mano_el_gorrion_va_dentro", () -> TENANT.isRemoved() && storedIn(TENANT) != null);
        cmd(3, "setblock 902 -59 904 minecraft:air");
        check(10, "sin_pared_el_buitre_va_dentro", () -> ROOMER.isRemoved() && storedIn(ROOMER) != null);
        server(5, () -> serverPlayer().setItemInHand(InteractionHand.MAIN_HAND, storedIn(TENANT).copy()));
        shot(20, "247_caseta_con_ave_en_la_mano");
        then(5, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(
                new Vec3(897.5, -60, 901.5), Direction.UP, new BlockPos(897, -61, 901), false)));
        check(10, "al_colocarla_el_gorrion_sigue_dentro", () -> serverPlayer().serverLevel().getEntity(TENANT.getUUID())
                instanceof com.voley.Sparrow back && back.housed() && back.isTamed()
                && new BlockPos(897, -60, 901).equals(back.house()));
        cmd(3, "kill @e[type=item]", "clear @a", "time set noon", "tp @a 897.5 -60 899.2 0 15");
        then(1, () -> mc.options.hideGui = true);
        shot(30, "248_caseta_de_cerca");
        then(1, () -> mc.options.hideGui = false);
        // Cambio de madera: clic con tablones, se conserva al romperla.
        cmd(3, "gamemode survival @a", "item replace entity @a weapon.mainhand with minecraft:cherry_planks 3");
        then(10, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(
                new Vec3(897.5, -59.6, 901.3), Direction.NORTH, new BlockPos(897, -60, 901), false)));
        check(10, "tablones_cambian_la_madera", () -> serverPlayer().serverLevel().getBlockState(new BlockPos(897, -60, 901))
                .getValue(com.voley.BirdHouseBlock.WOOD) == com.voley.BirdHouseWood.CHERRY
                && serverPlayer().getMainHandItem().getCount() == 2);
        cmd(3, "setblock 897 -60 901 minecraft:air destroy");
        check(10, "rota_conserva_la_madera", () -> serverPlayer().serverLevel()
                .getEntitiesOfClass(ItemEntity.class, new AABB(894, -61, 896, 908, -55, 908), e -> e.getItem().is(Voley.BIRDHOUSE_ITEM))
                .stream().anyMatch(e -> e.getItem().has(net.minecraft.core.component.DataComponents.BLOCK_STATE)));
        cmd(3, "kill @e[type=!player]", "gamemode creative @a", "clear @a", "tp @a 900.5 -60 896.5 0 15");
        String[] woods = {"natural", "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"};
        for (int i = 0; i < woods.length; i++) {
            cmd(1, "setblock " + (895 + i % 6 * 2) + " -60 " + (900 + i / 6 * 2) + " voley:birdhouse[wood=" + woods[i] + "]");
        }
        then(1, () -> mc.options.hideGui = true);
        shot(30, "249_casetas_de_cada_madera");
        then(1, () -> mc.options.hideGui = false);
    }

    /** El objeto caseta tirado en el suelo que lleva dentro a esta ave. */
    private static ItemStack storedIn(Entity bird) {
        return serverPlayer().serverLevel()
                .getEntitiesOfClass(ItemEntity.class, new AABB(894, -61, 896, 908, -55, 908),
                        e -> com.voley.Links.data(e.getItem()).getCompound("Stored").hasUUID("UUID")
                                && com.voley.Links.data(e.getItem()).getCompound("Stored").getUUID("UUID").equals(bird.getUUID()))
                .stream().map(ItemEntity::getItem).findFirst().orElse(null);
    }

    /** Se asocia la caseta con un clic de verdad al ave y se coloca en la cara dada del bloque. */
    private void houseStep(Minecraft mc, java.util.function.Supplier<Entity> bird, BlockPos on, Direction face) {
        cmd(2, "item replace entity @a weapon.mainhand with voley:birdhouse",
                "tp @a " + (on.getX() + 0.5) + " -60 " + (face == Direction.UP ? on.getZ() - 2.0 : 900.5) + " 0 20");
        server(3, () -> bird.get().moveTo(on.getX() + 0.5, -60, face == Direction.UP ? on.getZ() - 1.0 : 902.0, 0, 0));
        then(10, () -> interact(mc, bird.get()));
        then(5, () -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(
                Vec3.atCenterOf(on).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)), face, on, false)));
    }

    private static void interact(Minecraft mc, Entity target) {
        Entity seen = mc.level.getEntity(target.getId());
        if (seen != null) mc.gameMode.interact(mc.player, seen, InteractionHand.MAIN_HAND);
    }

    private void tameVultureScript(Minecraft mc) {
        // Volando alto, la carne podrida lo hace bajar y se la come en el suelo.
        cmd(3, "kill @e[type=!player]", "gamemode spectator @a", "tp @a 60.5 -50 20.5 0 30");
        server(10, () -> {
            VULTURE = spawnVulture(60.5, -60, 40.5, 0);
            VULTURE.takeOff();
        });
        check(120, "buitre_vuela_antes_del_cebo", () -> VULTURE.airborne() && VULTURE.getY() > -54);
        server(1, () -> {
            var bait = new ItemEntity(serverPlayer().serverLevel(), 66.5, -59.9, 44.5, new ItemStack(Items.ROTTEN_FLESH));
            bait.setDeltaMovement(Vec3.ZERO);
            serverPlayer().serverLevel().addFreshEntity(bait);
        });
        then(1, () -> OK_A = false);
        for (int i = 0; i < 70; i++) {
            then(10, () -> OK_A |= !VULTURE.airborne() && VULTURE.isEating()
                    && VULTURE.position().distanceTo(new Vec3(66.5, -60, 44.5)) < 3);
        }
        check(1, "buitre_baja_por_carne_podrida", () -> OK_A && VULTURE.getMainHandItem().isEmpty()
                && serverPlayer().serverLevel().getEntitiesOfClass(ItemEntity.class, VULTURE.getBoundingBox().inflate(16),
                        e -> e.getItem().is(Items.ROTTEN_FLESH)).isEmpty());
        // Hacen falta 32 piezas de carne de cualquier tipo.
        cmd(3, "gamemode survival @a", "clear @a", "tp @a 60.5 -60 92.5 0 25",
                "item replace entity @a weapon.mainhand with minecraft:cooked_beef 20");
        server(5, () -> VULTURE.moveTo(60.5, -60, 94.5, 90, 0));
        then(15, () -> look(mc, 0, 25));
        then(5, () -> interact(mc, VULTURE));
        check(10, "buitre_pide_32", () -> !VULTURE.isTamed() && VULTURE.fed() == 20 && serverPlayer().getMainHandItem().isEmpty());
        cmd(3, "item replace entity @a weapon.mainhand with minecraft:porkchop 20");
        then(10, () -> interact(mc, VULTURE));
        check(10, "buitre_se_domestica_con_32", () -> VULTURE.isTamed() && serverPlayer().getUUID().equals(VULTURE.owner())
                && serverPlayer().getMainHandItem().getCount() == 8);
        shot(5, "140_buitre_manso");
        // Agachado y con la mano vacía, al brazo.
        cmd(3, "clear @a");
        then(5, () -> mc.options.keyShift.setDown(true));
        then(10, () -> interact(mc, VULTURE));
        then(8, () -> mc.options.keyShift.setDown(false));
        check(5, "buitre_al_brazo", () -> VULTURE.perched() && VULTURE.perchSlot() == com.voley.Vulture.ARM);
        cmd(5, "tp @a 60.5 -60 100.5 0 0");
        check(20, "buitre_en_el_brazo_te_acompana", () -> VULTURE.perched()
                && VULTURE.position().distanceTo(VULTURE.perchPoint(serverPlayer(), 1f)) < 0.2);
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(50);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            square(mc, 0, 0);
        });
        then(10, () -> square(mc, 0, 0));
        shot(20, "141_buitre_en_el_brazo");
        then(1, () -> square(mc, 40, 15));
        then(10, () -> square(mc, 40, 15));
        shot(20, "142_buitre_en_el_brazo_de_lado");
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        // Al golpear a un cerdo, sale a por él, lo remata y vuelve al brazo.
        server(3, () -> {
            PIG = net.minecraft.world.entity.EntityType.PIG.create(serverPlayer().serverLevel());
            PIG.moveTo(60.5, -60, 102.5, 0, 0);
            PIG.setNoAi(true);
            serverPlayer().serverLevel().addFreshEntity(PIG);
        });
        then(10, () -> look(mc, 0, 35));
        then(10, () -> mc.gameMode.attack(mc.player, mc.level.getEntity(PIG.getId())));
        check(5, "buitre_sale_a_atacar", () -> !VULTURE.perched() && VULTURE.airborne() && VULTURE.prey() != null);
        then(1, () -> OK_B = false);
        for (int i = 0; i < 60; i++) then(10, () -> OK_B |= !PIG.isAlive());
        check(1, "buitre_acaba_con_la_presa", () -> OK_B);
        then(1, () -> OK_C = false);
        for (int i = 0; i < 40; i++) then(10, () -> OK_C |= VULTURE.perched());
        check(1, "buitre_vuelve_al_brazo", () -> OK_C);
        // Shift + clic en el suelo lo baja. El cerdo suelta chuletas: se vacía la mano antes.
        then(1, () -> LOG.info("SHOTS INFO en la mano {}, posado {}", serverPlayer().getMainHandItem(), VULTURE.perched()));
        cmd(3, "kill @e[type=item]", "clear @a");
        then(1, () -> look(mc, 0, 60));
        then(5, () -> mc.options.keyShift.setDown(true));
        then(8, () -> clickTop(mc, 60, -61, 101, 0.5, 0.5));
        check(10, "buitre_baja_del_brazo", () -> !VULTURE.perched() && VULTURE.getY() < -59.5);
        then(1, () -> mc.options.keyShift.setDown(false));
        check(1, "buitre_manso_se_guarda", () -> {
            var tag = new net.minecraft.nbt.CompoundTag();
            VULTURE.saveWithoutId(tag);
            com.voley.Vulture copy = Voley.VULTURE.create(serverPlayer().serverLevel());
            copy.load(tag);
            return copy.isTamed() && serverPlayer().getUUID().equals(copy.owner()) && copy.fed() == 32;
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    private static com.voley.Phoenix PHOENIX;

    private static com.voley.Phoenix spawnPhoenix(double x, double y, double z, float yaw) {
        ServerPlayer p = serverPlayer();
        com.voley.Phoenix bird = Voley.PHOENIX.create(p.serverLevel());
        bird.moveTo(x, y, z, yaw, 0);
        bird.yBodyRot = yaw;
        bird.yHeadRot = yaw;
        p.serverLevel().addFreshEntity(bird);
        return bird;
    }

    private void phoenixScript(Minecraft mc) {
        double z = 40.5;
        cmd(3, "kill @e[type=!player]", "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(45);
        });
        server(5, () -> {
            PHOENIX = spawnPhoenix(100.5, -60, z, 40);
            PHOENIX.setNoAi(true);
        });
        camera(mc, 97.5, -56.2, z + 10.5, 101.0, -58.0, z - 1.0);
        shot(50, "150_fenix_posado");
        camera(mc, 92.0, -57.0, z - 9.8, 101.8, -58.0, z - 1.5);
        shot(10, "151_fenix_perfil");
        // En el aire, quieto: desde arriba y en picado corto.
        camera(mc, 93.0, -46.0, z + 11.0, 101.0, -55.0, z - 1.0);
        server(1, () -> {
            PHOENIX.teleportTo(100.5, -57, z);
            PHOENIX.setNoGravity(true);
            PHOENIX.setState(com.voley.Phoenix.FLYING);
        });
        shot(50, "152_fenix_volando");
        camera(mc, 87.0, -52.0, z + 4.0, 101.0, -55.5, z - 1.0);
        shot(20, "153_fenix_volando_perfil");
        then(1, () -> mc.options.fov().set(70));
        // Vuela de verdad y vuelve a posarse.
        cmd(3, "kill @e[type=!player]");
        camera(mc, 100.5, -52, z + 30, 100.5, -52, z);
        server(5, () -> PHOENIX = spawnPhoenix(100.5, -60, z, -90));
        server(5, () -> PHOENIX.takeOff());
        then(1, () -> {
            NUM = 0;
            OK_B = false;
        });
        shot(30, "154_fenix_rastro");
        for (int i = 0; i < 130; i++) {
            then(10, () -> {
                NUM = Math.max(NUM, (int) (PHOENIX.getY() + 60));
                OK_B |= NUM > 4 && !PHOENIX.airborne() && PHOENIX.onGround();
            });
        }
        check(1, "fenix_vuela_y_se_posa", () -> OK_B);
        // Al matarlo queda en cenizas y renace; las cenizas no se pueden golpear.
        server(5, () -> {
            PHOENIX.teleportTo(100.5, -60, z);
            PHOENIX.setState(com.voley.Phoenix.GROUND);
            PHOENIX.setNoGravity(false);
            PHOENIX.hurt(serverPlayer().damageSources().generic(), 1000);
        });
        camera(mc, 100.5, -57.6, z + 5.5, 100.5, -59.6, z);
        check(10, "fenix_queda_en_cenizas", () -> PHOENIX.isAlive() && PHOENIX.inAshes() && !PHOENIX.airborne()
                && !PHOENIX.hurt(serverPlayer().damageSources().generic(), 1000));
        shot(20, "155_fenix_cenizas");
        check(1, "fenix_suelta_plumas", () -> {
            int feathers = serverPlayer().serverLevel().getEntitiesOfClass(ItemEntity.class, PHOENIX.getBoundingBox().inflate(6),
                    e -> e.getItem().is(Voley.PHOENIX_FEATHER)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            return feathers >= 1 && feathers <= 3;
        });
        check(1, "fenix_cenizas_se_guardan", () -> {
            var tag = new net.minecraft.nbt.CompoundTag();
            PHOENIX.saveWithoutId(tag);
            com.voley.Phoenix copy = Voley.PHOENIX.create(serverPlayer().serverLevel());
            copy.load(tag);
            return copy.inAshes();
        });
        then(1, () -> OK_C = false);
        for (int i = 0; i < 30; i++) {
            then(10, () -> OK_C |= !PHOENIX.inAshes() && PHOENIX.isAlive() && PHOENIX.getHealth() == PHOENIX.getMaxHealth()
                    && PHOENIX.airborne());
        }
        check(1, "fenix_renace", () -> OK_C);
        // Las cenizas mojadas no vuelven.
        server(5, () -> {
            PHOENIX.teleportTo(100.5, -60, z);
            PHOENIX.setState(com.voley.Phoenix.GROUND);
            PHOENIX.setNoGravity(false);
            PHOENIX.hurt(serverPlayer().damageSources().generic(), 1000);
        });
        cmd(20, "setblock 100 -60 40 minecraft:water");
        check(40, "fenix_mojado_muere", () -> !PHOENIX.isAlive());
        cmd(3, "setblock 100 -60 40 minecraft:air");
        // Con /kill muere sin más.
        server(5, () -> PHOENIX = spawnPhoenix(100.5, -60, z, 0));
        cmd(10, "kill @e[type=voley:phoenix]");
        check(10, "fenix_kill_lo_mata", () -> !PHOENIX.isAlive() && !PHOENIX.inAshes());
        then(1, () -> mc.options.hideGui = false);
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    private void angryPhoenixScript(Minecraft mc) {
        cmd(3, "kill @e[type=!player]", "weather clear", "gamemode survival @a", "clear @a", "tp @a 100.5 -60 77.5 0 10",
                "effect give @a minecraft:regeneration 200 4 true");
        server(10, () -> PHOENIX = spawnPhoenix(100.5, -60, 79.5, 180));
        then(15, () -> look(mc, 0, 10));
        then(2, () -> mc.gameMode.attack(mc.player, mc.level.getEntity(PHOENIX.getId())));
        check(5, "fenix_se_enfada", () -> PHOENIX.isAngry() && PHOENIX.airborne() && PHOENIX.angryAt() == serverPlayer());
        then(1, () -> {
            OK_A = false;
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        for (int i = 0; i < 60; i++) {
            then(5, () -> {
                // La cámara sigue al fénix.
                Vec3 to = PHOENIX.position().add(0, 2, 0).subtract(mc.player.getEyePosition());
                look(mc, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                        (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
                OK_A |= serverPlayer().getTags().contains(com.voley.PhoenixFire.TAG) && serverPlayer().getRemainingFireTicks() > 0;
            });
            if (i == 16 || i == 40) shot(1, "156_fenix_escupe_" + i);
        }
        check(1, "fenix_escupe_fuego", () -> OK_A);
        cmd(1, "kill @e[type=voley:phoenix]");
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        then(5, () -> look(mc, 0, 10));
        shot(20, "157_ardiendo");
        check(240, "fuego_de_fenix_no_se_apaga", () -> serverPlayer().getTags().contains(com.voley.PhoenixFire.TAG)
                && serverPlayer().getRemainingFireTicks() > 0);
        cmd(1, "setblock 100 -60 77 minecraft:water");
        check(15, "el_agua_apaga_el_fuego", () -> !serverPlayer().getTags().contains(com.voley.PhoenixFire.TAG)
                && serverPlayer().getRemainingFireTicks() <= 0);
        cmd(1, "setblock 100 -60 77 minecraft:air");
        check(40, "el_fuego_no_vuelve", () -> serverPlayer().getRemainingFireTicks() <= 0);
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        cmd(1, "effect clear @a", "kill @e[type=!player]", "gamemode creative @a");
    }

    private static com.voley.Phoenix clientPhoenix(Minecraft mc) {
        return (com.voley.Phoenix) mc.level.getEntity(PHOENIX.getId());
    }

    private void ridePhoenixScript(Minecraft mc) {
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "weather clear", "time set day",
                "tp @a 200.5 -60 200.5 0 15", "effect give @a minecraft:instant_health 1 4");
        server(40, () -> {
            PHOENIX = spawnPhoenix(200.5, -60, 204.0, 180);
            PHOENIX.setNoAi(true);
        });
        // Las patas, de cerca.
        cmd(3, "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(40);
        });
        camera(mc, 197.8, -58.6, 200.6, 200.5, -59.3, 204.0);
        shot(40, "159_fenix_patas");
        cmd(3, "gamemode survival @a", "tp @a 200.5 -60 200.5 0 15");
        then(1, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        // Doma: se come 8 de los 10 polvos de blaze.
        cmd(5, "give @a minecraft:blaze_powder 10");
        then(10, () -> look(mc, 0, 15));
        then(2, () -> interact(mc, PHOENIX));
        check(10, "fenix_se_domestica_con_blaze", () -> PHOENIX.isTamed() && serverPlayer().getUUID().equals(PHOENIX.owner())
                && serverPlayer().getMainHandItem().getCount() == 2);
        cmd(2, "clear @a");
        server(2, () -> PHOENIX.setNoAi(false));
        then(10, () -> interact(mc, PHOENIX));
        check(10, "fenix_se_monta", () -> serverPlayer().getVehicle() == PHOENIX);
        then(1, () -> {
            mc.player.input = new TestInput();
            TestInput.fwd = 0;
            TestInput.jump = false;
            TestInput.sneak = false;
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            look(mc, 0, 15);
        });
        shot(20, "160_fenix_montado");
        // Con la tecla escupe fuego hacia la mira.
        server(2, () -> {
            var level = serverPlayer().serverLevel();
            var pig = net.minecraft.world.entity.EntityType.PIG.create(level);
            pig.moveTo(200.5, -60, 194.0, 90, 0);
            pig.setNoAi(true);
            level.addFreshEntity(pig);
            TARGET = pig;
        });
        then(5, () -> look(mc, 180, 15));
        // De lado, desde una cámara suelta, para que se vea salir el fuego (el jinete propio no se dibuja así).
        then(30, () -> {
            var eye = new net.minecraft.world.entity.decoration.ArmorStand(mc.level, 211.0, -58.8, 199.5);
            eye.moveTo(211.0, -58.8, 199.5, 90, 4);
            eye.yHeadRot = eye.yHeadRotO = 90;
            eye.setOldPosAndRot();
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.setCameraEntity(eye);
            breathKey(mc).setDown(true);
        });
        shot(20, "160b_fenix_escupe_montado");
        then(1, () -> {
            mc.setCameraEntity(mc.player);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        then(25, () -> breathKey(mc).setDown(false));
        check(10, "fenix_montado_escupe", () -> TARGET.getTags().contains(com.voley.PhoenixFire.TAG)
                || TARGET.getHealth() < TARGET.getMaxHealth());
        check(1, "fenix_montado_no_se_quema", () -> serverPlayer().getHealth() == serverPlayer().getMaxHealth()
                && !serverPlayer().getTags().contains(com.voley.PhoenixFire.TAG)
                && PHOENIX.getHealth() == PHOENIX.getMaxHealth());
        check(20, "fenix_sin_tecla_no_escupe", () -> !PHOENIX.breathing());
        cmd(2, "kill @e[type=minecraft:pig]", "kill @e[type=item]");
        // Posado y con la cámara mirando muy abajo, la llamarada sale igual hacia delante.
        server(5, () -> {
            var level = serverPlayer().serverLevel();
            var pig = net.minecraft.world.entity.EntityType.PIG.create(level);
            Vec3 ahead = Vec3.directionFromRotation(0, PHOENIX.getYRot());
            pig.moveTo(PHOENIX.getX() + ahead.x * 9, -60, PHOENIX.getZ() + ahead.z * 9, 0, 0);
            pig.setNoAi(true);
            level.addFreshEntity(pig);
            TARGET = pig;
        });
        then(5, () -> look(mc, 180, 55));
        then(5, () -> breathKey(mc).setDown(true));
        shot(14, "160c_llamarada_posado");
        then(10, () -> breathKey(mc).setDown(false));
        check(5, "llamarada_posado_mirando_abajo", () -> !PHOENIX.airborne()
                && (TARGET.getTags().contains(com.voley.PhoenixFire.TAG) || TARGET.getHealth() < TARGET.getMaxHealth()));
        cmd(2, "kill @e[type=minecraft:pig]", "kill @e[type=item]");
        then(1, () -> look(mc, 0, 15));
        then(30, () -> {
        });
        // Andar.
        then(1, () -> {
            NUM2 = (float) PHOENIX.getZ();
            TestInput.fwd = 1;
        });
        then(20, () -> TestInput.fwd = 0);
        check(10, "fenix_montado_anda", () -> PHOENIX.getZ() > NUM2 + 1.5 && !PHOENIX.airborne());
        // Despegar y subir.
        then(5, () -> TestInput.jump = true);
        shot(8, "161_fenix_despegue");
        then(28, () -> TestInput.jump = false);
        check(1, "fenix_despega_con_jinete", () -> PHOENIX.airborne() && clientPhoenix(mc).airborne() && PHOENIX.getY() > -48
                && serverPlayer().getVehicle() == PHOENIX);
        // Crucero.
        then(1, () -> {
            look(mc, 0, 0);
            TestInput.fwd = 1;
        });
        then(45, () -> NUM = (int) (clientPhoenix(mc).getDeltaMovement().length() * 100));
        check(1, "fenix_vuela_rapido", () -> NUM >= 85);
        shot(1, "162_fenix_vuelo");
        // La curva es suave: la mirada gira de golpe y el ave la sigue con inercia.
        then(1, () -> look(mc, 90, 0));
        then(3, () -> {
            float turned = Math.abs(net.minecraft.util.Mth.wrapDegrees(clientPhoenix(mc).getYRot()));
            OK_A = turned > 2 && turned < 45;
        });
        check(1, "fenix_gira_con_suavidad", () -> OK_A);
        shot(4, "163_fenix_curva");
        check(40, "fenix_termina_el_giro", () -> Math.abs(net.minecraft.util.Mth.wrapDegrees(clientPhoenix(mc).getYRot() - 90)) < 8);
        // Acelerón.
        then(1, () -> mc.options.keySprint.setDown(true));
        then(40, () -> NUM = (int) (clientPhoenix(mc).getDeltaMovement().length() * 100));
        check(1, "fenix_aceleron", () -> NUM >= 160 && clientPhoenix(mc).rush(1f) > 0.6f);
        shot(1, "164_fenix_aceleron");
        then(1, () -> breathKey(mc).setDown(true));
        check(10, "fenix_escupe_en_vuelo", () -> PHOENIX.breathing() && serverPlayer().getHealth() == serverPlayer().getMaxHealth()
                && PHOENIX.getHealth() == PHOENIX.getMaxHealth());
        shot(1, "164b_fenix_escupe_en_vuelo");
        then(1, () -> breathKey(mc).setDown(false));
        then(1, () -> {
            mc.options.keySprint.setDown(false);
            TestInput.jump = true;
        });
        // Subir bien alto y lanzarse en picado.
        then(50, () -> {
            TestInput.jump = false;
            look(mc, 90, 55);
        });
        then(30, () -> NUM = (int) (clientPhoenix(mc).getDeltaMovement().length() * 100));
        check(1, "fenix_en_picado_gana_velocidad", () -> NUM >= 140);
        shot(1, "165_fenix_picado");
        then(1, () -> {
            look(mc, 90, -20);
            TestInput.jump = true;
        });
        then(30, () -> {
            TestInput.jump = false;
            TestInput.fwd = 0;
            look(mc, 90, 10);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        shot(20, "166_fenix_primera_persona");
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        shot(20, "167_fenix_de_frente");
        // Agacharse baja hasta el suelo sin desmontar.
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            TestInput.sneak = true;
            OK_B = true;
            OK_C = false;
        });
        for (int i = 0; i < 80; i++) {
            then(5, () -> {
                OK_B &= serverPlayer().getVehicle() == PHOENIX;
                OK_C |= !PHOENIX.airborne() && !clientPhoenix(mc).airborne();
            });
        }
        check(1, "fenix_aterriza_sin_desmontar", () -> OK_B && OK_C && serverPlayer().getHealth() == serverPlayer().getMaxHealth());
        shot(1, "168_fenix_aterrizado");
        // Soltar y volver a agacharse, ya en el suelo: ahora sí se baja.
        then(1, () -> TestInput.sneak = false);
        then(10, () -> TestInput.sneak = true);
        check(10, "fenix_desmontar_en_el_suelo", () -> !serverPlayer().isPassenger());
        then(1, () -> {
            TestInput.sneak = false;
            mc.player.input = new net.minecraft.client.player.KeyboardInput(mc.options);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    /** Anda hasta salirse de la plataforma. */
    private void stepOff(Minecraft mc) {
        then(5, () -> {
            look(mc, -90, 10);
            mc.options.keyUp.setDown(true);
        });
        then(20, () -> mc.options.keyUp.setDown(false));
    }

    private static boolean onPlatform() {
        ServerPlayer p = serverPlayer();
        return !p.isPassenger() && p.onGround() && Math.abs(p.getY() + 40) < 0.1 && p.getX() > 57.9 && p.getX() < 63.3
                && p.getZ() > 117.9 && p.getZ() < 123.1 && p.getHealth() == p.getMaxHealth();
    }

    private void rescueScript(Minecraft mc) {
        cmd(3, "tp @a 60.5 -60 120.5");
        then(40, () -> {
        });
        cmd(3, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "effect give @a minecraft:instant_health 1 4",
                "fill 58 -41 118 62 -41 122 minecraft:stone", "tp @a 60.5 -40 120.5 -90 30");
        server(20, () -> {
            VULTURE = spawnVulture(62.0, -40, 120.5, 90);
            VULTURE.tame(serverPlayer().getUUID());
            VULTURE.setNoAi(true);
        });
        then(10, () -> mc.options.keyShift.setDown(true));
        then(10, () -> interact(mc, VULTURE));
        then(8, () -> mc.options.keyShift.setDown(false));
        server(2, () -> VULTURE.setNoAi(false));
        check(5, "rescate_parte_del_brazo", () -> VULTURE.perched() && onPlatform());
        then(1, () -> {
            OK_A = false;
            mc.options.hideGui = true;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        stepOff(mc);
        for (int i = 0; i < 80; i++) {
            then(2, () -> {
                OK_A |= serverPlayer().getVehicle() == VULTURE;
                if (serverPlayer().isPassenger()) look(mc, -50, 5);
            });
            if (i == 0) shot(0, "158_rescate");
            if (i == 3) shot(0, "159_rescate_subiendo");
        }
        check(1, "buitre_te_agarra", () -> OK_A);
        check(40, "buitre_te_devuelve_al_bloque", () -> onPlatform());
        then(1, () -> OK_B = false);
        for (int i = 0; i < 40; i++) then(5, () -> OK_B |= VULTURE.perched());
        check(1, "buitre_vuelve_al_brazo_tras_rescate", () -> OK_B);
        // Sin llevarlo encima: acude desde el suelo.
        server(5, () -> {
            VULTURE.getDown();
            VULTURE.moveTo(72.5, -60, 120.5, 90, 0);
        });
        cmd(5, "tp @a 60.5 -40 120.5 -90 30");
        then(10, () -> OK_C = false);
        stepOff(mc);
        for (int i = 0; i < 80; i++) then(2, () -> OK_C |= serverPlayer().getVehicle() == VULTURE);
        check(40, "buitre_rescata_desde_lejos", () -> OK_C && onPlatform());
        then(1, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
        });
        cmd(1, "fill 58 -41 118 62 -41 122 minecraft:air", "kill @e[type=!player]", "gamemode creative @a");
    }

    private static com.voley.ChalkLineBlock.Arm armPos(int x, int z) {
        return Minecraft.getInstance().level.getBlockState(new BlockPos(x, -60, z)).getValue(com.voley.ChalkLineBlock.ARM_POS);
    }

    private static boolean joined(int x, int z) {
        return Minecraft.getInstance().level.getBlockState(new BlockPos(x, -60, z)).getValue(com.voley.ChalkLineBlock.JOINED);
    }

    private static boolean noLine(int x, int z) {
        return Minecraft.getInstance().level.getBlockState(new BlockPos(x, -60, z)).isAir();
    }

    private void chalkScript(Minecraft mc) {
        var min = com.voley.ChalkLineBlock.Side.MIN;
        var mid = com.voley.ChalkLineBlock.Side.CENTER;
        var max = com.voley.ChalkLineBlock.Side.MAX;
        cmd(5, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "tp @a 20.5 -60 20.5 180 45",
                "item replace entity @a weapon.mainhand with voley:chalk");
        // Mirando al norte: la derecha del jugador es +x.
        then(10, () -> look(mc, 180, 45));
        then(5, () -> clickTop(mc, 20, -61, 18, 0.9, 0.5));
        then(3, () -> clickTop(mc, 20, -61, 17, 0.1, 0.5));
        then(3, () -> clickTop(mc, 20, -61, 19, 0.5, 0.5));
        check(5, "tiza_norte_derecha", () -> lineIs(20, 18, Direction.Axis.Z, max));
        check(1, "tiza_norte_izquierda", () -> lineIs(20, 17, Direction.Axis.Z, min));
        check(1, "tiza_norte_medio", () -> lineIs(20, 19, Direction.Axis.Z, mid));
        // Segundo clic sobre la línea, por el otro lado: no cambia ni apila otra encima.
        then(1, () -> clickTop(mc, 20, -60, 18, 0.1, 0.5));
        check(5, "tiza_una_por_bloque", () -> lineIs(20, 18, Direction.Axis.Z, max)
                && Minecraft.getInstance().level.getBlockState(new BlockPos(20, -59, 18)).isAir());
        // Mirando al este (derecha = +z) y al sur (derecha = -x).
        cmd(1, "tp @a 20.5 -60 20.5 -90 45");
        then(5, () -> look(mc, -90, 45));
        then(5, () -> clickTop(mc, 22, -61, 20, 0.5, 0.9));
        check(5, "tiza_este_derecha", () -> lineIs(22, 20, Direction.Axis.X, max));
        cmd(1, "tp @a 20.5 -60 20.5 0 45");
        then(5, () -> look(mc, 0, 45));
        then(5, () -> clickTop(mc, 20, -61, 22, 0.1, 0.5));
        check(5, "tiza_sur_derecha", () -> lineIs(20, 22, Direction.Axis.Z, min));
        cmd(1, "tp @a 20.5 -60 20.5 180 45");
        then(5, () -> look(mc, 180, 45));
        shot(10, "128_tiza_en_mano");
        // Borrar: con la mano vacía y sin shift no; con shift sí, aunque se lleve un escudo en la otra mano.
        cmd(2, "item replace entity @a weapon.mainhand with minecraft:air",
                "item replace entity @a weapon.offhand with minecraft:shield");
        then(10, () -> clickTop(mc, 20, -60, 18, 0.5, 0.5));
        check(5, "tiza_sin_shift_no_borra", () -> lineIs(20, 18, Direction.Axis.Z, max));
        then(1, () -> mc.options.keyShift.setDown(true));
        then(5, () -> clickTop(mc, 20, -60, 18, 0.5, 0.5));
        check(5, "tiza_shift_borra", () -> noLine(20, 18));
        then(1, () -> mc.options.keyShift.setDown(false));
        // Uniones: una línea que llega de lado (mirando al este) se une sola; con shift, no.
        then(1, () -> mc.options.keyShift.setDown(false));
        cmd(1, "clear @a", "item replace entity @a weapon.mainhand with voley:chalk",
                "setblock 20 -60 18 voley:chalk_line[axis=z,side=min]", "tp @a 20.5 -60 20.5 -90 45");
        then(10, () -> look(mc, -90, 45));
        then(5, () -> clickTop(mc, 21, -61, 18, 0.5, 0.5));
        check(5, "tiza_se_une", () -> armPos(20, 18) == com.voley.ChalkLineBlock.Arm.CENTER);
        shot(5, "131_tiza_union");
        then(1, () -> mc.options.keyShift.setDown(true));
        then(5, () -> clickTop(mc, 21, -60, 18, 0.5, 0.5));
        check(5, "tiza_shift_separa", () -> armPos(20, 18) == com.voley.ChalkLineBlock.Arm.NONE && !joined(21, 18));
        then(1, () -> clickTop(mc, 21, -60, 18, 0.5, 0.5));
        check(5, "tiza_shift_vuelve_a_unir", () -> armPos(20, 18) == com.voley.ChalkLineBlock.Arm.CENTER);
        cmd(1, "setblock 21 -60 18 minecraft:air");
        check(5, "tiza_al_borrar_se_quita_el_tramo", () -> armPos(20, 18) == com.voley.ChalkLineBlock.Arm.NONE);
        then(3, () -> clickTop(mc, 21, -61, 18, 0.5, 0.5));
        check(5, "tiza_pintada_con_shift_no_se_une", () -> !joined(21, 18)
                && armPos(20, 18) == com.voley.ChalkLineBlock.Arm.NONE);
        then(1, () -> mc.options.keyShift.setDown(false));
        // Sin suelo, la línea desaparece.
        cmd(3, "setblock 20 -61 17 minecraft:air");
        check(5, "tiza_sin_suelo_cae", () -> noLine(20, 17));
        // Una pista dibujada, para verla.
        cmd(1, "setblock 20 -61 17 minecraft:grass_block", "clear @a", "gamemode spectator @a",
                "fill 30 -61 14 36 -61 24 minecraft:sand",
                "fill 30 -60 14 30 -60 24 voley:chalk_line[axis=z,side=min]",
                "fill 36 -60 14 36 -60 24 voley:chalk_line[axis=z,side=max]",
                "fill 31 -60 14 35 -60 14 voley:chalk_line[axis=x,side=min]",
                "fill 31 -60 19 35 -60 19 voley:chalk_line[axis=x,side=center]",
                "fill 31 -60 24 35 -60 24 voley:chalk_line[axis=x,side=max]");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(60);
        });
        camera(mc, 33.5, -51, 29, 33.5, -60, 19);
        shot(30, "129_tiza_pista");
        camera(mc, 29, -57.5, 26, 32, -60, 22);
        shot(20, "130_tiza_de_cerca");
        then(2, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "gamemode creative @a");
    }

    private static List<Entity> balls() {
        ServerPlayer p = serverPlayer();
        return p.level().getEntities(p, new AABB(p.blockPosition()).inflate(96), e -> e instanceof BallEntity && e.isAlive());
    }

    private static BallEntity ball() {
        return (BallEntity) balls().get(0);
    }

    private boolean rose;
    private double lastY;

    private void ballScript(Minecraft mc) {
        // Escaparate: los cuatro modelos y pelotas básicas con franjas.
        cmd(3, "kill @e[type=!player]", "fill -12 -60 3 12 -60 20 minecraft:air", "tp @a 0.5 -60 -0.5 0 -2");
        server(2, () -> {
            ServerLevel level = serverPlayer().serverLevel();
            com.voley.BallItem[] models = {Voley.BALL_CLASSIC, Voley.BALL_TOURNAMENT, Voley.BALL_BEACH, Voley.BALL_BASIC};
            for (int i = 0; i < 4; i++) {
                Voley.spawnBall(level, new Vec3(-0.95 + i * 0.63, -59.1, 2.2), Vec3.ZERO, models[i]).setNoGravity(true);
            }
            int[][] palettes = {{0xF38BAA, 0x169C9C, 0xFED83D}, {0xB02E26, 0xF9FFFE, 0x3C44AA}, {0x80C71F, 0x1D1D21, 0xF9801D}, {0x8932B8, 0xFED83D, 0xF9FFFE}};
            for (int i = 0; i < 4; i++) {
                ItemStack stack = new ItemStack(Voley.BALL_BASIC);
                stack.set(Voley.STRIPES, new BallStripes(palettes[i][0], palettes[i][1], palettes[i][2]));
                Voley.spawnBall(level, new Vec3(-0.95 + i * 0.63, -58.5, 2.2), Vec3.ZERO, stack).setNoGravity(true);
            }
        });
        then(1, () -> look(mc, 0, -6));
        shot(20, "20_pelotas_modelos");
        check(1, "pelotas_traen_ajustes_de_fabrica", () -> {
            BallTune beach = Voley.BALL_BEACH.getDefaultInstance().get(Voley.TUNE);
            BallTune tournament = Voley.BALL_TOURNAMENT.getDefaultInstance().get(Voley.TUNE);
            return beach != null && tournament != null && beach.v().get(0) == 22 && tournament.v().get(0) == 68
                    && !beach.equals(tournament) && Voley.BALL_BASIC.getDefaultInstance().get(Voley.TUNE).isDefault();
        });
        // Desde abajo, por si algún dibujo no casa en las caras inferiores.
        server(1, () -> {
            for (Entity e : balls()) e.discard();
            ServerLevel level = serverPlayer().serverLevel();
            com.voley.BallItem[] show = {Voley.BALL_CLASSIC, Voley.BALL_TOURNAMENT, Voley.BALL_BEACH, Voley.BALL_BASIC};
            for (int i = 0; i < 4; i++) {
                Voley.spawnBall(level, new Vec3(-0.8 + i * 0.55, -57.2, 1.5), Vec3.ZERO, show[i]).setNoGravity(true);
            }
        });
        then(1, () -> look(mc, 0, -40));
        shot(20, "21_pelotas_desde_abajo");

        // Inflador: cinco tamaños, de la normal a un bloque entero.
        cmd(2, "kill @e[type=!player]", "tp @a 0.5 -60 -2.5 0 -4");
        server(2, () -> {
            for (int i = 0; i < 5; i++) {
                ItemStack stack = new ItemStack(Voley.BALL_CLASSIC);
                stack.set(Voley.SIZE, i);
                double x = -2.4 + i * 1.2;
                Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(x, -59.9, 2.5), Vec3.ZERO, stack);
            }
        });
        then(1, () -> look(mc, 0, -4));
        shot(25, "24_tamanos");
        check(1, "tamanos_cambian_la_hitbox", () -> {
            float[] expected = {0.4f, 0.55f, 0.7f, 0.85f, 1.0f};
            List<Entity> list = balls();
            if (list.size() != 5) return false;
            boolean[] seen = new boolean[5];
            for (Entity e : list) {
                for (int i = 0; i < 5; i++) if (Math.abs(e.getBbWidth() - expected[i]) < 0.01 && Math.abs(e.getBbHeight() - expected[i]) < 0.01) seen[i] = true;
            }
            for (boolean b : seen) if (!b) return false;
            return true;
        });
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -2");
        server(2, () -> {
            serverPlayer().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Voley.INFLATOR));
            serverPlayer().setShiftKeyDown(false);
            Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.9, 2), Vec3.ZERO, Voley.BALL_CLASSIC);
        });
        server(2, () -> {
            for (int i = 0; i < 5; i++) ball().interact(serverPlayer(), InteractionHand.MAIN_HAND);
        });
        check(2, "inflador_llega_a_un_bloque", () -> ball().sizeLevel() == 4 && Math.abs(ball().getBbWidth() - 1.0f) < 0.01);
        server(1, () -> {
            serverPlayer().setShiftKeyDown(true);
            ball().interact(serverPlayer(), InteractionHand.MAIN_HAND);
            serverPlayer().setShiftKeyDown(false);
        });
        check(2, "inflador_deshincha_con_shift", () -> ball().sizeLevel() == 3 && Math.abs(ball().getBbHeight() - 0.85f) < 0.01);
        server(1, () -> {
            serverPlayer().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Voley.BALL_BASIC, 2));
            Voley.INFLATOR.use(serverPlayer().level(), serverPlayer(), InteractionHand.MAIN_HAND);
        });
        check(2, "inflador_con_pelota_en_la_otra_mano", () -> serverPlayer().getOffhandItem().getCount() == 1
                && serverPlayer().getInventory().items.stream().anyMatch(st -> st.is(Voley.BALL_BASIC) && st.getOrDefault(Voley.SIZE, 0) == 1));
        server(1, () -> {
            serverPlayer().setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            serverPlayer().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 8");

        // Física: cae y rebota.
        cmd(2, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 8");
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -56, 2), Vec3.ZERO, Voley.BALL_CLASSIC));
        then(0, () -> { rose = false; lastY = 1000; });
        for (int i = 0; i < 30; i++) then(2, () -> {
            if (balls().isEmpty()) return;
            double y = ball().getY();
            if (y > lastY + 0.05) rose = true;
            lastY = y;
        });
        check(1, "pelota_rebota", () -> rose);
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
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.8, 1.8), Vec3.ZERO, Voley.BALL_TOURNAMENT));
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
        server(2, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.8, 1.2), Vec3.ZERO, Voley.BALL_BEACH));
        server(10, () -> ball().interact(serverPlayer(), InteractionHand.MAIN_HAND));
        check(1, "toque_de_dedos_sube", () -> ball().getDeltaMovement().y > 0.4);

        // Recoger con Shift + clic derecho.
        cmd(40, "clear @a");
        server(2, () -> {
            serverPlayer().setShiftKeyDown(true);
            ball().interact(serverPlayer(), InteractionHand.MAIN_HAND);
            serverPlayer().setShiftKeyDown(false);
        });
        check(3, "recoger_pelota", () -> balls().isEmpty() && serverPlayer().getInventory().countItem(Voley.BALL_BEACH) == 1);

        // Colocar con el objeto.
        cmd(1, "item replace entity @a weapon.mainhand with voley:ball_classic 3", "setblock 3 -61 -1 minecraft:stone", "setblock 3 -61 -1 minecraft:air");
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
        server(3, () -> Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -59.7, 4.2), new Vec3(0, 0.0, 0.7), Voley.BALL_CLASSIC));
        check(25, "red_rebota_la_pelota", () -> ball().getZ() < 5.9 && ball().getDeltaMovement().z < 0.05);
        // Una pelota alta pasa por encima.
        server(2, () -> {
            ball().discard();
            Voley.spawnBall(serverPlayer().serverLevel(), new Vec3(0.5, -58.2, 4.2), new Vec3(0, 0.15, 0.5), Voley.BALL_CLASSIC);
        });
        shot(8, "23_pelota_junto_a_la_red");
        check(30, "pelota_alta_cruza_la_red", () -> ball().getZ() > 6.3);
        cmd(1, "kill @e[type=!player]");
    }

    private static TuneBenchMenu menu() {
        return (TuneBenchMenu) serverPlayer().containerMenu;
    }

    private BallEntity pa;
    private BallEntity pb;

    private static BallEntity tuned(double x, double y, double z, int index, int value, Vec3 motion, boolean noGravity) {
        int[] v = {50, 50, 50, 50, 50, 50};
        v[index] = value;
        ItemStack stack = new ItemStack(Voley.BALL_BASIC);
        stack.set(Voley.TUNE, BallTune.of(v));
        BallEntity ball = Voley.spawnBall(serverPlayer().level(), new Vec3(x, y, z), motion, stack);
        ball.setNoGravity(noGravity);
        return ball;
    }

    /** Dos pelotas iguales salvo un ajuste; comprueba que se comportan distinto. */
    private void physics(String name, int index, int a, int b, double y, Vec3 motion, boolean noGravity, int ticks,
                         java.util.function.BiPredicate<BallEntity, BallEntity> ok) {
        cmd(2, "kill @e[type=!player]");
        server(2, () -> {
            pa = tuned(-2, y, 2, index, a, motion, noGravity);
            pb = tuned(2, y, 2, index, b, motion, noGravity);
        });
        check(ticks, name, () -> ok.test(pa, pb));
    }

    private void benchScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "clear @a", "tp @a 0.5 -60 0.5 0 0", "setblock 0 -60 3 voley:ball_bench");
        server(3, () -> {
            ItemStack custom = new ItemStack(Voley.BALL_BASIC);
            custom.set(Voley.STRIPES, new BallStripes(0xF38BAA, 0x169C9C, 0xFED83D));
            serverPlayer().getInventory().add(custom);
            serverPlayer().getInventory().add(new ItemStack(Items.RED_DYE, 5));
            serverPlayer().openMenu(Voley.benchProvider(serverPlayer().level(), new BlockPos(0, -60, 3)));
        });
        server(5, () -> {
            TuneBenchMenu m = menu();
            m.getSlot(0).set(new ItemStack(Voley.BALL_BASIC, 3));
            m.getSlot(1).set(new ItemStack(Items.RED_DYE, 2));
            m.getSlot(2).set(new ItemStack(Items.LIME_DYE, 2));
            m.getSlot(3).set(new ItemStack(Items.BLUE_DYE, 2));
        });
        check(2, "mesa_franjas_personalizadas", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.is(Voley.BALL_BASIC) && new BallStripes(Voley.rgb(DyeColor.RED), Voley.rgb(DyeColor.LIME), Voley.rgb(DyeColor.BLUE))
                    .equals(o.get(Voley.STRIPES));
        });
        server(1, () -> {
            TuneBenchMenu m = menu();
            m.clickMenuButton(serverPlayer(), TuneBenchMenu.SET_BASE + 0 * 101 + 90);   // saque peso 90
            m.clickMenuButton(serverPlayer(), TuneBenchMenu.SET_BASE + 4 * 101 + 20);   // remate suelo 20
            m.clickMenuButton(serverPlayer(), TuneBenchMenu.STEP_BASE + 5 * 2 + 1);     // remate aire +5
            m.clickMenuButton(serverPlayer(), TuneBenchMenu.STEP_BASE + 1 * 2);         // saque suelo -5
        });
        check(2, "mesa_guarda_ajustes", () -> {
            BallTune t = menu().getSlot(TuneBenchMenu.OUT).getItem().get(Voley.TUNE);
            return t != null && t.v().equals(java.util.List.of(90, 45, 50, 50, 20, 55));
        });
        shot(12, "30_mesa");
        server(1, () -> menu().clicked(TuneBenchMenu.OUT, 0, ClickType.PICKUP, serverPlayer()));
        check(2, "mesa_entrega_y_consume", () -> {
            TuneBenchMenu m = menu();
            return m.getCarried().is(Voley.BALL_BASIC) && m.getSlot(0).getItem().getCount() == 2
                    && m.getSlot(1).getItem().getCount() == 1 && m.getSlot(3).getItem().getCount() == 1;
        });
        server(1, () -> {
            serverPlayer().getInventory().add(menu().getCarried());
            menu().setCarried(ItemStack.EMPTY);
            menu().getSlot(2).set(ItemStack.EMPTY);
            menu().getSlot(3).set(ItemStack.EMPTY);
        });
        check(2, "mesa_un_tinte_una_franja", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.is(Voley.BALL_BASIC) && o.get(Voley.TUNE).v().get(0) == 90
                    && new BallStripes(Voley.rgb(DyeColor.RED), 0xFAFAFA, 0xFAFAFA).equals(o.get(Voley.STRIPES));
        });
        server(1, () -> {
            for (int i = 0; i < 6; i++) menu().clickMenuButton(serverPlayer(), TuneBenchMenu.SET_BASE + i * 101 + 50);
        });
        check(2, "mesa_ajustes_normales_son_los_de_fabrica", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.is(Voley.BALL_BASIC) && o.get(Voley.TUNE).isDefault();
        });
        server(1, () -> menu().getSlot(1).set(ItemStack.EMPTY));
        check(2, "mesa_sin_cambios_no_da_nada", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().isEmpty());
        // Una pelota ya ajustada pasa sus valores a las barras.
        server(1, () -> {
            ItemStack tunedBall = new ItemStack(Voley.BALL_BASIC);
            tunedBall.set(Voley.TUNE, BallTune.of(new int[]{10, 20, 30, 40, 60, 70}));
            menu().getSlot(0).set(ItemStack.EMPTY);
            menu().getSlot(0).set(tunedBall);
        });
        check(2, "mesa_carga_ajustes_de_la_pelota", () -> menu().value(0) == 10 && menu().value(5) == 70);
        shot(8, "31_mesa_ajustada");
        // Un diseño fijo no se tiñe, pero sí se ajusta.
        server(1, () -> {
            menu().getSlot(0).set(ItemStack.EMPTY);
            menu().getSlot(0).set(new ItemStack(Voley.BALL_TOURNAMENT));
            menu().getSlot(1).set(new ItemStack(Items.RED_DYE));
        });
        check(2, "mesa_no_tine_diseno_fijo", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().isEmpty() && menu().dyeRejected()
                && menu().value(0) == 68);
        server(1, () -> {
            menu().getSlot(1).set(ItemStack.EMPTY);
            menu().clickMenuButton(serverPlayer(), TuneBenchMenu.SET_BASE + 10);
        });
        check(2, "mesa_ajusta_diseno_fijo", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.is(Voley.BALL_TOURNAMENT) && o.get(Voley.TUNE).v().get(0) == 10;
        });
        shot(8, "33_mesa_torneo");
        server(2, () -> serverPlayer().closeContainer());
        check(3, "mesa_devuelve_objetos", () -> serverPlayer().getInventory().countItem(Voley.BALL_BASIC) >= 2
                && serverPlayer().getInventory().countItem(Voley.BALL_TOURNAMENT) >= 1);

        // Física de cada ajuste.
        physics("peso_ligera_cae_menos", 0, 0, 100, -52, Vec3.ZERO, false, 8, (a, b) -> a.getY() - b.getY() > 1);
        physics("suelo_resbala_mas", 1, 100, 0, -60, new Vec3(0, 0, 0.5), false, 25, (a, b) -> a.getZ() - b.getZ() > 5);
        physics("aire_frena", 2, 0, 100, -55, new Vec3(0, 0, 1), true, 10, (a, b) -> a.getZ() - b.getZ() > 1.5);
        // Franjas propias en el mundo.
        cmd(2, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -6");
        server(2, () -> {
            int[][] palettes = {{0xF38BAA, 0x169C9C, 0xFED83D}, {0xB02E26, 0xF9FFFE, 0x3C44AA}, {0x80C71F, 0x1D1D21, 0xF9801D}, {0x8932B8, 0xFED83D, 0xF9FFFE}};
            for (int i = 0; i < 4; i++) {
                ItemStack stack = new ItemStack(Voley.BALL_BASIC);
                stack.set(Voley.STRIPES, new BallStripes(palettes[i][0], palettes[i][1], palettes[i][2]));
                Voley.spawnBall(serverPlayer().level(), new Vec3(-0.95 + i * 0.63, -59.1, 2.2), Vec3.ZERO, stack).setNoGravity(true);
            }
            Voley.spawnBall(serverPlayer().level(), new Vec3(0.5, -58.4, 2.2), Vec3.ZERO, Voley.BALL_BEACH).setNoGravity(true);
        });
        shot(20, "32_pelotas_personalizadas");
        // Remate usa el perfil de remate; el resto, el de saque.
        cmd(2, "kill @e[type=!player]");
        server(2, () -> {
            pa = tuned(-2, -59.8, 2, 3, 100, Vec3.ZERO, false);
            pb = tuned(2, -59.8, 2, 3, 100, Vec3.ZERO, false);
        });
        server(3, () -> {
            ServerPlayer p = serverPlayer();
            p.fallDistance = 3;
            p.setOnGround(false);
            pa.hurt(p.damageSources().playerAttack(p), 1);
            p.fallDistance = 0;
            p.setOnGround(true);
            pb.hurt(p.damageSources().playerAttack(p), 1);
        });
        check(1, "remate_y_saque_usan_su_perfil", () -> pa.mode() == 1 && pb.mode() == 0);
        // Guardado y recogida conservan todo.
        check(1, "pelota_conserva_ajustes_al_guardar", () -> {
            CompoundTag tag = new CompoundTag();
            ItemStack stack = new ItemStack(Voley.BALL_BASIC);
            stack.set(Voley.STRIPES, new BallStripes(1, 2, 3));
            stack.set(Voley.TUNE, BallTune.of(new int[]{1, 2, 3, 4, 5, 6}));
            stack.set(Voley.SIZE, 3);
            BallEntity src = Voley.spawnBall(serverPlayer().level(), new Vec3(5, -59, 5), Vec3.ZERO, stack);
            src.saveWithoutId(tag);
            BallEntity copy = new BallEntity(Voley.BALL, serverPlayer().level());
            copy.load(tag);
            ItemStack back = copy.toStack();
            return back.is(Voley.BALL_BASIC) && new BallStripes(1, 2, 3).equals(back.get(Voley.STRIPES))
                    && BallTune.of(new int[]{1, 2, 3, 4, 5, 6}).equals(back.get(Voley.TUNE))
                    && back.getOrDefault(Voley.SIZE, 0) == 3 && Math.abs(copy.getBbWidth() - 0.85f) < 0.01;
        });
        cmd(1, "kill @e[type=!player]");
    }

    private com.voley.VoleyDolphin dolphin;

    private void dolphinScript(Minecraft mc) {
        // Piscina pequeña al otro lado: agua de 5x5 y 3 de fondo, rodeada de piedra.
        cmd(5, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 0",
                "fill -4 -63 8 4 -60 16 minecraft:stone",
                "fill -3 -62 9 3 -60 15 minecraft:water");
        server(3, () -> {
            dolphin = Voley.DOLPHIN.create(serverPlayer().serverLevel());
            dolphin.moveTo(0.5, -61, 12.5, 0, 0);
            serverPlayer().serverLevel().addFreshEntity(dolphin);
        });
        // La pelota llega en arco desde el jugador hacia la piscina.
        server(20, () -> Voley.spawnBall(serverPlayer().level(), new Vec3(0.5, -59, 3), new Vec3(0, 0.55, 0.35), Voley.BALL_CLASSIC));
        for (int i = 0; i < 12; i++) then(10, () -> LOG.info("SHOTS INFO dolphin pos={} water={} hits={} balls={}", dolphin.position(), dolphin.isInWater(), dolphin.hits,
                balls().stream().map(e -> e.position() + " v=" + e.getDeltaMovement()).toList()));
        check(1, "delfin_devuelve_la_pelota", () -> dolphin.hits >= 1);
        shot(1, "40_delfin");
        check(1, "delfin_envia_hacia_el_jugador", () -> {
            List<Entity> list = balls();
            return !list.isEmpty() && (list.get(0).getDeltaMovement().z < 0 || list.get(0).getZ() < 11);
        });
        check(1, "delfin_sigue_en_el_agua", () -> dolphin.isInWater() && dolphin.isAlive());
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Tamaño solo visual ----------
    private void sizeScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -6");
        server(3, () -> {
            for (int level : new int[]{0, 4}) {
                ItemStack stack = new ItemStack(Voley.BALL_CLASSIC);
                if (level > 0) stack.set(Voley.SIZE, level);
                Voley.spawnBall(serverPlayer().level(), new Vec3(level == 0 ? -2.5 : 3.5, -59.4, -4), new Vec3(0, 0.4, -0.3), stack);
            }
        });
        for (int i = 0; i < 3; i++) then(20, () -> LOG.info("SHOTS INFO tamano {}", balls().stream().map(e -> e.position() + "").toList()));
        check(5, "pelota_grande_vuela_igual", () -> {
            List<Entity> list = balls();
            if (list.size() != 2) return false;
            Entity small = list.get(0).getBbWidth() < list.get(1).getBbWidth() ? list.get(0) : list.get(1);
            Entity big = small == list.get(0) ? list.get(1) : list.get(0);
            LOG.info("SHOTS INFO tamano small={} big={}", small.position(), big.position());
            return big.getBbWidth() > 0.9 && Math.abs(small.getY() - big.getY()) < 0.06 && Math.abs(small.getZ() - big.getZ()) < 0.06;
        });
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Delfín fuera del agua ----------
    private com.voley.VoleyDolphin stranded;

    private void strandedScript(Minecraft mc) {
        server(3, () -> {
            stranded = Voley.DOLPHIN.create(serverPlayer().serverLevel());
            stranded.moveTo(0.5, -59, 8.5, 0, 0);   // sobre el borde de piedra
            serverPlayer().serverLevel().addFreshEntity(stranded);
        });
        for (int i = 0; i < 9; i++) then(15, () -> LOG.info("SHOTS INFO varado pos={} water={} ground={} target={} goals={}", stranded.position(), stranded.isInWater(), stranded.onGround(), stranded.returnTarget, stranded.getDeltaMovement()));
        check(5, "delfin_vuelve_al_agua", () -> stranded.isInWater() && stranded.isAlive());
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Silbato ----------
    private com.voley.VoleyDolphin whistled;
    private NetEntity whistleNet;
    private double lastZ = 99;
    private double crossY = Double.NaN;

    private void whistleScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -6",
                "setblock -3 -60 6 minecraft:oak_fence", "setblock 3 -60 6 minecraft:oak_fence");
        server(3, () -> {
            whistleNet = Voley.createNet(serverPlayer().serverLevel(), new BlockPos(-3, -60, 6), new BlockPos(3, -60, 6), DyeColor.WHITE);
            whistled = Voley.DOLPHIN.create(serverPlayer().serverLevel());
            whistled.moveTo(0.5, -61, 12.5, 0, 0);
            serverPlayer().serverLevel().addFreshEntity(whistled);
            ServerPlayer p = serverPlayer();
            ItemStack whistle = new ItemStack(Voley.WHISTLE);
            p.setItemInHand(InteractionHand.MAIN_HAND, whistle);
            Voley.WHISTLE.interactLivingEntity(whistle, p, whistled, InteractionHand.MAIN_HAND);
            BlockPos fence = new BlockPos(3, -60, 6);
            Voley.WHISTLE.useOn(new net.minecraft.world.item.context.UseOnContext(p.level(), p, InteractionHand.MAIN_HAND, whistle,
                    new BlockHitResult(Vec3.atCenterOf(fence), Direction.UP, fence, false)));
        });
        check(2, "silbato_une_delfin_y_red", () -> whistled.netId() != null && whistled.netId().equals(whistleNet.getUUID()));
        server(10, () -> Voley.spawnBall(serverPlayer().level(), new Vec3(0.5, -59, 3), new Vec3(0, 0.55, 0.35), Voley.BALL_CLASSIC));
        server(1, () -> {
            lastZ = 99;
            crossY = Double.NaN;
        });
        for (int i = 0; i < 200; i++) then(1, () -> {
            for (Entity b : balls()) {
                if (whistled.hits > 0 && Double.isNaN(crossY)) {
                    if (lastZ > 6 && b.getZ() <= 6) crossY = b.getY();
                    lastZ = b.getZ();
                }
            }
        });
        check(1, "delfin_pasa_la_red_por_encima", () -> {
            LOG.info("SHOTS INFO silbato hits={} crossY={} netTop={}", whistled.hits, crossY, whistleNet.getY() + NetEntity.HEIGHT);
            return whistled.hits >= 1 && !Double.isNaN(crossY) && crossY > whistleNet.getY() + NetEntity.HEIGHT;
        });
        cmd(1, "kill @e[type=!player]", "setblock -3 -60 6 minecraft:air", "setblock 3 -60 6 minecraft:air");
    }

    // ---------- Patrones ----------
    private static BallEntity patBall(int pattern, int[] rgb, double x, double y, double z, int size) {
        ItemStack stack = new ItemStack(Voley.BALL_BASIC);
        if (rgb != null) stack.set(Voley.STRIPES, new BallStripes(rgb[0], rgb[1], rgb[2]));
        BallPatterns.set(stack, pattern);
        if (size > 0) stack.set(Voley.SIZE, size);
        BallEntity ball = Voley.spawnBall(serverPlayer().level(), new Vec3(x, y, z), Vec3.ZERO, stack);
        ball.setNoGravity(true);
        return ball;
    }

    private void patternScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "clear @a", "tp @a 0.5 -60 0.5 0 0", "setblock 0 -60 3 voley:ball_bench");
        server(3, () -> {
            serverPlayer().getInventory().add(new ItemStack(Voley.BALL_BASIC, 4));
            serverPlayer().openMenu(Voley.benchProvider(serverPlayer().level(), new BlockPos(0, -60, 3)));
        });
        server(5, () -> {
            menu().getSlot(0).set(new ItemStack(Voley.BALL_BASIC, 3));
            menu().getSlot(TuneBenchMenu.PATTERN).set(new ItemStack(Voley.PATTERN_BEACH));
        });
        check(2, "patron_playa_sale_en_resultado", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().getOrDefault(Voley.PATTERN, 0) == BallPatterns.BEACH);
        server(1, () -> {
            menu().getSlot(1).set(new ItemStack(Items.RED_DYE));
            menu().getSlot(2).set(new ItemStack(Items.BLUE_DYE));
        });
        check(2, "patron_playa_con_franjas", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.getOrDefault(Voley.PATTERN, 0) == BallPatterns.BEACH && o.get(Voley.STRIPES).a() == Voley.rgb(DyeColor.RED)
                    && o.get(Voley.STRIPES).b() == Voley.rgb(DyeColor.BLUE);
        });
        shot(8, "50_mesa_patron_playa");
        // Peculiar: un solo tinte.
        server(1, () -> {
            menu().getSlot(TuneBenchMenu.PATTERN).set(new ItemStack(Voley.PATTERN_PECULIAR));
            menu().getSlot(1).set(new ItemStack(Items.YELLOW_DYE));
            menu().getSlot(2).set(ItemStack.EMPTY);
        });
        check(2, "peculiar_amarillo_es_huevo", () -> {
            ItemStack o = menu().getSlot(TuneBenchMenu.OUT).getItem();
            return o.getOrDefault(Voley.PATTERN, 0) == BallPatterns.peculiar(DyeColor.YELLOW) && BallPatterns.dyeName(o.get(Voley.PATTERN)).equals("yellow");
        });
        server(1, () -> menu().getSlot(2).set(new ItemStack(Items.LIME_DYE)));
        check(2, "peculiar_rechaza_dos_tintes", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().isEmpty() && menu().peculiarRejected());
        shot(8, "51_mesa_peculiar_rechazado");
        server(1, () -> {
            menu().getSlot(1).set(new ItemStack(Items.GREEN_DYE));
            menu().getSlot(2).set(ItemStack.EMPTY);
        });
        check(2, "peculiar_verde_es_creeper", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().getOrDefault(Voley.PATTERN, 0) == BallPatterns.peculiar(DyeColor.GREEN));
        server(1, () -> menu().getSlot(1).set(ItemStack.EMPTY));
        check(2, "peculiar_rechaza_cero_tintes", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().isEmpty() && menu().peculiarRejected());
        server(1, () -> menu().getSlot(1).set(new ItemStack(Items.GREEN_DYE)));
        shot(8, "52_mesa_creeper");
        server(1, () -> menu().clicked(TuneBenchMenu.OUT, 0, ClickType.PICKUP, serverPlayer()));
        check(2, "patron_no_se_gasta", () -> !menu().getSlot(TuneBenchMenu.PATTERN).getItem().isEmpty() && menu().getSlot(1).getItem().isEmpty()
                && menu().getCarried().getOrDefault(Voley.PATTERN, 0) == BallPatterns.peculiar(DyeColor.GREEN));
        // Diseño fijo no admite patrón.
        server(1, () -> {
            menu().setCarried(ItemStack.EMPTY);
            menu().getSlot(0).set(new ItemStack(Voley.BALL_BEACH));
            menu().getSlot(TuneBenchMenu.PATTERN).set(new ItemStack(Voley.PATTERN_DOTS));
        });
        check(2, "diseno_fijo_rechaza_patron", () -> menu().getSlot(TuneBenchMenu.OUT).getItem().isEmpty() && menu().dyeRejected());
        server(2, () -> serverPlayer().closeContainer());
        // La pelota con patrón sobrevive a objeto -> entidad -> objeto.
        check(2, "patron_ida_y_vuelta", () -> {
            ItemStack stack = new ItemStack(Voley.BALL_BASIC);
            BallPatterns.set(stack, BallPatterns.peculiar(DyeColor.YELLOW));
            BallEntity b = Voley.spawnBall(serverPlayer().level(), new Vec3(5, -59, 0), Vec3.ZERO, stack);
            CompoundTag tag = new CompoundTag();
            b.save(tag);
            BallEntity copy = new BallEntity(Voley.BALL, serverPlayer().level());
            copy.load(tag);
            ItemStack back = copy.toStack();
            b.discard();
            return copy.pattern() == 14 && back.getOrDefault(Voley.PATTERN, 0) == 14;
        });
        // Escaparate: todos los peculiares y los patrones de franjas.
        cmd(2, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -6");
        server(2, () -> {
            for (int i = 0; i < 16; i++) {
                patBall(BallPatterns.PECULIAR_BASE + i, null, -2.1 + (i % 8) * 0.6, i < 8 ? -59.6 : -58.9, 3, 0);
            }
            int[][] pal = {{0xB02E26, 0xF9FFFE, 0x3C44AA}, {0xFED83D, 0x169C9C, 0xF38BAA}, {0x8932B8, 0xFED83D, 0xF9FFFE}};
            patBall(BallPatterns.BEACH, pal[0], -2.1, -58.2, 3, 0);
            patBall(BallPatterns.BEACH, pal[1], -1.5, -58.2, 3, 0);
            patBall(BallPatterns.DOTS, pal[0], -0.9, -58.2, 3, 0);
            patBall(BallPatterns.DOTS, pal[2], -0.3, -58.2, 3, 0);
            patBall(BallPatterns.SPIRAL, pal[1], 0.3, -58.2, 3, 0);
            patBall(BallPatterns.SPIRAL, pal[2], 0.9, -58.2, 3, 0);
            patBall(0, pal[0], 1.5, -58.2, 3, 0);
            patBall(BallPatterns.BEACH, pal[0], 2.1, -58.2, 3, 0);
        });
        shot(25, "53_patrones");
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -3");
        server(2, () -> {
            patBall(BallPatterns.peculiar(DyeColor.YELLOW), null, -0.6, -59.3, 1.8, 2);
            patBall(BallPatterns.peculiar(DyeColor.GREEN), null, 0.7, -59.3, 1.8, 2);
        });
        shot(25, "54_huevo_y_creeper");
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Racha ardiente ----------
    private BallEntity fireBall;

    private void rachaScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -3");
        server(3, () -> {
            ItemStack stack = new ItemStack(Voley.BALL_CLASSIC);
            stack.enchant(Voley.rachaHolder(serverPlayer().level().registryAccess()), 2);
            fireBall = Voley.spawnBall(serverPlayer().level(), new Vec3(0.5, -58.5, 1.8), Vec3.ZERO, stack);
            fireBall.setNoGravity(true);
        });
        server(3, () -> {
            for (int i = 0; i < 10; i++) fireBall.hitToward(new Vec3(0.5, -60, 1.8));
            fireBall.setDeltaMovement(Vec3.ZERO);
        });
        check(4, "racha_10_arde", () -> fireBall.fire() == 1);
        shot(6, "60_pelota_arde");
        server(1, () -> {
            for (int i = 0; i < 10; i++) fireBall.hitToward(new Vec3(0.5, -60, 1.8));
            fireBall.setDeltaMovement(Vec3.ZERO);
        });
        check(4, "racha_20_fuego_azul", () -> fireBall.fire() == 2);
        shot(40, "61_pelota_fuego_azul");
        check(1, "racha_se_conserva_al_recoger", () -> fireBall.toStack().isEnchanted());
        server(1, () -> {
            BallEntity plain = Voley.spawnBall(serverPlayer().level(), new Vec3(3, -59.2, 2.0), Vec3.ZERO, Voley.BALL_CLASSIC);
            for (int i = 0; i < 25; i++) plain.hitToward(new Vec3(3, -60, 2));
            fireBall.discard();
            fireBall = plain;
        });
        check(4, "sin_encantar_no_arde", () -> fireBall.fire() == 0);
        cmd(1, "kill @e[type=!player]");
    }

    // ---------- Pelotas portal y sculk, aleta del delfín ----------
    private void extraScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -3");
        server(3, () -> {
            ServerLevel level = serverPlayer().serverLevel();
            Voley.spawnBall(level, new Vec3(-0.3, -58.5, 1.8), Vec3.ZERO, Voley.BALL_PORTAL).setNoGravity(true);
            Voley.spawnBall(level, new Vec3(0.7, -58.5, 1.8), Vec3.ZERO, Voley.BALL_SCULK).setNoGravity(true);
        });
        check(2, "pelotas_portal_y_sculk_existen", () -> balls().size() == 2 && balls().stream().allMatch(b -> ((BallEntity) b).design() >= 3));
        check(1, "pelotas_portal_y_sculk_vuelven_a_objeto", () -> balls().stream().map(b -> ((BallEntity) b).toStack().getItem())
                .allMatch(it -> it == Voley.BALL_PORTAL || it == Voley.BALL_SCULK));
        shot(10, "70_portal_y_sculk");
        shot(12, "71_portal_y_sculk_parpadeo");
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 0 -3");
        server(3, () -> {
            com.voley.VoleyDolphin d = Voley.DOLPHIN.create(serverPlayer().serverLevel());
            d.moveTo(0.5, -60, 2.2, 90, 0);
            d.setNoAi(true);
            serverPlayer().serverLevel().addFreshEntity(d);
        });
        cmd(1, "tp @a 0.5 -59.5 -0.5 0 12");
        shot(25, "72_delfin_aleta");
        // Primeros planos de la cinta de la aleta derecha.
        cmd(1, "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(40);
        });
        camera(mc, 0.5, -59.2, 0.3, 0.5, -59.75, 2.2);
        shot(15, "72b_delfin_cinta");
        camera(mc, -1.2, -58.7, 0.8, 0.5, -59.75, 2.2);
        shot(10, "72c_delfin_cinta");
        then(2, () -> {
            mc.options.hideGui = false;
            mc.options.fov().set(70);
        });
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    // ---------- Marcador ----------
    private static final BlockPos SCORE = new BlockPos(0, -60, 1);

    private static void scoreClick(int side, boolean shift) {
        ServerPlayer p = serverPlayer();
        p.setShiftKeyDown(shift);
        // Marcador de dos bloques mirando al norte: izquierda del jugador = +x (bloque 0), derecha = bloque -1.
        BlockPos clicked = side == 2 ? SCORE.west() : SCORE;
        double x = side == 1 ? 0.9 : side == 2 ? -0.9 : 0.02;
        BlockHitResult hit = new BlockHitResult(new Vec3(x, SCORE.getY() + 0.5, SCORE.getZ() + 5 / 16.0), Direction.NORTH, clicked, false);
        p.level().getBlockState(clicked).useWithoutItem(p.level(), p, hit);
        p.setShiftKeyDown(false);
    }

    /** Los bloques con datos solo se leen desde el hilo del servidor: se copian aquí para las comprobaciones. */
    private static final int[] SNAP = new int[5];

    private static void snap() {
        ScoreboardBlockEntity be = score();
        SNAP[4] = be == null ? 0 : 1;
        if (be == null) return;
        SNAP[0] = be.left;
        SNAP[1] = be.right;
        SNAP[2] = be.winner;
        SNAP[3] = be.celebrating();
    }

    private static ScoreboardBlockEntity score() {
        return (ScoreboardBlockEntity) serverPlayer().level().getBlockEntity(SCORE);
    }

    private void scoreScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "tp @a 0 -60 -0.5 0 20", "setblock 0 -60 1 voley:scoreboard[facing=north,part=left]",
                "setblock -1 -60 1 voley:scoreboard[facing=north,part=right]");
        server(1, Shots::snap);
        check(12, "marcador_existe", () -> SNAP[4] == 1);
        server(1, () -> {
            scoreClick(1, false);
            scoreClick(1, false);
            scoreClick(2, false);
        });
        server(1, Shots::snap);
        check(6, "marcador_suma_izquierda_y_derecha", () -> SNAP[0] == 2 && SNAP[1] == 1);
        server(1, () -> scoreClick(1, true));
        server(1, Shots::snap);
        check(6, "marcador_shift_resta", () -> SNAP[0] == 1);
        server(1, () -> {
            score().set(ScoreboardBlockEntity.TARGET, 3);
            scoreClick(1, false);
            scoreClick(1, false);
        });
        server(1, Shots::snap);
        check(6, "marcador_anuncia_ganador", () -> SNAP[2] == 1 && SNAP[3] > 0);
        server(1, () -> scoreClick(1, false));
        server(1, Shots::snap);
        check(6, "marcador_bloquea_tras_ganar", () -> SNAP[0] == 3);
        server(1, () -> {
            score().left = 0;
            score().right = 0;
            score().set(ScoreboardBlockEntity.WIN_BY_TWO, 1);
            score().add(2, 2);
            score().add(1, 3);
        });
        server(1, Shots::snap);
        check(6, "marcador_ganar_por_2_no_gana_con_1", () -> SNAP[2] == 0);
        server(1, () -> score().add(1, 1));
        server(1, Shots::snap);
        check(6, "marcador_ganar_por_2_gana_con_2", () -> SNAP[2] == 1);
        server(1, () -> {
            score().set(ScoreboardBlockEntity.WIN_BY_TWO, 0);
            score().reset();
            score().set(ScoreboardBlockEntity.TARGET, 25);
            score().add(1, 12);
            score().add(2, 9);
        });
        shot(60, "80_marcador");
        server(1, () -> scoreClick(0, true));
        check(12, "marcador_shift_centro_abre_ajustes", () -> serverPlayer().containerMenu instanceof ScoreboardMenu);
        shot(6, "82_marcador_ajustes");
        server(1, () -> serverPlayer().containerMenu.clickMenuButton(serverPlayer(), ScoreboardMenu.RESET));
        server(1, Shots::snap);
        check(6, "marcador_ajustes_reinician", () -> SNAP[0] == 0 && SNAP[1] == 0);
        server(1, () -> {
            serverPlayer().closeContainer();
            score().add(1, 24);
            score().add(2, 20);
            score().add(1, 1);
        });
        shot(14, "81_marcador_confeti");
        cmd(1, "kill @e[type=!player]", "setblock 0 -60 1 minecraft:air");
        check(12, "marcador_rompe_las_dos_mitades", () -> serverPlayer().level().getBlockState(SCORE.west()).isAir());
    }

    // ---------- Pegaso ----------
    private static Pegasus PEG;
    private static Pegasus PEG2;
    private static net.minecraft.world.entity.animal.horse.Horse HORSE;
    private static boolean OK_A;
    private static boolean OK_B;
    private static boolean OK_C;
    private static int NUM;
    private static double Y0;
    private static double NUM2;
    private static final java.util.List<Pegasus> ROW = new java.util.ArrayList<>();

    private static void setFlightLeft(int ticks) {
        try {
            java.lang.reflect.Field field = Pegasus.class.getDeclaredField("flightLeft");
            field.setAccessible(true);
            field.setInt(PEG, ticks);
        } catch (ReflectiveOperationException e) {
            LOG.error("SHOTS FAIL estamina de prueba", e);
        }
    }

    /** Puntos de las alas (en las cuatro formas, con la postura actual) que caen dentro del tronco del caballo. */
    private static int wingsInsideBody(Minecraft mc, Pegasus pegasus) {
        float[] box = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
        mc.getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.HORSE).getChild("body")
                .visit(new com.mojang.blaze3d.vertex.PoseStack(), (pose, path, index, cube) -> {
                    if (!path.isEmpty()) return;
                    for (int c = 0; c < 8; c++) {
                        org.joml.Vector3f v = pose.pose().transformPosition(new org.joml.Vector3f(
                                ((c & 1) == 0 ? cube.minX : cube.maxX) / 16f,
                                ((c & 2) == 0 ? cube.minY : cube.maxY) / 16f,
                                ((c & 4) == 0 ? cube.minZ : cube.maxZ) / 16f));
                        for (int a = 0; a < 3; a++) {
                            box[a] = Math.min(box[a], v.get(a));
                            box[a + 3] = Math.max(box[a + 3], v.get(a));
                        }
                    }
                });
        LOG.info("SHOTS INFO tronco (px) x {} {} y {} {} z {} {}", box[0] * 16, box[3] * 16, box[1] * 16, box[4] * 16, box[2] * 16, box[5] * 16);
        int total = 0;
        for (int type = 0; type < com.voley.WingStyle.ALL.length; type++) {
            var model = new com.voley.PegasusWingsModel(mc.getEntityModels().bakeLayer(com.voley.PegasusRenderer.WINGS_LAYERS[type]),
                    com.voley.WingStyle.ALL[type]);
            int[] hits = {0};
            for (int edad = 0; edad <= 140; edad += 3) {
            model.setupAnim(pegasus, 0, 0, pegasus.tickCount + edad, 0, 0);
            var stack = new com.mojang.blaze3d.vertex.PoseStack();
            float k = net.minecraft.util.Mth.lerp(pegasus.wingSpread(), 0.8f, 1.3f);
            stack.translate(0f, 5f / 16f, -6f / 16f);
            stack.scale(k, k, k);
            stack.translate(0f, -5f / 16f, 6f / 16f);
            model.root().visit(stack, (pose, path, index, cube) -> {
                for (float x = cube.minX; x <= cube.maxX; x += 0.5f) {
                    for (float y = cube.minY; y <= cube.maxY; y += 0.5f) {
                        for (float z = cube.minZ; z <= cube.maxZ; z += 0.5f) {
                            org.joml.Vector3f v = pose.pose().transformPosition(new org.joml.Vector3f(x / 16f, y / 16f, z / 16f));
                            if (v.x > box[0] + 0.005f && v.x < box[3] - 0.005f && v.y > box[1] + 0.005f && v.y < box[4] - 0.005f
                                    && v.z > box[2] + 0.005f && v.z < box[5] - 0.005f) hits[0]++;
                        }
                    }
                }
            });
            }
            LOG.info("SHOTS INFO ala {} puntos dentro del tronco: {}", type, hits[0]);
            total += hits[0];
        }
        return total;
    }

    private static Pegasus clientPeg() {
        return (Pegasus) Minecraft.getInstance().level.getEntity(PEG.getId());
    }

    private static Pegasus spawnPegasus(double x, double y, double z, float yaw, int coat, int mane, int wings, int markings) {
        ServerPlayer p = serverPlayer();
        Pegasus pegasus = Voley.PEGASUS.create(p.serverLevel());
        pegasus.moveTo(x, y, z, yaw, 0);
        pegasus.setColor(PegasusGenes.COAT, coat);
        pegasus.setColor(PegasusGenes.MANE, mane);
        pegasus.setColor(PegasusGenes.WINGS, wings);
        pegasus.setColor(PegasusGenes.MARKINGS, markings);
        pegasus.setPersistenceRequired();
        p.serverLevel().addFreshEntity(pegasus);
        return pegasus;
    }

    /** Teclas falsas para controlar al jinete desde la prueba. */
    private static final class TestInput extends net.minecraft.client.player.Input {
        static volatile boolean jump;
        static volatile float fwd;
        static volatile boolean sneak;

        @Override
        public void tick(boolean sneaking, float sneakSpeed) {
            jumping = jump;
            forwardImpulse = fwd;
            leftImpulse = 0;
            up = fwd > 0;
            down = false;
            left = false;
            right = false;
            shiftKeyDown = sneak;
        }
    }

    private void pegasusScript(Minecraft mc) {
        cmd(5, "kill @e[type=!player]", "gamemode survival @a", "tp @a 0.5 -60 -0.5 180 0",
                "fill -14 -63 -30 14 -61 -4 minecraft:grass_block", "fill -14 -60 -30 14 -50 -4 minecraft:air");
        // Genes al azar: todo dentro de rango.
        server(2, () -> {
            OK_A = true;
            OK_B = true;
            for (int i = 0; i < 60; i++) {
                Pegasus p = Voley.PEGASUS.create(serverPlayer().serverLevel());
                p.finalizeSpawn(serverPlayer().serverLevel(), serverPlayer().serverLevel().getCurrentDifficultyAt(serverPlayer().blockPosition()),
                        net.minecraft.world.entity.MobSpawnType.NATURAL, null);
                for (int k = 0; k < 4; k++) {
                    OK_A &= p.stat(k) >= 0 && p.stat(k) <= 15 && p.color(k) >= 0 && p.color(k) < 20;
                }
                OK_A &= p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > 0.1;
                OK_B &= p.wingType() == 0;
            }
            Pegasus q = Voley.PEGASUS.create(serverPlayer().serverLevel());
            q.setColor(PegasusGenes.MARKINGS, 7);
            OK_A &= q.color(PegasusGenes.MARKINGS) == 2 && q.getMarkings() == net.minecraft.world.entity.animal.horse.Markings.WHITE_FIELD;
        });
        check(2, "pegaso_genes_en_rango", () -> OK_A);
        check(1, "formas_de_ala_especiales_no_salen_al_azar", () -> OK_B);
        // Fila de pegasos con distintas mezclas de color.
        int[][] looks = {{0, 0, 0, 1}, {6, 5, 0, 2}, {5, 12, 11, 4}, {8, 15, 15, 0}, {3, 18, 12, 3}, {10, 19, 13, 1}, {4, 16, 17, 2}};
        server(2, () -> {
            for (int i = 0; i < looks.length; i++) {
                Pegasus p = spawnPegasus(-9 + i * 3, -60, -10, 0, looks[i][0], looks[i][1], looks[i][2], looks[i][3]);
                p.setNoAi(true);
                if (i == 3) p.forceFlight(true);
            }
        });
        cmd(1, "tp @a 0.5 -58 -2 180 12");
        then(1, () -> look(mc, 180, 12));
        shot(30, "90_pegasos_colores");
        cmd(1, "tp @a -3 -59 -6 150 8");
        then(1, () -> look(mc, 150, 8));
        shot(15, "91_pegasos_de_cerca");
        cmd(1, "tp @a -4.5 -59 -6.5 180 12");
        then(1, () -> look(mc, 180, 12));
        shot(12, "96_pegasos_ojos");
        cmd(1, "tp @a -12.5 -59.2 -10 -90 8");
        then(1, () -> look(mc, -90, 8));
        shot(12, "98_alas_plegadas_costado");
        cmd(1, "tp @a -1 -54 -13.5 0 55");
        then(1, () -> look(mc, 0, 55));
        shot(12, "97_pegasos_alas_plegadas");
        // Formas de ala (solo con el editor): cuatro pegasos con alas abiertas, vistos por detrás y de frente, y luego plegadas.
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -58 -17.5 0 18");
        server(2, () -> {
            int[] wingColors = {11, 13, 10, 12};
            ROW.clear();
            for (int i = 0; i < 4; i++) {
                Pegasus p = spawnPegasus(-7.5 + i * 5, -60, -10, 0, 0, i == 0 ? 0 : 1, wingColors[i], 0);
                p.setWingType(i);
                p.setNoAi(true);
                p.forceFlight(true);
                ROW.add(p);
            }
        });
        then(1, () -> look(mc, 0, 18));
        shot(30, "100_alas_formas_detras");
        cmd(1, "tp @a 0.5 -58 -2.5 180 18");
        then(1, () -> look(mc, 180, 18));
        shot(12, "100b_alas_formas_frente");
        server(1, () -> ROW.forEach(p -> p.forceFlight(false)));
        cmd(1, "tp @a 0.5 -58 -17.5 0 18");
        then(1, () -> look(mc, 0, 18));
        shot(40, "101_alas_formas_plegadas");
        // Reposo: las alas asoman un poco. Golpe: el caballo se encabrita y las alas siguen al cuerpo.
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -58 -2 180 12");
        server(2, () -> PEG = spawnPegasus(0.5, -60, -6, 0, 0, 1, 11, 0));
        then(1, () -> look(mc, 180, 12));
        check(30, "alas_en_reposo_asoman_un_poco", () -> clientPeg().wingSpread() > 0.4f && clientPeg().wingSpread() < 0.6f);
        check(1, "alas_en_reposo_no_atraviesan_el_cuerpo", () -> wingsInsideBody(mc, clientPeg()) == 0);
        shot(1, "104_alas_en_reposo");
        server(1, () -> {
            OK_A = false;
            try {
                for (java.lang.reflect.Method m : net.minecraft.world.entity.animal.horse.AbstractHorse.class.getDeclaredMethods()) {
                    if (m.getName().equals("standIfPossible") && m.getParameterCount() == 0) {
                        m.setAccessible(true);
                        m.invoke(PEG);
                        OK_A = true;
                    }
                }
                if (!OK_A) {
                    for (java.lang.reflect.Method m : net.minecraft.world.entity.animal.horse.AbstractHorse.class.getDeclaredMethods()) {
                        if (m.getName().equals("setStanding") && m.getParameterCount() == 1) {
                            m.setAccessible(true);
                            m.invoke(PEG, true);
                            OK_A = true;
                        }
                    }
                }
            } catch (Exception e) {
                LOG.warn("encabritar: " + e);
            }
        });
        check(1, "se_pudo_encabritar", () -> OK_A);
        check(3, "pegaso_se_encabrita", () -> clientPeg().getStandAnim(1f) > 0.3f);
        shot(1, "104b_pegaso_encabritado");
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 180 0");
        server(2, () -> {
            PEG = spawnPegasus(0.5, -60, -5, 90, 90, 1, 11, 0);
            PEG.setTamed(true);
            PEG.equipSaddle(new ItemStack(Items.SADDLE), null);
            var jinete = net.minecraft.world.entity.EntityType.HUSK.create(PEG.level());
            jinete.setNoAi(true);
            jinete.moveTo(0.5, -60, -5, 90, 0);
            PEG.level().addFreshEntity(jinete);
            jinete.startRiding(PEG, true);
        });
        cmd(10, "tp @a 5.5 -60 -4.5 90 12");
        then(1, () -> look(mc, 90, 12));
        shot(20, "105b_jinete_en_reposo_costado");
        // Montado en el suelo y, después, bajarse en el aire: el pegaso planea despacio hasta el suelo aleteando.
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 180 0");
        server(2, () -> {
            PEG = spawnPegasus(0.5, -60, -7, 0, 0, 1, 11, 0);
            PEG.setTamed(true);
            PEG.equipSaddle(new ItemStack(Items.SADDLE), null);
            serverPlayer().startRiding(PEG, true);
        });
        then(10, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        shot(10, "105_montado_en_reposo");
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        server(1, () -> {
            OK_A = PEG.startFlight();
            serverPlayer().stopRiding();
            PEG.moveTo(0.5, -50, -7);
        });
        check(1, "despega_para_la_prueba_de_bajarse", () -> OK_A);
        cmd(1, "tp @a 0.5 -60 1.5 180 -40");
        then(1, () -> look(mc, 180, -40));
        check(20, "sin_jinete_sigue_aleteando_y_baja_despacio", () -> PEG.isFlying() && PEG.getY() < -50.5 && PEG.getY() > -55
                && clientPeg().wingSpread() > 0.9f);
        shot(1, "106_bajando_sin_jinete");
        check(100, "sin_jinete_aterriza_sin_hacerse_dano", () -> !PEG.isFlying() && PEG.onGround() && PEG.getHealth() >= PEG.getMaxHealth());
        // Doma con zanahoria dorada, silla y armadura.
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 180 0");
        server(2, () -> {
            PEG = spawnPegasus(0.5, -60, -4, 0, 2, 3, 0, 4);
            PEG.setNoAi(true);
            serverPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_CARROT, 3));
            OK_A = !PEG.isTamed();
            PEG.mobInteract(serverPlayer(), net.minecraft.world.InteractionHand.MAIN_HAND);
            OK_B = PEG.isTamed();
        });
        check(4, "pegaso_se_doma_con_zanahoria_dorada", () -> OK_A && OK_B);
        server(1, () -> {
            PEG.equipSaddle(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE), net.minecraft.sounds.SoundSource.NEUTRAL);
            PEG.setItemSlot(net.minecraft.world.entity.EquipmentSlot.BODY, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HORSE_ARMOR));
            OK_C = PEG.isSaddled() && PEG.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY).is(net.minecraft.world.item.Items.DIAMOND_HORSE_ARMOR);
        });
        check(4, "pegaso_admite_silla_y_armadura", () -> OK_C);
        cmd(1, "tp @a -2.5 -59 -1 215 5");
        then(1, () -> look(mc, 215, 5));
        then(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(true));
        shot(20, "92_pegaso_ensillado_y_armado");
        // Analizador de ADN.
        server(1, () -> {
            serverPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(Voley.DNA_SCANNER));
            OK_A = Voley.DNA_SCANNER.interactLivingEntity(serverPlayer().getMainHandItem(), serverPlayer(), PEG, net.minecraft.world.InteractionHand.MAIN_HAND)
                    == net.minecraft.world.InteractionResult.SUCCESS;
        });
        check(4, "analizador_de_adn_lee_al_pegaso", () -> OK_A);
        check(10, "analizador_abre_su_propia_pantalla", () -> serverPlayer().containerMenu instanceof PegasusDnaMenu
                && Minecraft.getInstance().screen instanceof com.voley.PegasusDnaScreen);
        then(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(true));
        shot(14, "99_adn_pantalla");
        server(1, () -> serverPlayer().closeContainer());
        // Editor de genes: no funciona en supervivencia; en creativo cambia colores y estadísticas.
        server(1, () -> {
            serverPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(Voley.GENE_EDITOR));
            Voley.GENE_EDITOR.interactLivingEntity(serverPlayer().getMainHandItem(), serverPlayer(), PEG, net.minecraft.world.InteractionHand.MAIN_HAND);
            OK_A = !(serverPlayer().containerMenu instanceof PegasusEditorMenu);
        });
        check(4, "editor_de_genes_rechaza_supervivencia", () -> OK_A);
        cmd(1, "gamemode creative @a");
        server(8, () -> {
            serverPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(Voley.GENE_EDITOR));
            Voley.GENE_EDITOR.interactLivingEntity(serverPlayer().getMainHandItem(), serverPlayer(), PEG, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        check(10, "editor_de_genes_abre_menu", () -> serverPlayer().containerMenu instanceof PegasusEditorMenu);
        server(1, () -> {
            NUM = PEG.color(PegasusGenes.WINGS);
            serverPlayer().containerMenu.clickMenuButton(serverPlayer(), PegasusEditorMenu.colorButton(PegasusGenes.WINGS, true));
            serverPlayer().containerMenu.clickMenuButton(serverPlayer(), PegasusEditorMenu.colorButton(PegasusGenes.COAT, true));
            for (int i = 0; i < 20; i++) serverPlayer().containerMenu.clickMenuButton(serverPlayer(), PegasusEditorMenu.statButton(PegasusGenes.FLIGHT, true));
            for (int i = 0; i < 20; i++) serverPlayer().containerMenu.clickMenuButton(serverPlayer(), PegasusEditorMenu.statButton(PegasusGenes.JUMP, false));
            serverPlayer().containerMenu.clickMenuButton(serverPlayer(), PegasusEditorMenu.statButton(PegasusGenes.SPEED, true));
            OK_A = PEG.color(PegasusGenes.WINGS) == NUM + 1 && PEG.color(PegasusGenes.COAT) == 3
                    && PEG.stat(PegasusGenes.FLIGHT) == 15 && PEG.stat(PegasusGenes.JUMP) == 0;
        });
        check(4, "editor_de_genes_cambia_colores_y_estadisticas", () -> OK_A);
        server(1, () -> {
            var m = (PegasusEditorMenu) serverPlayer().containerMenu;
            var p = serverPlayer();
            m.clickMenuButton(p, PegasusEditorMenu.selectButton(PegasusGenes.MANE));
            m.clickMenuButton(p, PegasusEditorMenu.valueButton(14));
            OK_A = m.selectedPart() == PegasusGenes.MANE && PEG.color(PegasusGenes.MANE) == 14;
            m.clickMenuButton(p, PegasusEditorMenu.selectButton(PegasusGenes.MARKINGS));
            OK_B = !m.clickMenuButton(p, PegasusEditorMenu.valueButton(9)) && PEG.color(PegasusGenes.MARKINGS) == 4;
            m.clickMenuButton(p, PegasusEditorMenu.valueButton(3));
            OK_B &= PEG.color(PegasusGenes.MARKINGS) == 3;
            m.clickMenuButton(p, PegasusEditorMenu.statSet(PegasusGenes.SPEED, 12));
            m.clickMenuButton(p, PegasusEditorMenu.statSet(PegasusGenes.STAMINA, 0));
            OK_C = PEG.stat(PegasusGenes.SPEED) == 12 && PEG.stat(PegasusGenes.STAMINA) == 0;
            m.clickMenuButton(p, PegasusEditorMenu.MAX);
            OK_C &= PEG.stat(PegasusGenes.SPEED) == 15 && PEG.stat(PegasusGenes.STAMINA) == 15 && PEG.stat(PegasusGenes.JUMP) == 15;
        });
        check(4, "editor_selecciona_parte_y_fija_color", () -> OK_A);
        check(1, "editor_marcas_validas_y_rechaza_fuera_de_rango", () -> OK_B);
        check(1, "editor_fija_estadistica_directa_y_maximo", () -> OK_C);
        server(1, () -> {
            var m = (PegasusEditorMenu) serverPlayer().containerMenu;
            OK_A = m.clickMenuButton(serverPlayer(), PegasusEditorMenu.RANDOM)
                    && PEG.color(PegasusGenes.COAT) < PegasusGenes.range(PegasusGenes.COAT);
            // Deja el pegaso con un aspecto reconocible para la captura.
            for (int i = 0; i < 4; i++) PEG.setStat(i, new int[]{14, 6, 11, 9}[i]);
            PEG.setColor(PegasusGenes.COAT, 11);
            PEG.setColor(PegasusGenes.MANE, 13);
            PEG.setColor(PegasusGenes.WINGS, 10);
            PEG.setColor(PegasusGenes.MARKINGS, 3);
            m.clickMenuButton(serverPlayer(), PegasusEditorMenu.selectButton(PegasusGenes.COAT));
        });
        check(2, "editor_aleatorio_funciona", () -> OK_A);
        server(1, () -> {
            var m = (PegasusEditorMenu) serverPlayer().containerMenu;
            var p = serverPlayer();
            OK_A = PEG.wingType() == 0;
            m.clickMenuButton(p, PegasusEditorMenu.selectButton(PegasusEditorMenu.SHAPE));
            OK_A &= m.selectedPart() == PegasusEditorMenu.SHAPE;
            OK_A &= m.clickMenuButton(p, PegasusEditorMenu.valueButton(2)) && PEG.wingType() == 2;
            OK_B = !m.clickMenuButton(p, PegasusEditorMenu.valueButton(9)) && PEG.wingType() == 2;
            // La forma se guarda y se recupera, y el aleatorio no la toca.
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            PEG.addAdditionalSaveData(tag);
            Pegasus copy = Voley.PEGASUS.create(p.serverLevel());
            copy.readAdditionalSaveData(tag);
            OK_B &= copy.wingType() == 2;
            m.clickMenuButton(p, PegasusEditorMenu.RANDOM);
            OK_B &= PEG.wingType() == 2;
            m.clickMenuButton(p, PegasusEditorMenu.selectButton(PegasusEditorMenu.SHAPE));
            m.clickMenuButton(p, PegasusEditorMenu.valueButton(1));
            OK_C = PEG.wingType() == 1;
            // Deja el aspecto de la captura.
            for (int i = 0; i < 4; i++) PEG.setStat(i, new int[]{14, 6, 11, 9}[i]);
            PEG.setColor(PegasusGenes.COAT, 11);
            PEG.setColor(PegasusGenes.MANE, 13);
            PEG.setColor(PegasusGenes.WINGS, 10);
            PEG.setColor(PegasusGenes.MARKINGS, 3);
        });
        check(2, "editor_cambia_la_forma_de_las_alas", () -> OK_A);
        check(1, "forma_de_alas_se_guarda_rechaza_fuera_de_rango_y_aleatorio_no_la_toca", () -> OK_B);
        check(1, "editor_forma_alas_murcielago", () -> OK_C);
        check(8, "editor_pantalla_abierta_en_cliente", () -> Minecraft.getInstance().screen instanceof com.voley.PegasusEditorScreen);
        then(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(true));
        shot(14, "93_editor_de_genes");
        server(1, () -> ((PegasusEditorMenu) serverPlayer().containerMenu).clickMenuButton(serverPlayer(), PegasusEditorMenu.selectButton(PegasusGenes.MARKINGS)));
        shot(12, "93b_editor_marcas");
        server(1, () -> serverPlayer().closeContainer());
        cmd(1, "gamemode survival @a");
        // Cría: hereda de los padres y solo con pegasos.
        cmd(1, "kill @e[type=!player]");
        server(2, () -> {
            PEG = spawnPegasus(-3, -60, -8, 0, 0, 0, 0, 0);
            PEG2 = spawnPegasus(3, -60, -8, 0, 1, 1, 1, 1);
            for (int i = 0; i < 4; i++) {
                PEG.setStat(i, 15);
                PEG2.setStat(i, 15);
            }
            PEG.setTamed(true);
            PEG2.setTamed(true);
            PEG.setHealth(PEG.getMaxHealth());
            PEG2.setHealth(PEG2.getMaxHealth());
            PEG.setInLove(null);
            PEG2.setInLove(null);
            OK_A = PEG.canMate(PEG2);
            net.minecraft.world.entity.animal.horse.Horse horse = net.minecraft.world.entity.EntityType.HORSE.create(serverPlayer().serverLevel());
            horse.setTamed(true);
            horse.setInLove(null);
            OK_B = !PEG.canMate(horse);
            net.minecraft.world.entity.AgeableMob baby = PEG.getBreedOffspring(serverPlayer().serverLevel(), PEG2);
            OK_C = baby instanceof Pegasus b;
            if (baby instanceof Pegasus b) {
                for (int i = 0; i < 4; i++) OK_C &= b.stat(i) >= 10 && b.stat(i) <= 15;
            }
        });
        check(4, "pegasos_se_cruzan_entre_si", () -> OK_A);
        check(1, "pegaso_no_se_cruza_con_caballo", () -> OK_B);
        check(1, "cria_es_pegaso_y_hereda_estadisticas", () -> OK_C);
        // Un caballo salvaje se cambia por un pegaso (con probabilidad 1) una sola vez.
        cmd(1, "kill @e[type=!player]");
        server(2, () -> {
            net.minecraft.world.entity.animal.horse.Horse horse = net.minecraft.world.entity.EntityType.HORSE.create(serverPlayer().serverLevel());
            horse.moveTo(0.5, -60, -6, 0, 0);
            serverPlayer().serverLevel().addFreshEntity(horse);
            horse.removeTag("voley_checked");
            OK_A = Voley.maybeReplaceHorse(horse, 1.0);
            OK_B = !Voley.maybeReplaceHorse(horse, 1.0);
        });
        check(10, "caballo_se_sustituye_por_pegaso", () -> {
            if (!OK_A || !OK_B) return false;
            ServerPlayer p = serverPlayer();
            List<Entity> all = p.level().getEntities(p, new AABB(p.blockPosition()).inflate(20), e -> true);
            return all.stream().anyMatch(e -> e instanceof Pegasus) && all.stream().noneMatch(e -> e.getType() == net.minecraft.world.entity.EntityType.HORSE);
        });
        // Física del vuelo: mirando hacia arriba se asciende; sin teclas se frena.
        server(1, () -> {
            net.minecraft.world.phys.Vec3 v = net.minecraft.world.phys.Vec3.ZERO;
            net.minecraft.world.phys.Vec3 up = new net.minecraft.world.phys.Vec3(0, 0.7, 0.7).normalize();
            for (int i = 0; i < 40; i++) v = Pegasus.flightVelocity(v, up, 1, 0, 0.5, 20 + i);
            OK_A = v.y > 0.1 && v.z > 0.1;
            net.minecraft.world.phys.Vec3 w = v;
            for (int i = 0; i < 80; i++) w = Pegasus.flightVelocity(w, up, 0, 0, 0.5, 100 + i);
            OK_B = w.length() < 0.05;
        });
        check(2, "vuelo_asciende_mirando_arriba", () -> OK_A);
        check(1, "vuelo_se_frena_sin_teclas", () -> OK_B);
        // Montar y volar de verdad, con los controles del jugador (la barra de salto la carga el cliente).
        cmd(1, "kill @e[type=!player]", "tp @a 0.5 -60 -0.5 180 0");
        server(2, () -> {
            PEG = spawnPegasus(0.5, -60, -4, 180, 8, 15, 15, 15);
            PEG.setTamed(true);
            PEG.setOwnerUUID(serverPlayer().getUUID());
            PEG.equipSaddle(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE), net.minecraft.sounds.SoundSource.NEUTRAL);
            PEG.setStat(PegasusGenes.FLIGHT, 8);
            PEG.setStat(PegasusGenes.STAMINA, 15);
            serverPlayer().startRiding(PEG, true);
        });
        then(1, () -> mc.player.input = new TestInput());
        then(10, () -> {
            OK_A = serverPlayer().getVehicle() == PEG;
            Y0 = PEG.getY();
        });
        check(1, "jinete_monta_el_pegaso", () -> OK_A);
        // El jinete se sienta a la misma altura que sobre un caballo normal (no hundido).
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        then(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(true));
        shot(4, "95_jinete_sentado");
        server(1, () -> {
            NUM2 = serverPlayer().getY() - PEG.getY();
            serverPlayer().stopRiding();
            net.minecraft.world.entity.animal.horse.Horse h = net.minecraft.world.entity.EntityType.HORSE.create(serverPlayer().serverLevel());
            h.moveTo(PEG.getX(), PEG.getY(), PEG.getZ(), 180, 0);
            h.setTamed(true);
            h.equipSaddle(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SADDLE), net.minecraft.sounds.SoundSource.NEUTRAL);
            serverPlayer().serverLevel().addFreshEntity(h);
            serverPlayer().startRiding(h, true);
            HORSE = h;
        });
        server(8, () -> {
            double dyHorse = serverPlayer().getY() - HORSE.getY();
            LOG.info("SHOTS INFO sentado pegaso={} caballo={}", NUM2, dyHorse);
            OK_A = Math.abs(NUM2 - dyHorse) < 0.06;
            serverPlayer().stopRiding();
            HORSE.discard();
            serverPlayer().startRiding(PEG, true);
        });
        check(1, "jinete_igual_de_alto_que_en_caballo", () -> OK_A);
        then(6, () -> OK_A = serverPlayer().getVehicle() == PEG);
        check(1, "jinete_vuelve_al_pegaso", () -> OK_A);
        // Media barra: salto normal, no despega.
        then(1, () -> TestInput.jump = true);
        then(5, () -> TestInput.jump = false);
        then(12, () -> OK_A = !PEG.isFlying());
        check(1, "media_barra_de_salto_no_despega", () -> OK_A);
        then(40, () -> OK_A = PEG.onGround());
        check(1, "pegaso_vuelve_al_suelo_tras_el_salto", () -> OK_A);
        // Barra llena: despega.
        then(1, () -> TestInput.jump = true);
        then(10, () -> TestInput.jump = false);
        then(10, () -> OK_B = PEG.isFlying());
        check(1, "barra_llena_despega", () -> OK_B);
        then(30, () -> OK_C = PEG.getY() > Y0 + 1.0);
        check(1, "pegaso_asciende_en_vuelo", () -> OK_C);
        then(1, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        then(1, () -> Minecraft.getInstance().gui.getChat().clearMessages(true));
        shot(3, "94_vuelo");
        // En vuelo las patas no andan, aunque avance.
        then(1, () -> TestInput.fwd = 1);
        then(25, () -> OK_A = clientPeg().walkAnimation.speed() < 0.05f && clientPeg().getDeltaMovement().horizontalDistance() > 0.1);
        check(1, "en_vuelo_las_patas_no_andan", () -> OK_A);
        then(1, () -> TestInput.fwd = 0);
        // El giro es gradual: la cámara gira 90 grados de golpe y el pegaso la sigue con retardo.
        then(1, () -> {
            NUM2 = clientPeg().getYRot();
            mc.player.setYRot(mc.player.getYRot() + 90);
        });
        then(3, () -> {
            float moved = Math.abs(net.minecraft.util.Mth.wrapDegrees(clientPeg().getYRot() - (float) NUM2));
            LOG.info("giro tras unos tics: {}", moved);
            OK_B = moved > 3 && moved < 80;
        });
        shot(1, "104c_vuelo_giro");
        check(1, "giro_del_vuelo_es_gradual", () -> OK_B);
        then(20, () -> OK_C = Math.abs(net.minecraft.util.Mth.wrapDegrees(clientPeg().getYRot() - mc.player.getYRot())) < 3);
        check(1, "giro_alcanza_la_mirada", () -> OK_C);
        // Mantener salto en vuelo carga una carrera y gasta estamina.
        then(1, () -> {
            NUM = PEG.flightLeft();
            TestInput.jump = true;
        });
        then(9, () -> TestInput.jump = false);
        then(6, () -> {
            OK_A = PEG.sprintLeft() > 0;
            OK_B = PEG.flightLeft() < NUM - 25;
        });
        check(1, "salto_en_vuelo_carga_carrera", () -> OK_A);
        check(1, "carrera_gasta_estamina", () -> OK_B);
        check(1, "estamina_se_sincroniza_al_cliente", () -> Minecraft.getInstance().player.getVehicle() instanceof com.voley.Pegasus cp
                && cp.isFlying() && cp.staminaNow() < cp.maxFlight() && cp.sprintLeft() > 0);
        check(1, "el_aceleron_se_nota", () -> clientPeg().boost(1f) > 0.5f && clientPeg().getDeltaMovement().length()
                > PegasusGenes.flightSpeed(clientPeg().stat(PegasusGenes.FLIGHT)) * 2.0);
        shot(1, "99b_hud_estamina_carrera");
        // La barra de alitas a medio gastar: quedan alitas, una reventando y puntos.
        server(30, () -> setFlightLeft(PEG.maxFlight() * 45 / 100));
        shot(6, "99c_barra_de_alas_a_medias");
        check(1, "jinete_dibujado_sobre_el_pegaso", () -> com.voley.PegasusSeat.applied > 0);
        check(1, "barra_de_alas_cuenta_como_las_burbujas", () -> com.voley.PegasusHud.full(100, 100) == 10
                && com.voley.PegasusHud.full(0, 100) == 0 && com.voley.PegasusHud.popping(0, 100) == 0
                && com.voley.PegasusHud.full(51, 100) == 5 && com.voley.PegasusHud.popping(51, 100) == 1);
        server(1, () -> setFlightLeft(PEG.maxFlight()));
        // En el aire no se puede volver a despegar.
        server(1, () -> {
            PEG.endFlight();
            PEG.handleStartJump(100);
            OK_A = !PEG.isFlying();
        });
        check(1, "no_se_despega_en_el_aire", () -> OK_A);
        then(80, () -> OK_A = PEG.onGround() && !PEG.isFlying());
        check(1, "pegaso_cae_y_no_vuela", () -> OK_A);
        // Despega otra vez y se lanza hacia el suelo: al tocarlo deja de volar.
        then(40, () -> TestInput.jump = true);
        then(10, () -> TestInput.jump = false);
        then(10, () -> OK_A = PEG.isFlying());
        check(1, "vuelve_a_despegar_con_estamina", () -> OK_A);
        then(1, () -> {
            mc.player.setXRot(75);
            TestInput.fwd = 1;
        });
        then(70, () -> OK_A = !PEG.isFlying() && PEG.onGround());
        check(1, "aterriza_al_tocar_el_suelo", () -> OK_A);
        then(1, () -> {
            TestInput.fwd = 0;
            TestInput.jump = false;
            mc.player.setXRot(0);
        });
        server(1, () -> serverPlayer().stopRiding());
        then(1, () -> {
            mc.player.input = new net.minecraft.client.player.KeyboardInput(mc.options);
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        cmd(1, "kill @e[type=!player]");
        // Pestaña de voley: cada sección empieza con una fila de barra que no se puede coger.
        cmd(1, "gamemode creative @a");
        then(10, () -> {
            var screen = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                    mc.player, mc.player.connection.enabledFeatures(), true);
            mc.setScreen(screen);
            try {
                var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(Voley.id("voley"));
                var select = screen.getClass().getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                select.setAccessible(true);
                // Fabric pagina las pestañas: la de vóley está en la segunda página.
                screen.getClass().getMethod("switchToNextPage").invoke(screen);
                select.invoke(screen, tab);
                List<ItemStack> items = new java.util.ArrayList<>(tab.getDisplayItems());
                int bars = 0;
                boolean ok = true;
                for (int k = 0; k < items.size(); k++) {
                    if (com.voley.TabSections.sectionOf(items.get(k)) != null) {
                        ok &= k % 9 == bars % 9;
                        bars++;
                    }
                }
                ok &= bars == 9 * com.voley.TabSections.SECTIONS.size() && items.get(items.size() - 1).is(Voley.SHARK_EGG);
                var click = screen.getClass().getDeclaredMethod("slotClicked", net.minecraft.world.inventory.Slot.class,
                        int.class, int.class, ClickType.class);
                click.setAccessible(true);
                var menu = screen.getMenu();
                for (ClickType type : new ClickType[]{ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.CLONE}) {
                    click.invoke(screen, menu.slots.get(0), 0, 0, type);
                    ok &= menu.getCarried().isEmpty();
                }
                click.invoke(screen, menu.slots.get(9), 9, 0, ClickType.PICKUP);
                ok &= !menu.getCarried().isEmpty();
                menu.setCarried(ItemStack.EMPTY);
                OK_A = ok;
                LOG.info("SHOTS INFO pestana barras={} total={}", bars, items.size());
            } catch (Exception e) {
                LOG.error("SHOTS FAIL pestana", e);
                OK_A = false;
            }
        });
        check(1, "pestana_secciones_con_barra_no_recogible", () -> OK_A);
        shot(10, "110_secciones_arriba");
        then(2, () -> mc.screen.mouseScrolled(0, 0, 0, -100));
        shot(10, "111_secciones_abajo");
        then(2, () -> mc.setScreen(null));
        cmd(1, "kill @e[type=!player]");
        // Primeros planos cenitales de las alas de murciélago, mariposa y libélula.
        cmd(1, "gamemode spectator @a");
        then(1, () -> mc.options.hideGui = true);
        String[] names = {"murcielago", "mariposa", "libelula"};
        int[] colors = {13, 11, 12};
        for (int i = 0; i < names.length; i++) {
            int n = i;
            cmd(1, "kill @e[type=!player]", "tp @a 0.5 -57.4 -6 0 90");
            server(2, () -> {
                Pegasus p = spawnPegasus(0.5, -60, -6, 0, 0, 1, colors[n], 0);
                p.setWingType(n + 1);
                p.setNoAi(true);
                p.forceFlight(true);
            });
            then(1, () -> look(mc, 0, 90));
            shot(50, "112_" + (n + 1) + "_alas_" + names[n]);
        }
        then(2, () -> mc.options.hideGui = false);
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
        crowScript(mc);
    }

    private static com.voley.Crow CROW;

    private static com.voley.Crow spawnCrow(double x, double y, double z, float yaw) {
        ServerPlayer p = serverPlayer();
        com.voley.Crow crow = Voley.CROW.create(p.serverLevel());
        crow.moveTo(x, y, z, yaw, 0);
        crow.yBodyRot = yaw;
        crow.yHeadRot = yaw;
        p.serverLevel().addFreshEntity(crow);
        return crow;
    }

    /** Coloca al jugador (en espectador) con los ojos en un punto, mirando a otro. */
    private void camera(Minecraft mc, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        cmd(1, String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", x, y - 1.62, z, yaw, pitch));
        then(2, () -> look(mc, yaw, pitch));
    }

    private void crowScript(Minecraft mc) {
        double z = 40.5;
        cmd(1, "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
        });
        // Posado: de tres cuartos y de perfil.
        camera(mc, -0.45, -59.35, z + 1.05, 0.5, -59.75, z);
        server(5, () -> {
            CROW = spawnCrow(0.5, -60, z, 0);
            CROW.setNoAi(true);
        });
        check(5, "cuervo_es_mas_pequeno_que_un_bloque", () -> CROW.getBbWidth() < 1 && CROW.getBbHeight() < 1);
        shot(20, "120_cuervo_posado");
        camera(mc, -1.0, -59.55, z, 0.5, -59.75, z);
        shot(10, "120b_cuervo_perfil");
        // En el aire (postura de vuelo, quieto) visto desde delante y arriba.
        camera(mc, -0.7, -57.7, z + 1.5, 0.5, -58.75, z);
        server(1, () -> {
            CROW.teleportTo(0.5, -59, z);
            CROW.setNoGravity(true);
            CROW.setState(com.voley.Crow.FLYING);
        });
        shot(20, "120c_cuervo_volando");
        shot(3, "120d_cuervo_volando");
        cmd(1, "kill @e[type=!player]");
        // Vuelo completo por una ruta fija, en fotogramas.
        then(1, () -> mc.options.fov().set(50));
        camera(mc, 0.5, -56.8, z + 9.5, 0.5, -58.0, z);
        server(10, () -> CROW = spawnCrow(-4.5, -60, z, -90));
        then(20, () -> {
        });
        server(1, () -> CROW.takeOff(List.of(new Vec3(-0.5, -57.5, z + 1), new Vec3(4.5, -57, z - 1),
                new Vec3(1, -56.2, z - 4), new Vec3(-3.5, -57.5, z - 1)), new Vec3(2.5, -60, z + 1.5)));
        for (int i = 0; i < 45; i++) {
            shot(3, String.format(java.util.Locale.ROOT, "121_vuelo_%02d", i));
            if (i == 8) check(0, "cuervo_despega_y_vuela", () -> CROW.airborne() && CROW.getY() > -59);
        }
        then(100, () -> {
        });
        check(1, "cuervo_aterriza_donde_se_le_manda", () -> !CROW.airborne() && CROW.onGround()
                && CROW.position().distanceTo(new Vec3(2.5, -60, z + 1.5)) < 1.5);
        // Con su propia IA: elige la ruta, vuela y termina posado.
        server(1, () -> CROW.takeOff());
        then(20, () -> OK_A = CROW.airborne());
        check(1, "cuervo_echa_a_volar_solo", () -> OK_A);
        then(1, () -> OK_B = false);
        for (int i = 0; i < 100; i++) then(10, () -> OK_B |= !CROW.airborne() && CROW.onGround());
        check(1, "cuervo_vuelve_a_posarse", () -> OK_B && CROW.isAlive());
        cmd(1, "kill @e[type=!player]");
        check(10, "cuervo_tiene_sonidos", () -> List.of("ambient", "hurt", "death", "flap").stream()
                .allMatch(s -> mc.getSoundManager().getSoundEvent(Voley.id("entity.crow." + s)) != null));
        // Semilla en el pico, de cerca.
        then(1, () -> mc.options.fov().set(30));
        camera(mc, -0.45, -59.35, z + 1.05, 0.5, -59.75, z);
        server(5, () -> {
            CROW = spawnCrow(0.5, -60, z, 0);
            CROW.setNoAi(true);
            CROW.hold(new ItemStack(Items.WHEAT_SEEDS));
        });
        shot(20, "122_cuervo_comiendo");
        cmd(1, "kill @e[type=!player]");
        // Con su IA: recoge las semillas del suelo y se las come.
        then(1, () -> mc.options.fov().set(70));
        camera(mc, 0.5, -55, z + 8, 0.5, -60, z);
        server(5, () -> {
            CROW = spawnCrow(-2.5, -60, z, -90);
            dropSeeds(1.5, z, 3);
        });
        then(40, () -> {
        });
        then(1, () -> OK_B = false);
        for (int i = 0; i < 60; i++) then(10, () -> OK_B |= seeds() == 0 && !CROW.isEating());
        check(1, "cuervo_se_come_las_semillas", () -> OK_B && CROW.getMainHandItem().isEmpty());
        // Con una calabaza tallada: huye a más de 12 bloques y no vuelve a por las semillas.
        cmd(1, "kill @e[type=!player]", "setblock 0 -60 40 minecraft:carved_pumpkin");
        server(5, () -> {
            CROW = spawnCrow(4.5, -60, z, 90);
            dropSeeds(2.5, z, 3);
        });
        then(200, () -> {
            OK_A = true;
            NUM2 = 999;
        });
        for (int i = 0; i < 80; i++) {
            then(10, () -> {
                double d = CROW.position().distanceTo(new Vec3(0.5, -59.5, 40.5));
                OK_A &= d > 11;
                if (d < NUM2) {
                    NUM2 = d;
                    OK_C = CROW.airborne();
                }
            });
        }
        then(1, () -> LOG.info("SHOTS INFO calabaza distancia_minima={} volando={}", NUM2, OK_C));
        check(1, "cuervo_no_se_acerca_a_la_calabaza", () -> OK_A && CROW.isAlive());
        check(1, "cuervo_deja_las_semillas_junto_a_la_calabaza", () -> seeds() == 3);
        cmd(1, "setblock 0 -60 40 minecraft:air");
        // Solo ve semillas a 12 bloques: tras huir hay que devolverlo cerca.
        // Si le pilla volando seguiría a su destino anterior: se le manda posarse ahí.
        server(30, () -> {
            CROW.teleportTo(5.5, -60, z);
            CROW.takeOff(List.of(), new Vec3(5.5, -60, z));
        });
        then(1, () -> OK_B = false);
        for (int i = 0; i < 90; i++) then(10, () -> OK_B |= seeds() < 3);
        check(1, "cuervo_vuelve_sin_calabaza", () -> {
            LOG.info("SHOTS INFO cuervo pos={} volando={} semillas={}", CROW.position(), CROW.airborne(), seeds());
            return OK_B;
        });
        then(1, () -> {
            mc.options.fov().set(70);
            mc.options.hideGui = false;
        });
        vultureScript(mc);
        cmd(1, "kill @e[type=!player]", "gamemode creative @a");
    }

    private static com.voley.Vulture VULTURE;
    private static com.voley.Vulture VULTURE2;
    private static net.minecraft.world.entity.animal.Pig PIG;
    private static final List<com.voley.Crow> FLOCK = new java.util.ArrayList<>();

    private static com.voley.Vulture spawnVulture(double x, double y, double z, float yaw) {
        ServerPlayer p = serverPlayer();
        com.voley.Vulture bird = Voley.VULTURE.create(p.serverLevel());
        bird.moveTo(x, y, z, yaw, 0);
        bird.yBodyRot = yaw;
        bird.yHeadRot = yaw;
        p.serverLevel().addFreshEntity(bird);
        return bird;
    }

    private void vultureScript(Minecraft mc) {
        double z = 40.5;
        cmd(1, "kill @e[type=!player]", "gamemode spectator @a");
        then(1, () -> {
            mc.options.hideGui = true;
            mc.options.fov().set(30);
        });
        // Cuervo blanco: la probabilidad, el guardado y su aspecto.
        check(1, "cuervo_blanco_uno_de_cada_mil", () -> {
            var random = net.minecraft.util.RandomSource.create(1);
            int white = 0;
            for (int i = 0; i < 1_000_000; i++) if (com.voley.Crow.rollsWhite(random)) white++;
            LOG.info("SHOTS INFO blancos por millon={}", white);
            return white > 850 && white < 1150;
        });
        camera(mc, -0.45, -59.35, z + 1.05, 0.5, -59.75, z);
        server(5, () -> {
            CROW = spawnCrow(0.5, -60, z, 0);
            CROW.setNoAi(true);
            CROW.setWhite(true);
        });
        check(5, "cuervo_blanco_se_guarda", () -> {
            var tag = new net.minecraft.nbt.CompoundTag();
            CROW.saveWithoutId(tag);
            var copy = Voley.CROW.create(serverPlayer().serverLevel());
            copy.load(tag);
            return copy.isWhite();
        });
        shot(15, "123_cuervo_blanco");
        cmd(1, "kill @e[type=!player]");
        // Buitre posado: de tres cuartos y de perfil.
        then(1, () -> mc.options.fov().set(45));
        camera(mc, -1.5, -58.6, z + 2.2, 0.5, -59.4, z);
        server(5, () -> {
            VULTURE = spawnVulture(0.5, -60, z, 0);
            VULTURE.setNoAi(true);
        });
        shot(70, "124_buitre_posado");
        camera(mc, -2.5, -59.0, z, 0.5, -59.4, z);
        shot(10, "124b_buitre_perfil");
        // En el aire, quieto: desde arriba y desde abajo.
        camera(mc, -1.0, -53.0, z + 3.0, 0.5, -56.4, z);
        server(1, () -> {
            VULTURE.teleportTo(0.5, -57, z);
            VULTURE.setNoGravity(true);
            VULTURE.setState(com.voley.Vulture.FLYING);
        });
        then(50, () -> mc.options.fov().set(60));
        shot(5, "124c_buitre_volando");
        camera(mc, -0.5, -60.0, z + 2.0, 0.5, -56.5, z);
        shot(10, "124d_buitre_desde_abajo");
        cmd(1, "kill @e[type=!player]");
        // Con su IA: sube en círculos y vuelve a posarse.
        then(1, () -> mc.options.fov().set(70));
        camera(mc, 0.5, -52, z + 36, 0.5, -48, z);
        server(10, () -> VULTURE = spawnVulture(0.5, -60, z, -90));
        server(10, () -> VULTURE.takeOff());
        then(1, () -> NUM = 0);
        for (int i = 0; i < 30; i++) {
            shot(4, String.format(java.util.Locale.ROOT, "125_buitre_%02d", i));
            then(0, () -> NUM = Math.max(NUM, (int) (VULTURE.getY() + 60)));
        }
        then(1, () -> OK_B = false);
        for (int i = 0; i < 160; i++) {
            then(10, () -> {
                NUM = Math.max(NUM, (int) (VULTURE.getY() + 60));
                OK_B |= !VULTURE.airborne() && VULTURE.onGround();
            });
        }
        check(1, "buitre_sube_alto", () -> {
            LOG.info("SHOTS INFO buitre altura={} pos={} volando={}", NUM, VULTURE.position(), VULTURE.airborne());
            return NUM >= 14;
        });
        check(1, "buitre_vuelve_a_posarse", () -> OK_B && VULTURE.isAlive());
        flockSteps(mc, z);
        solitaryAndHuntSteps(mc, z);
        then(1, () -> {
            mc.options.fov().set(70);
            mc.options.hideGui = false;
        });
    }

    private void flockSteps(Minecraft mc, double z) {
        cmd(1, "kill @e[type=!player]");
        then(1, () -> mc.options.fov().set(70));
        camera(mc, 0.5, -55, z + 16, 0.5, -56, z);
        server(10, () -> {
            FLOCK.clear();
            for (int i = 0; i < 5; i++) FLOCK.add(spawnCrow(-4.5 + i * 1.5, -60, z + (i % 2), -90));
        });
        server(10, () -> FLOCK.get(0).takeOff());
        check(3, "cuervos_despegan_en_manada", () -> FLOCK.stream().allMatch(com.voley.Crow::airborne));
        for (int i = 0; i < 4; i++) shot(8, "126_manada_" + i);
        then(1, () -> OK_B = false);
        for (int i = 0; i < 120; i++) {
            then(10, () -> OK_B |= FLOCK.stream().noneMatch(com.voley.Crow::airborne) && spread() < 9);
        }
        check(1, "cuervos_se_posan_juntos", () -> {
            LOG.info("SHOTS INFO manada separacion={}", spread());
            return OK_B;
        });
    }

    /** Distancia máxima de un cuervo de la manada al primero. */
    private static double spread() {
        return FLOCK.stream().mapToDouble(c -> Math.sqrt(c.distanceToSqr(FLOCK.get(0)))).max().orElse(99);
    }

    private void solitaryAndHuntSteps(Minecraft mc, double z) {
        cmd(1, "kill @e[type=!player]", "difficulty normal");
        server(10, () -> {
            VULTURE = spawnVulture(-0.5, -60, z, 0);
            VULTURE2 = spawnVulture(1.5, -60, z, 0);
        });
        then(1, () -> OK_B = false);
        for (int i = 0; i < 60; i++) then(10, () -> OK_B |= VULTURE.distanceTo(VULTURE2) > 12);
        check(1, "buitres_no_se_juntan", () -> OK_B);
        // Con un cerdo sano no hace nada; herido (2 de 10), baja a por él.
        cmd(1, "kill @e[type=!player]");
        camera(mc, 0.5, -55, z + 11, 0.5, -58, z);
        server(10, () -> {
            PIG = net.minecraft.world.entity.EntityType.PIG.create(serverPlayer().serverLevel());
            PIG.moveTo(0.5, -60, z);
            PIG.setNoAi(true);
            serverPlayer().serverLevel().addFreshEntity(PIG);
            VULTURE = spawnVulture(8.5, -60, z, 90);
        });
        server(2, () -> VULTURE.takeOff());
        then(1, () -> OK_A = true);
        for (int i = 0; i < 20; i++) then(10, () -> OK_A &= VULTURE.prey() == null && PIG.getHealth() == PIG.getMaxHealth());
        check(1, "buitre_ignora_al_sano", () -> OK_A);
        server(1, () -> PIG.setHealth(2));
        then(1, () -> OK_B = false);
        // Capturas del picado.
        for (int i = 0; i < 12; i++) {
            shot(10, String.format(java.util.Locale.ROOT, "127_caza_%02d", i));
            then(0, () -> OK_B |= PIG.getHealth() < 2 || !PIG.isAlive());
        }
        for (int i = 0; i < 40; i++) then(10, () -> OK_B |= PIG.getHealth() < 2 || !PIG.isAlive());
        check(1, "buitre_ataca_al_mob_herido", () -> OK_B);
        // Jugador en supervivencia a 4 de vida (el 25% son 5), sin regeneración.
        cmd(1, "kill @e[type=!player]", "gamerule naturalRegeneration false", "gamemode survival @a", "tp @a 0.5 -60 40.5");
        server(10, () -> {
            serverPlayer().setHealth(4);
            VULTURE = spawnVulture(10.5, -60, z, 90);
        });
        then(1, () -> OK_B = false);
        for (int i = 0; i < 40; i++) {
            server(10, () -> {
                if (!OK_B && serverPlayer().getHealth() < 4) {
                    OK_B = true;
                    VULTURE.discard();
                    serverPlayer().setHealth(20);
                }
            });
        }
        check(2, "buitre_ataca_al_jugador_herido", () -> OK_B);
        cmd(1, "kill @e[type=!player]", "gamerule naturalRegeneration true", "gamemode spectator @a");
    }

    /** El marcador ocupa dos bloques, pero al romperlo por cualquiera de los dos solo debe salir un objeto. */
    private void scoreDropScript(Minecraft mc) {
        String[] place = {"kill @e[type=!player]", "setblock 840 -60 600 minecraft:air", "setblock 839 -60 600 minecraft:air",
                "setblock 840 -60 600 voley:scoreboard[facing=north,part=left]",
                "setblock 839 -60 600 voley:scoreboard[facing=north,part=right]"};
        cmd(5, "kill @e[type=!player]", "clear @a", "gamemode survival @a", "tp @a 840.5 -60 592.5 0 20");
        String[] mode = {"survival", "survival", "creative", "creative"};
        int[] half = {840, 839, 840, 839};
        int[] expected = {1, 1, 0, 0};
        String[] name = {"marcador_suelta_uno_izquierda", "marcador_suelta_uno_derecha",
                "marcador_creativo_izquierda_no_suelta", "marcador_creativo_derecha_no_suelta"};
        for (int i = 0; i < 4; i++) {
            int x = half[i], want = expected[i];
            String test = name[i];
            cmd(10, "gamemode " + mode[i] + " @a");
            cmd(3, place);
            server(10, () -> serverPlayer().gameMode.destroyBlock(new BlockPos(x, -60, 600)));
            server(5, () -> {
                int got = serverPlayer().serverLevel().getEntitiesOfClass(ItemEntity.class,
                        new AABB(836, -61, 597, 844, -57, 604), e -> e.getItem().is(Voley.SCOREBOARD_ITEM))
                        .stream().mapToInt(e -> e.getItem().getCount()).sum();
                boolean gone = serverPlayer().level().getBlockState(new BlockPos(839, -60, 600)).isAir()
                        && serverPlayer().level().getBlockState(new BlockPos(840, -60, 600)).isAir();
                LOG.info("SHOTS INFO {} objetos={}", test, got);
                LOG.info("SHOTS {} {}", got == want && gone ? "PASS" : "FAIL", test);
            });
        }
        cmd(5, "kill @e[type=!player]", "gamemode spectator @a");
    }

    private static com.voley.Shark SHARK;
    private static double SHARK_Z, SHARK_Y;

    private static com.voley.Shark spawnShark(double x, double y, double z, float yaw) {
        ServerLevel level = serverPlayer().serverLevel();
        com.voley.Shark shark = Voley.SHARK.create(level);
        shark.moveTo(x, y, z, yaw, 0);
        shark.yBodyRot = shark.yHeadRot = yaw;
        level.addFreshEntity(shark);
        return shark;
    }

    /** Tiburón peregrino: aspecto, doma, monta, filtrado y boca. */
    private void sharkScript(Minecraft mc) {
        // Posado en seco, para verlo bien.
        cmd(3, "kill @e[type=!player]", "gamemode spectator @a", "clear @a", "weather clear", "time set noon",
                "tp @a 900.5 -55 590.5");
        server(40, () -> {
            SHARK = spawnShark(900.5, -60, 600.5, 0);
            SHARK.setNoAi(true);
        });
        then(1, () -> mc.options.hideGui = true);
        camera(mc, 909.5, -58.5, 600.5, 900.5, -59.0, 600.5);
        shot(40, "220_tiburon_perfil");
        camera(mc, 906.0, -57.5, 607.0, 900.5, -59.2, 601.0);
        shot(20, "221_tiburon_delante");
        camera(mc, 894.5, -55.5, 593.5, 900.5, -59.2, 599.5);
        shot(20, "222_tiburon_detras");
        // Piscina con bioma de océano.
        cmd(3, "kill @e[type=!player]", "fill 888 -61 588 912 -55 660 minecraft:stone hollow",
                "fill 889 -55 589 911 -55 659 minecraft:air", "fill 889 -60 589 911 -56 659 minecraft:water",
                "fillbiome 888 -61 588 912 -50 660 minecraft:ocean", "gamemode survival @a", "tp @a 900.5 -55 595.5 0 20",
                "effect give @a minecraft:water_breathing 600 0 true");
        // Quieto desde que nace, y el jugador a su lado: así no depende de por dónde nade ni de cuánto se hunda.
        server(40, () -> {
            SHARK = spawnShark(900.5, -58, 600.5, 0);
            SHARK.setNoAi(true);
        });
        cmd(3, "give @a minecraft:sea_pickle 10");
        server(10, () -> serverPlayer().teleportTo(SHARK.getX() + 2.2, SHARK.getY() + 0.5, SHARK.getZ()));
        then(5, () -> interact(mc, SHARK));
        check(10, "tiburon_se_domestica_con_pepinos", () -> SHARK.isTamed() && serverPlayer().getUUID().equals(SHARK.owner())
                && serverPlayer().getMainHandItem().getCount() == 2);
        cmd(2, "clear @a");
        // El jugador se hunde mientras tanto: se le pone a su lado antes de montar.
        server(2, () -> serverPlayer().teleportTo(SHARK.getX() + 2.2, SHARK.getY() + 0.5, SHARK.getZ()));
        then(5, () -> interact(mc, SHARK));
        check(10, "tiburon_se_monta", () -> serverPlayer().getVehicle() == SHARK);
        server(1, () -> SHARK.setNoAi(false));
        server(2, () -> {
            SECOND = net.minecraft.world.entity.EntityType.PIG.create(serverPlayer().serverLevel());
            SECOND.moveTo(SHARK.getX(), SHARK.getY(), SHARK.getZ(), 0, 0);
            serverPlayer().serverLevel().addFreshEntity(SECOND);
            // Un cerdo hace de segundo pasajero: la prueba solo tiene un jugador.
            SECOND.startRiding(SHARK, true);
        });
        check(10, "tiburon_lleva_a_dos", () -> SHARK.getPassengers().size() == 2 && SHARK.getFirstPassenger() == serverPlayer()
                && SECOND.getZ() < serverPlayer().getZ() - 0.5);
        then(1, () -> {
            mc.player.input = new TestInput();
            TestInput.fwd = 0;
            TestInput.jump = false;
            TestInput.sneak = false;
            look(mc, 0, 0);
            SHARK_Z = mc.player.getZ();
            TestInput.fwd = 1;
        });
        then(40, () -> ownCamera(mc, net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        shot(5, "223_tiburon_montado_nadando");
        // Los dos jinetes, de costado.
        then(1, () -> sideCamera(mc, mc.player.getX() + 7, mc.player.getY() - 1.2, mc.player.getZ()));
        shot(1, "227_tiburon_dos_jinetes");
        // De frente, donde se ve también al primero.
        then(1, () -> ownCamera(mc, net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
        shot(1, "228_tiburon_jinetes_de_frente");
        then(1, () -> ownCamera(mc, net.minecraft.client.CameraType.FIRST_PERSON));
        check(1, "tiburon_nada_con_w", () -> {
            LOG.info("SHOTS INFO tiburon avance={} y={}", mc.player.getZ() - SHARK_Z, SHARK.getY());
            return mc.player.getZ() - SHARK_Z > 8 && SHARK.isFeeding();
        });
        server(1, () -> SHARK_Y = SHARK.getY());
        then(1, () -> look(mc, 0, 45));
        then(25, () -> {
            TestInput.fwd = 0;
            look(mc, 0, 0);
        });
        check(5, "tiburon_se_sumerge_mirando_abajo", () -> SHARK.getY() < SHARK_Y - 0.5 || SHARK.getY() < -59.5);
        // Traga lo que tiene delante y encuentra cosas.
        server(20, () -> {
            serverPlayer().setYRot(0);
            ServerLevel level = serverPlayer().serverLevel();
            ItemEntity item = new ItemEntity(level, SHARK.getX(), SHARK.getY() + 0.5, SHARK.getZ() + 6,
                    new ItemStack(Items.DIAMOND, 3), 0, 0, 0);
            item.setNoGravity(true);
            item.setNoPickUpDelay();
            level.addFreshEntity(item);
        });
        then(1, () -> TestInput.fwd = 1);
        then(25, () -> TestInput.fwd = 0);
        check(10, "tiburon_traga_lo_de_delante", () -> SHARK.mouth.countItem(Items.DIAMOND) == 3);
        server(2, () -> {
            for (int i = 0; i < 40; i++) SHARK.catchSomething();
        });
        server(5, () -> SHARK.openCustomInventoryScreen(serverPlayer()));
        check(10, "tiburon_abre_la_boca_en_pantalla", () -> mc.screen instanceof com.voley.SharkMouthScreen);
        then(1, () -> mc.options.hideGui = false);
        shot(10, "224_tiburon_boca_ui");
        // Sacar con shift funciona y meter no.
        then(2, () -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, 0, 0,
                net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player));
        check(10, "tiburon_boca_se_saca", () -> !serverPlayer().getInventory().isEmpty());
        server(2, () -> {
            serverPlayer().getInventory().clearContent();
            serverPlayer().getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
            serverPlayer().containerMenu.broadcastChanges();
        });
        // Ranura 54: la primera de la barra.
        then(10, () -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, 54, 0,
                net.minecraft.world.inventory.ClickType.QUICK_MOVE, mc.player));
        check(10, "tiburon_boca_no_admite_meter", () -> SHARK.mouth.countItem(Items.DIRT) == 0
                && serverPlayer().getInventory().countItem(Items.DIRT) == 5);
        then(1, () -> mc.player.closeContainer());
        // La tecla de inventario, montado, abre la boca.
        then(10, () -> mc.player.sendOpenInventory());
        check(10, "tiburon_boca_con_tecla_inventario", () -> mc.screen instanceof com.voley.SharkMouthScreen);
        then(1, () -> mc.player.closeContainer());
        server(5, () -> {
            SECOND.stopRiding();
            SECOND.discard();
            serverPlayer().stopRiding();
        });
        // Boca abierta: se le desplaza a pasitos para que filtre y se fotografía de frente.
        cmd(5, "fill 888 -55 588 912 -50 660 minecraft:air", "gamemode spectator @a", "effect give @a minecraft:night_vision 60 0 true");
        server(5, () -> {
            SHARK.setNoAi(true);
            SHARK.moveTo(900.5, -58.5, 610.5, 0, 0);
            SHARK.yBodyRot = SHARK.yHeadRot = 0;
            while (!SHARK.hasRoom()) SHARK.mouth.removeItemNoUpdate(0);
            SHARK.mouth.clearContent();
        });
        then(1, () -> mc.options.hideGui = true);
        camera(mc, 904.5, -57.6, 618.0, 900.5, -58.0, 612.5);
        for (int i = 0; i < 70; i++) server(1, () -> SHARK.setPos(900.5, -58.5, SHARK.getZ() + 0.025));
        shot(0, "225_tiburon_boca_abierta");
        check(1, "tiburon_boca_abierta_al_filtrar", () -> SHARK.isFeeding());
        camera(mc, 900.5, -57.6, 619.0, 900.5, -58.0, 612.5);
        for (int i = 0; i < 40; i++) server(1, () -> SHARK.setPos(900.5, -58.5, SHARK.getZ() + 0.025));
        shot(0, "229_tiburon_boca_de_frente");
        server(1, () -> SHARK.setPos(900.5, -58.5, 610.5));
        // De costado, para ver los laterales de la boca.
        server(1, () -> SHARK.setPos(900.5, -58.5, 610.5));
        camera(mc, 908.5, -58.0, 614.0, 900.5, -58.0, 614.0);
        for (int i = 0; i < 70; i++) server(1, () -> SHARK.setPos(900.5, -58.5, SHARK.getZ() + 0.025));
        shot(0, "226_tiburon_boca_costado");
        then(1, () -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        cmd(1, "kill @e[type=!player]", "effect clear @a", "gamemode spectator @a");
    }

    private static void dropSeeds(double x, double z, int count) {
        ServerLevel level = serverPlayer().serverLevel();
        ItemEntity item = new ItemEntity(level, x, -60, z, new ItemStack(Items.WHEAT_SEEDS, count), 0, 0, 0);
        level.addFreshEntity(item);
    }

    /** Semillas sueltas en el suelo de la zona de prueba. */
    private static int seeds() {
        return serverPlayer().serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(-20, -62, 20, 20, -55, 60),
                e -> e.isAlive() && e.getItem().is(Items.WHEAT_SEEDS)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }
}
