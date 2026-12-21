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

    public static final EntityType<Walrus> WALRUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("walrus"),
            EntityType.Builder.<Walrus>of(Walrus::new, MobCategory.WATER_CREATURE).sized(1.4f, 1.0f)
                    .eyeHeight(0.6f).clientTrackingRange(10).build("walrus"));
    public static final Item WALRUS_EGG = Registry.register(BuiltInRegistries.ITEM, id("walrus_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(WALRUS, 0xA4745A, 0xF4EEDA, new Item.Properties()));

    public static final EntityType<Pegasus> PEGASUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("pegasus"),
            EntityType.Builder.<Pegasus>of(Pegasus::new, MobCategory.CREATURE).sized(1.3964844f, 1.6f)
                    .eyeHeight(1.52f).passengerAttachments(1.1125f).ridingOffset(-0.2f).clientTrackingRange(10).build("pegasus"));
    public static final Item PEGASUS_EGG = Registry.register(BuiltInRegistries.ITEM, id("pegasus_spawn_egg"),
            new net.minecraft.world.item.SpawnEggItem(PEGASUS, 0xF4F4F2, 0x8FCBEF, new Item.Properties()));
    /** Huecos de relleno de la pestaña: sin nombre ni descripción, solo separan los apartados. */
    public static final Item TAB_SPACER = Registry.register(BuiltInRegistries.ITEM, id("tab_spacer"),
            new Item(new Item.Properties().component(net.minecraft.core.component.DataComponents.HIDE_TOOLTIP, net.minecraft.util.Unit.INSTANCE)));
    public static final Item TAB_DIVIDER = Registry.register(BuiltInRegistries.ITEM, id("tab_divider"),
            new Item(new Item.Properties().component(net.minecraft.core.component.DataComponents.HIDE_TOOLTIP, net.minecraft.util.Unit.INSTANCE)));
    public static final Item DNA_SCANNER = Registry.register(BuiltInRegistries.ITEM, id("dna_scanner"), new DnaScannerItem());
    public static final Item GENE_EDITOR = Registry.register(BuiltInRegistries.ITEM, id("gene_editor"), new GeneEditorItem());
    public static final MenuType<PegasusEditorMenu> EDITOR_MENU = Registry.register(BuiltInRegistries.MENU, id("pegasus_editor"),
            new MenuType<>(PegasusEditorMenu::new, FeatureFlags.VANILLA_SET));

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
                .displayItems((params, generated) -> {
                    int[] count = {0};
                    CreativeModeTab.Output output = new CreativeModeTab.Output() {
                        @Override
                        public void accept(ItemStack stack, CreativeModeTab.TabVisibility visibility) {
                            count[0]++;
                            generated.accept(stack, visibility);
                        }
                    };
                    NETS.values().forEach(output::accept);
                    output.accept(BALL_BASIC);
                    output.accept(BALL_CLASSIC);
                    output.accept(BALL_TOURNAMENT);
                    output.accept(BALL_BEACH);
                    output.accept(BALL_PORTAL);
                    output.accept(BALL_SCULK);
                    output.accept(INFLATOR);
                    output.accept(WHISTLE);
                    output.accept(PATTERN_BEACH);
                    output.accept(PATTERN_PECULIAR);
                    output.accept(PATTERN_DOTS);
                    output.accept(PATTERN_SPIRAL);
                    output.accept(DOLPHIN_EGG);
                    output.accept(WALRUS_EGG);
                    try {
                        var racha = rachaHolder(params.holders());
                        for (int lvl = 1; lvl <= 2; lvl++) {
                            output.accept(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                                    new net.minecraft.world.item.enchantment.EnchantmentInstance(racha, lvl)));
                        }
                    } catch (RuntimeException ignored) {
                        // sin datos del encantamiento (datapack quitado): no se ofrecen libros
                    }
                    output.accept(BENCH_ITEM);
                    output.accept(SCOREBOARD_ITEM);
                    // Línea divisoria: rellena la fila, dibuja una fila de raya y los pegasos empiezan debajo.
                    // La pestaña no admite dos pilas iguales: cada hueco lleva un número distinto.
                    int slot = 0;
                    for (int pad = (9 - count[0] % 9) % 9; pad > 0; pad--) output.accept(filler(TAB_SPACER, slot++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                    for (int i = 0; i < 9; i++) output.accept(filler(TAB_DIVIDER, slot++), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                    output.accept(PEGASUS_EGG);
                    output.accept(DNA_SCANNER);
                    output.accept(GENE_EDITOR);
                })
                .build());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(DOLPHIN, VoleyDolphin.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(WALRUS, VoleyDolphin.attributes());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(PEGASUS, Pegasus.attributes());
        // De vez en cuando, un caballo salvaje recién cargado resulta ser un pegaso.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.world.entity.animal.horse.Horse horse) maybeReplaceHorse(horse, Pegasus.REPLACE_CHANCE);
        });
        // Efectos de la selección de postes (anillo, previsualización de la red).
        ServerTickEvents.END_SERVER_TICK.register(NetEffects::tick);
        // Picar un poste rompe al instante las redes que cuelgan de él.
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerLevel level && NetItem.isPost(state)) NetEntity.postBroken(level, pos, player);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SELECTIONS.clear());
    }

    private static ItemStack filler(Item item, int slot) {
        ItemStack stack = new ItemStack(item);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putInt("slot", slot);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        return stack;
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
