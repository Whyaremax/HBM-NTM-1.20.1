package com.hbm_m.gametest;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineIntakeBlock;
import com.hbm_m.blockentity.machines.MachineIntakeBlockEntity;
import com.hbm_m.client.model.IntakeModelChecks;
import com.hbm_m.client.render.implementations.IntakeRenderer;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ClientSoundManager;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Real initial100FE→1000AIR, then a finite paid reservoir through normal horizontal capabilities. */
public final class IntakeClientSmoke {
    private static final int POOL_FE = 6000, POOL_AIR = 60000;
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float yaw, pitch;
    private static boolean gravity;
    private static ItemStack previous;
    private static final AtomicBoolean ready = new AtomicBoolean(), inventorySaved = new AtomicBoolean(), worldSaved = new AtomicBoolean();
    private static final AtomicInteger paid = new AtomicInteger(), collected = new AtomicInteger();
    private IntakeClientSmoke() {}
    public static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 500) throw new AssertionError("Intake client smoke timed out phase=" + phase + " paid=" + paid + " collected=" + collected);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 30; client.setScreen(null); IntakeRenderer.resetSmoke();
            returnPos = client.player.position(); yaw = client.player.getYRot(); pitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(-80, 12, -144);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel(); player.closeContainer();
                gravity = player.isNoGravity(); player.setNoGravity(true);
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 3; z++) for (int y = -1; y <= 2; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                level.setBlockAndUpdate(pos, ModBlocks.INTAKE.get().defaultBlockState().setValue(MachineIntakeBlock.FACING, Direction.NORTH));
                var be = (MachineIntakeBlockEntity) level.getBlockEntity(pos);
                if (be.getMaxEnergyStored() != 2000 || be.getCapability(ForgeCapabilities.ENERGY, Direction.UP).isPresent()
                        || be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent()) throw new AssertionError("Original intake horizontal-only/2000HE contract changed");
                if (be.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new).receiveEnergy(100, false) != 100)
                    throw new AssertionError("Intake cannot receive its actual100FE air production batch");
                previous = player.getInventory().getItem(9).copy(); player.getInventory().setItem(9, new ItemStack(ModBlocks.INTAKE.get()));
                player.teleportTo(level, pos.getX() + 3.5, pos.getY() + 1, pos.getZ() - 3.5, 30, 18); ready.set(true);
            });
        } else if (phase == 1 && ready.get() && ticks >= after && client.level.getBlockEntity(pos) instanceof MachineIntakeBlockEntity be
                && be.getTank().getFill() == 1000 && be.getTank().getStoredFluid() == ModFluids.AIR.getSource() && be.getEnergyStored() == 0) {
            MainRegistry.LOGGER.info("HBM_INTAKE_MODEL {}", IntakeModelChecks.verify(client));
            client.setScreen(new InventoryScreen(client.player)); phase = 2; after = ticks + 12;
        } else if (phase == 2 && ticks >= after && client.screen instanceof InventoryScreen) {
            Screenshot.grab(client.gameDirectory, "hbm-intake-inventory.png", client.getMainRenderTarget(), message -> inventorySaved.set(true));
            client.setScreen(null); phase = 3; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var be = (MachineIntakeBlockEntity) player.serverLevel().getBlockEntity(pos);
                var batch = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).orElseThrow(AssertionError::new).drain(1000, IFluidHandler.FluidAction.EXECUTE);
                if (batch.getFluid() != ModFluids.AIR.getSource() || batch.getAmount() != 1000 || be.getEnergyStored() != 0)
                    throw new AssertionError("Initial paid100FE did not yield exactly1000mB horizontally extractable AIR");
                ready.set(true);
            });
        } else if (phase == 3 && ready.get()) {
            phase = 4; after = ticks + 12;
        } else if (phase == 4 && ticks >= after && inventorySaved.get() && IntakeRenderer.smokeFanMoved
                && IntakeRenderer.smokeDrawnParts.containsAll(java.util.List.of("Base", "Fan")) && ClientSoundManager.isSoundActive(pos, "machine")) {
            Screenshot.grab(client.gameDirectory, "hbm-intake-world.png", client.getMainRenderTarget(), message -> worldSaved.set(true)); phase = 5;
        } else if (phase == 5 && worldSaved.get() && paid.get() == POOL_FE && collected.get() == POOL_AIR
                && client.level.getBlockEntity(pos) instanceof MachineIntakeBlockEntity be && be.getEnergyStored() == 0 && be.getTank().isEmpty()) {
            phase = 6; ready.set(false);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var serverBe = (MachineIntakeBlockEntity) player.serverLevel().getBlockEntity(pos);
                if (serverBe.getEnergyStored() != 0 || !serverBe.getTank().isEmpty()) throw new AssertionError("Finite intake fixture retained unaccounted energy or air");
                player.getInventory().setItem(9, previous); player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
                player.setNoGravity(gravity); ready.set(true);
            });
        } else if (phase == 6 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 8;
            MainRegistry.LOGGER.info("HBM_INTAKE_CLIENT_SMOKE_PASS originalParts=2 fan=true motorLoop=true itemBounds=true horizontal=true paid100to1000=true finite6000to60000=true noResidual=true inventoryScreenshot=true worldScreenshot=true restored=true");
            return true;
        }
        if (phase == 4 || phase == 5) server.execute(() -> {
            var player = server.getPlayerList().getPlayer(uuid); if (player == null) return;
            var be = (MachineIntakeBlockEntity) player.serverLevel().getBlockEntity(pos);
            if (collected.get() < POOL_AIR) {
                var fluid = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).orElseThrow(AssertionError::new)
                        .drain(Math.min(1000, POOL_AIR - collected.get()), IFluidHandler.FluidAction.EXECUTE);
                if (!fluid.isEmpty() && fluid.getFluid() != ModFluids.AIR.getSource()) throw new AssertionError("Intake automation produced a wrong fluid");
                collected.addAndGet(fluid.getAmount());
            }
            if (paid.get() < POOL_FE) paid.addAndGet(be.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new)
                    .receiveEnergy(Math.min(100, POOL_FE - paid.get()), false));
        });
        return false;
    }
}
