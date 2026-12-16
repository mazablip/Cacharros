package com.cacharros;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public final class Mobs {
    public static final EntityType<Bombucho> BOMBUCHO = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("bombucho"), EntityType.Builder.<Bombucho>of(Bombucho::new, MobCategory.MONSTER)
                    .sized(0.7f, 0.9f).clientTrackingRange(8).build("bombucho"));

    public static final EntityType<Ladronzuelo> LADRONZUELO = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("ladronzuelo"), EntityType.Builder.<Ladronzuelo>of(Ladronzuelo::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.25f).clientTrackingRange(8).build("ladronzuelo"));

    public static final EntityType<Dragon> DRAGON = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("dragon"), EntityType.Builder.<Dragon>of(Dragon::new, MobCategory.CREATURE)
                    .sized(2.4f, 2.2f).eyeHeight(2f).fireImmune().clientTrackingRange(10).updateInterval(2)
                    .build("dragon"));

    public static final EntityType<Fantasmita> FANTASMITA = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("fantasmita"), EntityType.Builder.<Fantasmita>of(Fantasmita::new, MobCategory.AMBIENT)
                    .sized(0.5f, 0.75f).eyeHeight(0.5f).clientTrackingRange(8).build("fantasmita"));

    public static final EntityType<Chispin> CHISPIN = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("chispin"), EntityType.Builder.<Chispin>of(Chispin::new, MobCategory.CREATURE)
                    .sized(0.6f, 0.6f).eyeHeight(0.4f).clientTrackingRange(8).build("chispin"));

    public static final EntityType<Alienita> ALIENITA = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            Cacharros.id("alienita"), EntityType.Builder.<Alienita>of(Alienita::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.45f).eyeHeight(1.15f).clientTrackingRange(8).build("alienita"));

    static final Item ALIENITA_EGG = egg("huevo_alienita", ALIENITA, 0x5ccbb8, 0xff6eaa);
    static final Item CHISPIN_EGG = egg("huevo_chispin", CHISPIN, 0x545e84, 0xffdc46);
    static final Item FANTASMITA_EGG = egg("huevo_fantasmita", FANTASMITA, 0xdff0ff, 0x8a7ad0);
    static final Item DRAGON_EGG = egg("huevo_dragon", DRAGON, 0x8c1f24, 0xf0a03c);
    static final Item BOMBUCHO_EGG = egg("huevo_bombucho", BOMBUCHO, 0x2b2b33, 0xff7a1a);
    static final Item LADRONZUELO_EGG = egg("huevo_ladronzuelo", LADRONZUELO, 0x5b8c3a, 0x6b4a2b);

    private static Item egg(String name, EntityType<? extends Mob> type, int base, int spots) {
        return Registry.register(BuiltInRegistries.ITEM, Cacharros.id(name),
                new SpawnEggItem(type, base, spots, new Item.Properties()));
    }

    static void init() {
        FabricDefaultAttributeRegistry.register(CHISPIN, Chispin.attributes());
        SpawnPlacements.register(CHISPIN, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
                        level.getRawBrightness(pos, 0) > 8 && Mob.checkMobSpawnRules(type, level, reason, pos, random));
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
                Biomes.MEADOW, Biomes.FOREST, Biomes.SAVANNA, Biomes.TAIGA), MobCategory.CREATURE, CHISPIN, 10, 1, 3);
        FabricDefaultAttributeRegistry.register(ALIENITA, Alienita.attributes());
        SpawnPlacements.register(ALIENITA, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
                        level.getRawBrightness(pos, 0) > 8 && Mob.checkMobSpawnRules(type, level, reason, pos, random));
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.CHERRY_GROVE, Biomes.FLOWER_FOREST,
                Biomes.MEADOW, Biomes.DESERT, Biomes.MUSHROOM_FIELDS), MobCategory.CREATURE, ALIENITA, 6, 1, 2);
        FabricDefaultAttributeRegistry.register(BOMBUCHO, Bombucho.attributes());
        FabricDefaultAttributeRegistry.register(DRAGON, Dragon.attributes());
        FabricDefaultAttributeRegistry.register(FANTASMITA, Fantasmita.attributes());
        // Aparecen de noche (o en la oscuridad) en el mundo normal.
        SpawnPlacements.register(FANTASMITA, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) ->
                        Monster.isDarkEnoughToSpawn(level, pos, random)
                                && Mob.checkMobSpawnRules(type, level, reason, pos, random));
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.AMBIENT, FANTASMITA, 8, 1, 2);
        PayloadTypeRegistry.playC2S().register(FirePayload.TYPE, FirePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> {
            if (context.player().getVehicle() instanceof Dragon dragon
                    && dragon.getControllingPassenger() == context.player()) {
                dragon.perform(payload.action());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(FirePayload.TYPE, (payload, context) -> {
            if (context.player().getVehicle() instanceof Dragon dragon
                    && dragon.getControllingPassenger() == context.player()) {
                dragon.setWantsFire(payload.firing());
            }
        });
        FabricDefaultAttributeRegistry.register(LADRONZUELO, Ladronzuelo.attributes());

        SpawnPlacements.register(BOMBUCHO, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
        SpawnPlacements.register(LADRONZUELO, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getDifficulty() != Difficulty.PEACEFUL
                        && level.canSeeSky(pos) && Mob.checkMobSpawnRules(type, level, reason, pos, random));

        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, BOMBUCHO, 25, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER, LADRONZUELO, 8, 1, 1);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
            entries.accept(DRAGON_EGG);
            entries.accept(FANTASMITA_EGG);
            entries.accept(CHISPIN_EGG);
            entries.accept(ALIENITA_EGG);
            entries.accept(BOMBUCHO_EGG);
            entries.accept(LADRONZUELO_EGG);
        });
    }
}
