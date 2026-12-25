package com.voley;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Línea de tiza pintada sobre el suelo: sin colisión y una sola por bloque. {@code axis} es la dirección en la que
 * corre; {@code side} la coloca en un borde o en el medio del eje perpendicular.
 */
public class ChalkLineBlock extends Block {
    /** Posición a lo ancho: hacia las coordenadas menores, en el medio o hacia las mayores. */
    public enum Side implements StringRepresentable {
        MIN, CENTER, MAX;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Side> SIDE = EnumProperty.create("side", Side.class);

    /** Ocupa todo el bloque al apuntar, para poder borrarla mirando a cualquier punto del suelo. */
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);

    public ChalkLineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(SIDE, Side.CENTER));
    }

    /**
     * Tercio del bloque al que apunta el jugador, visto desde donde mira: izquierda, medio o derecha.
     * El resultado va en coordenadas del mundo.
     */
    public static Side sideFor(Direction facing, Vec3 hit, BlockPos pos) {
        Direction right = facing.getClockWise();
        double toRight = (hit.x - pos.getX() - 0.5) * right.getStepX() + (hit.z - pos.getZ() - 0.5) * right.getStepZ();
        if (Math.abs(toRight) < 1.0 / 6) return Side.CENTER;
        boolean positive = (toRight > 0) == (right.getAxisDirection() == Direction.AxisDirection.POSITIVE);
        return positive ? Side.MAX : Side.MIN;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, SIDE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
}
