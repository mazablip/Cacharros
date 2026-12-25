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
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tiza: clic derecho en el suelo pinta una línea en la dirección en la que mira el jugador, en el borde izquierdo,
 * en el medio o en el borde derecho según dónde apunte. Las líneas que se tocan en un borde se unen solas, salvo que
 * se pinten con shift; shift + clic sobre una línea la separa o la vuelve a unir. Con shift y la mano vacía se borra.
 * Encantada con "Rúnico" pinta runas en vez de líneas (ver {@link RuneCircle}).
 */
public class ChalkItem extends Item {
    public ChalkItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        for (int i = 1; i <= 5; i++) lines.add(Component.translatable("item.voley.chalk.ayuda" + i).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // Ese bloque ya tiene su línea: con shift se separa de las vecinas o se vuelve a unir.
        BlockPos clicked = context.getClickedPos();
        BlockState existing = level.getBlockState(clicked);
        if (existing.is(Voley.CHALK_LINE)) {
            if (!player.isShiftKeyDown() || !player.mayUseItemAt(clicked, Direction.UP, context.getItemInHand())) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                BlockState toggled = existing.cycle(ChalkLineBlock.JOINED);
                level.setBlockAndUpdate(clicked, ChalkLineBlock.connect(toggled, level, clicked));
                level.playSound(null, clicked, SoundEvents.CALCITE_HIT, SoundSource.BLOCKS, 0.8f, 1.7f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (existing.is(Voley.CHALK_RUNE)) return InteractionResult.FAIL;
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.replacingClickedOnBlock() && context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        BlockPos pos = place.getClickedPos();
        if (!place.canPlace() || level.getBlockState(pos).is(Voley.CHALK_LINE)
                || level.getBlockState(pos).is(Voley.CHALK_RUNE) || !level.getFluidState(pos).isEmpty()
                || !player.mayUseItemAt(pos, Direction.UP, context.getItemInHand())) return InteractionResult.FAIL;
        Direction facing = player.getDirection();
        if (EnchantmentHelper.getItemEnchantmentLevel(Voley.runicoHolder(level.registryAccess()), context.getItemInHand()) > 0) {
            BlockState rune = Voley.CHALK_RUNE.defaultBlockState().setValue(ChalkRuneBlock.FACING, facing)
                    .setValue(ChalkRuneBlock.GLYPH, level.random.nextInt(4));
            if (!rune.canSurvive(level, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, rune);
                level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6f, 1.3f);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        BlockState state = Voley.CHALK_LINE.defaultBlockState()
                .setValue(ChalkLineBlock.AXIS, facing.getAxis())
                .setValue(ChalkLineBlock.SIDE, ChalkLineBlock.sideFor(facing, context.getClickLocation(), pos))
                .setValue(ChalkLineBlock.JOINED, !player.isShiftKeyDown());
        state = ChalkLineBlock.connect(state, level, pos);
        if (!state.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state);
            level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6f, 1.7f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
