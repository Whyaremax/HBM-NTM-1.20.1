package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.missile.CustomMissileData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ModularMissileRegressionGameTests {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", path);
    }

    private static ItemStack missile(String fuselage, String thruster) {
        var parts = new CustomMissileData(id("mp_c_1"), id("mp_warhead_10_he"), id(fuselage), null, id(thruster));
        if (!parts.resolve().valid()) throw new AssertionError("Invalid modular missile test fixture: " + parts.resolve().status());
        var item = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        parts.writeToStack(item);
        return item;
    }

    @GameTest(template = "empty", batch = "modular_missile")
    public static void realPadFuelSurvivesSyncAndCanBeRecoveredAfterAMissileSwap(GameTestHelper h) {
        var at = new BlockPos(0, 1, 0);
        h.setBlock(at, ModBlocks.LAUNCH_PAD.get());
        var pad = (LaunchPadBlockEntity) h.getBlockEntity(at);
        var cap = pad.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new);
        var kerosene = ModFluids.KEROSENE.getSource();
        var peroxide = ModFluids.PEROXIDE.getSource();
        var xenon = ModFluids.XENON.getSource();
        var keroseneMissile = missile("mp_fuselage_10_long_kerosene", "mp_thruster_10_kerosene");
        int slot = LaunchPadBaseBlockEntity.SLOT_MISSILE;
        pad.setEnergyStored(100_000);
        pad.getInventory().setStackInSlot(slot, keroseneMissile);
        h.assertTrue(pad.getDemand(kerosene, 0) == 5_000 && pad.getDemand(kerosene, 1) == 0
                && pad.getDemand(xenon, 0) == 0, "Native pad advertised wrong demand before its first tick");
        h.assertTrue(pad.transferFluid(kerosene, 0, 8_000) == 3_000
                && cap.fill(new FluidStack(peroxide, 8_000), FluidAction.EXECUTE) == 5_000
                && cap.drain(1, FluidAction.EXECUTE).isEmpty() && pad.canLaunch(),
                "Native/Forge feeds failed the exact 5,000 mB invoice or a loaded pad could be siphoned");
        var saved = pad.saveWithoutMetadata();
        var preview = new LaunchPadBlockEntity(pad.getBlockPos(), pad.getBlockState());
        preview.load(pad.getUpdateTag());
        pad.load(saved);
        for (var copy : new LaunchPadBlockEntity[]{pad, preview}) {
            h.assertTrue(copy.getTanks()[0].getStoredFluid() == kerosene && copy.getTanks()[0].getFill() == 5_000
                    && copy.getTanks()[1].getStoredFluid() == peroxide && copy.getTanks()[1].getFill() == 5_000
                    && copy.getFuelState() == 1 && copy.getOxidizerState() == 1,
                    "Save or client update tag dropped launch propellant");
        }
        pad.getInventory().setStackInSlot(slot, missile("mp_fuselage_10_xenon", "mp_thruster_10_xenon"));
        LaunchPadBlockEntity.tick(h.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);
        h.assertTrue(pad.hasIncompatibleFluid(0) && !pad.canLaunch()
                && pad.getTanks()[0].getStoredFluid() == kerosene && pad.getTanks()[0].getFill() == 5_000
                && cap.fill(new FluidStack(xenon, 5_000), FluidAction.EXECUTE) == 0,
                "Fuel swap destroyed the old fuel or accepted old kerosene as xenon");
        var newMissile = pad.getInventory().extractItem(slot, 1, false);
        h.assertTrue(pad.getDemand(xenon, 0) == 0, "Empty pad requested new propellant instead of recovering leftovers");
        for (var fluid : new net.minecraft.world.level.material.Fluid[]{kerosene, peroxide}) {
            var request = new FluidStack(fluid, 5_000);
            h.assertTrue(cap.drain(request, FluidAction.SIMULATE).getAmount() == 5_000
                    && cap.drain(request, FluidAction.EXECUTE).getAmount() == 5_000
                    && cap.drain(request, FluidAction.EXECUTE).isEmpty(),
                    "Could not recover exactly the originally supplied fluid once");
        }
        pad.getInventory().setStackInSlot(slot, newMissile);
        h.assertTrue(cap.fill(new FluidStack(xenon, 6_000), FluidAction.EXECUTE) == 5_000
                && pad.hasFuel() && pad.getOxidizerState() == 0, "Recovered pad could not refuel the xenon missile");
        MainRegistry.LOGGER.info("HBM_MODULAR_MISSILE_PAD_PASS actualPad=true nativeAndForgeDemand=true saveAndUpdateTag=true typedStock=true recoverOnlyWhenUnloaded=true");
        h.succeed();
    }
}
