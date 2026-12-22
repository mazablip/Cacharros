package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Analizador de ADN: clic derecho a un pegaso y muestra sus cuatro estadísticas (0-15) y sus colores. */
public class DnaScannerItem extends Item {
    public DnaScannerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable("item.voley.dna_scanner.ayuda1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.voley.dna_scanner.ayuda2").withStyle(ChatFormatting.GRAY));
    }

    static Component bar(int value) {
        int v = PegasusGenes.clampStat(value);
        return Component.literal("\u2588".repeat(v)).withStyle(ChatFormatting.AQUA)
                .append(Component.literal("\u2591".repeat(PegasusGenes.MAX_STAT - v)).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + v + "/" + PegasusGenes.MAX_STAT).withStyle(ChatFormatting.WHITE));
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Pegasus pegasus)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        player.displayClientMessage(Component.translatable("message.voley.dna.titulo").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD), false);
        String[] stats = {"speed", "jump", "flight", "stamina"};
        for (int i = 0; i < 4; i++) {
            player.displayClientMessage(Component.translatable("message.voley.dna." + stats[i]).withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(" ")).append(bar(pegasus.stat(i))), false);
        }
        String[] parts = {"coat", "mane", "wings", "markings"};
        Component colors = Component.empty();
        for (int i = 0; i < 4; i++) {
            if (i > 0) colors = colors.copy().append(Component.literal(" \u00b7 ").withStyle(ChatFormatting.DARK_GRAY));
            colors = colors.copy().append(Component.translatable("message.voley.dna." + parts[i]).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" ")).append(Component.translatable((i == PegasusGenes.MARKINGS ? "pegasus.marking." : "pegasus.color.") + pegasus.color(i)).withStyle(ChatFormatting.WHITE));
        }
        player.displayClientMessage(colors, false);
        return InteractionResult.SUCCESS;
    }
}
