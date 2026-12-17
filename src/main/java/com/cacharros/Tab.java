package com.cacharros;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Pestaña propia del inventario creativo, con fondo de taller. */
final class Tab {
    static final CreativeModeTab TAB = FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.cacharros").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
            .icon(() -> new ItemStack(Cacharros.GANCHO))
            .backgroundTexture(Cacharros.id("textures/gui/tab_cacharros.png"))
            .displayItems((parameters, output) -> {
                output.accept(Cacharros.GANCHO);
                output.accept(Cacharros.MARTILLO);
                output.accept(Cacharros.GUANTE);
                output.accept(Mobs.DRAGON_EGG);
                output.accept(Mobs.FANTASMITA_EGG);
                output.accept(Mobs.CHISPIN_EGG);
                output.accept(Mobs.ALIENITA_EGG);
                output.accept(Sandevistan.CHEST);
                output.accept(Banco.ITEM);
                output.accept(Armors.CHISPA);
                output.accept(Armors.ESENCIA);
                for (var piece : Armors.STORM) output.accept(piece);
                for (var piece : Armors.GHOST) output.accept(piece);
                output.accept(Mobs.BOMBUCHO_EGG);
                output.accept(Mobs.LADRONZUELO_EGG);
            })
            .build();

    static void init() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Cacharros.id("taller"), TAB);
    }
}
