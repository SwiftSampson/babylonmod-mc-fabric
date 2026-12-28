package com.palana.babylonmod.block.custom;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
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
 * Two blocks placed as one: the left and right gate borders side by side, with one of the Ishtar
 * gate animals drawn small between their gold strips.
 *
 * Placing it puts down both blocks, the one clicked and the one to its right. Right clicking it,
 * with this block or an empty hand, steps through the eight animals. The next one placed starts as
 * the animal last chosen, so a run of the same animal needs choosing only once.
 *
 * The order of the animals is repeated in tools/gate/GenGateAnimals.java, which makes the textures
 * and models, and has to stay the same in both.
 */
public class GateBorderAnimalBlock extends HorizontalFacingBlock {
    private static final String[] NAMES = { "White dragon, facing left", "White dragon, facing right",
            "Gold dragon, facing left", "Gold dragon, facing right", "White aurochs, facing left",
            "White aurochs, facing right", "Gold aurochs, facing left", "Gold aurochs, facing right" };

    /** Even numbers face left and the one after each faces right. */
    public static final IntProperty ANIMAL = IntProperty.of("animal", 0, NAMES.length - 1);
    /** The second block of the pair, to the right of the first as seen from the front. */
    public static final BooleanProperty SECOND = BooleanProperty.of("second");

    /** The animal each player chose last, which their next block starts as. */
    private static final Map<UUID, Integer> CHOSEN = new ConcurrentHashMap<>();

    public GateBorderAnimalBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ANIMAL, 0).with(SECOND, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANIMAL, SECOND);
    }

    /** Where the other block of the pair is. */
    private static BlockPos other(BlockPos pos, BlockState state) {
        Direction right = state.get(FACING).rotateYCounterclockwise();
        return pos.offset(state.get(SECOND) ? right.getOpposite() : right);
    }

    private boolean paired(BlockState state, BlockState partner) {
        return partner.isOf(this) && partner.get(FACING) == state.get(FACING) && partner.get(SECOND) != state.get(SECOND);
    }

    /** The front faces whoever places it, and it only goes where there is room for both blocks. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        PlayerEntity player = context.getPlayer();
        BlockState state = getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(ANIMAL, player == null ? 0 : CHOSEN.getOrDefault(player.getUuid(), 0));
        BlockPos second = other(context.getBlockPos(), state);
        World world = context.getWorld();
        return world.isInBuildLimit(second) && world.getBlockState(second).canReplace(context) ? state : null;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!world.isClient && !state.get(SECOND)) {
            world.setBlockState(other(pos, state), state.with(SECOND, true), Block.NOTIFY_ALL);
        }
    }

    /** Taking out either block takes the other with it. */
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (world.isClient || moved || newState.isOf(this)) {
            return;
        }
        BlockPos partner = other(pos, state);
        if (paired(state, world.getBlockState(partner))) {
            world.setBlockState(partner, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
        }
    }

    /** Steps both blocks on to the next animal. */
    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && !held.isOf(asItem())) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        int animal = (state.get(ANIMAL) + 1) % NAMES.length;
        world.setBlockState(pos, state.with(ANIMAL, animal), Block.NOTIFY_ALL);
        BlockPos partner = other(pos, state);
        BlockState beside = world.getBlockState(partner);
        if (paired(state, beside)) {
            world.setBlockState(partner, beside.with(ANIMAL, animal), Block.NOTIFY_ALL);
        }
        CHOSEN.put(player.getUuid(), animal);
        player.sendMessage(Text.literal(NAMES[animal]), true);
        return ActionResult.CONSUME;
    }

    /** Turned over, the two blocks change places and the animal faces the other way. */
    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) {
            return state;
        }
        return state.with(FACING, mirror.apply(state.get(FACING))).with(SECOND, !state.get(SECOND))
                .with(ANIMAL, state.get(ANIMAL) ^ 1);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("Two blocks wide: places the block to its right as well.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Right click it to step through the animals.").formatted(Formatting.GRAY));
    }
}
