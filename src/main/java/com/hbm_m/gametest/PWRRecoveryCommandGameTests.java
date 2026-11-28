package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.pwr.PWRMeltdownSavedData;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class PWRRecoveryCommandGameTests {
    @GameTest(template = "empty", batch = "pwr_recovery")
    public static void pendingReactorJobsAreVisibleAndPermissionProtectedCancellationSurvivesReload(GameTestHelper h) throws Exception {
        var level = h.getLevel(); var queue = PWRMeltdownSavedData.get(level); var id = UUID.randomUUID();
        var core = h.absolutePos(new BlockPos(2, 1, 2)); var far = new BlockPos(-23_000_000, 0, 23_000_000);
        var pending = new PWRMeltdownSavedData.Pending(id, core, core, List.of(core.east()), List.of(far));
        var server = level.getServer(); var dispatcher = server.getCommands().getDispatcher();
        try {
            h.assertTrue(queue.register(pending) && !level.hasChunkAt(far), "Recovery fixture did not create a safely deferred reaction");
            var admin = server.createCommandSourceStack().withSuppressedOutput();
            h.assertTrue(dispatcher.execute("hbm radiation jobs list", admin) > 0 && queue.isPending(id), "Pending PWR is invisible to normal recovery commands");
            try {
                dispatcher.execute("hbm radiation jobs cancel " + id, admin.withPermission(0));
                throw new AssertionError("Unprivileged source reached PWR job cancellation");
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException expected) { /* Permission-level-two root is inaccessible. */ }
            h.assertTrue(queue.isPending(id), "Permission failure nevertheless cancelled pending PWR state");
            h.assertTrue(dispatcher.execute("hbm radiation jobs cancel " + id, admin) == 1
                    && queue.isCancelled(id) && !queue.isPending(id) && !level.hasChunkAt(far), "Admin cancellation failed or loaded absent geometry");
            var reloaded = PWRMeltdownSavedData.load(queue.save(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(reloaded.isCancelled(id) && !reloaded.register(pending), "Cancelled PWR reaction replayed after serialization");
            h.succeed();
        } finally { queue.cancel(id); }
    }
}
