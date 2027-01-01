package com.voley;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.ItemLike;

/**
 * Secciones de la pestaña creativa. Para añadir, quitar o reordenar categorías basta con
 * editar {@link #SECTIONS}. Cada sección usa el título {@code itemGroup.voley.section.<id>}
 * y la barra {@code textures/gui/section/<id>.png} (162x18).
 */
public final class TabSections {
    public record Section(String id, BiConsumer<CreativeModeTab.ItemDisplayParameters, List<ItemStack>> items) {
    }

    public static final List<Section> SECTIONS = List.of(
            new Section("voley", TabSections::voley),
            new Section("fantasia", TabSections::fantasia),
            new Section("nature", TabSections::nature));

    private static final String TAG = "section";

    private static void voley(CreativeModeTab.ItemDisplayParameters params, List<ItemStack> out) {
        add(out, Voley.PANDORA_BOX);
        for (DyeColor color : DyeColor.values()) add(out, Voley.NETS.get(color));
        add(out, Voley.BALL_BASIC, Voley.BALL_CLASSIC, Voley.BALL_TOURNAMENT, Voley.BALL_BEACH, Voley.BALL_PORTAL,
                Voley.BALL_SCULK, Voley.INFLATOR, Voley.WHISTLE, Voley.HAND_BELL, Voley.CHALK, Voley.PATTERN_BEACH, Voley.PATTERN_PECULIAR,
                Voley.PATTERN_DOTS, Voley.PATTERN_SPIRAL, Voley.DOLPHIN_EGG);
        try {
            var racha = Voley.rachaHolder(params.holders());
            for (int lvl = 1; lvl <= 2; lvl++) {
                out.add(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(racha, lvl)));
            }
            out.add(EnchantedBookItem.createForEnchantment(
                    new EnchantmentInstance(Voley.runicoHolder(params.holders()), 1)));
        } catch (RuntimeException ignored) {
            // sin datos del encantamiento (datapack quitado): no se ofrecen libros
        }
        add(out, Voley.BENCH_ITEM, Voley.SCOREBOARD_ITEM);
    }

    private static void fantasia(CreativeModeTab.ItemDisplayParameters params, List<ItemStack> out) {
        add(out, Voley.PEGASUS_EGG, Voley.PHOENIX_EGG, Voley.PHOENIX_FEATHER, Voley.DNA_SCANNER, Voley.GENE_EDITOR);
    }

    private static void nature(CreativeModeTab.ItemDisplayParameters params, List<ItemStack> out) {
        add(out, Voley.CROW_EGG, Voley.VULTURE_EGG, Voley.SPARROW_EGG, Voley.TUBE_WHISTLE, Voley.CROW_LAID_EGG,
                Voley.VULTURE_LAID_EGG, Voley.SPARROW_LAID_EGG,
                Voley.BIRDHOUSE_ITEM, Voley.SHARK_EGG);
    }

    private static void add(List<ItemStack> out, ItemLike... items) {
        for (ItemLike item : items) out.add(new ItemStack(item));
    }

    /** Monta la pestaña: por sección, una fila reservada para la barra y debajo sus objetos. */
    static void fill(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output output) {
        int slot = 0;
        int count = 0;
        for (Section section : SECTIONS) {
            List<ItemStack> items = new ArrayList<>();
            section.items().accept(params, items);
            if (items.isEmpty()) continue;
            // Completa la fila anterior antes de la barra (así la última sección no deja huecos al final).
            for (; count % 9 != 0; count++) filler(output, slot++, null);
            for (int i = 0; i < 9; i++, count++) filler(output, slot++, section.id());
            for (ItemStack stack : items) output.accept(stack);
            count += items.size();
        }
    }

    /** La pestaña no admite dos pilas iguales: cada hueco lleva un número distinto. No sale en la búsqueda. */
    private static void filler(CreativeModeTab.Output output, int slot, String section) {
        ItemStack stack = new ItemStack(Voley.TAB_SPACER);
        CompoundTag tag = new CompoundTag();
        tag.putInt("slot", slot);
        if (section != null) tag.putString(TAG, section);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        output.accept(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
    }

    /** Sección cuya barra ocupa este hueco, o null. */
    public static String sectionOf(ItemStack stack) {
        if (!stack.is(Voley.TAB_SPACER)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(TAG)) return null;
        return data.copyTag().getString(TAG);
    }

    private TabSections() {
    }
}
