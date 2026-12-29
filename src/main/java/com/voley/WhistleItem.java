package com.voley;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Silbato: clic a un delfín y clic a una valla con red (en cualquier orden) y el delfín medirá su fuerza para que
 * la pelota pase siempre por encima de esa red. Con una pelota en vez de la red, el delfín solo juega con ella.
 * Shift + clic al delfín olvida las dos cosas.
 */
public class WhistleItem extends Item {
    private static final Map<UUID, UUID> DOLPHINS = new HashMap<>();
    private static final Map<UUID, UUID> NETS = new HashMap<>();
    private static final Map<UUID, UUID> BALLS = new HashMap<>();

    public WhistleItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.voley.whistle.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    private static void say(Player player, String key, ChatFormatting color) {
        player.displayClientMessage(Component.translatable("message.voley.whistle." + key).withStyle(color), true);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof VoleyDolphin dolphin)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) {
            dolphin.setNet(null);
            dolphin.setBall(null);
            say(player, "borrada", ChatFormatting.YELLOW);
            player.level().playSound(null, dolphin.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
            return InteractionResult.SUCCESS;
        }
        DOLPHINS.put(player.getUUID(), dolphin.getUUID());
        say(player, "delfin", ChatFormatting.AQUA);
        player.level().playSound(null, dolphin.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        link(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !NetItem.isPost(level.getBlockState(pos))) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        NetEntity found = null;
        for (NetEntity net : server.getEntitiesOfClass(NetEntity.class, new AABB(pos).inflate(Voley.MAX_LENGTH + 2, 4, Voley.MAX_LENGTH + 2))) {
            if (net.postA().equals(pos) || net.postB().equals(pos)) found = net;
        }
        if (found == null) {
            say(player, "sin_red", ChatFormatting.RED);
            return InteractionResult.SUCCESS;
        }
        NETS.put(player.getUUID(), found.getUUID());
        say(player, "red", ChatFormatting.AQUA);
        server.playSound(null, pos, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        NetEffects.burst(server, found.postA(), found.postB(), Voley.rgb(found.color()), 0.5, 1);
        link(player);
        return InteractionResult.SUCCESS;
    }

    /** Clic a una pelota con el silbato: el delfín elegido solo jugará con ella. */
    static void pickBall(Player player, BallEntity ball) {
        BALLS.put(player.getUUID(), ball.ensureMark());
        say(player, "pelota", ChatFormatting.AQUA);
        ball.level().playSound(null, ball.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        link(player);
    }

    private static void link(Player player) {
        UUID dolphinId = DOLPHINS.get(player.getUUID());
        UUID netId = NETS.get(player.getUUID());
        UUID ballId = BALLS.get(player.getUUID());
        if (dolphinId == null || (netId == null && ballId == null) || !(player.level() instanceof ServerLevel server)) return;
        if (server.getEntity(dolphinId) instanceof VoleyDolphin dolphin) {
            if (netId != null) dolphin.setNet(netId);
            if (ballId != null) dolphin.setBall(ballId);
            say(player, netId != null ? "listo" : "listo_pelota", ChatFormatting.GREEN);
            server.sendParticles(ParticleTypes.NOTE, dolphin.getX(), dolphin.getY() + 1, dolphin.getZ(), 6, 0.4, 0.3, 0.4, 1);
            server.playSound(null, dolphin.blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.NEUTRAL, 1f, 1.3f);
        }
        DOLPHINS.remove(player.getUUID());
        NETS.remove(player.getUUID());
        BALLS.remove(player.getUUID());
    }
}
