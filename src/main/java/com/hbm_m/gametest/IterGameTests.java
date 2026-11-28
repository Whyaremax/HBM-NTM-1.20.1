package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineIterBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_fusion")
@PrefixGameTestTemplate(false)
public final class IterGameTests {
    private static final long STARTUP = 15_000_000_000_000L;
    private static final long OUTPUT = 50_000_000_000L;

    @GameTest(template = "fusion_facility", batch = "iter_torus", timeoutTicks = 100)
    public static void oneRatedTorusTickChargesIterOverPhysicalCable(GameTestHelper h) {
        var core = FusionFacilityGameTests.CORE;
        var torus = FusionFacilityGameTests.buildTorus(h, core);
        var klystron = FusionFacilityGameTests.buildKlystron(h, FusionFacilityGameTests.KLY, Direction.NORTH);
        FusionFacilityGameTests.cool(h, torus);
        var mhd = FusionMhdtGameTests.build(h, core.east(14), Direction.EAST);
        var coolant = mhd.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(coolant.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 50),
                FluidAction.EXECUTE) == 50, "MHD rejected coolant for one rated pulse");
        var port = h.getBlockEntity(core.east(21).above());
        h.assertTrue(port != null && port.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER, Direction.EAST).isPresent(),
                "MHD front port is missing its native output capability");
        h.setBlock(core.east(22).above(), ModBlocks.WIRE_COATED.get());
        var iterPos = core.east(23).above();
        var iter = place(h, iterPos);

        h.runAfterDelay(37, () -> {
            FusionFacilityGameTests.fuel(h, torus, "do");
            FusionFacilityGameTests.ignite(h, klystron, 250_000, 25_000_000, 150_000);
        });
        h.succeedWhen(() -> {
            h.assertTrue(iter.getEnergyStored() == STARTUP,
                    "ITER startup charge " + iter.getEnergyStored() + ", MHD buffer " + mhd.getEnergyStored());
            h.assertTrue(mhd.getEnergyStored() == 5_000_000_000_000L && iter.getCurrentMode() == 1,
                    "One Torus pulse did not pay precisely three quarters of its output into ITER");
            use(h, iterPos);
            h.assertTrue(iter.getCurrentMode() == 2 && iter.getEnergyStored() == 0,
                    "The start control did not spend the full startup charge");
            MainRegistry.LOGGER.info("HBM_ITER_TORUS_STARTUP_PASS charged={} torusMhdRemainder={}", STARTUP, mhd.getEnergyStored());
        });
    }

    @GameTest(template = "fusion_facility", batch = "iter_output", timeoutTicks = 100)
    public static void exactStartupAndFullNativeOutputWithStopAndReload(GameTestHelper h) {
        var pos = new BlockPos(6, 4, 5);
        var iter = place(h, pos);
        var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "fusioniter"))
                .orElseThrow();
        h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(ModBlocks.ITER.get().asItem()),
                "ITER is absent from the Assembler recipe registry");

        var fe = iter.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        long received = 0;
        while (received < STARTUP - 1) {
            int requested = (int) Math.min(Integer.MAX_VALUE, STARTUP - 1 - received);
            int step = fe.receiveEnergy(requested, true);
            h.assertTrue(step > 0 && iter.getEnergyStored() == received && fe.receiveEnergy(requested, false) == step,
                    "Forge FE could not stream startup energy or simulation spent energy");
            received += step;
        }
        use(h, pos);
        h.assertTrue(iter.getEnergyStored() == STARTUP - 1 && iter.getCurrentMode() == 1 && !fe.canExtract(),
                "ITER started or lost its charge one FE below the threshold");
        iter.load(iter.saveWithoutMetadata());
        h.assertTrue(fe.receiveEnergy(1, false) == 1 && fe.receiveEnergy(1, false) == 0,
                "Last FE was refused or charging exceeded the startup cost after reload");

        h.setBlock(pos.below(), ModBlocks.WIRE_COATED.get());
        var bankPos = pos.south();
        h.setBlock(bankPos.below(), ModBlocks.WIRE_COATED.get());
        h.setBlock(bankPos, ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get());
        var bank = (MachineBatteryBlockEntity) h.getBlockEntity(bankPos);
        bank.modeOnNoSignal = 1;
        use(h, pos);
        var provider = iter.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);
        h.assertTrue(iter.getEnergyStored() == 0 && !fe.canReceive() && provider.getProvideSpeed() == OUTPUT,
                "ITER did not spend exactly the startup charge or left input enabled while running");

        h.succeedWhen(() -> {
            long delivered = bank.getEnergyStored();
            h.assertTrue(delivered > 0, "Native cable network has not delivered output");
            h.assertTrue(delivered == OUTPUT, "First native network tick did not transmit all 50 billion FE");
            use(h, pos);
            iter.load(iter.saveWithoutMetadata());
            h.assertTrue(!fe.canExtract() && fe.receiveEnergy(1, true) == 1 && iter.getEnergyStored() == 0,
                    "Stopped ITER did not return to an empty charge state after reload");
            MainRegistry.LOGGER.info("HBM_ITER_NATIVE_OUTPUT_PASS firstTick={}", delivered);
        });
    }

    @GameTest(template = "fusion_facility", batch = "iter_output")
    public static void existingIterDrainsItsOldBufferAtTheNewRate(GameTestHelper h) {
        var iter = place(h, new BlockPos(6, 4, 5));
        var oldSave = iter.saveWithoutMetadata();
        long legacyOutput = 20_000_000_000_000L;
        oldSave.putString("iterPhase", "RUNNING");
        oldSave.putLong("energy", legacyOutput);
        oldSave.putLong("capacity", legacyOutput);
        iter.load(oldSave);
        h.assertTrue(iter.isRunning() && iter.getEnergyStored() == legacyOutput, "Older running ITER lost its buffer");
        iter.toggle();
        h.assertTrue(!iter.isRunning() && !iter.canReceive(), "ITER began charging before draining its old buffer");
        h.assertTrue(iter.extractEnergy(legacyOutput, true) == OUTPUT && iter.getEnergyStored() == legacyOutput,
                "Preview drained the buffer or advertised the old rate");
        h.assertTrue(iter.extractEnergy(legacyOutput, false) == OUTPUT
                && iter.getEnergyStored() == legacyOutput - OUTPUT, "Draining dropped or overpaid the old buffer");
        iter.load(iter.saveWithoutMetadata());
        h.assertTrue(iter.getEnergyStored() == legacyOutput - OUTPUT
                && iter.getMaxEnergyStored() == legacyOutput - OUTPUT, "Older excess energy did not survive another save");
        h.succeed();
    }

    private static MachineIterBlockEntity place(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, ModBlocks.ITER.get());
        return (MachineIterBlockEntity) h.getBlockEntity(pos);
    }

    private static void use(GameTestHelper h, BlockPos pos) {
        var absolutePos = h.absolutePos(pos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false);
        h.getBlockState(pos).use(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND, hit);
    }
}
