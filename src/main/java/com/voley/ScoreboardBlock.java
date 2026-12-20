package com.voley;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Marcador de medio bloque (16 x 12 x 6 píxeles). Clic derecho en el tercio izquierdo o derecho de la cara
 * suma un punto; con Shift resta; Shift + clic en el centro abre los ajustes.
 */
public class ScoreboardBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
    private static final VoxelShape NS = Block_box(0, 0, 5, 16, 12, 11);
    private static final VoxelShape EW = Block_box(5, 0, 0, 11, 12, 16);

    private static VoxelShape Block_box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return net.minecraft.world.level.block.Block.box(x0, y0, z0, x1, y1, z1);
    }

    public ScoreboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(ScoreboardBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ScoreboardBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Voley.SCORE_BE, ScoreboardBlockEntity::serverTick);
    }

    /** 1 = izquierda, 2 = derecha, 0 = centro, vistos desde delante. */
    public static int sideOf(BlockState state, BlockPos pos, Vec3 location) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        double u = (location.x - pos.getX() - 0.5) * right.getStepX() + (location.z - pos.getZ() - 0.5) * right.getStepZ();
        return u < -1.0 / 6 ? 1 : u > 1.0 / 6 ? 2 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(FACING)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ScoreboardBlockEntity be)) return InteractionResult.PASS;
        int side = sideOf(state, pos, hit.getLocation());
        if (side == 0) {
            if (player.isShiftKeyDown()) {
                ContainerData data = new ContainerData() {
                    @Override
                    public int get(int index) {
                        return be.get(index);
                    }

                    @Override
                    public void set(int index, int value) {
                        be.set(index, value);
                    }

                    @Override
                    public int getCount() {
                        return ScoreboardBlockEntity.COUNT;
                    }
                };
                player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                        new ScoreboardMenu(id, inventory, data, ContainerLevelAccess.create(level, pos)),
                        Component.translatable("container.voley.scoreboard")));
            } else {
                player.displayClientMessage(Component.translatable("message.voley.scoreboard.ayuda"), true);
            }
            return InteractionResult.CONSUME;
        }
        int delta = player.isShiftKeyDown() ? -1 : 1;
        if (be.add(side, delta)) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.8f, delta > 0 ? 1.4f : 0.9f);
        } else if (delta > 0 && be.winner != 0) {
            player.displayClientMessage(Component.translatable("message.voley.scoreboard.terminado"), true);
        }
        return InteractionResult.CONSUME;
    }
}
