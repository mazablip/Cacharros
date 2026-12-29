package com.voley;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;

/**
 * Silbato de tubo: se asocia a un gorrión propio y a un botón (en cualquier orden). Al soplarlo, el gorrión va
 * volando y pulsa el botón. La asociación se guarda en el propio silbato.
 */
public class TubeWhistleItem extends Item {
    private static final String SPARROW = "Sparrow";
    private static final String BUTTON = "Button";
    private static final String DIMENSION = "Dimension";
    public static final double SITTING_REACH = 3;

    public TubeWhistleItem() {
        super(new Item.Properties().stacksTo(1));
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    public static UUID sparrowOf(ItemStack stack) {
        CompoundTag tag = data(stack);
        return tag.hasUUID(SPARROW) ? tag.getUUID(SPARROW) : null;
    }

    public static BlockPos buttonOf(ItemStack stack) {
        CompoundTag tag = data(stack);
        return tag.contains(BUTTON) ? BlockPos.of(tag.getLong(BUTTON)) : null;
    }

    private static void say(Player player, String key, ChatFormatting color, Object... args) {
        player.displayClientMessage(Component.translatable("message.voley.tube." + key, args).withStyle(color), true);
    }

    private static void peep(Level level, Player player, float pitch) {
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1f, pitch);
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.5f, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (sparrowOf(stack) != null) lines.add(Component.translatable("item.voley.asociado", Links.to(stack, "gorrion")).withStyle(ChatFormatting.AQUA));
        BlockPos button = buttonOf(stack);
        if (button != null) {
            lines.add(Component.translatable("item.voley.tube_whistle.boton", button.getX(), button.getY(), button.getZ()).withStyle(ChatFormatting.AQUA));
        }
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.voley.tube_whistle.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity holder, int slot, boolean selected) {
        Links.refresh(stack, level, holder, sparrowOf(stack));
    }

    /** Lo que el gorrión sabe accionar: botones y palancas. */
    public static boolean presses(net.minecraft.world.level.block.state.BlockState state) {
        return state.getBlock() instanceof ButtonBlock || state.getBlock() instanceof LeverBlock;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Sparrow sparrow)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> {
                tag.remove(SPARROW);
                tag.remove(BUTTON);
                tag.remove(DIMENSION);
                Links.forget(tag);
            });
            say(player, "borrado", ChatFormatting.YELLOW);
            peep(player.level(), player, 0.7f);
            return InteractionResult.SUCCESS;
        }
        if (!player.getUUID().equals(sparrow.owner())) {
            say(player, "ajeno", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        Links.edit(held, tag -> {
            tag.putUUID(SPARROW, sparrow.getUUID());
            Links.name(tag, sparrow);
        });
        say(player, buttonOf(held) == null ? "gorrion" : "listo", ChatFormatting.GREEN, Links.to(held, "gorrion"));
        sparrow.playAmbientSound();
        peep(player.level(), player, 1.8f);
        return InteractionResult.SUCCESS;
    }

    /** Clic en un botón con el silbato: lo apunta (lo llama el evento, antes de que el botón se pulse). */
    public static InteractionResult pickButton(Player player, Level level, InteractionHand hand, BlockPos pos) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof TubeWhistleItem) || !presses(level.getBlockState(pos))) {
            return InteractionResult.PASS;
        }
        // El botón ya apuntado se deja pulsar con normalidad.
        if (pos.equals(buttonOf(held)) && level.dimension().location().toString().equals(data(held).getString(DIMENSION))) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> {
                tag.putLong(BUTTON, pos.asLong());
                tag.putString(DIMENSION, level.dimension().location().toString());
            });
            String what = level.getBlockState(pos).getBlock() instanceof LeverBlock ? "palanca" : "boton";
            if (sparrowOf(held) == null) say(player, what, ChatFormatting.GREEN);
            else say(player, what + "_a", ChatFormatting.GREEN, Links.to(held, "gorrion"));
            peep(level, player, 1.4f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            peep(server, player, 2f);
            player.getCooldowns().addCooldown(this, 20);
            blow(server, player, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void blow(ServerLevel level, Player player, ItemStack stack) {
        UUID id = sparrowOf(stack);
        BlockPos button = buttonOf(stack);
        if (id == null || button == null) {
            say(player, id == null ? "sin_gorrion" : "sin_boton", ChatFormatting.YELLOW);
            return;
        }
        if (!level.dimension().location().toString().equals(data(stack).getString(DIMENSION))
                || !(level.getEntity(id) instanceof Sparrow sparrow) || !sparrow.isAlive()) {
            say(player, "lejos", ChatFormatting.RED);
            return;
        }
        if (!player.getUUID().equals(sparrow.owner())) {
            say(player, "ajeno", ChatFormatting.RED);
            return;
        }
        if (!level.hasChunkAt(button) || !presses(level.getBlockState(button))) {
            say(player, "no_boton", ChatFormatting.RED);
            return;
        }
        // Sentado solo atiende palancas que tenga muy cerca.
        if (level.getBlockState(button).getBlock() instanceof LeverBlock && sparrow.satDown()
                && sparrow.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(button)) > SITTING_REACH) {
            say(player, "sentado_lejos", ChatFormatting.RED);
            return;
        }
        sparrow.errand(button);
    }
}
