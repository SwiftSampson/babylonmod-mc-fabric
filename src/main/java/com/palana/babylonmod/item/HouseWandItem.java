package com.palana.babylonmod.item;

import java.util.List;

import com.palana.babylonmod.build.HouseBuilder;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Builder's tool for the township houses. With {@code roofer} false it is the house wand, which
 * turns an outline into a house; with it true it is the courtyard tool, which roofs a courtyard
 * of a house the wand built. Both work on whatever block the crosshair is on, however far away.
 * Creative mode only.
 */
public class HouseWandItem extends Item {
    /** How far the wands reach, in blocks. */
    public static final double RANGE = 320.0;

    private final boolean roofer;

    public HouseWandItem(Settings settings, boolean roofer) {
        super(settings);
        this.roofer = roofer;
    }

    /**
     * The block the player is looking at, out to the wand's range, or null if there is none.
     * Looks straight through grass, flowers and anything else that can be walked through.
     */
    public static BlockPos aim(PlayerEntity player) {
        Vec3d from = player.getCameraPosVec(1.0f);
        Vec3d to = from.add(player.getRotationVec(1.0f).multiply(RANGE));
        BlockHitResult hit = player.getWorld().raycast(new RaycastContext(from, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
    }

    protected void apply(PlayerEntity player, World world, BlockPos pos) {
        if (world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            if (roofer) {
                HouseBuilder.useRoofer(serverPlayer, serverWorld, pos);
            } else {
                HouseBuilder.useWand(serverPlayer, serverWorld, pos, player.isSneaking());
            }
        }
    }

    /** A block within arm's reach. */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isCreative()) {
            return ActionResult.PASS;
        }
        apply(player, context.getWorld(), context.getBlockPos());
        return ActionResult.SUCCESS;
    }

    /** Anything further away. Aimed at the sky, the client opens the settings instead. */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!player.isCreative()) {
            return TypedActionResult.pass(stack);
        }
        BlockPos pos = aim(player);
        if (pos == null) {
            return TypedActionResult.pass(stack);
        }
        apply(player, world, pos);
        return TypedActionResult.success(stack);
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (roofer) {
            tooltip.add(Text.literal("Aim at a courtyard of a wand-built house and click to roof it").formatted(Formatting.GRAY));
            tooltip.add(Text.literal("Click it again to open it").formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.literal("Aim at a baked brick outline and click to build a house").formatted(Formatting.GRAY));
            tooltip.add(Text.literal("Click the house again for another variation").formatted(Formatting.GRAY));
            tooltip.add(Text.literal("Sneak-click the house, or press Ctrl+Z, to put the outline back").formatted(Formatting.GRAY));
        }
        tooltip.add(Text.literal("Works at any distance. Click the sky to open the settings").formatted(Formatting.GRAY));
    }
}
