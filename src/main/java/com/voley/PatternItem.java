package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Patrón de pelota: se pone en la mesa junto a una pelota básica; no se gasta. */
public class PatternItem extends Item {
    private final int kind;

    public PatternItem(int kind) {
        super(new Item.Properties().stacksTo(16));
        this.kind = kind;
    }

    public int kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable("item.voley.pattern.ayuda").withStyle(ChatFormatting.GRAY));
        if (kind == BallPatterns.PECULIAR) lines.add(Component.translatable("item.voley.pattern_peculiar.ayuda").withStyle(ChatFormatting.GOLD));
    }
}
