package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineChemicalFactoryBlock;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineChemicalFactoryMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.network.SetChemicalFactoryRecipeC2SPacket;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

/** Actual parallel processing, port transactions and lifecycle checks in disposable worlds. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ChemicalFactoryGameTests {
    @GameTest(template = "empty", batch = "chemical_factory")
    public static void nativeLaneSharedAndForgeViewsIdentifyTheActualSharedFactoryStore(GameTestHelper h) {
        var be=place(h);var core=be.getBlockPos();
        for(var delta:List.of(BlockPos.ZERO,new BlockPos(1,0,2),new BlockPos(2,0,1),new BlockPos(2,0,-1),new BlockPos(-2,0,1),new BlockPos(-2,0,-1))) {
            var endpoint=be.getFluidEndpointForPart(core.offset(delta));
            h.assertTrue(endpoint.fluidStorageIdentity()==be,"Factory lane/shared/coolant view hides its backing owner");
        }
        var adapter=new com.hbm_m.api.fluids.ForgeFluidHandlerAdapter(h.getLevel(),core,null,ModFluids.HYDROGEN.getSource());
        h.assertTrue(adapter.fluidStorageIdentity()==be,"Forge factory alias differs from its native store identity");
        h.succeed();
    }
    @GameTest(template = "empty", batch = "chemical_factory")
    public static void idleSelectedLanesDoNotContinuouslyReinstallAndResyncRecipes(GameTestHelper h) {
        var be = place(h);
        for (int lane = 0; lane < 4; lane++) h.assertTrue(be.setSelectedRecipe(lane, recipe(h, "chem_polymer").getId()), "Missing idle selection");
        tick(be);
        var installed = be.getModule(0).getCurrentRecipe();
        for (int repeat = 0; repeat < 20; repeat++) {
            tick(be);
            for (int lane = 0; lane < 4; lane++) h.assertTrue(be.getModule(lane).getCurrentRecipe() == installed
                    && !be.getModule(lane).needsSync && be.getModule(lane).getProgressInt() == 0,
                    "Idle explicit recipe was needlessly reinstalled/fingerprinted/synchronized");
        }
        h.succeed();
    }

    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
    private static ChemicalPlantRecipe recipe(GameTestHelper h, String name) {
        return (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("chemplant/" + name)).orElseThrow();
    }
    private static MachineChemicalFactoryBlockEntity place(GameTestHelper h) {
        h.setBlock(POS, Blocks.AIR);
        h.setBlock(POS, ModBlocks.CHEMICAL_FACTORY.get());
        return (MachineChemicalFactoryBlockEntity) h.getBlockEntity(POS);
    }
    private static void tick(MachineChemicalFactoryBlockEntity be) {
        MachineChemicalFactoryBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static void load(GameTestHelper h, MachineChemicalFactoryBlockEntity be, int lane, ChemicalPlantRecipe recipe) {
        h.assertTrue(be.setSelectedRecipe(lane, recipe.getId()), "Factory rejected available channel recipe: " + recipe.getId());
        for (int i = 0; i < recipe.getItemInputs().size(); i++) {
            var input = recipe.getItemInputs().get(i);
            h.assertTrue(input.ingredient().getItems().length > 0, "Empty factory ingredient: " + recipe.getId());
            be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(lane) + i,
                    input.ingredient().getItems()[0].copyWithCount(input.count()));
        }
        for (int i = 0; i < recipe.getFluidInputs().size(); i++) {
            var input = recipe.getFluidInputs().get(i);
            h.assertTrue(be.getInputTanks()[lane * 3 + i].fillMb(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount()) == input.amount(),
                    "Factory channel batch does not fit: " + recipe.getId());
        }
    }
    private static int runPowered(GameTestHelper h, MachineChemicalFactoryBlockEntity be, int ticks, int powerPerTick, int coolantPerTick) {
        var fe = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Factory lacks Forge Energy input"));
        int initialSteam = be.getSpentSteam().getFill();
        int producedSteam = 0;
        for (int i = 0; i < ticks; i++) {
            producedSteam += be.getSpentSteam().drainMb(4000);
            h.assertTrue(be.getCoolingWater().fillMb(Fluids.WATER, coolantPerTick) == coolantPerTick, "Cooling water was rejected");
            h.assertTrue(fe.receiveEnergy(powerPerTick, false) == powerPerTick, "Factory rejected continuous recipe power");
            tick(be);
        }
        return producedSteam + be.getSpentSteam().getFill() - initialSteam;
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void fourIndependentChannelsDoubleSpeedAndConservePowerCoolingAndItems(GameTestHelper h) {
        var be = place(h); var polymer = recipe(h, "chem_polymer");
        h.assertTrue(polymer.getDuration() == 100 && polymer.getPowerConsumption() == 100, "Factory test recipe balance changed");
        for (int lane = 0; lane < 4; lane++) load(h, be, lane, polymer);
        int steam = runPowered(h, be, 50, 800, 400);
        h.assertTrue(steam == 20_000 && be.getCoolingWater().isEmpty(), "Factory did not convert exactly 100 mB coolant per working channel/tick");
        h.assertTrue(be.getEnergyStored() == 0, "Four channels did not consume exactly 40,000 HE");
        for (int lane = 0; lane < 4; lane++) {
            var result = be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(lane));
            h.assertTrue(result.is(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.POLYMER).get()) && result.getCount() == 4,
                    "Independent factory channel did not finish in half the plant's duration: " + lane);
            for (int input = 0; input < 3; input++) {
                h.assertTrue(be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(lane) + input).isEmpty(), "Factory did not consume an exact item input");
                h.assertTrue(be.getInputTanks()[lane * 3 + input].isEmpty(), "Factory did not consume its exact fluid batch");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void realUpgradeItemsApplyLegacySpeedPowerAndOverdriveCosts(GameTestHelper h) {
        var polymer = recipe(h, "chem_polymer");
        h.assertTrue(polymer.getDuration() == 100 && polymer.getPowerConsumption() == 100, "Factory upgrade test recipe balance changed");
        int[] durations = {25, 50, 10}, powers = {800, 50, 2650}, steps = {4, 2, 10};
        for (int configuration = 0; configuration < durations.length; configuration++) {
            var be = place(h); load(h, be, 0, polymer);
            if (configuration == 0 || configuration == 2)
                be.getInventory().setStackInSlot(1, new ItemStack(ModItems.UPGRADE_SPEED_3.get()));
            if (configuration == 1 || configuration == 2)
                be.getInventory().setStackInSlot(2, new ItemStack(ModItems.UPGRADE_POWER_3.get()));
            if (configuration == 2)
                be.getInventory().setStackInSlot(3, new ItemStack(ModItems.UPGRADE_OVERDRIVE_3.get()));
            for (var type : List.of(com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType.SPEED,
                    com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType.POWER,
                    com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType.OVERDRIVE))
                h.assertTrue(Integer.valueOf(3).equals(be.getValidUpgrades().get(type)), "Factory does not advertise its real supported upgrade level");
            int steam = runPowered(h, be, durations[configuration] - 1, powers[configuration], 100);
            h.assertTrue(be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0)).isEmpty()
                    && be.getModule(0).getProgressInt() == polymer.getDuration() - steps[configuration],
                    "An upgrade finished early or used the wrong speed: configuration " + configuration);
            steam += runPowered(h, be, 1, powers[configuration], 100);
            var result = be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0));
            h.assertTrue(result.is(polymer.getItemOutputs().get(0).getItem()) && result.getCount() == 4
                    && be.getEnergyStored() == 0 && steam == durations[configuration] * 100 && be.getCoolingWater().isEmpty(),
                    "Actual upgrade items changed output, exact operating power or per-active-tick cooling: configuration " + configuration);
            for (int index = 0; index < 3; index++) h.assertTrue(
                    be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(0) + index).isEmpty()
                            && be.getInputTanks()[index].isEmpty(), "An upgraded channel did not consume its exact input batch");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void blockedOutputPausesOnlyItsLaneWithoutConsumingPowerOrCooling(GameTestHelper h) {
        var be = place(h); var polymer = recipe(h, "chem_polymer");
        for (int lane = 0; lane < 4; lane++) load(h, be, lane, polymer);
        for (int output = 0; output < 3; output++)
            be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0) + output, polymer.getItemOutputs().get(0).copyWithCount(64));
        h.assertTrue(runPowered(h, be, 50, 600, 300) == 15_000 && be.getEnergyStored() == 0, "Blocked channel consumed coolant/power or blocked other channels");
        h.assertTrue(be.getModule(0).getProgressInt() == 0 && be.getInputTanks()[0].getFill() == 1000
                && be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(0)).getCount() == 2,
                "Blocked channel consumed input or banked progress");
        for (int lane = 1; lane < 4; lane++)
            h.assertTrue(be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(lane)).getCount() == 4, "Output congestion crossed lanes");
        for (int output = 0; output < 3; output++) be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0) + output, ItemStack.EMPTY);
        h.assertTrue(runPowered(h, be, 50, 200, 100) == 5000 && be.getEnergyStored() == 0, "Unblocked lane charged the wrong operating cost");
        h.assertTrue(be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0)).getCount() == 4, "Unblocked factory lane did not resume");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void missingCoolantAndFullSteamPauseWithoutLosingInputs(GameTestHelper h) {
        var be = place(h); load(h, be, 0, recipe(h, "chem_polymer")); be.setEnergyStored(10_000);
        for (int i = 0; i < 10; i++) tick(be);
        h.assertTrue(be.getEnergyStored() == 10_000 && be.getModule(0).getProgressInt() == 0, "Dry factory processed a recipe");
        be.getCoolingWater().fillMb(Fluids.WATER, 100);
        be.getSpentSteam().fillMb(ModFluids.SPENTSTEAM.getSource(), 4000); tick(be);
        h.assertTrue(be.getCoolingWater().getFill() == 100 && be.getEnergyStored() == 10_000, "Steam backpressure consumed coolant or power");
        be.getSpentSteam().drainMb(100); tick(be);
        h.assertTrue(be.getCoolingWater().isEmpty() && be.getSpentSteam().getFill() == 4000
                && be.getEnergyStored() == 9800 && be.getModule(0).getProgressInt() == 2, "One available cooling quantum did not support exactly one tick");
        tick(be);
        h.assertTrue(be.getModule(0).getProgressInt() == 2 && be.getEnergyStored() == 9800
                && be.getInputTanks()[0].getFill() == 1000, "Cooling starvation lost buffered recipe progress/material");
        h.succeed();
    }

    private static BlockPos rotated(BlockPos offset, Direction facing) {
        Direction right = facing.getClockWise();
        // Canonical NORTH has right=EAST and forward=NORTH.
        return new BlockPos(offset.getX() * right.getStepX() - offset.getZ() * facing.getStepX(), offset.getY(),
                offset.getX() * right.getStepZ() - offset.getZ() * facing.getStepZ());
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void rotatedPortsSeparateCoolantLaneInputsAndOutputsAndSimulationIsReadOnly(GameTestHelper h) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            h.setBlock(POS, Blocks.AIR);
            h.setBlock(POS, ModBlocks.CHEMICAL_FACTORY.get().defaultBlockState().setValue(MachineChemicalFactoryBlock.FACING, facing));
            var be = (MachineChemicalFactoryBlockEntity) h.getBlockEntity(POS);
            h.assertTrue(be.setSelectedRecipe(1, recipe(h, "bomb_heavy_water_extraction").getId()), "Water recipe rejected");
            BlockPos coolantPos = h.absolutePos(POS.offset(rotated(new BlockPos(1, 0, -2), facing)));
            BlockPos lanePos = h.absolutePos(POS.offset(rotated(new BlockPos(2, 0, 1), facing)));
            var coolantPart = h.getLevel().getBlockEntity(coolantPos);
            var lanePart = h.getLevel().getBlockEntity(lanePos);
            h.assertTrue(coolantPart != null && lanePart != null, "Rotated factory ports have no real proxy blocks");
            var cooling = coolantPart.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(() -> new AssertionError("Missing dedicated cooling port"));
            var process = lanePart.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(() -> new AssertionError("Missing lane fluid port"));
            h.assertTrue(cooling.fill(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.SIMULATE) == 700
                    && be.getCoolingWater().isEmpty(), "Coolant simulation mutated the factory");
            h.assertTrue(cooling.fill(new FluidStack(Fluids.WATER, 700), IFluidHandler.FluidAction.EXECUTE) == 700
                    && be.getCoolingWater().getFill() == 700 && be.getInputTanks()[3].isEmpty(), "Coolant entered recipe tanks");
            h.assertTrue(process.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                    && be.getInputTanks()[3].getFill() == 1000 && be.getCoolingWater().getFill() == 700, "Recipe water entered coolant or another lane");
            var nativeCooling = be.getFluidEndpointForPart(coolantPos);
            var nativeProcess = be.getFluidEndpointForPart(lanePos);
            h.assertTrue(nativeCooling.transferFluid(Fluids.WATER, 0, 300) == 0 && be.getCoolingWater().getFill() == 1000
                    && be.getInputTanks()[3].getFill() == 1000, "HBM-native coolant transfer reached recipe tanks");
            h.assertTrue(nativeProcess.transferFluid(Fluids.WATER, 0, 500) == 0 && be.getInputTanks()[3].getFill() == 1500
                    && be.getCoolingWater().getFill() == 1000, "HBM-native recipe transfer reached coolant");
            h.assertTrue(nativeProcess.transferFluid(Fluids.WATER, 1, 100) == 100 && be.getInputTanks()[3].getFill() == 1500,
                    "HBM-native port silently changed fluid pressure");
            h.assertTrue(cooling.fill(new FluidStack(ModFluids.PETROLEUM.getSource(), 250), IFluidHandler.FluidAction.EXECUTE) == 0,
                    "Dedicated coolant port accepts industrial process fluids");
            be.getSpentSteam().fillMb(ModFluids.SPENTSTEAM.getSource(), 500);
            h.assertTrue(nativeCooling.getFluidAvailable(ModFluids.SPENTSTEAM.getSource(), 0) == 500
                    && nativeProcess.getFluidAvailable(ModFluids.SPENTSTEAM.getSource(), 0) == 0, "HBM-native coolant output leaked into process ports");
            h.assertTrue(cooling.drain(500, IFluidHandler.FluidAction.SIMULATE).getAmount() == 500 && be.getSpentSteam().getFill() == 500,
                    "Simulated steam extraction drained real coolant output");
            h.assertTrue(cooling.drain(500, IFluidHandler.FluidAction.EXECUTE).getAmount() == 500 && be.getSpentSteam().isEmpty(), "Steam output could not be drained");
            h.assertTrue(process.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "A process port extracts recipe inputs");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void internalFluidSharingIsTypeSafeBoundedAndConservative(GameTestHelper h) {
        var be = place(h);
        h.assertTrue(be.setSelectedRecipe(0, recipe(h, "bomb_crude_oil_fractionation").getId())
                && be.setSelectedRecipe(1, recipe(h, "chem_polymer").getId()), "Factory rejected a valid chained pair");
        be.getOutputTanks()[1].fillMb(ModFluids.PETROLEUM.getSource(), 1000);
        tick(be);
        h.assertTrue(be.getInputTanks()[3].getFill() == 50 && be.getOutputTanks()[1].getFill() == 950,
                "Internal chaining did not respect its 50 mB matching-pair budget");
        tick(be);
        h.assertTrue(be.getInputTanks()[3].getFill() == 100 && be.getOutputTanks()[1].getFill() == 900
                && be.getEnergyStored() == 0 && be.getCoolingWater().isEmpty(), "Fluid sharing created/lost material or powered a dry recipe");
        for (int tank = 0; tank < 12; tank++) if (tank != 3)
            h.assertTrue(be.getInputTanks()[tank].isEmpty(), "Fluid chaining crossed into an incompatible/unselected tank");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void automationCapabilitiesInvalidateAndCannotPullInputsOrDuplicateOutputs(GameTestHelper h) {
        var be = place(h); load(h, be, 0, recipe(h, "chem_polymer"));
        BlockPos port = be.getBlockPos().offset(2, 0, -1);
        var fluid = be.getFluidCapabilityForPart(port); var items = be.getItemCapabilityForPart(port);
        var itemHandler = items.orElseThrow(() -> new AssertionError("Missing factory lane item capability"));
        h.assertTrue(itemHandler.extractItem(0, 64, false).isEmpty(), "Automation can extract a live recipe input");
        var coal = be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(0)).copyWithCount(1);
        h.assertTrue(itemHandler.insertItem(1, coal.copy(), true).getCount() == 1
                && itemHandler.insertItem(2, coal.copy(), true).getCount() == 1,
                "Automation can clog a different ingredient position or an unused input slot");
        int secondInput = MachineChemicalFactoryBlockEntity.inputStart(0) + 1;
        var fluorite = be.getInventory().getStackInSlot(secondInput).copy();
        be.getInventory().setStackInSlot(secondInput, coal.copy());
        h.assertTrue(itemHandler.extractItem(1, 1, false).is(coal.getItem()), "Automation cannot recover an old misplaced ingredient");
        be.getInventory().setStackInSlot(secondInput, fluorite);
        be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0), new ItemStack(Items.DIAMOND, 2));
        int diamonds = 0;
        for (int slot = 0; slot < itemHandler.getSlots(); slot++) {
            var simulated = itemHandler.extractItem(slot, 1, true);
            if (simulated.is(Items.DIAMOND)) {
                h.assertTrue(be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0)).getCount() == 2, "Item simulation extracted output");
                diamonds += itemHandler.extractItem(slot, 1, false).getCount();
            }
        }
        h.assertTrue(diamonds == 1 && be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0)).getCount() == 1, "Factory output duplicated during automation");
        var energy = be.getCapability(ForgeCapabilities.ENERGY);
        h.assertTrue(energy.orElseThrow(AssertionError::new).receiveEnergy(12_345, true) == 12_345 && be.getEnergyStored() == 0,
                "Forge Energy simulation mutated factory energy");
        be.invalidateCaps();
        h.assertTrue(!fluid.isPresent() && !items.isPresent() && !energy.isPresent(), "Removed factory retained live capabilities");
        be.reviveCaps();
        h.assertTrue(be.getCapability(ForgeCapabilities.ENERGY).isPresent() && be.getFluidCapabilityForPart(port).isPresent()
                && be.getItemCapabilityForPart(port).isPresent(), "Factory capability revival lost automation");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void independentSelectionsProgressAndFluidsSurviveSaveAndLegacyStacksRemainIntact(GameTestHelper h) {
        var be = place(h);
        var names = List.of("chem_polymer", "bomb_crude_oil_fractionation", "bomb_heavy_water_extraction", "processing_solvent");
        for (int lane = 0; lane < 4; lane++) load(h, be, lane, recipe(h, names.get(lane)));
        be.setEnergyStored(1_000_000); be.getCoolingWater().fillMb(Fluids.WATER, 4000);
        for (int i = 0; i < 6; i++) tick(be);
        var restored = new MachineChemicalFactoryBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel()); restored.load(be.saveWithFullMetadata());
        for (int lane = 0; lane < 4; lane++) h.assertTrue(recipe(h, names.get(lane)).getId().equals(restored.getSelectedRecipeId(lane))
                && restored.getModule(lane).getProgressInt() == be.getModule(lane).getProgressInt()
                && restored.getModule(lane).getMaxProgress() == be.getModule(lane).getMaxProgress(), "A channel overwrote another channel's serialized module state");
        for (int i = 0; i < 3; i++) { tick(be); tick(restored); }
        h.assertTrue(restored.getEnergyStored() == be.getEnergyStored() && restored.getCoolingWater().getFill() == be.getCoolingWater().getFill()
                && restored.getSpentSteam().getFill() == be.getSpentSteam().getFill(), "Reload changed operating energy/cooling evolution");
        for (int lane = 0; lane < 4; lane++) h.assertTrue(restored.getModule(lane).getProgressInt() == be.getModule(lane).getProgressInt(), "Reload did not resume a channel identically");
        var legacyInventory = new ItemStackHandler(10);
        var old = new ItemStack(Items.DIAMOND, 7); old.getOrCreateTag().putInt("legacy_factory_marker", 2468);
        legacyInventory.setStackInSlot(9, old);
        CompoundTag legacy = new CompoundTag(); legacy.put("inventory", legacyInventory.serializeNBT()); legacy.putLong("energy", 12345); legacy.putLong("capacity", 1_000_000);
        restored.load(legacy);
        h.assertTrue(restored.getInventory().getSlots() == 32 && ItemStack.matches(old, restored.getInventory().getStackInSlot(9))
                && restored.getEnergyStored() == 12345, "Old ten-slot placeholder contents were deleted or rewritten");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void changedOrRemovedRecipeCancelsWithoutRefundingSpentPowerOrConsumingMaterials(GameTestHelper h) {
        var be = place(h); var original = recipe(h, "chem_polymer"); load(h, be, 0, original);
        be.setEnergyStored(20_000); be.getCoolingWater().fillMb(Fluids.WATER, 4000);
        for (int i = 0; i < 10; i++) tick(be);
        h.assertTrue(be.getModule(0).getProgressInt() == 20 && be.getEnergyStored() == 18_000, "Factory did not establish the expected active recipe");
        var manager = h.getLevel().getRecipeManager(); var oldRecipes = new ArrayList<Recipe<?>>(manager.getRecipes());
        try {
            var replacement = new ChemicalPlantRecipe(original.getId(), original.getItemInputs(), original.getFluidInputs(),
                    original.getItemOutputs(), original.getFluidOutputs(), 200, original.getPowerConsumption(), ItemStack.EMPTY, null, original.getBlueprintPool());
            var changed = new ArrayList<Recipe<?>>();
            for (Recipe<?> value : oldRecipes) changed.add(value.getId().equals(original.getId()) ? replacement : value);
            manager.replaceRecipes(changed); ModRecipeIndex.invalidateAll(); tick(be);
            h.assertTrue(be.getModule(0).getProgressInt() <= 2 && be.getEnergyStored() <= 18_000
                    && be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.outputStart(0)).isEmpty(), "Changed recipe reused old progress or refunded consumed power");
            manager.replaceRecipes(oldRecipes.stream().filter(value -> !value.getId().equals(original.getId())).toList());
            ModRecipeIndex.invalidateAll(); long before = be.getEnergyStored(); tick(be);
            h.assertTrue(be.getModule(0).getProgressInt() == 0 && be.getEnergyStored() == before
                    && be.getInputTanks()[0].getFill() == 1000
                    && be.getInventory().getStackInSlot(MachineChemicalFactoryBlockEntity.inputStart(0)).getCount() == 2,
                    "Removing a recipe lost inputs, kept progressing or consumed idle power");
            // A reload may change the input's substance without changing its ID.
            // Retain the old fluid, but stop advertising/accepting either kind
            // until the incompatible buffer has been recovered or drained.
            var changedFluid = new ChemicalPlantRecipe(original.getId(), original.getItemInputs(),
                    List.of(new ChemicalPlantRecipe.FluidIngredient(id("naphtha"), 1000)),
                    original.getItemOutputs(), original.getFluidOutputs(), 200, original.getPowerConsumption(),
                    ItemStack.EMPTY, null, original.getBlueprintPool());
            var fluidRecipes = new ArrayList<Recipe<?>>();
            for (Recipe<?> value : oldRecipes) fluidRecipes.add(value.getId().equals(original.getId()) ? changedFluid : value);
            manager.replaceRecipes(fluidRecipes); ModRecipeIndex.invalidateAll(); tick(be);
            BlockPos port = be.getBlockPos().offset(2, 0, -1);
            var forgePort = be.getFluidCapabilityForPart(port).orElseThrow(AssertionError::new);
            var nativePort = be.getFluidEndpointForPart(port);
            var fluidA = ModFluids.PETROLEUM.getSource(); var fluidB = ModFluids.NAPHTHA.getSource();
            h.assertTrue(be.getInputTanks()[0].getStoredFluid() == fluidA && be.getInputTanks()[0].getFill() == 1000,
                    "Changing a recipe's fluid silently destroyed the old substance");
            for (var fluid : List.of(fluidA, fluidB)) {
                h.assertTrue(!forgePort.isFluidValid(0, new FluidStack(fluid, 100))
                        && forgePort.fill(new FluidStack(fluid, 100), IFluidHandler.FluidAction.EXECUTE) == 0
                        && nativePort.getDemand(fluid, 0) == 0 && nativePort.transferFluid(fluid, 0, 100) == 100,
                        "Changed-fluid recipe port accepts or advertises incompatible incoming fluid");
            }
            h.assertTrue(be.getInputTanks()[0].getFill() == 1000 && be.getModule(0).getProgressInt() == 0
                    && be.getEnergyStored() == before, "Blocked reloaded recipe mutated material or spent power");
            be.getInputTanks()[0].drainMb(1000); tick(be);
            h.assertTrue(original.getId().equals(be.getSelectedRecipeId(0))
                    && forgePort.fill(new FluidStack(fluidB, 400), IFluidHandler.FluidAction.SIMULATE) == 400
                    && be.getInputTanks()[0].isEmpty(), "Drained recipe did not reconfigure without changing its ID");
            h.assertTrue(forgePort.fill(new FluidStack(fluidB, 400), IFluidHandler.FluidAction.EXECUTE) == 400
                    && nativePort.transferFluid(fluidB, 0, 200) == 0
                    && be.getInputTanks()[0].getStoredFluid() == fluidB && be.getInputTanks()[0].getFill() == 600,
                    "Forge/native ports did not accept the new substance after draining the old buffer");
            h.assertTrue(forgePort.fill(new FluidStack(fluidA, 100), IFluidHandler.FluidAction.EXECUTE) == 0
                    && nativePort.transferFluid(fluidA, 0, 100) == 100 && be.getInputTanks()[0].getFill() == 600,
                    "The old recipe substance remained accepted after reconfiguration");
        } finally { manager.replaceRecipes(oldRecipes); ModRecipeIndex.invalidateAll(); }
        h.succeed();
    }

    private static void split16(SimpleContainerData data, int first, long value, int count) {
        for (int i = 0; i < count; i++) data.set(first + i, (short) ((value >>> (i * 16)) & 0xFFFF));
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void menuSlotsAreLiveAndSignedShortWireSlicesRetainLargeProgressAndEnergy(GameTestHelper h) {
        var be = place(h); var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(4));
        try {
            var data = new SimpleContainerData(28);
            long energy = 3_222_333_444L, maximum = 10_000_000_007L;
            for (int lane = 0; lane < 4; lane++) {
                split16(data, lane * 2, 50_000 + lane, 2);
                split16(data, 8 + lane * 2, 100_003 + lane, 2);
                data.set(16 + lane, 1);
            }
            split16(data, 20, energy, 4); split16(data, 24, maximum, 4);
            var menu = new MachineChemicalFactoryMenu(1, player.getInventory(), be, data);
            h.assertTrue(be.getMenuData().getCount() == 28 && menu.slots.size() == 68, "Factory omitted player/machine inventory or data slices");
            for (int lane = 0; lane < 4; lane++) h.assertTrue(menu.getProgress(lane) == 50_000 + lane
                    && menu.getMaxProgress(lane) == 100_003 + lane && menu.getDidProcess(lane), "Signed 16-bit progress synchronization truncated a channel");
            h.assertTrue(menu.getEnergyStored() == energy && menu.getMaxEnergyStored() == maximum, "Signed 16-bit wire values truncated factory energy");
            for (var slot : menu.slots) h.assertTrue(slot.x >= 1 && slot.y >= 1 && slot.x + 17 <= 248 && slot.y + 17 <= 216,
                    "Factory slot escapes its GUI: " + slot.index);
            be.getInventory().setStackInSlot(5, new ItemStack(Items.IRON_INGOT, 3));
            h.assertTrue(menu.getSlot(5).getItem().getCount() == 3, "Factory GUI displays a detached machine inventory");
            player.getInventory().setItem(9, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
            h.assertTrue(!menu.quickMoveStack(player, 32).isEmpty() && be.getInventory().getStackInSlot(0).is(ModItems.CREATIVE_BATTERY.get()),
                    "Shift-click did not route battery to the real utility slot");
            h.assertTrue(menu.stillValid(player), "Nearby valid factory GUI rejected its player");
            player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!menu.stillValid(player), "Factory GUI accepts a distant player");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void selectionRequiresTheMatchingNearbyMenuAndNeverVoidsIncompatibleFluid(GameTestHelper h) {
        var be = place(h); var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(4));
        var polymer = recipe(h, "chem_polymer");
        try {
            h.assertTrue(!SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 0, polymer.getId()),
                    "Factory can be reconfigured without its active menu");
            var menu = new MachineChemicalFactoryMenu(1, player.getInventory(), be, be.getMenuData());
            player.containerMenu = menu;
            h.assertTrue(SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 0, polymer.getId()), "Nearby factory recipe selection failed");
            h.assertTrue(!SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), -1, polymer.getId())
                    && !SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 4, polymer.getId())
                    && !SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos().east(), 0, polymer.getId())
                    && !SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 0, id("missing_factory_recipe")),
                    "Invalid lane, position or unavailable recipe reached a factory channel");
            load(h, be, 0, polymer); be.setEnergyStored(20_000); be.getCoolingWater().fillMb(Fluids.WATER, 4000);
            for (int i = 0; i < 5; i++) tick(be);
            int progress = be.getModule(0).getProgressInt();
            h.assertTrue(progress == 10 && SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 0, polymer.getId())
                    && be.getModule(0).getProgressInt() == progress, "Reapplying the same selection reset paid progress");
            h.assertTrue(!SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 0, recipe(h, "bomb_heavy_water_extraction").getId())
                    && be.getInputTanks()[0].getFill() == 1000 && polymer.getId().equals(be.getSelectedRecipeId(0)),
                    "Changing a recipe silently voided incompatible buffered fluid");
            var pooled = recipe(h, "chem_birkeland");
            h.assertTrue(pooled.requiresBlueprint() && !SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 1, pooled.getId()),
                    "A channel bypassed its own blueprint pool");
            var folder = new ItemStack(ModItems.BLUEPRINT_FOLDER.get()); ItemBlueprintFolder.writeBlueprintPool(folder, pooled.getBlueprintPool());
            be.getInventory().setStackInSlot(MachineChemicalFactoryBlockEntity.blueprintSlot(1), folder);
            h.assertTrue(SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 1, pooled.getId())
                    && !SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 2, pooled.getId()), "Blueprint authorization leaked to another channel");
            h.assertTrue(be.setSelectedRecipe(2, recipe(h, "bomb_crude_oil_fractionation").getId()), "Factory rejected an available second recipe");
            be.getOutputTanks()[6].fillMb(ModFluids.LIGHTOIL.getSource(), 500);
            h.assertTrue(!be.setSelectedRecipe(2, polymer.getId()) && be.getOutputTanks()[6].getFill() == 500,
                    "Selecting a recipe silently voided buffered fluid output");
            player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!SetChemicalFactoryRecipeC2SPacket.apply(player, be.getBlockPos(), 1, null), "Distant packet reconfigured the factory");
        } finally { player.containerMenu = player.inventoryMenu; player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void placementAndDismantlingPreserveNeighborsAndDropAllInventoryExactlyOnce(GameTestHelper h) {
        var state = ModBlocks.CHEMICAL_FACTORY.get().defaultBlockState();
        BlockPos blocked = POS.offset(2, 2, 2);
        h.setBlock(blocked, Blocks.DIAMOND_BLOCK);
        h.assertTrue(!state.canSurvive(h.getLevel(), h.absolutePos(POS)), "Factory placement accepts an occupied required cell");
        h.assertBlockPresent(Blocks.DIAMOND_BLOCK, blocked);
        h.setBlock(blocked, Blocks.AIR);
        var be = place(h); BlockPos core = be.getBlockPos();
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) for (int z = -2; z <= 2; z++) {
            BlockPos absolute = core.offset(x, y, z);
            var actual = h.getLevel().getBlockState(absolute);
            h.assertTrue(!actual.getCollisionShape(h.getLevel(), absolute).isEmpty(), "Factory contains a missing collision cell");
            if (x == 0 && y == 0 && z == 0) continue;
            h.assertTrue(actual.is(ModBlocks.UNIVERSAL_MACHINE_PART.get())
                    && h.getLevel().getBlockEntity(absolute) instanceof com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity part
                    && core.equals(part.getControllerPos()), "A factory part lost its owner or physical block");
        }
        BlockPos unrelated = POS.offset(3, 1, 0); h.setBlock(unrelated, Blocks.DIAMOND_BLOCK);
        String marker = UUID.randomUUID().toString();
        var diamonds = new ItemStack(Items.DIAMOND, 7); diamonds.getOrCreateTag().putString("factory_drop_marker", marker);
        var upgrade = new ItemStack(ModItems.UPGRADE_POWER_1.get()); upgrade.getOrCreateTag().putString("factory_drop_marker", marker);
        be.getInventory().setStackInSlot(9, diamonds); be.getInventory().setStackInSlot(1, upgrade);
        AABB area = new AABB(core.offset(-3, -1, -3), core.offset(4, 4, 4));
        int factoriesBefore = h.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream()
                .filter(entity -> entity.getItem().is(ModBlocks.CHEMICAL_FACTORY.get().asItem())).mapToInt(entity -> entity.getItem().getCount()).sum();
        var energy = be.getCapability(ForgeCapabilities.ENERGY);
        h.getLevel().destroyBlock(core.above(2).east(), true);
        h.assertTrue(be.isRemoved() && !energy.isPresent(), "Removing an upper factory part left an active controller");
        for (int x = -2; x <= 2; x++) for (int y = 0; y < 3; y++) for (int z = -2; z <= 2; z++)
            h.assertTrue(h.getLevel().getBlockState(core.offset(x, y, z)).isAir(), "Dismantling left an orphaned factory part");
        h.assertBlockPresent(Blocks.DIAMOND_BLOCK, unrelated);
        int recoveredDiamonds = 0, recoveredUpgrades = 0, recoveredFactories = 0;
        for (var entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, area)) {
            var stack = entity.getItem();
            if (stack.is(ModBlocks.CHEMICAL_FACTORY.get().asItem())) recoveredFactories += stack.getCount();
            if (stack.hasTag() && marker.equals(stack.getTag().getString("factory_drop_marker"))) {
                if (stack.is(Items.DIAMOND)) recoveredDiamonds += stack.getCount();
                if (stack.is(ModItems.UPGRADE_POWER_1.get())) recoveredUpgrades += stack.getCount();
            }
        }
        h.assertTrue(recoveredDiamonds == 7 && recoveredUpgrades == 1 && recoveredFactories - factoriesBefore == 1,
                "Dismantling duplicated/lost utility slots, process inventory or the machine itself: " + recoveredDiamonds + "/" + recoveredUpgrades + "/" + (recoveredFactories - factoriesBefore));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void ordinaryBucketsUseTheClickedCoolantPortAndCannotFallBackIntoRecipeWater(GameTestHelper h) {
        var be = place(h); h.assertTrue(be.setSelectedRecipe(1, recipe(h, "bomb_heavy_water_extraction").getId()), "Water recipe rejected");
        BlockPos port = be.getBlockPos().offset(1, 0, -2);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(4));
        try {
            player.setGameMode(GameType.SURVIVAL);
            var hit = new BlockHitResult(Vec3.atCenterOf(port), Direction.NORTH, port, false);
            for (int bucket = 1; bucket <= 4; bucket++) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
                var result = h.getLevel().getBlockState(port).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
                h.assertTrue(result.consumesAction() && player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET)
                        && be.getCoolingWater().getFill() == bucket * 1000 && be.getInputTanks()[3].isEmpty(), "A water bucket used the wrong clicked-port handler");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            h.getLevel().getBlockState(port).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.WATER_BUCKET)
                    && be.getCoolingWater().getFill() == 4000 && be.getInputTanks()[3].isEmpty(), "A full coolant port redirected the bucket into recipe water");
        } finally { player.containerMenu = player.inventoryMenu; player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void clearingAndDrainingRecoversLeftoverInputsWithoutExportingCoolantOrOtherActiveLanes(GameTestHelper h) {
        var be = place(h); h.assertTrue(be.setSelectedRecipe(0, recipe(h, "bomb_heavy_water_extraction").getId()), "Water recipe rejected");
        h.assertTrue(be.setSelectedRecipe(1, recipe(h, "chem_polymer").getId()), "Second channel recipe rejected");
        be.getInputTanks()[0].fillMb(Fluids.WATER, 200); be.getInputTanks()[3].fillMb(ModFluids.PETROLEUM.getSource(), 100);
        be.getCoolingWater().fillMb(Fluids.WATER, 300);
        BlockPos port = be.getBlockPos().offset(2, 0, -1);
        var fluid = be.getFluidCapabilityForPart(port).orElseThrow(AssertionError::new);
        var nativePort = be.getFluidEndpointForPart(port);
        h.assertTrue(fluid.drain(new FluidStack(Fluids.WATER, 200), IFluidHandler.FluidAction.EXECUTE).isEmpty()
                && nativePort.getFluidAvailable(Fluids.WATER, 0) == 0, "An active recipe input can be exported");
        h.assertTrue(be.setSelectedRecipe(0, null) && be.getInputTanks()[0].getFill() == 200, "Clearing a recipe deleted its retained fluid");
        h.assertTrue(nativePort.getFluidAvailable(Fluids.WATER, 0) == 200, "A cleared lane cannot recover leftover input through HBM pipes");
        nativePort.useUpFluid(Fluids.WATER, 0, 100);
        h.assertTrue(be.getInputTanks()[0].getFill() == 100 && fluid.drain(100, IFluidHandler.FluidAction.SIMULATE).getAmount() == 100
                && be.getInputTanks()[0].getFill() == 100, "Native cleanup or Forge drain simulation lost fluid");
        h.assertTrue(fluid.drain(100, IFluidHandler.FluidAction.EXECUTE).getAmount() == 100 && be.getInputTanks()[0].isEmpty()
                && be.getCoolingWater().getFill() == 300 && be.getInputTanks()[3].getFill() == 100, "Cleanup drained coolant or another active lane");
        h.assertTrue(be.setSelectedRecipe(0, recipe(h, "chem_polymer").getId()), "Drained lane remains locked to its former fluid type");
        var corrupt = be.saveWithFullMetadata();
        corrupt.getCompound("lane0").putDouble("Progress_0", Double.NaN);
        var restored = new MachineChemicalFactoryBlockEntity(be.getBlockPos(), be.getBlockState()); restored.setLevel(h.getLevel()); restored.load(corrupt);
        h.assertTrue(Double.isFinite(restored.getModule(0).getProgress()) && restored.getModule(0).getProgress() == 0,
                "Non-finite saved progress poisoned factory simulation");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory")
    public static void realAssemblerBuildsFactoryFromFourPlantsWithoutMissingIngredients(GameTestHelper h) {
        var construction = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id("factory/chemical_factory")).orElseThrow();
        h.assertTrue(construction.getInputDisplaySlots().stream().anyMatch(input -> input.count() == 4
                && input.ingredient().test(new ItemStack(ModBlocks.CHEMICAL_PLANT.get()))), "Factory construction bypasses its four working plant cores");
        h.setBlock(POS, Blocks.AIR); h.setBlock(POS, ModBlocks.MACHINE_ASSEMBLER.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(POS);
        var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get()); ItemAssemblyTemplate.writeRecipeOutput(template, new ItemStack(ModBlocks.CHEMICAL_FACTORY.get()));
        assembler.getInventory().setStackInSlot(4, template);
        int slot = 6;
        for (var input : construction.getInputDisplaySlots()) {
            h.assertTrue(input.ingredient().getItems().length > 0 && slot < 18, "Factory construction has missing or excess ingredients");
            assembler.getInventory().setStackInSlot(slot++, input.ingredient().getItems()[0].copyWithCount(input.count()));
        }
        var fe = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < construction.getDuration(); tick++) {
            h.assertTrue(fe.receiveEnergy(construction.getPowerConsumption(), false) == construction.getPowerConsumption(), "Assembler rejected factory construction power");
            MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
        }
        h.assertTrue(assembler.getInventory().getStackInSlot(5).is(ModBlocks.CHEMICAL_FACTORY.get().asItem())
                && assembler.getInventory().getStackInSlot(5).getCount() == 1 && assembler.getEnergyStored() == 0, "Powered factory assembly failed or used the wrong power");
        for (int input = 6; input < 18; input++) h.assertTrue(assembler.getInventory().getStackInSlot(input).isEmpty(), "Factory construction did not consume exact components");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_factory", timeoutTicks = 400)
    public static void completedFactoryRetainsPositiveProjectEValue(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                != com.hbm_m.config.ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        h.succeedWhen(() -> {
            try {
                if (((Number) value.invoke(proxy, new ItemStack(ModBlocks.CHEMICAL_FACTORY.get()))).longValue() <= 0) {
                    var diagnostic = new StringBuilder("The working Chemical Factory lost its ProjectE recipe mapping; components:");
                    for (String path : List.of("chemical_plant", "plate_steel", "plate_advanced_alloy", "rubber_ingot", "pipe_copper", "motor", "advanced_circuit",
                            "insulator", "coil_tungsten", "analog_circuit", "steel_ingot", "advanced_alloy_ingot", "sulfur", "wire_carbon", "capacitor", "microchip", "pcb")) {
                        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("hbm_m", path));
                        diagnostic.append(' ').append(path).append('=').append(value.invoke(proxy, new ItemStack(item)));
                    }
                    h.assertTrue(false, diagnostic.toString());
                }
                var construction = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id("factory/chemical_factory")).orElseThrow();
                long componentCost = 0;
                for (var ingredient : construction.getInputDisplaySlots()) {
                    long cheapest = Long.MAX_VALUE;
                    for (var alternative : ingredient.ingredient().getItems()) {
                        long emc = ((Number) value.invoke(proxy, alternative.copyWithCount(1))).longValue();
                        if (emc > 0) cheapest = Math.min(cheapest, emc);
                    }
                    h.assertTrue(cheapest < Long.MAX_VALUE, "A factory construction component has no positive ProjectE route: " + ingredient.ingredient().toJson());
                    componentCost += cheapest * ingredient.count();
                }
                long factoryValue = ((Number) value.invoke(proxy, new ItemStack(ModBlocks.CHEMICAL_FACTORY.get()))).longValue();
                h.assertTrue(factoryValue <= componentCost, "Factory assembly creates EMC from its construction inputs");
            } catch (ReflectiveOperationException error) { throw new AssertionError("Cannot inspect factory EMC", error); }
        });
    }

    @GameTest(template = "empty", batch = "chemical_factory", timeoutTicks = 400)
    public static void realCopperMeltingAndPipeCastingRetainConservativeProjectEValue(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                == com.hbm_m.config.ModClothConfig.ProjectEPolicy.OFF) { h.succeed(); return; }
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        var copper = new ItemStack(Items.COPPER_INGOT);
        var molten = com.hbm_m.recipe.CrucibleSmeltingRecipes.smelt(copper);
        h.assertTrue(molten != null && !molten.isEmpty(), "Real copper crucible input has no molten material output");
        var pipe = com.hbm_m.recipe.MoldCastingRecipes.getOutput(com.hbm_m.item.material.ItemCastMold.MoldType.PIPE, molten.type);
        h.assertTrue(pipe.is(ModItems.PIPE_COPPER.get()), "Real copper pipe mold resolves to a different output");
        int moldCost = com.hbm_m.recipe.MoldCastingRecipes.getCost(com.hbm_m.item.material.ItemCastMold.MoldType.PIPE);
        h.succeedWhen(() -> {
            try {
                long pipeValue = ((Number) value.invoke(proxy, pipe.copyWithCount(1))).longValue();
                long copperValue = ((Number) value.invoke(proxy, copper)).longValue();
                h.assertTrue(pipeValue > 0 && copperValue > 0
                        && pipeValue * pipe.getCount() * molten.amount <= copperValue * moldCost,
                        "Real copper melting/casting lost its pipe value or generated EMC: pipe=" + pipeValue + ", copper=" + copperValue);
            } catch (ReflectiveOperationException error) { throw new AssertionError("Cannot inspect foundry EMC", error); }
        });
    }
}
