package com.voley;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Madera de la caseta. NATURAL es la de recién fabricada. El orden fija el custom_model_data del icono. */
public enum BirdHouseWood implements StringRepresentable {
    NATURAL(null, null),
    OAK(Items.OAK_PLANKS, ItemTags.OAK_LOGS),
    SPRUCE(Items.SPRUCE_PLANKS, ItemTags.SPRUCE_LOGS),
    BIRCH(Items.BIRCH_PLANKS, ItemTags.BIRCH_LOGS),
    JUNGLE(Items.JUNGLE_PLANKS, ItemTags.JUNGLE_LOGS),
    ACACIA(Items.ACACIA_PLANKS, ItemTags.ACACIA_LOGS),
    DARK_OAK(Items.DARK_OAK_PLANKS, ItemTags.DARK_OAK_LOGS),
    MANGROVE(Items.MANGROVE_PLANKS, ItemTags.MANGROVE_LOGS),
    CHERRY(Items.CHERRY_PLANKS, ItemTags.CHERRY_LOGS),
    BAMBOO(Items.BAMBOO_PLANKS, ItemTags.BAMBOO_BLOCKS),
    CRIMSON(Items.CRIMSON_PLANKS, ItemTags.CRIMSON_STEMS),
    WARPED(Items.WARPED_PLANKS, ItemTags.WARPED_STEMS);

    private final Item planks;
    private final TagKey<Item> logs;

    BirdHouseWood(Item planks, TagKey<Item> logs) {
        this.planks = planks;
        this.logs = logs;
    }

    /** La madera de estos tablones o tronco, o null si no es madera. */
    public static BirdHouseWood of(ItemStack stack) {
        for (BirdHouseWood wood : values()) {
            if (wood != NATURAL && (stack.is(wood.planks) || stack.is(wood.logs))) return wood;
        }
        return null;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
