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
    /** El marcador ocupa dos bloques: LEFT (con los datos) y RIGHT, vistos desde delante. */
    public enum Part implements net.minecraft.util.StringRepresentable {
        LEFT("left"), RIGHT("right");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Part> PART =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("part", Part.class);
    public static final DirectionProperty FACING = net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;
    private static final VoxelShape NS = Block_box(0, 0, 5, 16, 12, 11);
    private static final VoxelShape EW = Block_box(5, 0, 0, 11, 12, 16);

    private static VoxelShape Block_box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return net.minecraft.world.level.block.Block.box(x0, y0, z0, x1, y1, z1);
    }

    public ScoreboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.LEFT));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(ScoreboardBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos other = context.getClickedPos().relative(facing.getCounterClockWise());
        if (!context.getLevel().getBlockState(other).canBeReplaced(context)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, Part.LEFT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) level.setBlock(pos.relative(state.getValue(FACING).getCounterClockWise()), state.setValue(PART, Part.RIGHT), 3);
    }

    /** Posición de la otra mitad. */
    private static BlockPos partner(BlockState state, BlockPos pos) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        return state.getValue(PART) == Part.LEFT ? pos.relative(right) : pos.relative(right.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (neighborPos.equals(partner(state, pos)) && !(neighbor.is(this) && neighbor.getValue(PART) != state.getValue(PART))) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /**
     * El objeto solo sale de la mitad izquierda (tabla de botín). En creativo, al romper la derecha hay que quitar
     * la izquierda sin que suelte nada.
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(PART) == Part.RIGHT) {
            BlockPos left = partner(state, pos);
            if (level.getBlockState(left).is(this)) {
                level.setBlock(left, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                        net.minecraft.world.level.block.Block.UPDATE_ALL | net.minecraft.world.level.block.Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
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
        return state.getValue(PART) == Part.LEFT ? new ScoreboardBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Voley.SCORE_BE, ScoreboardBlockEntity::serverTick);
    }

    /** 1 = izquierda, 2 = derecha, 0 = centro, vistos desde delante. state/pos son los de la mitad izquierda. */
    public static int sideOf(BlockState state, BlockPos pos, Vec3 location) {
        Direction right = state.getValue(FACING).getCounterClockWise();
        double cx = pos.getX() + 0.5 + right.getStepX() * 0.5;
        double cz = pos.getZ() + 0.5 + right.getStepZ() * 0.5;
        double u = (location.x - cx) * right.getStepX() + (location.z - cz) * right.getStepZ();
        return u < -0.2 ? 1 : u > 0.2 ? 2 : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState clicked, Level level, BlockPos clickedPos, Player player, BlockHitResult hit) {
        if (hit.getDirection() != clicked.getValue(FACING)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = clicked.getValue(PART) == Part.LEFT ? clickedPos : partner(clicked, clickedPos);
        BlockState state = level.getBlockState(pos);
        if (!state.is(this) || !(level.getBlockEntity(pos) instanceof ScoreboardBlockEntity be)) return InteractionResult.PASS;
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
