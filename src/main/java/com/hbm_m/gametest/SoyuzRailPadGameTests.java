package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.decorations.SoyuzLauncherBlock;
import com.hbm_m.block.machines.SoyuzRailPadBlock;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class SoyuzRailPadGameTests {
    private SoyuzRailPadGameTests() {}

    @GameTest(template = "fusion_facility", batch = "soyuz_rail", timeoutTicks = 1600)
    public static void realPadWaitsForFuelAndRunsPaidLaunchAfterReload(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(50, 245, 24));
        var block = (SoyuzRailPadBlock) ModBlocks.LAUNCHPAD_SOYUZ.get();
        var state = block.defaultBlockState().setValue(SoyuzLauncherBlock.FACING, Direction.NORTH);
        for (var part : block.getStructureHelper().getAllPartPositions(pos, Direction.NORTH)) {
            level.getChunkAt(part);
        }
        level.setBlockAndUpdate(pos, state);
        var pad = (SoyuzLauncherBlockEntity) level.getBlockEntity(pos);
        h.assertTrue(pad.isRailPadBuilt(), "New pad failed to form on clear land");
        var recipe = level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "launchpad_soyuz")).orElseThrow();
        h.assertTrue(recipe.getResultItem(level.registryAccess()).is(block.asItem()), "The Assembler recipe does not yield the new pad");
        int ports = 0;
        for (var at : block.getStructureHelper().getAllPartPositions(pos, Direction.NORTH)) {
            var part = (UniversalMachinePartBlockEntity) level.getBlockEntity(at);
            h.assertTrue(part != null && pos.equals(part.getControllerPos()), "Unowned rail pad part at " + at);
            if (!part.getAllowedFluidSides().isEmpty()) ports++;
        }
        h.assertTrue(ports == 12, "The rail pad did not form all twelve upstream I/O ports");

        var port = level.getBlockEntity(pos.offset(1, 1, -2));
        var fe = port.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new);
        var fluids = port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 100_000), FluidAction.SIMULATE) == 0
                && fluids.fill(new FluidStack(ModFluids.KEROSENE_REFORM.getSource(), 100_000), FluidAction.EXECUTE) == 100_000,
                "The new pad did not require reformed kerosene");
        pad.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_ROCKET, new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
        var satellite = new ItemStack(ModItems.SAT_MAPPER.get());
        ISatChip.setFreqS(satellite, 84_291);
        pad.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE, satellite);
        pad.startCountdown();
        h.assertTrue(!pad.isStarting(), "Rail pad accepted launch before preparation");

        h.onEachTick(() -> fe.receiveEnergy(10_000, false));
        h.runAfterDelay(505, () -> {
            h.assertTrue(pad.getRailPreparation() == 480 && !pad.canLaunch() && !pad.isStarting(),
                    "Without oxygen the pad passed the fueling checkpoint");
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.OXYGEN.getSource(), 100_000), FluidAction.EXECUTE) == 100_000,
                    "The rail pad rejected oxygen at an owned port");
        });
        h.runAfterDelay(825, () -> {
            h.assertTrue(pad.canLaunch() && pad.isRailReady(), "Paid staged preparation did not finish");
            pad.startCountdown();
        });
        h.runAfterDelay(850, () -> {
            int elapsed = pad.getCountdown();
            pad.load(pad.saveWithoutMetadata());
            h.assertTrue(pad.isStarting() && pad.getCountdown() == elapsed && elapsed < 600
                    && pad.isRailPadBuilt(), "Reload lost paid rail preparation or active countdown");
        });
        h.succeedWhen(() -> {
            var rockets = level.getEntitiesOfClass(SoyuzEntity.class, new AABB(pos.offset(-4, 4, 4)).inflate(1.5));
            h.assertTrue(!rockets.isEmpty(), "Waiting for rail-mounted Soyuz launch");
            h.assertTrue(rockets.size() == 1 && !pad.hasRocket() && pad.getTanks()[0].isEmpty() && pad.getTanks()[1].isEmpty()
                    && pad.getInventory().getStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE).isEmpty(),
                    "Pad did not atomically spend one rocket, one payload, and 100,000 mB of each propellant");
            var rocket = rockets.get(0);
            h.assertTrue(SoyuzFlightSavedData.get(level.getServer()).find(rocket.getUUID()).isPresent(),
                    "Ascent was not registered in persistent flight data");
            SoyuzFlightSavedData.get(level.getServer()).abort(level, rocket.getUUID());
            rocket.discard();
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            MainRegistry.LOGGER.info("HBM_SOYUZ_RAIL_PAD_PASS ports=12 reloadMidCountdown=true launch=true fuelPerTankMb=100000");
        });
    }
}
