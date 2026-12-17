package com.voley;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/** Red de vóley: clic en una valla, clic en otra, y se tiende la red entre las dos. */
public class NetItem extends Item {
    private final DyeColor color;

    public NetItem(DyeColor color) {
        super(new Item.Properties().stacksTo(16));
        this.color = color;
    }

    public DyeColor color() {
        return color;
    }

    static boolean isPost(BlockState state) {
        return state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS);
    }

    private static void say(ServerPlayer player, String key, ChatFormatting format) {
        player.displayClientMessage(Component.translatable("message.voley." + key).withStyle(format), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.voley.net.ayuda1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.voley.net.ayuda2").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!isPost(level.getBlockState(pos))) return InteractionResult.PASS;
        if (level.isClientSide || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ServerLevel server = (ServerLevel) level;

        Voley.Selection first = Voley.SELECTIONS.get(player.getUUID());
        if (first == null || !first.level().equals(server.dimension()) || !isPost(server.getBlockState(first.pos()))) {
            Voley.SELECTIONS.put(player.getUUID(), new Voley.Selection(server.dimension(), pos.immutable()));
            say(player, "primera", ChatFormatting.AQUA);
            server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
            return InteractionResult.SUCCESS;
        }
        BlockPos a = first.pos();
        if (a.equals(pos)) {
            Voley.SELECTIONS.remove(player.getUUID());
            say(player, "cancelada", ChatFormatting.YELLOW);
            return InteractionResult.SUCCESS;
        }
        boolean alongX = a.getZ() == pos.getZ();
        boolean alongZ = a.getX() == pos.getX();
        if (a.getY() != pos.getY() || alongX == alongZ) {
            say(player, "alineadas", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        int distance = Math.abs(a.getX() - pos.getX()) + Math.abs(a.getZ() - pos.getZ());
        if (distance < 2) {
            say(player, "cerca", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        if (distance > Voley.MAX_LENGTH) {
            say(player, "lejos", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        Voley.createNet(server, a, pos.immutable(), color);
        Voley.SELECTIONS.remove(player.getUUID());
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        say(player, "creada", ChatFormatting.GREEN);
        server.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.2f, 1f);
        server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8f, 1.6f);
        return InteractionResult.SUCCESS;
    }
}
