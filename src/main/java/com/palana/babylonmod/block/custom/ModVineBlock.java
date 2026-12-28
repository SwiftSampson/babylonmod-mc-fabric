package com.palana.babylonmod.block.custom;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.VineBlock;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/**
 * A vine for decorating, with two ways of sitting in the world:
 * <ul>
 * <li>flat against up to four walls and the ceiling, like the vanilla vine (place it against a wall);</li>
 * <li>hanging freely as a curtain (place it on the underside of a block, or under a hanging piece).</li>
 * </ul>
 * Unlike the vanilla vine it never spreads, and it clings to any block that has a collision shape (the mod's
 * arches, fences, peaks and leaves included), not only to full cube faces. The lowest piece of a column has
 * {@code tip=true} so it can show a ragged end.
 * <p>
 * A flat piece also records which of its neighbours carry the same vine on the same wall ({@code c_up} and the
 * four {@code c_<compass>} properties, with {@code tip} doing the job for the piece below). The blockstate file
 * uses them to thin the leaves out on the open sides, so a patch of vine has a ragged, grown outline instead
 * of square block edges.
 */
public class ModVineBlock extends Block {
    public static final BooleanProperty HANGING = BooleanProperty.of("hanging");
    public static final BooleanProperty TIP = BooleanProperty.of("tip");
    public static final BooleanProperty C_UP = BooleanProperty.of("c_up");
    public static final BooleanProperty C_NORTH = BooleanProperty.of("c_north");
    public static final BooleanProperty C_EAST = BooleanProperty.of("c_east");
    public static final BooleanProperty C_SOUTH = BooleanProperty.of("c_south");
    public static final BooleanProperty C_WEST = BooleanProperty.of("c_west");
    private static final Map<Direction, BooleanProperty> LINKS = Map.of(Direction.UP, C_UP, Direction.NORTH, C_NORTH,
            Direction.EAST, C_EAST, Direction.SOUTH, C_SOUTH, Direction.WEST, C_WEST);
    private static final Map<Direction, BooleanProperty> FACES = VineBlock.FACING_PROPERTIES;

    private static final VoxelShape HANGING_SHAPE = Block.createCuboidShape(2, 0, 2, 14, 16, 14);
    private static final VoxelShape UP_SHAPE = Block.createCuboidShape(0, 15, 0, 16, 16, 16);
    private static final VoxelShape EAST_SHAPE = Block.createCuboidShape(15, 0, 0, 16, 16, 16);
    private static final VoxelShape WEST_SHAPE = Block.createCuboidShape(0, 0, 0, 1, 16, 16);
    private static final VoxelShape SOUTH_SHAPE = Block.createCuboidShape(0, 0, 15, 16, 16, 16);
    private static final VoxelShape NORTH_SHAPE = Block.createCuboidShape(0, 0, 0, 16, 16, 1);

    /**
     * @param hangingByDefault the mode a state gets when it is loaded from a save that predates the
     *                         {@code hanging} property: true for the vines that used to be hanging only.
     */
    public ModVineBlock(Settings settings, boolean hangingByDefault) {
        super(settings);
        BlockState state = getStateManager().getDefaultState().with(HANGING, hangingByDefault).with(TIP, true);
        for (BooleanProperty face : FACES.values()) {
            state = state.with(face, false);
        }
        for (BooleanProperty link : LINKS.values()) {
            state = state.with(link, false);
        }
        setDefaultState(state);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HANGING, TIP, VineBlock.UP, VineBlock.NORTH, VineBlock.EAST, VineBlock.SOUTH, VineBlock.WEST,
                C_UP, C_NORTH, C_EAST, C_SOUTH, C_WEST);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(HANGING)) {
            return HANGING_SHAPE;
        }
        VoxelShape shape = VoxelShapes.empty();
        if (state.get(VineBlock.UP)) shape = UP_SHAPE;
        if (state.get(VineBlock.NORTH)) shape = VoxelShapes.union(shape, NORTH_SHAPE);
        if (state.get(VineBlock.SOUTH)) shape = VoxelShapes.union(shape, SOUTH_SHAPE);
        if (state.get(VineBlock.EAST)) shape = VoxelShapes.union(shape, EAST_SHAPE);
        if (state.get(VineBlock.WEST)) shape = VoxelShapes.union(shape, WEST_SHAPE);
        return shape.isEmpty() ? VoxelShapes.fullCube() : shape;
    }

    @Override
    public boolean isTransparent(BlockState state, BlockView world, BlockPos pos) {
        return true;
    }

    private static boolean isSolid(WorldView world, BlockPos pos) {
        return !world.getBlockState(pos).getCollisionShape(world, pos).isEmpty();
    }

    /** A hanging piece needs something solid above it, or another hanging piece of the same vine. */
    private boolean canHang(WorldView world, BlockPos pos) {
        BlockState above = world.getBlockState(pos.up());
        return (above.isOf(this) && above.get(HANGING)) || isSolid(world, pos.up());
    }

    /** A flat face holds if the block behind it is solid, or the same vine lies on that side just above. */
    private boolean holds(WorldView world, BlockPos pos, Direction side) {
        if (isSolid(world, pos.offset(side))) {
            return true;
        }
        if (side == Direction.UP) {
            return false;
        }
        BlockState above = world.getBlockState(pos.up());
        return above.isOf(this) && !above.get(HANGING) && above.get(FACES.get(side));
    }

    private static int faceCount(BlockState state) {
        int count = 0;
        for (BooleanProperty face : FACES.values()) {
            if (state.get(face)) count++;
        }
        return count;
    }

    /** Drops every flat face that has lost its support. */
    private BlockState trimmed(BlockState state, WorldView world, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> face : FACES.entrySet()) {
            if (state.get(face.getValue()) && !holds(world, pos, face.getKey())) {
                state = state.with(face.getValue(), false);
            }
        }
        return state;
    }

    /** True if the neighbour on that side is the same vine in the same mode and, when flat, on a shared wall. */
    private boolean linked(BlockState state, BlockView world, BlockPos pos, Direction side) {
        BlockState other = world.getBlockState(pos.offset(side));
        if (!other.isOf(this) || other.get(HANGING) != state.get(HANGING)) {
            return false;
        }
        if (state.get(HANGING)) {
            return true;
        }
        for (BooleanProperty face : FACES.values()) {
            if (state.get(face) && other.get(face)) {
                return true;
            }
        }
        return false;
    }

    /** Fills in {@code tip} and the neighbour links from the world. */
    private BlockState withLinks(BlockState state, BlockView world, BlockPos pos) {
        state = state.with(TIP, !linked(state, world, pos, Direction.DOWN));
        for (Map.Entry<Direction, BooleanProperty> link : LINKS.entrySet()) {
            state = state.with(link.getValue(), !state.get(HANGING) && linked(state, world, pos, link.getKey()));
        }
        return state;
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return state.get(HANGING) ? canHang(world, pos) : faceCount(trimmed(state, world, pos)) > 0;
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(HANGING)) {
            if (direction == Direction.UP && !canHang(world, pos)) {
                return Blocks.AIR.getDefaultState();
            }
            return withLinks(state, world, pos);
        }
        BlockState trimmed = direction == Direction.DOWN ? state : trimmed(state, world, pos);
        return faceCount(trimmed) > 0 ? withLinks(trimmed, world, pos) : Blocks.AIR.getDefaultState();
    }

    @Override
    public boolean canReplace(BlockState state, ItemPlacementContext context) {
        if (context.getStack().isOf(asItem())) {
            // Placing the same vine into a flat piece adds another face. A hanging piece is left alone,
            // so the new piece goes next to or under it instead.
            return !state.get(HANGING) && faceCount(state) < FACES.size();
        }
        return super.canReplace(state, context);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        BlockState existing = world.getBlockState(pos);
        boolean adding = existing.isOf(this) && !existing.get(HANGING);

        if (!adding) {
            // Under a ceiling or under a hanging piece: hang.
            BlockState above = world.getBlockState(pos.up());
            boolean underHanging = above.isOf(this) && above.get(HANGING);
            if (underHanging || (ctx.getSide() == Direction.DOWN && isSolid(world, pos.up()))) {
                return withLinks(getDefaultState().with(HANGING, true), world, pos);
            }
        }

        // Against a wall: the clicked face first, then the directions the player is looking in.
        BlockState state = adding ? existing : getDefaultState().with(HANGING, false);
        for (Direction side : ctx.getPlacementDirections()) {
            if (side == Direction.DOWN) {
                continue;
            }
            BooleanProperty face = FACES.get(side);
            if (!(adding && existing.get(face)) && holds(world, pos, side)) {
                return withLinks(state.with(face, true), world, pos);
            }
        }
        if (adding) {
            return existing;
        }
        // No wall to cling to, but there is a ceiling: hang after all.
        return canHang(world, pos) ? withLinks(getDefaultState().with(HANGING, true), world, pos) : null;
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        BlockState out = state;
        for (Direction side : Direction.Type.HORIZONTAL) {
            out = out.with(FACES.get(rotation.rotate(side)), state.get(FACES.get(side)));
            out = out.with(LINKS.get(rotation.rotate(side)), state.get(LINKS.get(side)));
        }
        return out;
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        BlockState out = state;
        for (Direction side : Direction.Type.HORIZONTAL) {
            out = out.with(FACES.get(mirror.apply(side)), state.get(FACES.get(side)));
            out = out.with(LINKS.get(mirror.apply(side)), state.get(LINKS.get(side)));
        }
        return out;
    }
}
