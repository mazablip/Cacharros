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

    /** Resultado de unir dos postes. */
    public enum Check {
        OK, SAME, ALIGN, NEAR, FAR
    }

    public static Check check(BlockPos a, BlockPos b) {
        if (a.equals(b)) return Check.SAME;
        boolean alongX = a.getZ() == b.getZ();
        boolean alongZ = a.getX() == b.getX();
        if (a.getY() != b.getY() || alongX == alongZ) return Check.ALIGN;
        int distance = Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ());
        if (distance < 2) return Check.NEAR;
        if (distance > Voley.MAX_LENGTH) return Check.FAR;
        return Check.OK;
    }

    private static void say(ServerPlayer player, String key, ChatFormatting format) {
        player.displayClientMessage(Component.translatable("message.voley." + key).withStyle(format), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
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
            server.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.6f, 1.6f);
            NetEffects.select(server, pos, Voley.rgb(color));
            return InteractionResult.SUCCESS;
        }
        BlockPos a = first.pos();
        if (a.equals(pos)) {
            Voley.SELECTIONS.remove(player.getUUID());
            say(player, "cancelada", ChatFormatting.YELLOW);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.2, 0.1, 0.2, 0.02);
            server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.6f);
            return InteractionResult.SUCCESS;
        }
        Check result = check(a, pos);
        if (result != Check.OK) {
            say(player, result == Check.ALIGN ? "alineadas" : result == Check.NEAR ? "cerca" : "lejos", ChatFormatting.RED);
            server.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
            return InteractionResult.SUCCESS;
        }
        Voley.createNet(server, a, pos.immutable(), color);
        NetEffects.burst(server, a, pos, Voley.rgb(color), 1.0, 1);
        Voley.SELECTIONS.remove(player.getUUID());
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        say(player, "creada", ChatFormatting.GREEN);
        server.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.2f, 1f);
        server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8f, 1.6f);
        return InteractionResult.SUCCESS;
    }
}
