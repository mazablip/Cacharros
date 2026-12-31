package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Caseta sin colocar: con clic en un cuervo, buitre o gorrión queda asociada a él. Con shift, se borra. */
public class BirdHouseItem extends BlockItem {
    public static final String BIRD = "Bird";
    private static final String KIND = "Kind";
    /** El ave entera, cuando se rompió la caseta con ella dentro. */
    public static final String STORED = "Stored";

    public BirdHouseItem(Block block) {
        super(block, new Properties().stacksTo(1));
    }

    private static String kind(LivingEntity bird) {
        return bird instanceof Crow ? "cuervo" : bird instanceof Vulture ? "buitre" : "gorrion";
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof FlyingBird bird)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        // Con un ave dentro no se cambia ni se borra: se perdería.
        if (Links.data(held).contains(STORED)) {
            player.displayClientMessage(Component.translatable("message.voley.birdhouse.ocupada").withStyle(ChatFormatting.RED), true);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            Links.edit(held, tag -> {
                tag.remove(BIRD);
                tag.remove(KIND);
                Links.forget(tag);
            });
            player.displayClientMessage(Component.translatable("message.voley.birdhouse.borrado").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResult.SUCCESS;
        }
        if (bird.owner() != null && !bird.owner().equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.voley.birdhouse.ajeno").withStyle(ChatFormatting.RED), true);
            return InteractionResult.SUCCESS;
        }
        Links.edit(held, tag -> {
            tag.putUUID(BIRD, bird.getUUID());
            tag.putString(KIND, kind(bird));
            Links.name(tag, bird);
        });
        player.displayClientMessage(Component.translatable("message.voley.birdhouse.asociada", Links.to(held, kind(bird)))
                .withStyle(ChatFormatting.GREEN), true);
        bird.playAmbientSound();
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), player.getSoundSource(), 0.6f, 1.6f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (Links.uuid(stack, BIRD) != null) {
            lines.add(Component.translatable("item.voley.asociado", Links.to(stack, Links.data(stack).getString(KIND)))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (Links.data(stack).contains(STORED)) {
            lines.add(Component.translatable("block.voley.birdhouse.dentro").withStyle(ChatFormatting.GOLD));
        }
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("block.voley.birdhouse.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity holder, int slot, boolean selected) {
        Links.refresh(stack, level, holder, Links.uuid(stack, BIRD));
    }
}
