package com.palana.babylonmod.block.custom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * The painted plaster frieze bent over an arch, as thin sheets laid in front of the wall round
 * a plaster arch. Lay the sheets where the band will run and when the last one goes in each
 * takes the look of its place. Until then, and wherever the shape is broken, a sheet shows a
 * texture that stands out.
 *
 * The shapes are worked out and printed by tools/arch/gen_frieze_arch.py, which makes the
 * textures and models, and have to stay the same in both.
 */
public class FriezeArchFacadeBlock extends FacadeBlock {
    /** Top row first. X is a sheet of the arch, O must stay free of sheets, a dot does not matter. Biggest first. */
    private static final String[][] ARCHES = { { "..XXX..", ".XXXXX.", "XXOOOXX", "XOOOOOX" }, { "XXXXX", "XOOOX" }, { "XXXX", "XXXX" }, { "XXX", "XXX" } };

    /** The number of the first part of each arch, less one. Fixed, so sheets already placed keep their look. */
    private static final int[] BASE = { 0, 14, 22, 30 };
    public static final int PARTS = 36;
    /** 0 is a sheet that is not part of an arch. */
    public static final IntProperty PART = IntProperty.of("part", 0, PARTS);

    /** For each part: its arch, and its place counted from the bottom left block of the arch's shape. */
    private static final int[] ARCH = new int[PARTS + 1], COL = new int[PARTS + 1], ROW = new int[PARTS + 1];
    private static final int[] MIRRORED = new int[PARTS + 1];
    private static final List<List<Integer>> MEMBERS = new ArrayList<>();
    private static final List<List<int[]>> OPENINGS = new ArrayList<>();
    /** How far from a change sheets are looked at, and how far from it they are given a new look. */
    private static final int SEARCH_ACROSS = 13, SEARCH_UP = 7, CHANGE_ACROSS = 6, CHANGE_UP = 3;

    static {
        for (int arch = 0; arch < ARCHES.length; arch++) {
            String[] rows = ARCHES[arch];
            int part = BASE[arch];
            List<Integer> members = new ArrayList<>();
            List<int[]> opening = new ArrayList<>();
            for (int ri = rows.length - 1; ri >= 0; ri--) {
                for (int ci = 0; ci < rows[ri].length(); ci++) {
                    int row = rows.length - 1 - ri;
                    if (rows[ri].charAt(ci) == 'X') {
                        part++;
                        ARCH[part] = arch;
                        COL[part] = ci;
                        ROW[part] = row;
                        members.add(part);
                    } else if (rows[ri].charAt(ci) == 'O') {
                        opening.add(new int[] { ci, row });
                    }
                }
            }
            MEMBERS.add(members);
            OPENINGS.add(opening);
        }
        for (int a : all()) {
            for (int b : all()) {
                if (ARCH[a] == ARCH[b] && ROW[a] == ROW[b] && COL[a] == ARCHES[ARCH[a]][0].length() - 1 - COL[b]) {
                    MIRRORED[a] = b;
                }
            }
        }
    }

    private static List<Integer> all() {
        List<Integer> all = new ArrayList<>();
        MEMBERS.forEach(all::addAll);
        return all;
    }

    public FriezeArchFacadeBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(PART, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PART);
    }

    /** Turned over, an arch keeps its shape but every part changes sides. */
    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        if (mirror == BlockMirror.NONE) {
            return state;
        }
        return state.with(FACING, mirror.apply(state.get(FACING))).with(PART, MIRRORED[state.get(PART)]);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !oldState.isOf(this)) {
            arrange(world, pos);
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!world.isClient && !newState.isOf(this)) {
            arrange(world, pos);
        }
    }

    private boolean mine(World world, BlockPos pos, Direction facing) {
        BlockState state = world.getBlockState(pos);
        return state.isOf(this) && state.get(FACING) == facing;
    }

    /**
     * Works out afresh which arch every sheet near a change belongs to, the biggest arches
     * first, and gives each the look of its place. A sheet in no whole arch goes back to part 0.
     */
    private void arrange(World world, BlockPos pos) {
        for (Direction facing : Direction.Type.HORIZONTAL) {
            Direction right = facing.rotateYCounterclockwise();      // the viewer's right
            Map<BlockPos, Integer> parts = new HashMap<>();
            for (int arch = 0; arch < ARCHES.length; arch++) {
                for (int dy = -SEARCH_UP; dy <= SEARCH_UP; dy++) {
                    for (int dx = -SEARCH_ACROSS; dx <= SEARCH_ACROSS; dx++) {
                        BlockPos origin = pos.offset(right, dx).up(dy);
                        if (!whole(world, origin, right, facing, arch, parts)) {
                            continue;
                        }
                        for (int part : MEMBERS.get(arch)) {
                            parts.put(origin.offset(right, COL[part]).up(ROW[part]), part);
                        }
                    }
                }
            }
            for (int dy = -CHANGE_UP; dy <= CHANGE_UP; dy++) {
                for (int dx = -CHANGE_ACROSS; dx <= CHANGE_ACROSS; dx++) {
                    BlockPos there = pos.offset(right, dx).up(dy);
                    if (!mine(world, there, facing)) {
                        continue;
                    }
                    int part = parts.getOrDefault(there, 0);
                    BlockState state = world.getBlockState(there);
                    if (state.get(PART) != part) {
                        world.setBlockState(there, state.with(PART, part), Block.NOTIFY_LISTENERS);
                    }
                }
            }
        }
    }

    /** Whether every sheet of an arch is in place from this origin, none of them taken, and its opening free. */
    private boolean whole(World world, BlockPos origin, Direction right, Direction facing, int arch,
            Map<BlockPos, Integer> taken) {
        for (int part : MEMBERS.get(arch)) {
            BlockPos there = origin.offset(right, COL[part]).up(ROW[part]);
            if (taken.containsKey(there) || !mine(world, there, facing)) {
                return false;
            }
        }
        for (int[] open : OPENINGS.get(arch)) {
            if (world.getBlockState(origin.offset(right, open[0]).up(open[1])).isOf(this)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable BlockView world, List<Text> tooltip, TooltipContext options) {
        tooltip.add(Text.literal("The frieze bent over a plaster arch. Lay the sheets in front of").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("the wall, counting up from the foot of the arch:").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("1 wide: 3 across, 2 high.  2 wide: 4 across, 2 high.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("3 wide: 1 at each side, then 5 across.").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("5 wide: 1 at each side, 2 at each side, 5 across, 3 on top.").formatted(Formatting.GRAY));
    }
}
