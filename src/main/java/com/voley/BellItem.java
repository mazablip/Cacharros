package com.voley;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * Campanilla: se asocia con un clic a un delfín jugador. Mientras alguien la lleve encima, ese delfín le pasa la
 * pelota a él y no al jugador más cercano.
 */
public class BellItem extends Item {
    private static final String DOLPHIN = "Dolphin";

    public BellItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** Delfín asociado a esta campanilla, o null. */
    public static UUID dolphinOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(DOLPHIN) ? tag.getUUID(DOLPHIN) : null;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity holder, int slot, boolean selected) {
        Links.refresh(stack, level, holder, dolphinOf(stack));
    }

    private static void bind(ItemStack stack, UUID dolphin) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            if (dolphin == null) tag.remove(DOLPHIN);
            else tag.putUUID(DOLPHIN, dolphin);
        });
    }

    /** ¿Lleva el jugador encima una campanilla de este delfín? */
    public static boolean carries(Player player, UUID dolphin) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof BellItem && dolphin.equals(dolphinOf(stack))) return true;
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (dolphinOf(stack) != null) lines.add(Component.translatable("item.voley.asociado", Links.to(stack, "delfin")).withStyle(ChatFormatting.AQUA));
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.voley.hand_bell.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    private static void ring(Level level, Player player, float pitch) {
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1f, pitch);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, pitch);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof VoleyDolphin dolphin)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        // En creativo llega una copia de la pila: hay que escribir en la de la mano.
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            bind(held, null);
            player.displayClientMessage(Component.translatable("message.voley.bell.libre").withStyle(ChatFormatting.YELLOW), true);
            ring(player.level(), player, 0.8f);
            return InteractionResult.SUCCESS;
        }
        bind(held, dolphin.getUUID());
        Links.edit(held, tag -> Links.name(tag, dolphin));
        player.displayClientMessage(Component.translatable("message.voley.bell.listo", Links.to(held, "delfin")).withStyle(ChatFormatting.GREEN), true);
        ring(player.level(), player, 1.6f);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.NOTE, dolphin.getX(), dolphin.getY() + 1, dolphin.getZ(), 6, 0.4, 0.3, 0.4, 1);
        return InteractionResult.SUCCESS;
    }

    /** Al aire, solo suena. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            ring(level, player, 1.4f);
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
