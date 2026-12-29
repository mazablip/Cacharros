package com.voley;

import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
 * Silbato: clic a un delfín y clic a una valla con red o a una pelota. Con la red, el delfín mide su fuerza para que
 * la pelota pase por encima; con la pelota, solo juega con ella. Se pueden tener las dos. El delfín elegido se queda
 * en el silbato, así que después basta con tocar la red o la pelota. Lo asociado brilla mientras se lleva en la mano.
 * Shift + clic al delfín olvida las dos cosas.
 */
public class WhistleItem extends Item {
    private static final String DOLPHIN = "Dolphin";
    private static final String NET = "Net";
    private static final String BALL = "Ball";

    public WhistleItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static UUID dolphinOf(ItemStack stack) {
        return Links.uuid(stack, DOLPHIN);
    }

    public static UUID netOf(ItemStack stack) {
        return Links.uuid(stack, NET);
    }

    public static UUID ballOf(ItemStack stack) {
        return Links.uuid(stack, BALL);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (dolphinOf(stack) != null) {
            lines.add(Component.translatable("item.voley.asociado", Links.to(stack, "delfin")).withStyle(ChatFormatting.AQUA));
        }
        if (netOf(stack) != null) lines.add(Component.translatable("item.voley.whistle.con_red").withStyle(ChatFormatting.AQUA));
        if (ballOf(stack) != null) lines.add(Component.translatable("item.voley.whistle.con_pelota").withStyle(ChatFormatting.AQUA));
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.voley.whistle.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        Links.refresh(stack, level, holder, dolphinOf(stack));
    }

    private static void say(Player player, String key, ChatFormatting color, Object... args) {
        player.displayClientMessage(Component.translatable("message.voley.whistle." + key, args).withStyle(color), true);
    }

    private static void peep(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 0.8f, pitch);
    }

    private static void cheer(ServerLevel level, VoleyDolphin dolphin) {
        level.sendParticles(ParticleTypes.NOTE, dolphin.getX(), dolphin.getY() + 1, dolphin.getZ(), 6, 0.4, 0.3, 0.4, 1);
        level.playSound(null, dolphin.blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.NEUTRAL, 1f, 1.3f);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof VoleyDolphin dolphin)) return InteractionResult.PASS;
        if (!(player.level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        // En creativo llega una copia de la pila: hay que escribir en la de la mano.
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            dolphin.setNet(null);
            dolphin.setBall(null);
            Links.edit(held, tag -> {
                tag.remove(DOLPHIN);
                tag.remove(NET);
                tag.remove(BALL);
                Links.forget(tag);
            });
            say(player, "borrada", ChatFormatting.YELLOW);
            peep(server, dolphin.blockPosition(), 0.7f);
            return InteractionResult.SUCCESS;
        }
        // Una red o pelota elegidas antes que el delfín se le dan ahora.
        boolean waiting = dolphinOf(held) == null;
        if (waiting && netOf(held) != null) dolphin.setNet(netOf(held));
        if (waiting && ballOf(held) != null) dolphin.setBall(ballOf(held));
        Links.edit(held, tag -> {
            tag.putUUID(DOLPHIN, dolphin.getUUID());
            put(tag, NET, dolphin.netId());
            put(tag, BALL, dolphin.ballId());
            Links.name(tag, dolphin);
        });
        say(player, "asociado", ChatFormatting.GREEN, Links.to(held, "delfin"));
        peep(server, dolphin.blockPosition(), 1.4f);
        cheer(server, dolphin);
        return InteractionResult.SUCCESS;
    }

    private static void put(CompoundTag tag, String key, UUID id) {
        if (id == null) tag.remove(key);
        else tag.putUUID(key, id);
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
        peep(server, pos, 1.4f);
        NetEffects.burst(server, found.postA(), found.postB(), Voley.rgb(found.color()), 0.5, 1);
        give(player, context.getItemInHand(), NET, found.getUUID(), "red");
        return InteractionResult.SUCCESS;
    }

    /** Clic a una pelota con el silbato: el delfín elegido solo jugará con ella. */
    static void pickBall(Player player, ItemStack held, BallEntity ball) {
        peep(ball.level(), ball.blockPosition(), 1.4f);
        give(player, held, BALL, ball.ensureMark(), "pelota");
    }

    /** Apunta la red o la pelota en el silbato y, si ya hay delfín, se la da. */
    private static void give(Player player, ItemStack held, String key, UUID id, String what) {
        ServerLevel server = (ServerLevel) player.level();
        UUID chosen = dolphinOf(held);
        VoleyDolphin dolphin = chosen != null && server.getEntity(chosen) instanceof VoleyDolphin found ? found : null;
        Links.edit(held, tag -> {
            // Sin el delfín a mano, queda a la espera del siguiente que se toque.
            if (dolphin == null) {
                tag.remove(DOLPHIN);
                Links.forget(tag);
            } else {
                Links.name(tag, dolphin);
            }
            tag.putUUID(key, id);
        });
        if (dolphin == null) {
            say(player, what, ChatFormatting.AQUA);
            return;
        }
        if (key.equals(NET)) dolphin.setNet(id);
        else dolphin.setBall(id);
        say(player, what + "_a", ChatFormatting.GREEN, Links.to(held, "delfin"));
        cheer(server, dolphin);
    }
}
