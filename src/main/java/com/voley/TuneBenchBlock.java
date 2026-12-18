package com.voley;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa de pelotas: abre la interfaz para ajustar la física y pintar las franjas. */
public class TuneBenchBlock extends Block {
    public TuneBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) player.openMenu(Voley.benchProvider(level, pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
