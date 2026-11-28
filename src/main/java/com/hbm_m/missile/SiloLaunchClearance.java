package com.hbm_m.missile;

import com.hbm_m.block.UniversalMachinePartBlock;
import com.hbm_m.block.decorations.DoorBlock;
import com.hbm_m.block.entity.doors.DoorBlockEntity;
import com.hbm_m.block.entity.doors.DoorDeclRegistry;
import com.hbm_m.interfaces.IMultiblockPart;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.shapes.CollisionContext;

/** A pad's vertical launch line must pass through an open aperture rather than a folded hatch or its frame. */
public final class SiloLaunchClearance {
    public static final int SEARCH_HEIGHT = 64;
    private SiloLaunchClearance() {}

    public static boolean hasClearHatch(ServerLevel level, BlockPos pad, int launchFloor) {
        if (!level.hasChunkAt(pad)) return false;
        var shaft = new BlockPos.MutableBlockPos();
        int end = Math.min(level.getMaxBuildHeight(), pad.getY() + SEARCH_HEIGHT + 1);
        for (int y = Math.max(pad.getY() + 1, launchFloor); y < end; y++) {
            shaft.set(pad.getX(), y, pad.getZ());
            var block = level.getBlockState(shaft);
            BlockPos controller = shaft;
            if (block.getBlock() instanceof UniversalMachinePartBlock
                    && level.getBlockEntity(shaft) instanceof IMultiblockPart part) {
                controller = part.getControllerPos();
                if (controller == null) continue;
                if (!level.hasChunkAt(controller)) return false;
            }
            var owner = level.getBlockState(controller);
            if (!(owner.getBlock() instanceof DoorBlock door)) continue;
            var definition = DoorDeclRegistry.getById(door.getDoorDeclId());
            if (definition == null || !definition.isSiloHatch()) continue;
            if (!(level.getBlockEntity(controller) instanceof DoorBlockEntity hatch)
                    || !hatch.isOpen() || !block.getCollisionShape(level, shaft, CollisionContext.empty()).isEmpty()) return false;
        }
        return true;
    }
}
