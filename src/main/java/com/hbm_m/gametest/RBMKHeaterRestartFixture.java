package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.handler.rbmk.NeutronNodeWorld;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Two-JVM earned nuclear steam checkpoint. QA provides fresh fuel/finite water, never heat/work/time. */
final class RBMKHeaterRestartFixture {
    private static final BlockPos POS = new BlockPos(-6488, 200, 8), MARKER = POS.north(3);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final int WATER = 1000;
    private static boolean initialized, pausing, prepared, verified, hook, ownedTicket;
    private static long pauseEpoch, checkpointEpoch, startedAt;
    private static int checkpointInput, checkpointOutput, resumedEpochs;
    private static long lastObserved = Long.MIN_VALUE;
    private static double initialYield;
    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static List<BlockPos> columns() { return List.of(POS, POS.south(), POS.south().west(), POS.south().east()); }
    private static void load(ServerLevel level) {
        level.getChunkAt(POS); long chunk = new ChunkPos(POS).toLong();
        if (!level.getForcedChunks().contains(chunk)) { level.setChunkForced(POS.getX() >> 4, POS.getZ() >> 4, true); ownedTicket = true; }
        if (!hook) { hook = true; LifecycleEvent.SERVER_STOPPING.register(server -> release(server.overworld())); }
    }
    private static void release(ServerLevel level) {
        if (ownedTicket) { level.setChunkForced(POS.getX() >> 4, POS.getZ() >> 4, false); ownedTicket = false; }
    }
    private static RBMKHeaterBlockEntity heater(ServerLevel level) {
        require(level.getBlockEntity(POS) instanceof RBMKHeaterBlockEntity, "Restart heater column missing");
        return (RBMKHeaterBlockEntity) level.getBlockEntity(POS);
    }
    private static RBMKControlManualBlockEntity control(ServerLevel level) { return (RBMKControlManualBlockEntity) level.getBlockEntity(POS.south()); }
    private static RBMKRodBlockEntity rod(ServerLevel level, boolean east) { return (RBMKRodBlockEntity) level.getBlockEntity(east ? POS.south().east() : POS.south().west()); }
    private static double fuelYield(ServerLevel level) { return RBMKRodItem.getYield(rod(level, false).fuelSlot) + RBMKRodItem.getYield(rod(level, true).fuelSlot); }
    private static IFluidHandler fluids(ServerLevel level) { return heater(level).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new); }
    private static BarrelBlockEntity marker(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity, "Restart heater ledger barrel missing");
        return (BarrelBlockEntity) level.getBlockEntity(MARKER);
    }
    private static void scram(ServerLevel level, boolean active) { level.setBlockAndUpdate(POS.south(2).above(3), (active ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState()); }
    private static void column(ServerLevel level, BlockPos at, Block block) {
        level.setBlock(at, block.defaultBlockState(), 3); ((RBMKColumnBlock) block).setPlacedBy(level, at, block.defaultBlockState(), null, new ItemStack(block));
    }
    static boolean prepareUntilReady(ServerLevel level) {
        if (prepared) return true;
        if (!initialized) {
            initialized = true; startedAt = level.getGameTime(); load(level);
            for (int x = -2; x <= 2; x++) for (int z = -3; z <= 3; z++) for (int y = -1; y <= 5; y++)
                level.setBlock(POS.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState(), 3);
            level.setBlock(MARKER, Blocks.BARREL.defaultBlockState(), 3);
            column(level, POS, ModBlocks.RBMK_HEATER.get()); column(level, POS.south(), ModBlocks.RBMK_CONTROL.get());
            column(level, POS.south().west(), ModBlocks.RBMK_ROD_MOD.get()); column(level, POS.south().east(), ModBlocks.RBMK_ROD_MOD.get());
            require(heater(level).heat == 20 && control(level).heat == 20 && rod(level, false).heat == 20 && rod(level, true).heat == 20,
                    "Natural restart fixture inherited heat");
            for (boolean east : new boolean[]{false, true}) { rod(level, east).load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get())); rod(level, east).setLidState(1); }
            initialYield = fuelYield(level);
            var id = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(id, Fluids.WATER, true);
            heater(level).inventory.setItem(0, id);
            require(heater(level).setSelectedFluid(Fluids.WATER) && fluids(level).fill(new FluidStack(Fluids.WATER, WATER), EXECUTE) == WATER,
                    "Restart heater rejected finite vanilla water");
            control(level).setTarget(.1); return false;
        }
        var b = heater(level);
        long elapsed = level.getGameTime() - startedAt;
        if (elapsed >= 1600) {
            release(level);
            throw new AssertionError("Natural RBMK restart cold start exceeded1600epochs: heat=" + b.heat
                    + " water=" + b.inputTank.getFill() + " steam=" + b.outputTank.getFill());
        }
        if (elapsed > 0 && elapsed % 200 == 0)
            MainRegistry.LOGGER.info("HBM_RBMK_HEATER_RESTART_PROGRESS actualEpochs={} heat={} water={} steam={} paused={}",
                    elapsed, b.heat, b.inputTank.getFill(), b.outputTank.getFill(), pausing);
        require(!b.isStateQuarantined() && b.inputTank.getFill() * 100 + b.outputTank.getFill() == WATER * 100,
                "Natural restart fixture lost finite water or paid steam");
        if (!pausing && b.outputTank.getFill() >= 1000) {
            require(fuelYield(level) < initialYield && b.heat > 20, "Checkpoint steam was not earned from fresh fuel and natural heat");
            require(b.setRecoveryPaused(true), "Cannot pause natural restart checkpoint");
            scram(level, true); pauseEpoch = level.getGameTime(); pausing = true;
        }
        if (!pausing || level.getGameTime() - pauseEpoch < 12) return false;
        require(control(level).level == 0 && control(level).targetLevel == 0 && rod(level, false).lastFluxQuantity == 0 && rod(level, true).lastFluxQuantity == 0,
                "Physical redstone SCRAM did not settle before disk checkpoint");
        require(b.isRecoveryPaused() && b.getLastOperations() == 0 && b.inputTank.getFill() > 0, "Earned checkpoint did not retain recoverable feed");
        prepared = true;
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_RESTART_PREPARED freshLeu2=true coldStart20C=true finiteWater1000=true earnedSteam={} remainingWater={} physicalScram=true naturalFuelDepleted=true", b.outputTank.getFill(), b.inputTank.getFill());
        return true;
    }
    static void freezeCheckpoint(ServerLevel level) {
        var b = heater(level);
        require(prepared && b.isRecoveryPaused() && !b.isStateQuarantined() && b.inputTank.getFill() * 100 + b.outputTank.getFill() == WATER * 100,
                "Earned heater checkpoint changed before freeze");
        // The harness halts this same post-tick. Remove only QA cache registrations so a later
        // central thermal callback cannot alter heat after our exact raw snapshot. No BE state is edited.
        for (var at : columns()) NeutronNodeWorld.removeNode(level, at);
        var barrel = marker(level); var raw = b.saveWithoutMetadata();
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_RESTART_CHECKPOINT heat={} water={} steam={} epoch={}",
                b.heat, b.inputTank.getFill(), b.outputTank.getFill(), raw.getLong("heaterEpoch"));
        barrel.getPersistentData().put("heaterCheckpoint", raw);
        barrel.getPersistentData().putDouble("heaterFreshYield", initialYield);
        barrel.getPersistentData().putDouble("heaterCheckpointYield", fuelYield(level));
        barrel.setChanged(); b.setChanged(); release(level);
    }
    static void recover(ServerLevel level) {
        load(level); var b = heater(level); var barrel = marker(level);
        CompoundTag expected = barrel.getPersistentData().getCompound("heaterCheckpoint");
        require(!expected.isEmpty() && expected.getInt("rbmkHeaterVersion") == 1 && expected.equals(b.saveWithoutMetadata()) && !b.isStateQuarantined(),
                "Heater raw heat/fluid/identifier/pause/epoch checkpoint changed across two JVMs");
        checkpointEpoch = expected.getLong("heaterEpoch"); checkpointInput = b.inputTank.getFill(); checkpointOutput = b.outputTank.getFill();
        initialYield = barrel.getPersistentData().getDouble("heaterFreshYield");
        require(checkpointInput > 0 && checkpointOutput >= 1000 && checkpointInput * 100 + checkpointOutput == WATER * 100
                        && b.getSelectedFluid() == Fluids.WATER && b.getOutputFluid() == ModFluids.STEAM.getSource() && b.isRecoveryPaused(),
                "Persisted natural heater typed mass or recovery mode mismatched");
        require(fuelYield(level) < initialYield && control(level).level == 0 && control(level).targetLevel == 0,
                "Fresh-fuel depletion or physical SCRAM did not survive disk reload");
        var steam = fluids(level).drain(new FluidStack(ModFluids.STEAM.getSource(), checkpointOutput), EXECUTE);
        var water = fluids(level).drain(new FluidStack(Fluids.WATER, checkpointInput), EXECUTE);
        require(steam.getAmount() == checkpointOutput && steam.getFluid() == ModFluids.STEAM.getSource()
                && water.getAmount() == checkpointInput && water.getFluid() == Fluids.WATER, "Typed paid output/feed cannot be drained after restart");
        barrel.setItem(0, filledBarrel(steam)); barrel.setItem(1, filledBarrel(water));
        require(b.setSelectedFluid(ModFluids.COOLANT.getSource()) && b.setSelectedFluid(Fluids.WATER), "Empty recovered tanks cannot safely retarget after restart");
        require(b.setRecoveryPaused(false), "Cannot resume recovered heater");
        var feed = itemPort(barrel.getItem(1)); var reused = feed.drain(1, EXECUTE);
        require(reused.getFluid() == Fluids.WATER && reused.getAmount() == 1 && fluids(level).fill(reused, EXECUTE) == 1,
                "Fresh post-restart batch was not drawn from genuinely recovered water");
        barrel.setItem(1, feed.getContainer().copy()); barrel.setChanged();
        scram(level, false); control(level).setTarget(.1); lastObserved = checkpointEpoch;
    }
    static boolean verifyUntilReady(ServerLevel level) {
        if (verified) return true;
        var b = heater(level); long epoch = b.saveWithoutMetadata().getLong("heaterEpoch");
        if (epoch != lastObserved) { resumedEpochs++; lastObserved = epoch; }
        require(!b.isStateQuarantined() && b.inputTank.getFill() * 100 + b.outputTank.getFill() == 100, "Fresh recovered-water batch changed mass");
        if (b.outputTank.getFill() != 100) return false;
        require(epoch > checkpointEpoch && resumedEpochs > 0 && b.inputTank.isEmpty(), "A serialized old pulse supplied post-restart steam");
        scram(level, true); require(b.setRecoveryPaused(true), "Cannot pause recovered natural batch");
        var fresh = fluids(level).drain(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE);
        require(fresh.getAmount() == 100 && fresh.getFluid() == ModFluids.STEAM.getSource(), "Fresh post-restart steam not recoverable");
        var barrel = marker(level); barrel.setItem(2, filledBarrel(fresh)); barrel.setChanged();
        var first = itemPort(barrel.getItem(0)).getFluidInTank(0); var left = itemPort(barrel.getItem(1)).getFluidInTank(0);
        var second = itemPort(barrel.getItem(2)).getFluidInTank(0);
        require(first.getFluid() == ModFluids.STEAM.getSource() && first.getAmount() == checkpointOutput
                && left.getFluid() == Fluids.WATER && left.getAmount() == checkpointInput - 1
                && second.getFluid() == ModFluids.STEAM.getSource() && second.getAmount() == 100
                && left.getAmount() * 100 + first.getAmount() + second.getAmount() == WATER * 100,
                "Actual recovered steam/water barrels do not conserve original1000water");
        verified = true; release(level);
        MainRegistry.LOGGER.info("HBM_RBMK_HEATER_RESTART_PASS twoJvms=true freshLeu2=true coldStart20C=true finiteVanillaWater1000=true exactVersion1RawCheckpointHeatIdentifierPauseAndEpoch=true earnedInitialSteam={} recoveredWater={} freshNaturalEpochs={} recoveredReusedWater1ToSteam100=true exactTypedRealBarrelMass=true noHeatWorkEpochInjection=true qaOwnedTicketReleased=true", checkpointOutput, checkpointInput, resumedEpochs);
        return true;
    }
    static boolean isVerified() { return verified; }
    private static IFluidHandlerItem itemPort(ItemStack item) { return item.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new); }
    private static ItemStack filledBarrel(FluidStack fluid) {
        var item = itemPort(new ItemStack(ModItems.FLUID_BARREL.get())); require(item.fill(fluid, EXECUTE) == fluid.getAmount(), "Actual item barrel rejected typed earned fluid");
        return item.getContainer().copy();
    }
}
