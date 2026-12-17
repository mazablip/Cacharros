package com.cacharros;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public class Cacharros implements ModInitializer {
    public static final String ID = "cacharros";

    public static final EntityType<HookEntity> HOOK = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("gancho"),
            EntityType.Builder.<HookEntity>of(HookEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(1)
                    .build("gancho"));

    public static final Item GANCHO = item("gancho", new GrappleItem(new Item.Properties().durability(600).rarity(Rarity.UNCOMMON)));
    public static final Item MARTILLO = item("martillo", new HammerItem(new Item.Properties().durability(500).rarity(Rarity.RARE)
            .attributes(SwordItem.createAttributes(Tiers.IRON, 6, -3.2f))));
    public static final Item GUANTE = item("guante", new GloveItem(new Item.Properties().durability(400).rarity(Rarity.RARE)));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static Item item(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    @Override
    public void onInitialize() {
        Armors.init();
        Banco.init();
        Sandevistan.init();
        Mobs.init();
        Tab.init();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(GANCHO);
            entries.accept(MARTILLO);
            entries.accept(GUANTE);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Slams.tick(server);
            Telekinesis.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Slams.clear();
            Telekinesis.clear();
            Armors.clear();
        });
        // El salto del martillo nunca hace daño de caída a quien lo usa.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(source.is(DamageTypeTags.IS_FALL) && Slams.isActive(entity.getUUID())));
    }
}
