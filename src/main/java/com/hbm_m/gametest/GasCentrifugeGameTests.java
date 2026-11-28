package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineGasCentrifugeBlock;
import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.PseudoFluidType;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual timed enrichment and cascade transfer, not a synthetic JEI summary. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class GasCentrifugeGameTests {
    private static final BlockPos FIRST = new BlockPos(3, 1, 1), SECOND = new BlockPos(3, 1, 2);
    private static MachineGasCentrifugeBlockEntity place(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(pos, ModBlocks.GAS_CENTRIFUGE.get().defaultBlockState().setValue(MachineGasCentrifugeBlock.FACING, Direction.NORTH));
        var be = (MachineGasCentrifugeBlockEntity) h.getBlockEntity(pos);
        var identifier = new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        FluidIdentifierItem.setType(identifier, ModFluids.UF6.getSource(), true);
        be.getInventory().setStackInSlot(5, identifier);
        be.getTank().conform(ModFluids.UF6.getSource());
        return be;
    }
    private static int count(MachineGasCentrifugeBlockEntity be, Item item) {
        int total = 0;
        for (int slot = 0; slot < 4; slot++) if (be.getInventory().getStackInSlot(slot).is(item)) total += be.getInventory().getStackInSlot(slot).getCount();
        return total;
    }
    private static void blockThreeSlots(MachineGasCentrifugeBlockEntity be) {
        for (int slot = 0; slot < 3; slot++) be.getInventory().setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
    }
    /** Real upstream plant operations; supplies no synthetic UF6/yellowcake source. */
    private static MachineChemicalPlantBlockEntity makeUf6(GameTestHelper h) {
        var pos = new BlockPos(3, 1, 5);
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        ItemStack yellowcake = ItemStack.EMPTY;
        var fe = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (String name : java.util.List.of("chem_yellowcake", "chem_uf6")) {
            var id = ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/" + name);
            var recipe = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id).orElseThrow();
            h.assertTrue(recipe.getDuration() == (name.equals("chem_yellowcake") ? 250 : 100)
                    && recipe.getPowerConsumption() == 500, "Legacy uranium conversion time/power changed");
            for (int slot = 4; slot <= 9; slot++) plant.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            for (var tank : plant.getInputTanks()) tank.drainMb(24000);
            for (var tank : plant.getOutputTanks()) tank.drainMb(24000);
            plant.setSelectedRecipe(id);
            for (int input = 0; input < recipe.getItemInputs().size(); input++) {
                var ingredient = recipe.getItemInputs().get(input);
                ItemStack stack = ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count());
                if (name.equals("chem_uf6") && ingredient.ingredient().test(yellowcake)) stack = yellowcake.copyWithCount(ingredient.count());
                plant.getInventory().setStackInSlot(4 + input, stack);
            }
            for (int input = 0; input < recipe.getFluidInputs().size(); input++) {
                var fluid = recipe.getFluidInputs().get(input);
                int inserted = plant.getInputTanks()[input].fillMb(BuiltInRegistries.FLUID.get(fluid.fluidId()), fluid.amount());
                h.assertTrue(inserted == fluid.amount(), "Upstream uranium fluid batch cannot fit: recipe=" + id + " slot=" + input
                        + " requested=" + fluid.fluidId() + "/" + fluid.amount() + " inserted=" + inserted
                        + " retained=" + plant.getInputTanks()[input].getFill() + " configured="
                        + BuiltInRegistries.FLUID.getKey(plant.getInputTanks()[input].getTankType()));
            }
            for (int tick = 0; tick < recipe.getDuration(); tick++) {
                h.assertTrue(fe.receiveEnergy(500, false) == 500, "Plant rejected actual uranium conversion power");
                MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
            }
            h.assertTrue(plant.getEnergyStored() == 0, "Uranium conversion did not consume exact paid FE");
            for (int input = 4; input <= 6; input++) h.assertTrue(plant.getInventory().getStackInSlot(input).isEmpty(), "Upstream uranium conversion did not consume its item inputs");
            if (name.equals("chem_yellowcake")) {
                yellowcake = plant.getInventory().getStackInSlot(7).copy();
                h.assertTrue(yellowcake.is(ModItems.POWDER_YELLOWCAKE.get()) && yellowcake.getCount() == 1, "Two uranium billets did not yield actual yellowcake");
            } else {
                h.assertTrue(plant.getOutputTanks()[0].getTankType() == ModFluids.UF6.getSource() && plant.getOutputTanks()[0].getFill() == 1200
                        && plant.getInventory().getStackInSlot(7).is(ModItems.SULFUR.get()) && plant.getInventory().getStackInSlot(7).getCount() == 2,
                        "Actual yellowcake conversion did not retain1200UF6 and two sulfur coproducts");
            }
        }
        return plant;
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 800)
    public static void realTwoStageUraniumCascadeConservesAllOutputsAndExactPaidEnergy(GameTestHelper h) {
        var plant = makeUf6(h);
        var first = place(h, FIRST); var second = place(h, SECOND);
        first.setEnergyStored(90_000); second.setEnergyStored(90_000);
        h.assertTrue(first.getTank().fillMb(plant.getOutputTanks()[0].getStoredFluid(), 1200) == 1200, "Actual plant UF6 batch did not fit the real centrifuge");
        plant.getOutputTanks()[0].drainMb(1200);
        h.succeedWhen(() -> {
            h.assertTrue(count(first, ModItems.NUGGET_U238.get()) + count(second, ModItems.NUGGET_U238.get()) == 6
                    && count(first, ModItems.NUGGET_URANIUM_FUEL.get()) + count(second, ModItems.NUGGET_URANIUM_FUEL.get()) == 6
                    && count(first, ModItems.FLUORITE.get()) + count(second, ModItems.FLUORITE.get()) == 4,
                    "The actual two-stage 1200mB UF6 cascade did not produce 6U238 +6MEU +4fluorite");
            h.assertTrue(first.getEnergyStored() == 0 && second.getEnergyStored() == 0, "Two-stage cascade did not consume exactly 180000HE");
            h.assertTrue(first.getTank().isEmpty() && second.getTank().isEmpty()
                    && first.getInputTank().getFill() == 0 && first.getOutputTank().getFill() == 0
                    && second.getInputTank().getFill() == 0 && second.getOutputTank().getFill() == 0, "Cascade duplicated or stranded process material");
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 650)
    public static void firstStageCannotProduceMixedFuelBeforeActualLeuf6Processing(GameTestHelper h) {
        var be = place(h, SECOND); be.setEnergyStored(90_000);
        be.getTank().fillMb(ModFluids.UF6.getSource(), 1200);
        h.succeedWhen(() -> {
            h.assertTrue(be.getOutputTank().getFill() == 900 && be.getEnergyStored() == 0, "First stage did not complete three real NUF6 operations");
            h.assertTrue(be.getInputTank().getTankType() == PseudoFluidType.NUF6 && be.getOutputTank().getTankType() == PseudoFluidType.LEUF6
                    && count(be, ModItems.NUGGET_U238.get()) == 3 && count(be, ModItems.NUGGET_URANIUM_FUEL.get()) == 0
                    && count(be, ModItems.FLUORITE.get()) == 0, "One centrifuge bypassed the legacy second-stage enrichment");
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 260)
    public static void enrichmentReservesEveryCoproductBeforeConsumingInputOrPower(GameTestHelper h) {
        var be = place(h, SECOND);
        be.getInputTank().setTankType(PseudoFluidType.LEUF6); be.getInputTank().setFill(300);
        be.getOutputTank().setTankType(PseudoFluidType.MEUF6); blockThreeSlots(be); be.setEnergyStored(30_000);
        h.runAfterDelay(25, () -> {
            h.assertTrue(be.getInputTank().getFill() == 300 && be.getOutputTank().getFill() == 0 && be.getEnergyStored() == 30_000
                    && be.getProgress() == 0 && be.getInventory().getStackInSlot(3).isEmpty(), "One free output slot was counted twice and lost a coproduct");
            be.getInventory().setStackInSlot(2, ItemStack.EMPTY);
        });
        h.succeedWhen(() -> {
            h.assertTrue(be.getInputTank().getFill() == 0 && be.getOutputTank().getFill() == 200 && be.getEnergyStored() == 0,
                    "Unclogged LEUF6 stage did not consume exactly one 30000HE process");
            h.assertTrue(count(be, ModItems.NUGGET_U238.get()) == 1 && count(be, ModItems.FLUORITE.get()) == 1,
                    "LEUF6 stage erased its isotope or fluoride coproduct");
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 90)
    public static void uncascadedFallbackIsAtomicAndRetainsMeuf6AcrossBlockedReload(GameTestHelper h) {
        var be = place(h, SECOND);
        be.getInputTank().setTankType(MachineGasCentrifugeBlockEntity.getUncascadedInputStage());
        be.getOutputTank().setTankType(MachineGasCentrifugeBlockEntity.getUncascadedOutputStage());
        be.getOutputTank().setFill(MachineGasCentrifugeBlockEntity.getUncascadedInputAmount()); blockThreeSlots(be);
        h.runAfterDelay(25, () -> {
            h.assertTrue(be.getOutputTank().getFill() == 600 && count(be, ModItems.NUGGET_URANIUM_FUEL.get()) == 0
                    && be.getInventory().getStackInSlot(3).isEmpty(), "Blocked fallback consumed MEUF6 or dropped fluorite");
            var saved = be.saveWithoutMetadata(); be.load(saved);
            h.assertTrue(be.getOutputTank().getTankType() == PseudoFluidType.MEUF6 && be.getOutputTank().getFill() == 600,
                    "Blocked MEUF6 process state did not survive save/reload");
            be.getInventory().setStackInSlot(2, ItemStack.EMPTY);
        });
        h.succeedWhen(() -> {
            h.assertTrue(be.getOutputTank().getFill() == 0 && count(be, ModItems.NUGGET_URANIUM_FUEL.get()) == 6
                    && count(be, ModItems.FLUORITE.get()) == 1 && be.getEnergyStored() == 0, "Fallback did not resume atomically with its exact outputs");
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 60)
    public static void filledCascadeStagesCannotBeRetypedOrFedRawFluidAsEnrichedMaterial(GameTestHelper h) {
        var be = place(h, SECOND);
        be.getInputTank().setTankType(PseudoFluidType.LEUF6); be.getInputTank().setFill(300);
        be.getOutputTank().setTankType(PseudoFluidType.MEUF6); be.getOutputTank().setFill(100);
        be.getTank().fillMb(ModFluids.UF6.getSource(), 1200);
        var id = be.getInventory().getStackInSlot(5); FluidIdentifierItem.setType(id, ModFluids.PUF6.getSource(), true);
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.getTank().getTankType() == ModFluids.UF6.getSource() && be.getTank().getFill() == 1200
                    && be.getInputTank().getTankType() == PseudoFluidType.LEUF6 && be.getInputTank().getFill() == 300
                    && be.getOutputTank().getTankType() == PseudoFluidType.MEUF6 && be.getOutputTank().getFill() == 100,
                    "Identifier or real feed silently replaced filled cascade material");
            h.succeed();
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 80)
    public static void cascadeTransferDoesNotDeleteIncompatibleFilledNeighborStages(GameTestHelper h) {
        var first = place(h, FIRST); var second = place(h, SECOND);
        first.getInputTank().setTankType(PseudoFluidType.NUF6); first.getOutputTank().setTankType(PseudoFluidType.LEUF6); first.getOutputTank().setFill(300);
        second.getInputTank().setTankType(PseudoFluidType.PF6); second.getInputTank().setFill(300); second.getOutputTank().setTankType(PseudoFluidType.NONE);
        h.runAfterDelay(20, () -> {
            h.assertTrue(first.getOutputTank().getFill() == 300 && second.getInputTank().getTankType() == PseudoFluidType.PF6
                    && second.getInputTank().getFill() == 300, "Cascade transfer voided an incompatible filled stage");
            second.getInputTank().setFill(0);
        });
        h.succeedWhen(() -> {
            h.assertTrue(first.getOutputTank().getFill() == 0 && second.getInputTank().getTankType() == PseudoFluidType.LEUF6
                    && second.getInputTank().getFill() == 300 && second.getOutputTank().getTankType() == PseudoFluidType.MEUF6,
                    "Empty downstream stage did not accept its correctly typed cascade transfer");
        });
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 50)
    public static void forgeFeedIsFilteredSimulationSafeInputOnlyAndGenerationBound(GameTestHelper h) {
        var be = place(h, SECOND);
        var raw = be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var uf6 = new FluidStack(ModFluids.UF6.getSource(), 1200);
        var before = be.saveWithoutMetadata();
        h.assertTrue(raw.fill(uf6, IFluidHandler.FluidAction.SIMULATE) == 1200 && before.equals(be.saveWithoutMetadata()),
                "SIMULATE changed gas centrifuge state or rejected a legitimate external tank feed");
        h.assertTrue(raw.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0
                && raw.fill(new FluidStack(ModFluids.PUF6.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "Forge fluid input bypassed the UF6 identifier filter");
        h.assertTrue(raw.fill(uf6, IFluidHandler.FluidAction.EXECUTE) == 1200
                && raw.drain(1200, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Default PULL operation can steal centrifuge startup fuel");
        be.invalidateCaps();
        h.assertTrue(raw.fill(uf6, IFluidHandler.FluidAction.EXECUTE) == 0 && raw.getTankCapacity(0) == 0,
                "Invalidated retained Forge handler still accepts fluids");
        be.reviveCaps();
        h.assertTrue(raw.fill(uf6, IFluidHandler.FluidAction.EXECUTE) == 0, "Old Forge handler revived with a new generation");
        var current = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(current.fill(new FluidStack(ModFluids.UF6.getSource(), 200), IFluidHandler.FluidAction.EXECUTE) == 200
                && be.getTank().getFill() == 1400, "Revived Forge handler cannot feed the live tank");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "gas_cascade", timeoutTicks = 70)
    public static void explicitRecoveryPersistsAndPausesConversionWithoutTouchingEnrichedStages(GameTestHelper h) {
        var be = place(h, SECOND);
        var raw = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(raw.fill(new FluidStack(ModFluids.UF6.getSource(), 1200), IFluidHandler.FluidAction.EXECUTE) == 1200
                && be.setRawFluidRecovery(true), "Empty process stages cannot enter deliberate raw-gas recovery");
        var saved = be.saveWithoutMetadata(); be.load(saved);
        h.assertTrue(be.isRawFluidRecovery(), "Recovery mode did not survive save/reload");
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.getTank().getFill() == 1200 && be.getInputTank().getFill() == 0 && be.getOutputTank().getFill() == 0,
                    "Recovery mode converted unprocessed UF6 instead of retaining it");
            var before = be.saveWithoutMetadata();
            h.assertTrue(raw.drain(500, IFluidHandler.FluidAction.SIMULATE).getAmount() == 500 && before.equals(be.saveWithoutMetadata()),
                    "Recovery SIMULATE mutated stored gas");
            h.assertTrue(raw.fill(new FluidStack(ModFluids.UF6.getSource(), 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                    "Recovery mode simultaneously accepted feed");
            var recovered = raw.drain(1200, IFluidHandler.FluidAction.EXECUTE);
            h.assertTrue(recovered.getFluid() == ModFluids.UF6.getSource() && recovered.getAmount() == 1200 && be.getTank().isEmpty(),
                    "Explicit recovery did not return the exact original unprocessed fluid");
            h.assertTrue(be.setRawFluidRecovery(false), "Recovery mode cannot resume normal operation");
            var identifier = be.getInventory().getStackInSlot(5); FluidIdentifierItem.setType(identifier, ModFluids.PUF6.getSource(), true);
            MachineGasCentrifugeBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            h.assertTrue(raw.fill(new FluidStack(ModFluids.PUF6.getSource(), 300), IFluidHandler.FluidAction.EXECUTE) == 300,
                    "Empty recovered machine cannot be safely retargeted to plutonium feed");
            MachineGasCentrifugeBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            h.assertTrue(be.getInputTank().getTankType() == PseudoFluidType.PF6 && be.getInputTank().getFill() == 300
                    && !be.setRawFluidRecovery(true) && raw.drain(300, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                    "Recovery mode exposed internal enriched process stages as raw fluid");
            h.succeed();
        });
    }
}
