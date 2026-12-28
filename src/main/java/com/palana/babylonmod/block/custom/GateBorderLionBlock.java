package com.palana.babylonmod.block.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A row of lions between two gate borders, made of one kind of block. Lay the blocks side by side
 * across the face of a tower: the two at the ends of the row become its borders, and the glazed
 * lions walk along the brick between them.
 *
 * A lion is two blocks long and the brick between the borders is one block shorter than the row,
 * so a row an odd number of blocks long holds a whole number of lions: one in three blocks, two in
 * five, three in seven. A row an even number long has half a lion's length to spare, and its lions
 * stand in the middle of it.
 *
 * Right clicking a row, with this block or an empty hand, turns its lions to face the other way.
 * The next row started faces the way last chosen.
 *
 * The numbering of the parts is repeated in tools/gate/GenGateAnimals.java, which makes the
 * textures and models, and has to stay the same in both.
 */
public class GateBorderLionBlock extends HorizontalFacingBlock {
    /**
     * Which picture of the row a block shows: 0 to 3 are the left end, the two that take turns
     * between the ends, and the right end, of a row an odd number of blocks long. 4 to 7 are the
     * same of a row an even number long.
     */
    public static final IntProperty PART = IntProperty.of("part", 0, 7);
    /** Whether the lions face right, as seen from the front. */
    public static final BooleanProperty RIGHT = BooleanProperty.of("right");

    /** The longest row looked for either side of a block. */
    private static final int REACH = 64;
    /** The way each player turned their lions last, which their next row starts as. */
    private static final Map<UUID, Boolean> CHOSEN = new ConcurrentHashMap<>();

    public GateBorderLionBlock(Settings settings) {
        super(settings);
        // A block on its own is a left end with no lion.
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(PART, 4).with(RIGHT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, RIGHT);
    }

    /** The front faces whoever places it. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        PlayerEntity player = context.getPlayer();
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(RIGHT, player != null && CHOSEN.getOrDefault(player.getUuid(), false));
    }

    private boolean inRow(World world, BlockPos pos, Direction facing) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(this) && state.get(FACING) == facing;
    }

    /** The blocks of the row through here, from its left end as seen from the front. Empty if this is not one. */
    private List<BlockPos> row(World world, BlockPos pos, Direction facing) {
        List<BlockPos> row = new ArrayList<>();
        if (!inRow(world, pos, facing)) {
            return row;
        }
        Direction right = facing.rotateYCounterclockwise();
        BlockPos start = pos;
        for (int i = 0; i < REACH && inRow(world, start.offset(right.getOpposite()), facing); i++) {
            start = start.offset(right.getOpposite());
        }
        for (BlockPos at = start; row.size() <= 2 * REACH && inRow(world, at, facing); at = at.offset(right)) {
            row.add(at);
        }
        return row;
    }

    /** Gives every block of a row its picture, with the lions facing one way. */
    private void draw(World world, List<BlockPos> row, Direction facing, boolean lionsRight) {
        int n = row.size(), length = n % 2 == 1 && n > 1 ? 0 : 4;
        for (int i = 0; i < n; i++) {
            int part = length + (i == 0 ? 0 : i == n - 1 ? 3 : i % 2 == 1 ? 1 : 2);
            BlockState state = getDefaultState().with(FACING, facing).with(PART, part).with(RIGHT, lionsRight);
            if (world.getBlockState(row.get(i)) != state) {
                world.setBlockState(row.get(i), state, Block.NOTIFY_LISTENERS);
            }
        }
    }

    /** A block joining a row takes up the way that row's lions face. */
    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (world.isClient || oldState.isOf(this)) {
            return;
        }
        Direction facing = state.get(FACING), right = facing.rotateYCounterclockwise();
        boolean lionsRight = state.get(RIGHT);
        for (BlockPos beside : new BlockPos[] { pos.offset(right.getOpposite()), pos.offset(right) }) {
            if (inRow(world, beside, facing)) {
                lionsRight = world.getBlockState(beside).get(RIGHT);
                break;
            }
        }
        draw(world, row(world, pos, facing), facing, lionsRight);
    }

    /** Taking a block out leaves a shorter row either side of the gap, each with its own ends. */
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (world.isClient || newState.isOf(this)) {
            return;
        }
        Direction facing = state.get(FACING), right = facing.rotateYCounterclockwise();
        for (BlockPos beside : new BlockPos[] { pos.offset(right.getOpposite()), pos.offset(right) }) {
            List<BlockPos> row = row(world, beside, facing);
            if (!row.isEmpty()) {
                draw(world, row, facing, world.getBlockState(beside).get(RIGHT));
            }
        }
    }

    /** Turns the lions of the whole row to face the other way. */
    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && !held.isOf(asItem())) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        boolean lionsRight = !state.get(RIGHT);
        draw(world, row(world, pos, state.get(FACING)), state.get(FACING), lionsRight);
        CHOSEN.put(player.getUuid(), lionsRight);
        player.sendMessage(Text.literal(lionsRight ? "Lions facing right" : "Lions facing left"), true);
        return ActionResult.CONSUME;
    }

    /** Turned over, the ends change places and the lions face the other way. */
    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) {
            return state;
        }
        int part = state.get(PART), length = part & 4, place = part & 3;
        if (place == 0 || place == 3) {
            place = 3 - place;
        } else if (length == 4) {
            // In a row an even number long, counting from the other end changes whose turn it is.
            place = 3 - place;
        }
        return state.with(FACING, mirror.apply(state.get(FACING))).with(PART, length + place).with(RIGHT, !state.get(RIGHT));
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("Lay a row: its ends become borders, with lions between.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Odd lengths fit exactly: 3, 5, 7, 9 blocks.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Right click a row to turn its lions round.").formatted(Formatting.GRAY));
    }
}
