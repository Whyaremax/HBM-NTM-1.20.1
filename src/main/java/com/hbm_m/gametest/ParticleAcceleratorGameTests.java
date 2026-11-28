package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.ParticleAcceleratorBlock;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.State;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ParticleAcceleratorGameTests {
    @GameTest(template = "fusion_facility", batch = "albion_particle_line", timeoutTicks = 230)
    public static void poweredCooledLineCollectsOneAntischrabidiumCapsule(GameTestHelper h) {
        var level = h.getLevel();
        // The machine footprint extends beyond the template's ticking chunks.
        // Advance the real controllers in lockstep so cooling and beam timing
        // do not depend on where this batch happens to land in the test world.
        var origin = h.absolutePos(new BlockPos(2, 1, 14)).atY(270);
        for (int x = -8; x < 70; x += 8) {
            level.getChunk(origin.offset(x, 0, -4));
            level.getChunk(origin.offset(x, 0, 4));
        }
        level.getChunk(origin.east(18).south(12));
        var source = place(h, origin, ModBlocks.SOURCE.get());
        h.assertTrue(source.control(0), "Could not disable source while commissioning");
        var drift = place(h, origin.east(6), ModBlocks.BEAMLINE.get());
        var rf = new ArrayList<ParticleAcceleratorBlockEntity>();
        var quad = new ArrayList<ParticleAcceleratorBlockEntity>();
        for (int pair = 0; pair < 4; pair++) {
            rf.add(place(h, origin.east(12 + pair * 12), ModBlocks.RFC.get()));
            quad.add(place(h, origin.east(18 + pair * 12), ModBlocks.QUADRUPOLE.get()));
        }
        var detector = place(h, origin.east(60), ModBlocks.DETECTOR.get());
        var dipole = place(h, origin.east(18).south(10), ModBlocks.DIPOLE.get());
        h.assertTrue(dipole.control(1) && dipole.control(2) && dipole.control(3) && dipole.control(7)
                && dipole.data.get(14) == 1000, "Dipole routing is not configurable on the server");
        supply(h, source, 100_000);
        supply(h, detector, 100_000);
        for (var cavity : rf) supply(h, cavity, 250_000);
        for (var magnet : quad) {
            supply(h, magnet, 100_000);
            h.assertTrue(magnet.getInventory().insertItem(A, new ItemStack(ModItems.PA_COIL_GOLD.get()), false).isEmpty(),
                    "Quadrupole rejected its coil");
        }
        h.assertTrue(!drift.getCapability(ForgeCapabilities.ENERGY, null).isPresent(), "Passive beamline exposed power");
        var sourceIo = port(h, source).block().getCapability(ForgeCapabilities.ITEM_HANDLER, port(h, source).side()).resolve().orElseThrow();
        h.assertTrue(!sourceIo.insertItem(A, new ItemStack(Items.DIRT), true).isEmpty(), "Invalid feedstock was accepted");

        var tickLine = (java.util.function.IntConsumer) ticks -> {
            for (int tick = 0; tick < ticks; tick++) {
                for (var cavity : rf) tick(h, cavity);
                for (var magnet : quad) tick(h, magnet);
                tick(h, detector);
                tick(h, source);
            }
        };
        {
            tickLine.accept(62);
            h.assertTrue(source.temperature() == 123F && detector.temperature() == 123F,
                    "Coolant did not cool the endpoints: source=" + source.temperature() + " detector=" + detector.temperature());
            var charge = new ItemStack(ModItems.PARTICLE_AMAT.get());
            h.assertTrue(sourceIo.insertItem(A, charge.copy(), false).isEmpty()
                    && sourceIo.insertItem(B, charge.copy(), false).isEmpty(), "Source rejected valid capsules");
            h.assertTrue(sourceIo.extractItem(A, 1, true).isEmpty(), "Automation could drain an input slot");
            h.assertTrue(source.control(0), "Could not enable source");
        }
        {
            tickLine.accept(6);
            h.assertTrue(source.hasShot() && source.momentum() >= 100 && source.momentum() < 400,
                    "Paid beam did not advance across several modules");
            var snapshot = source.saveWithoutMetadata();
            int momentum = source.momentum();
            source.load(snapshot);
            h.assertTrue(source.hasShot() && source.momentum() == momentum && source.getEnergyStored() == 0,
                    "An in-flight shot did not round trip through its save");
        }
        {
            tickLine.accept(15);
            h.assertTrue(source.operation() == State.WAITING_OUTPUT && source.result() == Status.NO_CONTAINER
                    && source.momentum() == 400 && source.hasShot() && detector.getEnergyStored() == 100_000,
                    "Detector did not leave the completed beam unpaid while its capsule was missing");
            h.assertTrue(detector.getInventory().insertItem(A, new ItemStack(ModItems.PARTICLE_EMPTY.get()), false).isEmpty(),
                    "Detector refused its empty output capsule");
        }
        {
            tickLine.accept(22);
            h.assertTrue(source.operation() == State.SUCCESS && !source.hasShot() && detector.operation() == State.SUCCESS,
                    "Beam did not finish after inserting a capsule");
            var detected = detector.getInventory().getStackInSlot(OUT_A);
            h.assertTrue(detected.is(ModItems.PARTICLE_ASCHRAB.get()) && detected.getCount() == 1
                    && detector.getInventory().getStackInSlot(A).isEmpty(), "Detector did not collect exactly one paid product");
            h.assertTrue(detector.getEnergyStored() == 0 && rf.stream().allMatch(be -> be.getEnergyStored() == 0)
                    && quad.stream().allMatch(be -> be.getEnergyStored() == 0), "Modules did not pay the exact power bill");
            h.assertTrue(sourceIo.extractItem(OUT_A, 2, false).is(ModItems.PARTICLE_EMPTY.get())
                    && sourceIo.extractItem(OUT_B, 2, false).is(ModItems.PARTICLE_EMPTY.get()),
                    "Injector did not return both input capsules");
            var side = port(h, detector);
            var fluids = side.block().getCapability(ForgeCapabilities.FLUID_HANDLER, side.side()).resolve().orElseThrow();
            var cold = fluids.getFluidInTank(0);
            var warm = fluids.getFluidInTank(1);
            h.assertTrue(cold.getAmount() + warm.getAmount() == 4000 && warm.getAmount() > 0,
                    "Cold-to-warm exchange lost or duplicated coolant");
            var drained = fluids.drain(100, IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(drained.getAmount() == 100 && drained.getFluid() == ModFluids.PERFLUOROMETHYL.getSource(),
                    "Port did not return the actual warm coolant");
            MainRegistry.LOGGER.info("HBM_ALBION_LINE_PASS modules=12 momentum=400 oneProduct=true paidPower=true pendingReload=true");
            // Pay nineteen more shots: the spark bills two counter-resonant,
            // two superheated and one black-hole branch, four doses apiece.
            for (int shot = 2; shot <= 20; shot++) {
                charge(h, source, 100_000);
                charge(h, detector, 100_000);
                for (var cavity : rf) charge(h, cavity, 250_000);
                for (var magnet : quad) charge(h, magnet, 100_000);
                h.assertTrue(sourceIo.insertItem(A, new ItemStack(ModItems.PARTICLE_AMAT.get()), false).isEmpty()
                                && sourceIo.insertItem(B, new ItemStack(ModItems.PARTICLE_AMAT.get()), false).isEmpty()
                                && detector.getInventory().insertItem(A, new ItemStack(ModItems.PARTICLE_EMPTY.get()), false).isEmpty(),
                        "Next shot rejected its billed inputs");
                tickLine.accept(12);
                h.assertTrue(!source.hasShot() && source.operation() == State.SUCCESS
                                && detector.getInventory().getStackInSlot(OUT_A).getCount() == shot,
                        "Repeated paid shot did not yield exactly one more capsule: " + shot);
            }
            DntSingularityGameTests.verifyChestplate(h, detector.getInventory().extractItem(OUT_A, 20, false));
            h.succeed();
        }
    }

    record Port(net.minecraft.world.level.block.entity.BlockEntity block, Direction side) {}

    private static ParticleAcceleratorBlockEntity place(GameTestHelper h, BlockPos pos, Block block) {
        return place(h, pos, block, Direction.EAST);
    }

    static ParticleAcceleratorBlockEntity place(GameTestHelper h, BlockPos pos, Block block, Direction direction) {
        var level = h.getLevel();
        var state = block.defaultBlockState().setValue(ParticleAcceleratorBlock.FACING, direction);
        var placement = (ParticleAcceleratorBlock) block;
        var footprint = placement.getStructureHelper().getAllPartPositions(pos, direction);
        for (BlockPos cell : footprint) {
            level.getChunk(cell);
            h.assertTrue(level.getBlockState(cell).canBeReplaced(), "Fixture was obstructed at " + cell + " by " + level.getBlockState(cell));
        }
        h.assertTrue(placement.canSurvive(state, level, pos), "Could not validate footprint for " + block + " at " + pos);
        h.assertTrue(level.setBlockAndUpdate(pos, state),
                "Could not place " + block + " at " + pos);
        for (BlockPos cell : footprint) if (!cell.equals(pos)) {
            h.assertTrue(level.getBlockEntity(cell) instanceof com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity part
                    && pos.equals(part.getControllerPos()), "Did not place an owned machine part at " + cell + " for " + block);
        }
        return (ParticleAcceleratorBlockEntity) level.getBlockEntity(pos);
    }

    static Port port(GameTestHelper h, ParticleAcceleratorBlockEntity machine) {
        var block = machine.partBlock();
        var entry = block.ports().entrySet().iterator().next();
        var worldPos = block.getStructureHelper().getRotatedPos(machine.getBlockPos(), entry.getKey(), machine.facing());
        var side = entry.getValue();
        if (side.getAxis().isHorizontal()) {
            for (var facing = Direction.NORTH; facing != machine.facing(); facing = facing.getClockWise()) side = side.getClockWise();
        }
        var part = h.getLevel().getBlockEntity(worldPos);
        h.assertTrue(part != null, "Part missing at " + worldPos + " for " + machine.kind() + " at " + machine.getBlockPos());
        h.assertTrue(!part.getCapability(ForgeCapabilities.FLUID_HANDLER, side.getOpposite()).isPresent(),
                "Non-port face exposes fluid IO at " + worldPos + " for " + machine.kind());
        return new Port(part, side);
    }

    private static void supply(GameTestHelper h, ParticleAcceleratorBlockEntity machine, int power) {
        var port = port(h, machine);
        charge(h, machine, power);
        var tank = port.block().getCapability(ForgeCapabilities.FLUID_HANDLER, port.side()).resolve().orElseThrow();
        h.assertTrue(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "Water incorrectly substituted for cold coolant");
        h.assertTrue(tank.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4000), IFluidHandler.FluidAction.EXECUTE) == 4000,
                "The actual part did not fill");
    }

    private static void charge(GameTestHelper h, ParticleAcceleratorBlockEntity machine, int power) {
        var port = port(h, machine);
        var fe = port.block().getCapability(ForgeCapabilities.ENERGY, port.side()).resolve().orElseThrow();
        h.assertTrue(fe.receiveEnergy(power, false) == power, "The actual part did not accept finite Forge power");
    }

    static void tick(GameTestHelper h, ParticleAcceleratorBlockEntity machine) {
        ParticleAcceleratorBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
}
