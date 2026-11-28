package com.hbm_m.gametest;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.dfc.DarkFusionBlock;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.authlib.GameProfile;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import static com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.EMITTER_STARTUP;
import static com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.EMITTER_SUSTAIN;
import static com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.OUTPUT_PER_TICK;
import static com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.STABILIZER_STARTUP;
import static com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.STABILIZER_SUSTAIN;

/** The optional restart run saves one paid pulse, restores it in another JVM, and runs one fresh world tick. */
final class DarkFusionRestartFixture {
    private static final BlockPos CORE = new BlockPos(8, 200, 8);
    private static final BlockPos EMITTER = CORE.west(4);
    private static final BlockPos RECEIVER = CORE.east(4);
    private static final BlockPos INJECTOR = CORE.south(4);
    private static final BlockPos STABILIZER = CORE.north(4);
    private static final UUID OPERATOR = UUID.fromString("2fe62289-6406-45d1-b2f2-91473f0481e3");

    private boolean initialized;
    private boolean freshPulseObserved;
    private int ticks;

    private DarkFusionRestartFixture() {}

    static void init(boolean prepare) {
        var fixture = new DarkFusionRestartFixture();
        if (prepare) {
            TickEvent.SERVER_POST.register(fixture::prepare);
        } else {
            LifecycleEvent.SERVER_STARTED.register(fixture::recover);
            TickEvent.SERVER_POST.register(fixture::verify);
        }
    }

    private void prepare(MinecraftServer server) {
        if (++ticks > 300) throw new AssertionError("DFC did not generate in the first dedicated JVM");
        var level = server.overworld();
        if (!initialized) {
            setUp(level);
            initialized = true;
            return;
        }
        var core = machine(level, CORE);
        if (core.lastGenerated() == 0) return;
        verifyPaidState(level, 1, OUTPUT_PER_TICK);
        pay(machine(level, EMITTER), EMITTER_SUSTAIN);
        pay(machine(level, STABILIZER), STABILIZER_SUSTAIN);
        MainRegistry.LOGGER.info("HBM_DFC_RESTART_PREPARED poweredPulse={} nextTickPrepaid={} operator={}",
                OUTPUT_PER_TICK, EMITTER_SUSTAIN + STABILIZER_SUSTAIN, OPERATOR);
        server.halt(false);
    }

    private static void setUp(ServerLevel level) {
        var chunk = new ChunkPos(CORE);
        level.setChunkForced(chunk.x, chunk.z, true);
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                level.setBlockAndUpdate(CORE.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
            }
        }
        place(level, CORE, ModBlocks.DFC_CORE.get(), Direction.NORTH);
        place(level, EMITTER, ModBlocks.DFC_EMITTER.get(), Direction.EAST);
        place(level, RECEIVER, ModBlocks.DFC_RECEIVER.get(), Direction.WEST);
        place(level, INJECTOR, ModBlocks.DFC_INJECTOR.get(), Direction.NORTH);
        place(level, STABILIZER, ModBlocks.DFC_STABILIZER.get(), Direction.SOUTH);
        // Old saves can contain these same block IDs with no corresponding block entity.
        var legacyBlocks = componentBlocks();
        for (int i = 0; i < legacyBlocks.length; i++) {
            var legacy = legacyPosition(i);
            place(level, legacy, legacyBlocks[i], Direction.NORTH);
            level.removeBlockEntity(legacy);
            require(!level.getChunkAt(legacy).getBlockEntities().containsKey(legacy),
                    "Could not produce a legacy placeholder without block-entity data");
        }

        var core = machine(level, CORE);
        var emitter = machine(level, EMITTER);
        var receiver = machine(level, RECEIVER);
        var injector = machine(level, INJECTOR);
        var stabilizer = machine(level, STABILIZER);
        require(core.isFacilityReady(), "DFC restart arrangement did not form");
        core.getInventory().insertItem(0, new ItemStack(ModItems.AMS_CATALYST_COPPER.get()), false);
        core.getInventory().insertItem(1, new ItemStack(ModItems.AMS_CORE_SING.get()), false);
        core.getInventory().insertItem(2, new ItemStack(ModItems.AMS_CATALYST_LITHIUM.get()), false);
        stabilizer.getInventory().insertItem(0, new ItemStack(ModItems.AMS_LENS.get()), false);
        fill(injector, ModFluids.DEUTERIUM.getSource(), 1_000);
        fill(injector, ModFluids.TRITIUM.getSource(), 1_000);
        fill(emitter, ModFluids.CRYOGEL.getSource(), 1_000);
        fill(receiver, ModFluids.CRYOGEL.getSource(), 1_000);
        pay(emitter, EMITTER_STARTUP);
        pay(stabilizer, STABILIZER_STARTUP);
        var operator = new ServerPlayer(level.getServer(), level, new GameProfile(OPERATOR, "dfc-restart-fixture"));
        require(core.control(operator, 0), "DFC could not arm in the first JVM");
    }

    private void recover(MinecraftServer server) {
        var level = server.overworld();
        level.getChunkAt(CORE);
        var core = machine(level, CORE);
        require(core.isFacilityReady() && core.armed() && core.running(),
                "Aligned running reactor did not recover the paid ignition");
        verifyPaidState(level, 1, OUTPUT_PER_TICK);
        require(core.lastGenerated() == 0 && machine(level, RECEIVER).lastGenerated() == 0
                        && machine(level, EMITTER).getEnergyStored() == EMITTER_SUSTAIN
                        && machine(level, STABILIZER).getEnergyStored() == STABILIZER_SUSTAIN,
                "Restart duplicated live generation or discarded the exact next sustain charge");

        var legacyBlocks = componentBlocks();
        for (int i = 0; i < legacyBlocks.length; i++) {
            var legacy = legacyPosition(i);
            require(level.getBlockState(legacy).is(legacyBlocks[i])
                            && machine(level, legacy).role() == ((DarkFusionBlock) legacyBlocks[i]).role(),
                    "A legacy block with no block-entity data did not recover its registered role");
        }
        initialized = true;
    }

    private void verify(MinecraftServer server) {
        if (++ticks > 300) throw new AssertionError("DFC did not resume in the restarted dedicated JVM");
        if (!initialized) return;
        var level = server.overworld();
        var core = machine(level, CORE);
        if (!freshPulseObserved) {
            if (core.lastGenerated() == 0) return;
            require(core.lastGenerated() == OUTPUT_PER_TICK,
                    "Restarted reactor did not make the rated pulse from fresh paid resources");
            verifyPaidState(level, 2, 2 * OUTPUT_PER_TICK);
            require(machine(level, EMITTER).getEnergyStored() == 0 && machine(level, STABILIZER).getEnergyStored() == 0,
                    "Restarted DFC did not spend exactly one sustain charge");
            freshPulseObserved = true;
            return;
        }
        require(core.lastGenerated() == 0, "Full receiver replayed a pulse without a new charge");
        verifyPaidState(level, 2, 2 * OUTPUT_PER_TICK);
        var receiver = machine(level, RECEIVER);
        var output = receiver.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.UP).orElseThrow(AssertionError::new);
        require(output.extractEnergy(OUTPUT_PER_TICK, false) == OUTPUT_PER_TICK
                        && receiver.getEnergyStored() == OUTPUT_PER_TICK,
                "Recovered output was not a usable independent long FE store");
        MainRegistry.LOGGER.info("HBM_DFC_RESTART_PASS legacyRoles={} paidStartupRetained=true liveOutputNotReplayed=true freshSustainPulse={} receiverExport={}",
                componentBlocks().length, OUTPUT_PER_TICK, OUTPUT_PER_TICK);
        server.halt(false);
    }

    private static void verifyPaidState(ServerLevel level, int pulses, long stored) {
        var core = machine(level, CORE);
        var emitter = machine(level, EMITTER);
        var receiver = machine(level, RECEIVER);
        var stabilizer = machine(level, STABILIZER);
        require(receiver.getEnergyStored() == stored
                        && core.tankFill(0) == 1_000 - 10 * pulses
                        && core.tankFill(1) == 1_000 - 10 * pulses
                        && emitter.tankFill(0) == 1_000 - 20 * pulses
                        && receiver.tankFill(0) == 1_000 - 20 * pulses
                        && stabilizer.getInventory().getStackInSlot(0).getDamageValue() == pulses * 100
                        && core.getInventory().getStackInSlot(1).is(ModItems.AMS_CORE_SING.get())
                        && OPERATOR.equals(Milestones.operator(core)),
                "DFC paid storage, fluids, hardware, or operator changed at pulse " + pulses);
    }

    private static Block[] componentBlocks() {
        return new Block[] {ModBlocks.DFC_CORE.get(), ModBlocks.DFC_EMITTER.get(), ModBlocks.DFC_RECEIVER.get(),
                ModBlocks.DFC_INJECTOR.get(), ModBlocks.DFC_STABILIZER.get()};
    }

    private static BlockPos legacyPosition(int index) {
        return CORE.offset(-6 + index, 0, -6);
    }

    private static void place(ServerLevel level, BlockPos pos, Block block, Direction facing) {
        level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
    }

    private static DarkFusionBlockEntity machine(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DarkFusionBlockEntity machine) return machine;
        throw new AssertionError("Missing DFC component at " + pos);
    }

    private static void fill(DarkFusionBlockEntity machine, Fluid fluid, int amount) {
        var port = machine.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        require(port.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE) == amount,
                "Restart fixture could not supply the DFC fluid port");
    }

    private static void pay(DarkFusionBlockEntity machine, long amount) {
        var port = machine.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.UP).orElseThrow(AssertionError::new);
        require(port.receiveEnergy(amount, false) == amount, "Restart fixture could not supply the exact native FE charge");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
