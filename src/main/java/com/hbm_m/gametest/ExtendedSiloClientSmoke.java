package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.entity.doors.DoorBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.client.render.implementations.DoorRenderer;
import com.hbm_m.entity.missile.MissileABMEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.server.missile.MissileFlightSavedData;
import com.hbm_m.sound.ModSounds;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;

/** Render/sound capture and real powered pad launch inside a disposable world. */
final class ExtendedSiloClientSmoke {
    private static volatile BlockPos hatch, pad, lever;
    private static int ticks, phase, openSounds, closeSounds;
    private static final AtomicBoolean movingShot = new AtomicBoolean(), openShot = new AtomicBoolean();
    private static final AtomicBoolean clearedShaft = new AtomicBoolean();

    static boolean verify(Minecraft client) {
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        var door = hatch != null && client.level.getBlockEntity(hatch) instanceof DoorBlockEntity be ? be : null;
        if (++ticks > 720) throw new AssertionError("Silo client timed out at phase " + phase
                + " state=" + (door == null ? null : door.getState()) + " angle=" + DoorRenderer.smokeSiloAngle
                + " openSounds=" + openSounds + " closeSounds=" + closeSounds);
        client.getToasts().clear();
        if (phase == 0) {
            MinecraftForge.EVENT_BUS.addListener(ExtendedSiloClientSmoke::listen);
            client.setScreen(null); client.options.hideGui = true;
            int x = client.player.blockPosition().getX() + 24, z = client.player.blockPosition().getZ() + 37;
            phase = 1;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setDayTime(6000); level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                hatch = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                pad = hatch.below(7); lever = hatch.offset(2, 1, 0);
                for (int a = -4; a <= 5; a++) for (int b = -4; b <= 5; b++) {
                    var surface = hatch.offset(a, 0, b);
                    for (int y = 0; y <= 5; y++) if (!level.isEmptyBlock(surface.above(y))) level.removeBlock(surface.above(y), false);
                    if (Math.abs(a) <= 2 && Math.abs(b) <= 2) {
                        for (int y = 1; y <= 7; y++) level.setBlockAndUpdate(surface.below(y), Blocks.AIR.defaultBlockState());
                    } else level.setBlockAndUpdate(surface, Blocks.SMOOTH_STONE.defaultBlockState());
                }
                level.setBlockAndUpdate(pad, ModBlocks.LAUNCH_PAD.get().defaultBlockState());
                var launcher = (LaunchPadBaseBlockEntity) level.getBlockEntity(pad);
                launcher.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, new ItemStack(ModItems.MISSILE_ABM.get()));
                launcher.setEnergyStored(75_000);
                level.setBlockAndUpdate(hatch, ModBlocks.SILO_HATCH.get().defaultBlockState());
                level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(
                        net.minecraft.world.level.block.LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
                p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
                p.setNoGravity(true);
                p.teleportTo(level, x + 4.7, hatch.getY() + 2.4, z + 3.8, 130, 32);
            });
        } else if (phase == 1 && door != null && hatch.equals(DoorRenderer.smokeSiloPosition)
                && client.player.getY() > hatch.getY() + 1 && client.level.getBlockState(lever).is(Blocks.LEVER)) {
            useLever(client);
            phase = 2;
        } else if (phase == 2 && door != null && door.getState() == 3 && openSounds == 1
                && DoorRenderer.smokeSiloAngle < -40 && DoorRenderer.smokeSiloAngle > -170) {
            Screenshot.grab(client.gameDirectory, "hbm-silo-opening.png", client.getMainRenderTarget(), ignored -> movingShot.set(true));
            phase = 3;
        } else if (phase == 3 && door != null && door.isOpen() && movingShot.get() && DoorRenderer.smokeSiloAngle < -239) {
            if (!client.level.getBlockState(hatch).getCollisionShape(client.level, hatch, CollisionContext.empty()).isEmpty())
                throw new AssertionError("Open hatch still blocks the shaft in the graphical client");
            phase = 4;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                // Power a real connector of the lower pad, separately from the hatch lever.
                p.serverLevel().setBlockAndUpdate(pad.offset(1, 0, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());
            });
        } else if (phase == 4 && door != null && door.isOpen()) {
            var rockets = client.level.getEntitiesOfClass(MissileABMEntity.class, new AABB(hatch).inflate(8, 25, 8));
            if (rockets.stream().noneMatch(rocket -> rocket.getY() > hatch.getY() + 1)) return false;
            Screenshot.grab(client.gameDirectory, "hbm-silo-clear-launch.png", client.getMainRenderTarget(), ignored -> openShot.set(true));
            phase = 5;
            server.execute(() -> {
                var level = server.getPlayerList().getPlayer(uuid).serverLevel();
                var launcher = (LaunchPadBaseBlockEntity) level.getBlockEntity(pad);
                var launched = level.getEntitiesOfClass(MissileABMEntity.class, new AABB(hatch).inflate(12, 64, 12));
                if (launched.size() != 1 || launcher.getEnergyStored() != 0
                        || !launcher.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE).isEmpty())
                    throw new AssertionError("Actual powered silo did not launch and debit once");
                var rocket = launched.get(0);
                MissileFlightSavedData.get(server).abort(level, rocket.getUUID());
                rocket.discard();
                clearedShaft.set(true);
            });
        } else if (phase == 5 && openShot.get() && clearedShaft.get()) {
            useLever(client);
            phase = 6;
        } else if (phase == 6 && door != null && door.getState() == 0 && closeSounds == 1) {
            if (openSounds != 1 || DoorRenderer.smokeSiloAngle != 0
                    || client.level.getBlockState(hatch).getCollisionShape(client.level, hatch, CollisionContext.empty()).isEmpty()) return false;
            client.options.hideGui = false;
            MainRegistry.LOGGER.info("HBM_EXTENDED_SILO_CLIENT_PASS redstone=true animated=true opened=1 closed=1 clearedShaft=true samePaidFlight=true");
            return true;
        }
        return false;
    }

    private static void useLever(Minecraft client) {
        var hit = new BlockHitResult(Vec3.atCenterOf(lever), Direction.UP, lever, false);
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
            throw new AssertionError("Silo control refused lever click");
    }

    private static void listen(PlaySoundEvent event) {
        var sound = event.getSound();
        if (sound == null || hatch == null) return;
        if (Math.abs(sound.getX() - hatch.getX() - .5) > 3 || Math.abs(sound.getZ() - hatch.getZ() - .5) > 3) return;
        if (sound.getLocation().equals(ModSounds.SILO_HATCH_OPEN.getId())) openSounds++;
        if (sound.getLocation().equals(ModSounds.SILO_HATCH_CLOSE.getId())) closeSounds++;
    }
}
