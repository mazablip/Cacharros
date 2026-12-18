package com.voley;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Pelota de vóley en objeto: se suelta en el suelo o se lanza al aire para sacar. */
public class BallItem extends Item {
    private final DyeColor color;
    private final boolean custom;

    public BallItem(DyeColor color, boolean custom) {
        super(custom ? new Item.Properties().stacksTo(16).component(Voley.STRIPES, BallStripes.DEFAULT)
                : new Item.Properties().stacksTo(16));
        this.color = color;
        this.custom = custom;
    }

    /** Pelota con tres franjas de colores propios. */
    public boolean isCustom() {
        return custom;
    }

    public DyeColor color() {
        return color;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 4; i++) {
            lines.add(Component.translatable("item.voley.ball.ayuda" + i).withStyle(ChatFormatting.GRAY));
        }
        BallTune tune = stack.get(Voley.TUNE);
        if (tune != null && !tune.isDefault()) {
            for (int profile = 0; profile < 2; profile++) {
                lines.add(Component.translatable("item.voley.ball.ajuste" + profile,
                        tune.v().get(BallTune.index(profile, BallTune.WEIGHT)),
                        tune.v().get(BallTune.index(profile, BallTune.SLIDE)),
                        tune.v().get(BallTune.index(profile, BallTune.AIR))).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Vec3 at = context.getClickLocation().add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(0.21));
        Voley.spawnBall(level, at, Vec3.ZERO, context.getItemInHand());
        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) context.getItemInHand().shrink(1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8f, 1.4f);
        return InteractionResult.CONSUME;
    }

    /** En el aire: saque, la pelota sale suave hacia delante y arriba, a la altura de la cabeza. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 look = player.getLookAngle();
            Vec3 at = player.getEyePosition().add(look.scale(0.5)).add(0, -0.1, 0);
            Voley.spawnBall(level, at, new Vec3(look.x * 0.2, 0.3, look.z * 0.2).add(player.getDeltaMovement().multiply(1, 0, 1)), stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8f, 1.5f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
