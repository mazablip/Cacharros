package com.voley;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Lo común de los objetos que se asocian a un animal (silbato, silbato de tubo y campanilla): leer y escribir sus
 * datos y decir a quién están asociados. Si el animal tiene nombre (etiqueta), solo se dice el nombre.
 */
public final class Links {
    private static final String NAMED = "Named";

    private Links() {
    }

    public static CompoundTag data(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    public static UUID uuid(ItemStack stack, String key) {
        CompoundTag tag = data(stack);
        return tag.hasUUID(key) ? tag.getUUID(key) : null;
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
    }

    /** Apunta en el objeto el nombre del animal (o que no tiene). */
    public static void name(CompoundTag tag, Entity animal) {
        if (animal != null && animal.hasCustomName()) tag.putString(NAMED, animal.getCustomName().getString());
        else tag.remove(NAMED);
    }

    public static void forget(CompoundTag tag) {
        tag.remove(NAMED);
    }

    /** "a Pepe" o, sin nombre, "al delfín" / "al gorrión". */
    public static Component to(ItemStack stack, String kind) {
        String name = data(stack).getString(NAMED);
        return name.isEmpty() ? Component.translatable("message.voley.link." + kind) : Component.translatable("message.voley.link.nombre", name);
    }

    /** Si al animal le ponen nombre después de asociarlo, el objeto se entera. */
    public static void refresh(ItemStack stack, Level level, Entity holder, UUID animal) {
        if (animal == null || !(level instanceof ServerLevel server) || holder.tickCount % 40 != 0) return;
        Entity found = server.getEntity(animal);
        if (found == null) return;
        String now = found.hasCustomName() ? found.getCustomName().getString() : "";
        if (!now.equals(data(stack).getString(NAMED))) edit(stack, tag -> name(tag, found));
    }
}
