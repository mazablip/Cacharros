package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tiza: clic derecho en el suelo pinta una línea en la dirección en la que mira el jugador, en el borde izquierdo,
 * en el medio o en el borde derecho según dónde apunte. Con shift y la mano vacía se borra.
 */
public class ChalkItem extends Item {
    public ChalkItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 3; i++) lines.add(Component.translatable("item.voley.chalk.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // Ese bloque ya tiene su línea.
        if (level.getBlockState(context.getClickedPos()).is(Voley.CHALK_LINE)) return InteractionResult.FAIL;
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.replacingClickedOnBlock() && context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        BlockPos pos = place.getClickedPos();
        if (!place.canPlace() || level.getBlockState(pos).is(Voley.CHALK_LINE) || !level.getFluidState(pos).isEmpty()
                || !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())) return InteractionResult.FAIL;
        Direction facing = player.getDirection();
        BlockState state = Voley.CHALK_LINE.defaultBlockState()
                .setValue(ChalkLineBlock.AXIS, facing.getAxis())
                .setValue(ChalkLineBlock.SIDE, ChalkLineBlock.sideFor(facing, context.getClickLocation(), pos));
        if (!state.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state);
            level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6f, 1.7f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
