package com.hbm_m.gametest;

import com.hbm_m.client.render.mob.MaskManRenderer;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.MaskManEntity;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Capture both synchronized phases after the original mesh really renders. */
final class MaskManClientSmoke {
    private static final AtomicReference<Throwable> error = new AtomicReference<>();
    private static final AtomicInteger captures = new AtomicInteger();
    private static volatile MaskManEntity serverBoss;
    private static BlockPos arena;
    private static String screenshot;
    private static int phase, ticks, readyAt;
    private MaskManClientSmoke() {}

    static void init() { MinecraftForge.EVENT_BUS.addListener(MaskManClientSmoke::rendered); }

    private static void rendered(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || screenshot == null) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, screenshot, client.getMainRenderTarget(), text -> captures.incrementAndGet());
        screenshot = null;
    }

    static boolean verify(Minecraft client) {
        if (phase == 4) return true;
        if (error.get() != null) throw new AssertionError("Mask Man client fixture setup failed", error.get());
        if (++ticks > 250) throw new AssertionError("Mask Man client timed out at phase " + phase);
        if (phase == 0) {
            client.setScreen(null);
            var server = client.getSingleplayerServer();
            var playerId = client.player.getUUID();
            var suggested = client.player.blockPosition().offset(-11, 20, 0);
            arena = suggested.atY(Math.min(suggested.getY(), 280));
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(playerId);
                    var level = player.serverLevel();
                    for (int x = -3; x <= 3; x++) for (int z = -3; z <= 10; z++)
                        level.setBlockAndUpdate(arena.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    var boss = ModEntities.MASK_MAN.get().create(level);
                    if (boss == null) throw new AssertionError("Client fixture could not create Mask Man");
                    boss.setNoAi(true);
                    boss.moveTo(arena.getX() + .5, arena.getY(), arena.getZ() + .5, 0, 0);
                    boss.yBodyRot = 0;
                    boss.setYHeadRot(0);
                    if (!level.addFreshEntity(boss)) throw new AssertionError("Client fixture did not place the actual boss");
                    serverBoss = boss;
                    player.teleportTo(level, arena.getX() + .5, arena.getY(), arena.getZ() + 9.5, 180, -6);
                } catch (Throwable failure) { error.set(failure); }
            });
            phase = 1;
            return false;
        }
        if (arena == null || client.player.position().distanceToSqr(arena.getX() + .5, arena.getY(), arena.getZ() + 9.5) > 1) return false;
        var local = client.level.getEntitiesOfClass(MaskManEntity.class, new AABB(arena).inflate(4)).stream().findFirst().orElse(null);
        if (local == null || !(client.getEntityRenderDispatcher().getRenderer(local) instanceof MaskManRenderer renderer)
                || !renderer.renderedOriginal()) return false;
        if (phase == 1 && local.getHealth() == 1000) {
            if (readyAt == 0) readyAt = ticks + 8;
            if (ticks < readyAt) return false;
            screenshot = "hbm-mask-man.png";
            phase = 2;
        } else if (phase == 2 && captures.get() == 1) {
            var boss = serverBoss;
            if (boss == null) return false;
            client.getSingleplayerServer().execute(() -> boss.setHealth(400));
            readyAt = ticks + 4;
            phase = 3;
        } else if (phase == 3 && local.getHealth() == 400 && ticks >= readyAt) {
            if (captures.get() == 1) {
                if (screenshot == null) screenshot = "hbm-mask-man-unmasked.png";
                return false;
            }
            var boss = serverBoss;
            if (boss != null) client.getSingleplayerServer().execute(boss::discard);
            phase = 4;
            MainRegistry.LOGGER.info("HBM_MASK_MAN_CLIENT_PASS renderedOriginal=true twoPhases=true syncedHealth=true");
            return true;
        }
        return false;
    }
}
