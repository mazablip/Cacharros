package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Pelota de vóley en objeto. Hay cuatro: la básica (franjas y ajustes a medida en la mesa) y tres
 * diseños fijos (Classic, Tournament y de playa) que traen ajustes de física de fábrica.
 */
public class BallItem extends Item {
    private final int design;
    private final BallTune base;

    /** design: -1 = básica; 0 a 4 = diseños fijos. */
    public BallItem(int design, BallTune base) {
        super(props(design, base));
        this.design = design;
        this.base = base;
    }

    private static Item.Properties props(int design, BallTune base) {
        Item.Properties properties = new Item.Properties().stacksTo(16).component(Voley.TUNE, base);
        if (design < 0) properties.component(Voley.STRIPES, BallStripes.DEFAULT);
        return properties;
    }

    /** Una cabeza guardada solo con el nombre pide el aspecto, como las cabezas normales. */
    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        ResolvableProfile profile = stack.get(DataComponents.PROFILE);
        if (profile != null && !profile.isResolved()) {
            profile.resolve().thenAcceptAsync(found -> stack.set(DataComponents.PROFILE, found), SkullBlockEntity.CHECKED_MAIN_THREAD_EXECUTOR);
        }
    }

    public int design() {
        return design;
    }

    /** La básica se tiñe en la mesa; las demás tienen el diseño fijo. */
    public boolean isBasic() {
        return design < 0;
    }

    public BallTune baseTune() {
        return base;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        BallTune tune = stack.getOrDefault(Voley.TUNE, base);
        {
            for (int profile = 0; profile < 2; profile++) {
                lines.add(Component.translatable("item.voley.ball.ajuste" + profile,
                        tune.v().get(BallTune.index(profile, BallTune.WEIGHT)),
                        tune.v().get(BallTune.index(profile, BallTune.SLIDE)),
                        tune.v().get(BallTune.index(profile, BallTune.AIR))).withStyle(ChatFormatting.AQUA));
            }
        }
        int pattern = stack.getOrDefault(Voley.PATTERN, 0);
        if (pattern > 0) lines.add(Component.translatable("item.voley.ball.patron", Component.translatable("pattern.voley." + pattern)).withStyle(ChatFormatting.LIGHT_PURPLE));
        ResolvableProfile head = stack.get(DataComponents.PROFILE);
        if (head != null) head.name().ifPresent(name -> lines.add(Component.literal(name).withStyle(ChatFormatting.WHITE)));
        int size = stack.getOrDefault(Voley.SIZE, 0);
        if (size > 0) lines.add(Component.translatable("item.voley.ball.tamano", size).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        float diameter = BallEntity.SIZES[Math.min(4, context.getItemInHand().getOrDefault(Voley.SIZE, 0))];
        Vec3 at = context.getClickLocation().add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(diameter / 2 + 0.01));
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
