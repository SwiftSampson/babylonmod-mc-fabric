package com.palana.babylonmod.item;

import com.palana.babylonmod.block.custom.DryingLineHookBlock;
import com.palana.babylonmod.block.entity.DryingLineHookBlockEntity;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Strings a washing line between two drying line hooks: use it on one hook,
 * then on the other. Sneak on the second hook for a bare rope. Using it again
 * on a hook that already has a line replaces that line.
 */
public class DryingLineItem extends Item {
    public static final int MAX_LENGTH = 32;
    private static final String START = "LineStart";

    public DryingLineItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        if (!(world.getBlockState(pos).getBlock() instanceof DryingLineHookBlock)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        PlayerEntity player = ctx.getPlayer();
        ItemStack stack = ctx.getStack();
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(START)) {
            stack.getOrCreateNbt().put(START, NbtHelper.fromBlockPos(pos));
            tell(player, "item.babylonmod.drying_line.started");
            return ActionResult.SUCCESS;
        }
        BlockPos start = NbtHelper.toBlockPos(nbt.getCompound(START));
        stack.removeSubNbt(START);
        if (start.equals(pos)) {
            tell(player, "item.babylonmod.drying_line.cancelled");
            return ActionResult.SUCCESS;
        }
        if (!start.isWithinDistance(pos, MAX_LENGTH)) {
            tell(player, "item.babylonmod.drying_line.too_far");
            return ActionResult.FAIL;
        }
        if (!(world.getBlockEntity(start) instanceof DryingLineHookBlockEntity from)) {
            tell(player, "item.babylonmod.drying_line.missing");
            return ActionResult.FAIL;
        }
        // a line drawn the other way would show twice
        if (world.getBlockEntity(pos) instanceof DryingLineHookBlockEntity other && start.equals(other.getTarget())) {
            other.link(null, 0, false);
        }
        boolean bare = player != null && player.isSneaking();
        from.link(pos, world.getRandom().nextLong(), bare);
        tell(player, "item.babylonmod.drying_line.joined");
        return ActionResult.SUCCESS;
    }

    private static void tell(PlayerEntity player, String key) {
        if (player != null) {
            player.sendMessage(Text.translatable(key), true);
        }
    }
}
