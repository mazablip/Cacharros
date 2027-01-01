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
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class Voley implements ModInitializer {
    public static final String ID = "voley";
    public static final int MAX_LENGTH = 24;

    public static final DataComponentType<BallTune> TUNE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("tune"),
            DataComponentType.<BallTune>builder().persistent(BallTune.CODEC).networkSynchronized(BallTune.STREAM_CODEC).build());
    public static final DataComponentType<BallStripes> STRIPES = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("stripes"),
            DataComponentType.<BallStripes>builder().persistent(BallStripes.CODEC).networkSynchronized(BallStripes.STREAM_CODEC).build());

    public static final DataComponentType<Integer> SIZE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("size"),
            DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 4))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** Patrón de la pelota básica: 0 = rayas, 1 playa, 3 lunares, 4 espiral, 10 + id de tinte = peculiar. */
    public static final DataComponentType<Integer> PATTERN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("pattern"),
            DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 40))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** Encantamiento "Racha ardiente" (datos en data/voley/enchantment). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> RACHA =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, id("racha_ardiente"));

    public static net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> rachaHolder(net.minecraft.core.HolderLookup.Provider access) {
        return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(RACHA);
    }

    /** Lo fija el cliente (Shift pulsado); en el servidor siempre es falso. */
    public static java.util.function.BooleanSupplier SHIFT = () -> false;

    public static final EntityType<NetEntity> NET = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("net"),
            EntityType.Builder.<NetEntity>of(NetEntity::new, MobCategory.MISC).sized(0.2f, 1.5f)
                    .clientTrackingRange(16).updateInterval(Integer.MAX_VALUE).fireImmune().build("net"));

    public static final EntityType<BallEntity> BALL = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("ball"),
            EntityType.Builder.<BallEntity>of(BallEntity::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(10).updateInterval(1).fireImmune().build("ball"));

    public static final EntityType<VoleyDolphin> DOLPHIN = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("dolphin"),
            EntityType.Builder.<VoleyDolphin>of(VoleyDolphin::new, MobCategory.WATER_CREATURE).sized(0.9f, 0.6f)
                    .eyeHeight(0.3f).clientTrackingRange(10).build("dolphin"));
    public static final Item DOLPHIN_EGG = Registry.register(BuiltInRegistries.ITEM, id("dolphin_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(DOLPHIN, 0x2E6FA3, 0xF4E7C5, new Item.Properties()));

    public static final EntityType<Pegasus> PEGASUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("pegasus"),
            EntityType.Builder.<Pegasus>of(Pegasus::new, MobCategory.CREATURE).sized(1.3964844f, 1.6f)
                    .eyeHeight(1.52f).passengerAttachments(1.44375f).clientTrackingRange(10).build("pegasus"));
    public static final Item PEGASUS_EGG = Registry.register(BuiltInRegistries.ITEM, id("pegasus_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(PEGASUS, 0xF4F4F2, 0x8FCBEF, new Item.Properties()));
    public static final EntityType<Crow> CROW = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("crow"),
            EntityType.Builder.<Crow>of(Crow::new, MobCategory.CREATURE).sized(0.4f, 0.45f)
                    .eyeHeight(0.38f).clientTrackingRange(10).updateInterval(1).build("crow"));
    public static final Item CROW_EGG = Registry.register(BuiltInRegistries.ITEM, id("crow_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(CROW, 0x1A1A24, 0x4A5080, new Item.Properties()));
    public static final EntityType<Sparrow> SPARROW = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("sparrow"),
            EntityType.Builder.<Sparrow>of(Sparrow::new, MobCategory.CREATURE).sized(0.35f, 0.4f)
                    .eyeHeight(0.32f).clientTrackingRange(10).updateInterval(1).build("sparrow"));
    public static final Item SPARROW_EGG = Registry.register(BuiltInRegistries.ITEM, id("sparrow_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(SPARROW, 0x964A26, 0xE8E4D8, new Item.Properties()));
    public static final EntityType<Vulture> VULTURE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("vulture"),
            EntityType.Builder.<Vulture>of(Vulture::new, MobCategory.CREATURE).sized(0.8f, 1.0f)
                    .eyeHeight(0.9f).clientTrackingRange(10).updateInterval(1).build("vulture"));
    public static final Item VULTURE_EGG = Registry.register(BuiltInRegistries.ITEM, id("vulture_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(VULTURE, 0x3C2C23, 0xC67064, new Item.Properties()));
    /** Huevos que ponen las aves (los "spawn_egg" de arriba son los de creativo). */
    public static final EntityType<BirdEgg> BIRD_EGG = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("bird_egg"),
            EntityType.Builder.<BirdEgg>of(BirdEgg::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build("bird_egg"));
    public static final Item CROW_LAID_EGG = Registry.register(BuiltInRegistries.ITEM, id("crow_egg"), new BirdEggItem(CROW));
    public static final Item VULTURE_LAID_EGG = Registry.register(BuiltInRegistries.ITEM, id("vulture_egg"), new BirdEggItem(VULTURE));
    public static final Item SPARROW_LAID_EGG = Registry.register(BuiltInRegistries.ITEM, id("sparrow_egg"), new BirdEggItem(SPARROW));
    public static final EntityType<Shark> SHARK = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("basking_shark"),
            EntityType.Builder.<Shark>of(Shark::new, MobCategory.WATER_CREATURE).sized(2.6f, 1.8f)
                    .eyeHeight(1.1f).clientTrackingRange(10).updateInterval(2).build("basking_shark"));
    public static final Item SHARK_EGG = Registry.register(BuiltInRegistries.ITEM, id("basking_shark_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(SHARK, 0x3A4048, 0xC4BCAC, new Item.Properties()));
    public static final EntityType<Phoenix> PHOENIX = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("phoenix"),
            EntityType.Builder.<Phoenix>of(Phoenix::new, MobCategory.CREATURE).sized(1.8f, 2.4f)
                    .eyeHeight(2.0f).fireImmune().clientTrackingRange(10).updateInterval(1).build("phoenix"));
    public static final Item PHOENIX_EGG = Registry.register(BuiltInRegistries.ITEM, id("phoenix_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(PHOENIX, 0xC8301A, 0xFFC83C, new Item.Properties()));
    public static final Item PHOENIX_FEATHER = Registry.register(BuiltInRegistries.ITEM, id("phoenix_feather"),
            new Item(new Item.Properties().fireResistant()));
    public static final net.minecraft.sounds.SoundEvent PHOENIX_AMBIENT = sound("entity.phoenix.ambient");
    public static final net.minecraft.sounds.SoundEvent PHOENIX_HURT = sound("entity.phoenix.hurt");
    public static final net.minecraft.sounds.SoundEvent PHOENIX_DEATH = sound("entity.phoenix.death");
    public static final net.minecraft.sounds.SoundEvent PHOENIX_FLAP = sound("entity.phoenix.flap");
    public static final net.minecraft.sounds.SoundEvent PHOENIX_REBIRTH = sound("entity.phoenix.rebirth");
    public static final net.minecraft.sounds.SoundEvent CROW_AMBIENT = sound("entity.crow.ambient");
    public static final net.minecraft.sounds.SoundEvent CROW_HURT = sound("entity.crow.hurt");
    public static final net.minecraft.sounds.SoundEvent CROW_DEATH = sound("entity.crow.death");
    public static final net.minecraft.sounds.SoundEvent CROW_FLAP = sound("entity.crow.flap");

    public static final net.minecraft.sounds.SoundEvent SPARROW_AMBIENT = sound("entity.sparrow.ambient");
    public static final net.minecraft.sounds.SoundEvent SPARROW_HURT = sound("entity.sparrow.hurt");
    public static final net.minecraft.sounds.SoundEvent SPARROW_DEATH = sound("entity.sparrow.death");

    public static final net.minecraft.sounds.SoundEvent VULTURE_AMBIENT = sound("entity.vulture.ambient");
    public static final net.minecraft.sounds.SoundEvent VULTURE_HURT = sound("entity.vulture.hurt");
    public static final net.minecraft.sounds.SoundEvent VULTURE_DEATH = sound("entity.vulture.death");
    public static final net.minecraft.sounds.SoundEvent VULTURE_FLAP = sound("entity.vulture.flap");

    private static net.minecraft.sounds.SoundEvent sound(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name),
                net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id(name)));
    }

    /** La guía del mod. */
    public static final Item PANDORA_BOX = Registry.register(BuiltInRegistries.ITEM, id("pandora_box"), new PandoraBoxItem());

    /** Hueco de relleno de la pestaña (fila de la barra y final de sección): invisible y no se puede coger. */
    public static final Item TAB_SPACER = Registry.register(BuiltInRegistries.ITEM, id("tab_spacer"),
            new Item(new Item.Properties()));
    public static final Item DNA_SCANNER = Registry.register(BuiltInRegistries.ITEM, id("dna_scanner"), new DnaScannerItem());
    public static final Item GENE_EDITOR = Registry.register(BuiltInRegistries.ITEM, id("gene_editor"), new GeneEditorItem());
    public static final MenuType<PhoenixSkinMenu> PHOENIX_MENU = Registry.register(BuiltInRegistries.MENU, id("phoenix_skins"),
            new MenuType<>(PhoenixSkinMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<PegasusEditorMenu> EDITOR_MENU = Registry.register(BuiltInRegistries.MENU, id("pegasus_editor"),
            new MenuType<>(PegasusEditorMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<SharkMouthMenu> SHARK_MENU = Registry.register(BuiltInRegistries.MENU, id("shark_mouth"),
            new MenuType<>(SharkMouthMenu::new, FeatureFlags.VANILLA_SET));
    public static final MenuType<PegasusDnaMenu> DNA_MENU = Registry.register(BuiltInRegistries.MENU, id("pegasus_dna"),
            new MenuType<>(PegasusDnaMenu::new, FeatureFlags.VANILLA_SET));

    public static final Map<DyeColor, NetItem> NETS = new EnumMap<>(DyeColor.class);
    /** Básica (se tiñe y ajusta en la mesa) y tres diseños con ajustes de fábrica: {peso, suelo, aire} de saque y de remate. */
    public static final BallItem BALL_BASIC = Registry.register(BuiltInRegistries.ITEM, id("ball_basic"), new BallItem(-1, BallTune.DEFAULT));
    public static final BallItem BALL_CLASSIC = Registry.register(BuiltInRegistries.ITEM, id("ball_classic"),
            new BallItem(0, BallTune.of(new int[]{50, 42, 42, 55, 40, 46})));
    public static final BallItem BALL_TOURNAMENT = Registry.register(BuiltInRegistries.ITEM, id("ball_tournament"),
            new BallItem(1, BallTune.of(new int[]{68, 35, 32, 78, 30, 28})));
    public static final BallItem BALL_BEACH = Registry.register(BuiltInRegistries.ITEM, id("ball_beach"),
            new BallItem(2, BallTune.of(new int[]{22, 30, 72, 30, 30, 78})));
    /** Del portal del End: ligera y flotante. De sculk: pesada, amortigua y apenas resbala. Ambas brillan. */
    public static final BallItem BALL_PORTAL = Registry.register(BuiltInRegistries.ITEM, id("ball_portal"),
            new BallItem(3, BallTune.of(new int[]{35, 38, 55, 45, 35, 55})));
    public static final BallItem BALL_SCULK = Registry.register(BuiltInRegistries.ITEM, id("ball_sculk"),
            new BallItem(4, BallTune.of(new int[]{75, 20, 45, 80, 20, 40})));
    public static final BallItem[] DESIGNS = {BALL_CLASSIC, BALL_TOURNAMENT, BALL_BEACH, BALL_PORTAL, BALL_SCULK};
    public static final PatternItem PATTERN_BEACH = Registry.register(BuiltInRegistries.ITEM, id("pattern_beach"), new PatternItem(BallPatterns.BEACH));
    public static final PatternItem PATTERN_PECULIAR = Registry.register(BuiltInRegistries.ITEM, id("pattern_peculiar"), new PatternItem(BallPatterns.PECULIAR));
    public static final PatternItem PATTERN_DOTS = Registry.register(BuiltInRegistries.ITEM, id("pattern_dots"), new PatternItem(BallPatterns.DOTS));
    public static final PatternItem PATTERN_SPIRAL = Registry.register(BuiltInRegistries.ITEM, id("pattern_spiral"), new PatternItem(BallPatterns.SPIRAL));
    public static final WhistleItem WHISTLE = Registry.register(BuiltInRegistries.ITEM, id("whistle"), new WhistleItem());
    public static final Item HAND_BELL = Registry.register(BuiltInRegistries.ITEM, id("hand_bell"), new BellItem());
    public static final Item TUBE_WHISTLE = Registry.register(BuiltInRegistries.ITEM, id("tube_whistle"), new TubeWhistleItem());
    public static final InflatorItem INFLATOR = Registry.register(BuiltInRegistries.ITEM, id("inflator"), new InflatorItem());

    public static final Block BENCH = Registry.register(BuiltInRegistries.BLOCK, id("ball_bench"),
            new TuneBenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).ignitedByLava()));
    public static final Item BENCH_ITEM = Registry.register(BuiltInRegistries.ITEM, id("ball_bench"), new BlockItem(BENCH, new Item.Properties()));
    public static final MenuType<TuneBenchMenu> BENCH_MENU = Registry.register(BuiltInRegistries.MENU, id("ball_bench"),
            new MenuType<>(TuneBenchMenu::new, FeatureFlags.VANILLA_SET));

    public static final Block SCOREBOARD = Registry.register(BuiltInRegistries.BLOCK, id("scoreboard"),
            new ScoreboardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    public static final Item SCOREBOARD_ITEM = Registry.register(BuiltInRegistries.ITEM, id("scoreboard"), new BlockItem(SCOREBOARD, new Item.Properties()));
    public static final net.minecraft.world.level.block.entity.BlockEntityType<ScoreboardBlockEntity> SCORE_BE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("scoreboard"),
            net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(ScoreboardBlockEntity::new, SCOREBOARD).build(null));
    public static final MenuType<ScoreboardMenu> SCORE_MENU = Registry.register(BuiltInRegistries.MENU, id("scoreboard"),
            new MenuType<>(ScoreboardMenu::new, FeatureFlags.VANILLA_SET));

    public static final Block BIRDHOUSE = Registry.register(BuiltInRegistries.BLOCK, id("birdhouse"),
            new BirdHouseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0f).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    public static final Item BIRDHOUSE_ITEM = Registry.register(BuiltInRegistries.ITEM, id("birdhouse"), new BirdHouseItem(BIRDHOUSE));
    public static final net.minecraft.world.level.block.entity.BlockEntityType<BirdHouseBlockEntity> BIRDHOUSE_BE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("birdhouse"),
            net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BirdHouseBlockEntity::new, BIRDHOUSE).build(null));

    public static final Block CHALK_LINE = Registry.register(BuiltInRegistries.BLOCK, id("chalk_line"),
            new ChalkLineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).noCollission().instabreak().noLootTable()
                    .replaceable().sound(SoundType.CALCITE).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final ChalkItem CHALK = Registry.register(BuiltInRegistries.ITEM, id("chalk"), new ChalkItem());

    public static final Block CHALK_RUNE = Registry.register(BuiltInRegistries.BLOCK, id("chalk_rune"),
            new ChalkRuneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().instabreak().noLootTable()
                    .replaceable().sound(SoundType.CALCITE).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** Encantamiento "Rúnico" de la tiza (datos en data/voley/enchantment). */
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> RUNICO =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, id("runico"));

    public static net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> runicoHolder(net.minecraft.core.HolderLookup.Provider access) {
        return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(RUNICO);
    }

    /** Vallas elegidas como primer poste por cada jugador. */
    public record Selection(ResourceKey<Level> level, BlockPos pos) {
    }

    public static final Map<UUID, Selection> SELECTIONS = new HashMap<>();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    static {
        for (DyeColor color : DyeColor.values()) {
            NETS.put(color, Registry.register(BuiltInRegistries.ITEM, id("net_" + color.getName()), new NetItem(color)));
        }
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("voley"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.voley"))
                .icon(() -> new ItemStack(NETS.get(DyeColor.WHITE)))
                .displayItems(TabSections::fill)
                .build());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(DOLPHIN, VoleyDolphin.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(PEGASUS, Pegasus.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(CROW, Crow.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SPARROW, Sparrow.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(VULTURE, Vulture.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SHARK, Shark.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(PHOENIX, Phoenix.attributes());
        for (Item egg : new Item[]{CROW_LAID_EGG, VULTURE_LAID_EGG, SPARROW_LAID_EGG}) {
            net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(egg);
        }
        // El fénix montado escupe fuego cuando su jinete pulsa la tecla.
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(PhoenixBreathPayload.TYPE, PhoenixBreathPayload.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(PhoenixBreathPayload.TYPE, (payload, context) -> {
            if (context.player().getVehicle() instanceof Phoenix phoenix) phoenix.breathe(context.player());
            if (context.player().getVehicle() instanceof Pegasus pegasus) pegasus.breathe(context.player());
        });
        // De vez en cuando, un caballo salvaje recién cargado resulta ser un pegaso.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.world.entity.animal.horse.Horse horse) maybeReplaceHorse(horse, Pegasus.REPLACE_CHANCE);
        });
        // Efectos de la selección de postes (anillo, previsualización de la red).
        ServerTickEvents.END_SERVER_TICK.register(NetEffects::tick);
        ServerTickEvents.END_SERVER_TICK.register(RuneCircle::tick);
        // Picar un poste rompe al instante las redes que cuelgan de él.
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerLevel level && NetItem.isPost(state)) NetEntity.postBroken(level, pos, player);
        });
        // Clic a un botón con el silbato de tubo: se apunta, en vez de pulsarlo.
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                player.isSpectator() ? net.minecraft.world.InteractionResult.PASS
                        : TubeWhistleItem.pickButton(player, level, hand, hit.getBlockPos()));
        // Shift + clic con la mano vacía borra la línea o la runa de tiza. Como evento, vale aunque se lleve algo en la otra mano.
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()
                    || !player.getMainHandItem().isEmpty()
                    || !(level.getBlockState(pos).is(CHALK_LINE) || level.getBlockState(pos).is(CHALK_RUNE))
                    || !player.mayUseItemAt(pos, hit.getDirection(), player.getMainHandItem())) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                level.removeBlock(pos, false);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CALCITE_BREAK,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.7f);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        // Shift + clic en un bloque con la mano vacía baja un ave: primero el buitre del brazo y luego las aves pequeñas.
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()
                    || !player.getMainHandItem().isEmpty()) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            var birds = FlyingBird.riding(player);
            if (birds.isEmpty()) return net.minecraft.world.InteractionResult.PASS;
            if (!level.isClientSide) {
                birds.stream().max(java.util.Comparator.comparingInt(FlyingBird::perchSlot)).get().getDown();
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        // Al golpear a alguien con un buitre en el brazo, sale a por él.
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide && !player.isSpectator() && entity instanceof net.minecraft.world.entity.LivingEntity target) {
                Vulture.sic(player, target);
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        // Rescate del buitre manso al caer desde muy alto.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) FallRescue.tick(player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FallRescue.clear());
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity.getVehicle() instanceof Vulture vulture && vulture.carrying()
                        && (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
                        || source.is(net.minecraft.world.damagesource.DamageTypes.FALL))));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SELECTIONS.clear());
    }

    private static final String CHECKED = "voley_checked";

    /** Con la probabilidad dada, cambia un caballo salvaje por un pegaso. Cada caballo se sortea una sola vez. */
    public static boolean maybeReplaceHorse(net.minecraft.world.entity.animal.horse.Horse horse, double chance) {
        if (horse.getType() != EntityType.HORSE || !(horse.level() instanceof ServerLevel level)) return false;
        if (horse.isTamed() || horse.isBaby() || horse.isVehicle() || horse.getTags().contains(CHECKED)) return false;
        horse.addTag(CHECKED);
        if (horse.getRandom().nextDouble() >= chance) return false;
        level.getServer().execute(() -> {
            if (horse.isRemoved()) return;
            Pegasus pegasus = PEGASUS.create(level);
            if (pegasus == null) return;
            pegasus.moveTo(horse.getX(), horse.getY(), horse.getZ(), horse.getYRot(), 0);
            pegasus.finalizeSpawn(level, level.getCurrentDifficultyAt(horse.blockPosition()), net.minecraft.world.entity.MobSpawnType.NATURAL, null);
            horse.discard();
            level.addFreshEntity(pegasus);
        });
        return true;
    }

    /** Color RGB (sin alfa) de un tinte, para las franjas. */
    public static int rgb(DyeColor color) {
        return color.getTextureDiffuseColor() & 0xFFFFFF;
    }

    public static MenuProvider benchProvider(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new TuneBenchMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                Component.translatable("container.voley.ball_bench"));
    }

    /** Suelta una pelota con el diseño, las franjas y los ajustes del objeto. */
    public static BallEntity spawnBall(Level level, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 motion, ItemStack stack) {
        BallEntity ball = new BallEntity(BALL, level);
        ball.setPos(at.x, at.y, at.z);
        ball.apply(stack);
        ball.setDeltaMovement(motion);
        level.addFreshEntity(ball);
        return ball;
    }

    public static BallEntity spawnBall(Level level, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 motion, BallItem item) {
        return spawnBall(level, at, motion, new ItemStack(item));
    }

    /** Crea una red entre dos vallas ya validadas. */
    public static NetEntity createNet(ServerLevel level, BlockPos a, BlockPos b, DyeColor color) {
        NetEntity net = new NetEntity(NET, level);
        net.setup(a, b, color);
        level.addFreshEntity(net);
        return net;
    }
}
