package com.palana.babylonmod.block.custom;

import com.palana.babylonmod.block.ModBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A bronze torch or brazier with a fire that a right click lights and puts out. Lit, it gives
 * light a little under a torch's. Its fire is a block of its own in the space above it, see
 * BrazierFlameBlock.
 */
public class BrazierBlock extends Block {
    public static final BooleanProperty LIT = Properties.LIT;
    /** A torch is 14. At 15 the room looked floodlit and at 11 it was too dim. */
    public static final int LIGHT = 13;

    private final VoxelShape shape;
    /** How high the flame stands above the bottom of the block, and how wide it is, in blocks. */
    private final double flameHeight, flameWidth;
    /** Which flame it has, see BrazierFlameBlock.KIND. */
    private final int kind;

    public BrazierBlock(Settings settings, VoxelShape shape, int kind, double flameHeight, double flameWidth) {
        super(settings.luminance(state -> state.get(LIT) ? LIGHT : 0));
        this.shape = shape;
        this.kind = kind;
        this.flameHeight = flameHeight;
        this.flameWidth = flameWidth;
        setDefaultState(getStateManager().getDefaultState().with(LIT, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shape;
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand,
            BlockHitResult hit) {
        if (!world.isClient) {
            boolean lit = !state.get(LIT);
            world.setBlockState(pos, state.with(LIT, lit), Block.NOTIFY_ALL);
            world.playSound(null, pos, lit ? SoundEvents.ITEM_FLINTANDSTEEL_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS, lit ? 1.0f : 0.5f, 1.0f);
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient) {
            lightAbove(world, pos, state.get(LIT));
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient && !newState.isOf(this)) {
            lightAbove(world, pos, false);
        }
    }

    /** The fire is lost if something is built in its place; it comes back when that is cleared. */
    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos,
            boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        if (!world.isClient && state.get(LIT)) {
            lightAbove(world, pos, true);
        }
    }

    /** Puts the fire in the space above, or takes it away. Nothing else up there is touched. */
    private void lightAbove(World world, BlockPos pos, boolean lit) {
        BlockPos above = pos.up();
        BlockState there = world.getBlockState(above);
        BlockState fire = ModBlocks.BRAZIER_FLAME.getDefaultState().with(BrazierFlameBlock.KIND, kind);
        // an unseen light block there is one an earlier version of this block left
        boolean ours = there.isOf(Blocks.LIGHT) || there.isOf(ModBlocks.BRAZIER_FLAME);
        if (lit && (there.isAir() || ours) && there != fire) {
            world.setBlockState(above, fire, Block.NOTIFY_ALL);
        } else if (!lit && ours) {
            world.setBlockState(above, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) {
            return;
        }
        double y = pos.getY() + flameHeight + 0.25;
        // only a thin wisp of smoke now and then, straight up from the tip of the flame
        if (random.nextInt(8) == 0) {
            world.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, y + flameWidth * 0.5, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(24) == 0) {
            world.playSound(pos.getX() + 0.5, y, pos.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                    SoundCategory.BLOCKS, 0.4f + random.nextFloat() * 0.3f, random.nextFloat() * 0.7f + 0.6f, false);
        }
    }
}
