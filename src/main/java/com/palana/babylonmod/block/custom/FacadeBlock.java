package com.palana.babylonmod.block.custom;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * A thin sheet that gives the wall behind it another face, in the same way as
 * {@link FlowerArchFacadeBlock} but for a single plain block: it lies against the block behind
 * it, can be walked through, and lets light past so the wall keeps its own light.
 */
public class FacadeBlock extends HorizontalFacingBlock {
    /** The sheet sits against the wall behind the block, the side away from its facing. */
    private static final VoxelShape[] SHEETS = new VoxelShape[4];

    static {
        SHEETS[Direction.NORTH.getHorizontal()] = Block.createCuboidShape(0, 0, 15, 16, 16, 16);
        SHEETS[Direction.SOUTH.getHorizontal()] = Block.createCuboidShape(0, 0, 0, 16, 16, 1);
        SHEETS[Direction.WEST.getHorizontal()] = Block.createCuboidShape(15, 0, 0, 16, 16, 16);
        SHEETS[Direction.EAST.getHorizontal()] = Block.createCuboidShape(0, 0, 0, 1, 16, 16);
    }

    public FacadeBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The front of the sheet faces whoever places it. */
    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHEETS[state.get(FACING).getHorizontal()];
    }

    /** Light passes straight through, so the wall behind is lit as if nothing were in front of it. */
    @Override
    public int getOpacity(BlockState state, BlockView world, BlockPos pos) {
        return 0;
    }

    @Override
    public boolean isTransparent(BlockState state, BlockView world, BlockPos pos) {
        return true;
    }

    /** Casts no soft shadow on the blocks around it. */
    @Override
    public float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0f;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("A thin layer for the front of a wall that is already built.").formatted(Formatting.GRAY));
    }
}
