package com.voley;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Caseta de pájaro, sobre el suelo (con un poste) o colgada de una pared. Su ave entra de noche, o al mandarla
 * quedarse cerca. Clic con la mano vacía: sale. Al romperla, el objeto recuerda a su ave.
 */
public class BirdHouseBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty WALL = BooleanProperty.create("wall");
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");
    public static final EnumProperty<BirdHouseWood> WOOD = EnumProperty.create("wood", BirdHouseWood.class);

    private static final VoxelShape FLOOR = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape NORTH = Block.box(1, 1, 4, 15, 16, 16);
    private static final VoxelShape SOUTH = Block.box(1, 1, 0, 15, 16, 12);
    private static final VoxelShape EAST = Block.box(0, 1, 1, 12, 16, 15);
    private static final VoxelShape WEST = Block.box(4, 1, 1, 16, 16, 15);

    public BirdHouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WALL, false)
                .setValue(OCCUPIED, false).setValue(WOOD, BirdHouseWood.NATURAL));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(BirdHouseBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WALL, OCCUPIED, WOOD);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) return null;
        BlockState state = face == Direction.UP
                ? defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                : defaultBlockState().setValue(FACING, face).setValue(WALL, true);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction support = state.getValue(WALL) ? state.getValue(FACING).getOpposite() : Direction.DOWN;
        BlockPos at = pos.relative(support);
        return !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? super.updateShape(state, direction, neighbor, level, pos, neighborPos)
                : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!state.getValue(WALL)) return FLOOR;
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Por donde entra el ave. */
    public static Vec3 door(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return new Vec3(pos.getX() + 0.5 + facing.getStepX() * 0.8, pos.getY() + 0.35, pos.getZ() + 0.5 + facing.getStepZ() * 0.8);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BirdHouseBlockEntity house) {
            house.link(Links.data(stack));
        }
    }

    /** Con tablones o troncos en la mano, la caseta se rehace con esa madera y gasta uno (salvo en creativo). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        BirdHouseWood wood = BirdHouseWood.of(stack);
        if (wood == null || wood == state.getValue(WOOD)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(WOOD, wood), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 1.2f);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BirdHouseBlockEntity house) house.knock(player);
        return InteractionResult.CONSUME;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (!(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BirdHouseBlockEntity house)) {
            return List.of(new ItemStack(Voley.BIRDHOUSE_ITEM));
        }
        // Sin botín de bloques el objeto no saldría: el ave se queda en el mundo.
        if (params.getLevel().getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) house.capture();
        return List.of(drop(house));
    }

    private static ItemStack drop(BirdHouseBlockEntity house) {
        ItemStack stack = new ItemStack(Voley.BIRDHOUSE_ITEM);
        CompoundTag link = house.data();
        if (!link.isEmpty()) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(link));
        BirdHouseWood wood = house.getBlockState().getValue(WOOD);
        if (wood != BirdHouseWood.NATURAL) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(WOOD, wood));
        }
        // El icono enseña la madera y, con el ave dentro, sus ojos.
        int model = wood.ordinal() * 2 + (link.contains(BirdHouseItem.STORED) ? 1 : 0);
        if (model > 0) stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(model));
        return stack;
    }

    /** La rompe un jugador: el ave que esté dentro se va con el objeto, también en creativo. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BirdHouseBlockEntity house
                && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            house.capture();
            // En creativo no hay botín: se suelta aquí para no perder al ave.
            if (player.isCreative() && house.data().contains(BirdHouseItem.STORED)) popResource(level, pos, drop(house));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BirdHouseBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Voley.BIRDHOUSE_BE, BirdHouseBlockEntity::serverTick);
    }
}
