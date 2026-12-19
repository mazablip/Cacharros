package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Inflador: clic derecho a una pelota la hincha un nivel (de 0 a 4, hasta medir un bloque entero);
 * con Shift la deshincha. También sirve con una pelota en la otra mano.
 */
public class InflatorItem extends Item {
    public static final int MAX = 4;

    public InflatorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable("item.voley.inflator.ayuda1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.voley.inflator.ayuda2").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.voley.inflator.ayuda3").withStyle(ChatFormatting.GRAY));
    }

    public static String bar(int level) {
        return "\u25A0".repeat(level) + "\u25A1".repeat(MAX - level);
    }

    /** Cambia un nivel. Devuelve el nuevo nivel, o -1 si ya está en el límite. */
    public static int step(Player player, int level) {
        int next = level + (player.isShiftKeyDown() ? -1 : 1);
        if (next < 0 || next > MAX) {
            player.displayClientMessage(Component.translatable(next < 0 ? "message.voley.tamano_min" : "message.voley.tamano_max")
                    .withStyle(ChatFormatting.YELLOW), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.6f, 1.4f);
            return -1;
        }
        player.displayClientMessage(Component.translatable("message.voley.tamano", next, bar(next)).withStyle(ChatFormatting.GOLD), true);
        player.level().playSound(null, player.blockPosition(),
                next > level ? SoundEvents.PUFFER_FISH_BLOW_UP : SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 0.8f, 1.2f);
        return next;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack self = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(other.getItem() instanceof BallItem)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.voley.inflador_ayuda").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.pass(self);
        }
        if (!level.isClientSide) {
            int next = step(player, other.getOrDefault(Voley.SIZE, 0));
            if (next >= 0) {
                ItemStack target = other.getCount() > 1 ? other.split(1) : other;
                target.set(Voley.SIZE, next);
                if (target != other && !player.getInventory().add(target)) player.drop(target, false);
                player.getCooldowns().addCooldown(this, 6);
            }
        }
        return InteractionResultHolder.sidedSuccess(self, level.isClientSide);
    }
}
