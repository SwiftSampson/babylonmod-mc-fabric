package com.palana.babylonmod.block.entity;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

/**
 * Remembers the hook this one's line runs to, plus the seed that decides which
 * sheets hang on it. Only the hook a line was started from stores it.
 */
public class DryingLineHookBlockEntity extends BlockEntity {
    @Nullable
    private BlockPos target;
    private long seed;
    /** a bare rope with no washing on it */
    private boolean bare;

    public DryingLineHookBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRYING_LINE_HOOK, pos, state);
    }

    @Nullable
    public BlockPos getTarget() {
        return target;
    }

    public long getSeed() {
        return seed;
    }

    public boolean isBare() {
        return bare;
    }

    public void link(@Nullable BlockPos target, long seed, boolean bare) {
        this.target = target;
        this.seed = seed;
        this.bare = bare;
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        if (target != null) {
            nbt.put("Target", NbtHelper.fromBlockPos(target));
            nbt.putLong("Seed", seed);
            nbt.putBoolean("Bare", bare);
        }
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        target = nbt.contains("Target") ? NbtHelper.toBlockPos(nbt.getCompound("Target")) : null;
        seed = nbt.getLong("Seed");
        bare = nbt.getBoolean("Bare");
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return createNbt();
    }
}
