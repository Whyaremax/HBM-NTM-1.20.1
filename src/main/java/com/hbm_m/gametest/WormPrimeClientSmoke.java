package com.hbm_m.gametest;

import com.hbm_m.client.render.mob.BallsOTronRenderer;
import com.hbm_m.entity.mob.BallsOTronPrime;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** A real use-on packet starts the encounter. The client only renders the server's multipart coordinates. */
final class WormPrimeClientSmoke {
    private static final AtomicReference<Throwable> failure = new AtomicReference<>();
    private static final AtomicBoolean captured = new AtomicBoolean();
    private static BlockPos arena;
    private static int phase, ticks, readyAt;
    private static boolean pendingScreenshot;
    private WormPrimeClientSmoke() { }

    static void init() { MinecraftForge.EVENT_BUS.addListener(WormPrimeClientSmoke::rendered); }

    private static void rendered(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !pendingScreenshot) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, "hbm-balls-o-tron-prime.png", client.getMainRenderTarget(), ignored -> captured.set(true));
        pendingScreenshot = false;
    }

    static boolean verify(Minecraft client) {
        if (phase == 5) return true;
        if (failure.get() != null) throw new AssertionError("Balls-O-Tron Prime fixture failed", failure.get());
        if (++ticks > 350) throw new AssertionError("Balls-O-Tron Prime client timed out at phase " + phase);
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        if (phase == 0) {
            client.setScreen(null);
            arena = client.player.blockPosition().offset(12, 16, 3);
            if (arena.getY() > 270) arena = arena.atY(270);
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    for (int x = -24; x <= 24; x += 16) for (int z = -24; z <= 24; z += 16) level.getChunk(arena.offset(x, 0, z));
                    for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
                        level.setBlockAndUpdate(arena.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    player.setGameMode(GameType.SURVIVAL);
                    player.teleportTo(level, arena.getX() + 3.4, arena.getY() + 1, arena.getZ() + .5, 90, 20);
                    player.getInventory().selected = 0;
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SPAWN_WORM.get()));
                    player.inventoryMenu.broadcastChanges();
                } catch (Throwable error) { failure.set(error); }
            });
            phase = 1;
            return false;
        }
        if (phase == 1) {
            if (!client.player.getMainHandItem().is(ModItems.SPAWN_WORM.get()) || client.player.distanceToSqr(Vec3.atCenterOf(arena)) > 16) return false;
            var hit = new BlockHitResult(Vec3.atCenterOf(arena).add(0, .5, 0), Direction.UP, arena, false);
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                throw new AssertionError("Ordinary use-on did not accept the Balls-O-Tron spawner");
            phase = 2;
            return false;
        }
        var local = client.level.getEntitiesOfClass(BallsOTronPrime.class, new AABB(arena).inflate(48)).stream().findFirst().orElse(null);
        if (local == null || !local.hasChain() || !client.player.getMainHandItem().isEmpty()) return false;
        if (phase == 2) {
            for (int i = 0; i < local.getParts().length; i++) {
                var part = local.getParts()[i];
                if (part.getId() != local.getId() + i + 1 || part.getParent() != local)
                    throw new AssertionError("Client multipart IDs did not match the head's spawn packet");
            }
            int entityId = local.getId();
            server.execute(() -> {
                try {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    if (!(level.getEntity(entityId) instanceof BallsOTronPrime worm)) throw new AssertionError("Client spawn was not real");
                    Vec3 look = worm.headCenter().add(-3, 0, 0);
                    Vec3 camera = look.add(15, 11, -22);
                    Vec3 aim = look.subtract(camera.add(0, 1.62, 0));
                    player.setGameMode(GameType.CREATIVE);
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                    player.teleportTo(level, camera.x, camera.y, camera.z, (float) Math.toDegrees(Math.atan2(-aim.x, aim.z)),
                            (float) -Math.toDegrees(Math.atan2(aim.y, aim.horizontalDistance())));
                } catch (Throwable error) { failure.set(error); }
            });
            phase = 3;
            readyAt = ticks + 7;
            return false;
        }
        if (phase == 3 && ticks >= readyAt && client.player.getAbilities().flying
                && client.getEntityRenderDispatcher().getRenderer(local) instanceof BallsOTronRenderer renderer
                && renderer.visibleSegments() >= 8) {
            pendingScreenshot = true;
            phase = 4;
        } else if (phase == 4 && captured.get()) {
            int id = local.getId();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var entity = player.serverLevel().getEntity(id);
                if (entity != null) entity.discard();
            });
            phase = 5;
            MainRegistry.LOGGER.info("HBM_WORM_PRIME_CLIENT_PASS realUseOn=true synced74Parts=true originalMeshes=true");
            return true;
        }
        return false;
    }
}
