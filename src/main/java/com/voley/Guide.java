package com.voley;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Contenido de la Caja de Pandora: un compartimento por sección del mod y en cada uno sus fichas.
 * El título de una ficha es {@code guide.voley.<id>} y su texto {@code guide.voley.<id>.text}.
 */
public final class Guide {
    /** Ficha. Con {@code mob} se ve el bicho en 3D; sin él, sus objetos ({@code items}; el primero es el icono). */
    public record Entry(String id, EntityType<?> mob, List<Item> items) {
    }

    public record Section(String id, List<Entry> entries) {
    }

    private static Entry mob(String id, EntityType<?> type, Item icon) {
        return new Entry(id, type, List.of(icon));
    }

    private static Entry item(String id, Item... items) {
        return new Entry(id, null, List.of(items));
    }

    public static final List<Section> SECTIONS = List.of(
            new Section("voley", List.of(
                    item("ball", Voley.BALL_BASIC),
                    item("designs", Voley.BALL_CLASSIC, Voley.BALL_TOURNAMENT, Voley.BALL_BEACH, Voley.BALL_PORTAL, Voley.BALL_SCULK),
                    item("inflator", Voley.INFLATOR),
                    item("net", Voley.NETS.values().toArray(Item[]::new)),
                    item("chalk", Voley.CHALK),
                    item("bench", Voley.BENCH_ITEM, Voley.PATTERN_BEACH, Voley.PATTERN_DOTS, Voley.PATTERN_SPIRAL, Voley.PATTERN_PECULIAR),
                    item("scoreboard", Voley.SCOREBOARD_ITEM),
                    item("racha", Items.ENCHANTED_BOOK),
                    item("whistle", Voley.WHISTLE),
                    item("bell", Voley.HAND_BELL),
                    mob("dolphin", Voley.DOLPHIN, Voley.DOLPHIN_EGG))),
            new Section("nature", List.of(
                    mob("crow", Voley.CROW, Voley.CROW_EGG),
                    mob("sparrow", Voley.SPARROW, Voley.SPARROW_EGG),
                    item("tube", Voley.TUBE_WHISTLE),
                    mob("vulture", Voley.VULTURE, Voley.VULTURE_EGG),
                    item("eggs", Voley.CROW_LAID_EGG, Voley.SPARROW_LAID_EGG, Voley.VULTURE_LAID_EGG),
                    item("birdhouse", Voley.BIRDHOUSE_ITEM),
                    mob("basking_shark", Voley.SHARK, Voley.SHARK_EGG))),
            new Section("fantasia", List.of(
                    mob("pegasus", Voley.PEGASUS, Voley.PEGASUS_EGG),
                    mob("phoenix", Voley.PHOENIX, Voley.PHOENIX_EGG),
                    item("runes", Items.ENCHANTED_BOOK, Voley.CHALK),
                    item("dna", Voley.DNA_SCANNER),
                    item("editor", Voley.GENE_EDITOR))));

    /** {sección, ficha} de una criatura del mod, o null si no tiene ficha. */
    public static int[] find(EntityType<?> type) {
        for (int s = 0; s < SECTIONS.size(); s++) {
            List<Entry> entries = SECTIONS.get(s).entries();
            for (int e = 0; e < entries.size(); e++) {
                if (entries.get(e).mob() == type) return new int[]{s, e};
            }
        }
        return null;
    }

    private Guide() {
    }
}
