package com.hbm_m.blockentity.machines;

import com.hbm_m.block.machines.MachinePoweredCondenserBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public final class MachinePoweredCondenserBlockEntity extends MachineSteamCondenserBlockEntity {
    public static final int TANK_CAPACITY = 1_000_000, POWER_PER_MB = 10;
    public static final long ENERGY_CAPACITY = 10_000_000;
    private BlockState cachedState;
    private List<BlockPos> members = List.of(), chunks = List.of();
    private boolean formed;
    private long checkedAt = Long.MIN_VALUE;

    public MachinePoweredCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWERED_CONDENSER_BE.get(), pos, state, TANK_CAPACITY, ENERGY_CAPACITY, POWER_PER_MB);
    }
    @Override protected boolean portSide(@Nullable Direction side) { return side == null || side.getAxis().isHorizontal(); }
    @Override protected List<Connection> connections() {
        var result = new ArrayList<Connection>();
        Direction forward = getBlockState().getValue(MachinePoweredCondenserBlock.FACING), right = forward.getClockWise();
        result.add(new Connection(worldPosition.above().relative(right, 4), right));
        result.add(new Connection(worldPosition.above().relative(right, -4), right.getOpposite()));
        for (int sign : new int[]{-1, 1}) for (int side : new int[]{-1, 1}) {
            var outward = sign == 1 ? forward : forward.getOpposite();
            result.add(new Connection(worldPosition.above().relative(forward, sign * 2).relative(right, side), outward));
        }
        return result;
    }
    @Override protected boolean facilityReady() {
        if (level == null || !(getBlockState().getBlock() instanceof MachinePoweredCondenserBlock block)) return false;
        var state = getBlockState();
        if (state != cachedState) {
            cachedState = state;
            var helper = block.getStructureHelper();
            Direction facing = state.getValue(MachinePoweredCondenserBlock.FACING);
            members = helper.getStructureMap().keySet().stream().map(local -> helper.getRotatedPos(worldPosition, local, facing)).filter(at -> !at.equals(worldPosition)).toList();
            chunks = members.stream().map(ChunkPos::new).distinct().map(chunk -> new BlockPos(chunk.x << 4, worldPosition.getY(), chunk.z << 4)).toList();
            checkedAt = Long.MIN_VALUE;
        }
        // Check only the few cached component chunks on hot paths. Full part
        // ownership is verified at most once per second, never by chunk load.
        for (var at : chunks) if (!level.hasChunkAt(at)) { formed = false; checkedAt = Long.MIN_VALUE; return false; }
        long now = level.getGameTime();
        if (checkedAt == Long.MIN_VALUE || now < checkedAt || now - checkedAt >= 20) {
            checkedAt = now; formed = true;
            for (var at : members) if (!(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part)
                    || !worldPosition.equals(part.getControllerPos())) { formed = false; break; }
        }
        return formed;
    }
    public boolean isFacilityReady() { return isLoaded() && facilityReady(); }
    public void refreshStructure() { cachedState = null; checkedAt = Long.MIN_VALUE; formed = false; }
    @Override protected Component getDefaultName() { return Component.translatable("block.hbm_m.condenser_powered"); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-4, -1, -4), worldPosition.offset(5, 4, 5)); }
}
