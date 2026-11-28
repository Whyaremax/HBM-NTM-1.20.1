package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CrystallizerRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_nuclear_repair")
@PrefixGameTestTemplate(false)
public final class OreProcessingGameTests {
    private OreProcessingGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void acidizerChargesThroughAnActualHbmCable(GameTestHelper helper) {
        BlockPos core = new BlockPos(2, 2, 4);
        helper.setBlock(core, ModBlocks.CRYSTALLIZER.get());
        helper.setBlock(core.north(2), ModBlocks.WIRE_COATED.get());
        helper.setBlock(core.north(3), ModBlocks.MACHINE_BATTERY.get());
        var battery = (com.hbm_m.blockentity.machines.MachineBatteryBlockEntity) helper.getBlockEntity(core.north(3));
        battery.setEnergyStored(50_000);
        battery.modeOnNoSignal = 2;
        var machine = (MachineCrystallizerBlockEntity) helper.getBlockEntity(core);
        helper.succeedWhen(() -> helper.assertTrue(machine.getEnergyStored() > 0,
                "Acidizer receives no power through HBM cable connected to the center of its base"));
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void acidizerAcceptsOrdinaryMinedRawMaterials(GameTestHelper helper) {
        var acid = dev.architectury.fluid.FluidStack.create(ModFluids.SULFURIC_ACID.getSource(), 500);
        for (var raw : new net.minecraft.world.item.Item[]{ModItems.URANIUM_RAW.get(), ModItems.THORIUM_RAW.get(),
                ModItems.TUNGSTEN_RAW.get(), ModItems.TITANIUM_RAW.get()}) {
            helper.assertTrue(CrystallizerRecipes.findRecipe(new ItemStack(raw), acid) != null,
                    "Acidizer requires Silk Touch instead of mined raw material: " + BuiltInRegistries.ITEM.getKey(raw));
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void generatedMachineRecipesHaveRealInputs(GameTestHelper helper) {
        var failures = new java.util.TreeSet<String>();
        for (var recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (!recipe.getId().getNamespace().equals("hbm_m")) continue;
            for (var ingredient : recipe.getIngredients()) {
                if (ingredient == net.minecraft.world.item.crafting.Ingredient.EMPTY) continue;
                if (java.util.Arrays.stream(ingredient.getItems()).filter(stack -> !stack.is(Items.BARRIER)).noneMatch(ingredient::test)) {
                    failures.add(recipe.getId() + " -> " + ingredient.toJson());
                }
            }
        }
        helper.assertTrue(failures.isEmpty(), "Unusable recipe ingredients: " + failures);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void acidizerAcceptsFeOnEveryBaseEdgeAndOrientation(GameTestHelper helper) {
        BlockPos core = new BlockPos(2, 2, 2);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            helper.setBlock(core, Blocks.AIR);
            helper.setBlock(core, ModBlocks.CRYSTALLIZER.get().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, facing));
            var machine = (MachineCrystallizerBlockEntity) helper.getBlockEntity(core);
            // Simulate a saved pre-fix center-edge part; existing structures
            // must acquire the new port role without destroying inventory.
            ((com.hbm_m.interfaces.IMultiblockPart) helper.getBlockEntity(core.west()))
                    .setPartRole(com.hbm_m.multiblock.PartRole.DEFAULT);
            var controller = (com.hbm_m.interfaces.IMultiblockController) machine.getBlockState().getBlock();
            // The production repair deliberately waits for a nearby player
            // and loaded neighboring chunks; satisfy those real prerequisites.
            var player = CompatibilityGameTests.makeHeadlessPlayer(helper, machine.getBlockPos().above(7));
            try {
                int chunkX = machine.getBlockPos().getX() >> 4;
                int chunkZ = machine.getBlockPos().getZ() >> 4;
                for (int x = chunkX - 2; x <= chunkX + 2; x++) {
                    for (int z = chunkZ - 2; z <= chunkZ + 2; z++) helper.getLevel().getChunk(x, z);
                }
                helper.assertTrue(controller.getStructureHelper().attemptAutoRepair(helper.getLevel(), machine.getBlockPos(),
                        machine.getBlockState(), controller), "Saved Acidizer port roles were not upgraded");
            } finally {
                helper.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            for (Direction edge : Direction.Plane.HORIZONTAL) {
                var part = helper.getBlockEntity(core.relative(edge));
                helper.assertTrue(part != null, "Missing Acidizer base part " + facing + "/" + edge);
                IEnergyStorage energy = part.getCapability(ForgeCapabilities.ENERGY, edge)
                        .orElseThrow(() -> new AssertionError("No cable power input " + facing + "/" + edge));
                long before = machine.getEnergyStored();
                helper.assertTrue(energy.receiveEnergy(1000, true) == 1000 && machine.getEnergyStored() == before,
                        "Simulated FE insertion changed Acidizer energy");
                helper.assertTrue(energy.receiveEnergy(1000, false) == 1000 && machine.getEnergyStored() == before + 1000,
                        "Cable input did not reach Acidizer controller");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 640)
    public static void acidizerActuallyProcessesPlutoniumFromExternalPowerAndAcid(GameTestHelper helper) {
        BlockPos core = new BlockPos(2, 2, 2);
        helper.setBlock(core, ModBlocks.CRYSTALLIZER.get());
        var machine = (MachineCrystallizerBlockEntity) helper.getBlockEntity(core);
        var port = helper.getBlockEntity(core.north());
        var energy = port.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).orElseThrow(AssertionError::new);
        var fluid = port.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        for (int i = 0; i < 600; i++) helper.assertTrue(energy.receiveEnergy(1000, false) == 1000, "FE rejected");
        helper.assertTrue(fluid.fill(new FluidStack(ModFluids.SULFURIC_ACID.getSource(), 500),
                IFluidHandler.FluidAction.EXECUTE) == 500, "Acidizer rejected sulfuric acid through its base");
        machine.getInventory().setStackInSlot(0, new ItemStack(ModItems.getIngot(ModIngots.PLUTONIUM).get(), 4));
        helper.runAtTickTime(610, () -> {
            helper.assertTrue(machine.getInventory().getStackInSlot(2).is(ModItems.CRYSTAL_PLUTONIUM.get()), "No plutonium crystal after full cycle");
            helper.assertTrue(machine.getInventory().getStackInSlot(0).isEmpty(), "Acidizer did not consume four ingots");
            helper.assertTrue(machine.getTank().getFluidAmountMb() == 0 && machine.getEnergyStored() == 0,
                    "Acidizer did not consume exactly 500 mB and 600,000 FE");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void centrifugeExecutesAllThreeBombIsotopeRecipes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) helper.getBlockEntity(pos);
        var inputs = new ModIngots[]{ModIngots.URANIUM, ModIngots.PLUTONIUM, ModIngots.SCHRABIDIUM};
        var outputs = new net.minecraft.world.item.Item[]{ModItems.NUGGET_U235.get(), ModItems.NUGGET_PU239.get(), ModItems.NUGGET_SOLINIUM.get()};
        for (int r = 0; r < inputs.length; r++) {
            for (int slot = 0; slot < 6; slot++) machine.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            machine.getInventory().setStackInSlot(1, new ItemStack(ModItems.getIngot(inputs[r]).get()));
            var energy = machine.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
            while (machine.getEnergyStored() < 4000) energy.receiveEnergy(1000, false);
            for (int t = 0; t < 145; t++) MachineCentrifugeBlockEntity.tick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
            boolean found = false;
            for (int slot = 2; slot < 6; slot++) found |= machine.getInventory().getStackInSlot(slot).is(outputs[r]);
            helper.assertTrue(found && machine.getInventory().getStackInSlot(1).isEmpty(), "Unusable bomb isotope recipe: " + inputs[r]);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void everyAcidizerOreCrystalHasWorkingDownstreamProcessing(GameTestHelper helper) {
        for (var recipe : CrystallizerRecipes.getAll()) {
            String path = BuiltInRegistries.ITEM.getKey(recipe.getOutput().getItem()).getPath();
            if (!path.startsWith("crystal_") || path.equals("crystal_trixite")) continue;
            var output = CentrifugeRecipes.getOutput(helper.getLevel(), recipe.getOutput());
            boolean chemical = helper.getLevel().getRecipeManager().getAllRecipesFor(com.hbm_m.recipe.ChemicalPlantRecipe.Type.INSTANCE)
                    .stream().anyMatch(r -> r.getIngredients().stream().anyMatch(i -> i.test(recipe.getOutput())));
            boolean smelting = helper.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.SMELTING)
                    .stream().anyMatch(r -> r.getIngredients().stream().anyMatch(i -> i.test(recipe.getOutput())));
            helper.assertTrue(chemical || smelting || output != null && java.util.Arrays.stream(output).anyMatch(stack -> !stack.isEmpty()),
                    "Acidizer produces a dead-end crystal: " + path);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void radiationSurvivesPowderAndStorageConversions(GameTestHelper helper) {
        for (ModIngots material : ModIngots.values()) {
            float base = radiation(new ItemStack(ModItems.getIngot(material).get()));
            var powder = ModItems.getPowder(material);
            if (powder != null) helper.assertTrue(Math.abs(radiation(new ItemStack(powder.get())) - base) < 0.001f,
                    "Powder radiation differs from ingot: " + material);
            if (base > 0 && ModBlocks.hasIngotBlock(material)) helper.assertTrue(
                    Math.abs(radiation(new ItemStack(ModBlocks.getIngotBlock(material).get())) - base * 9) < 0.01f,
                    "Storage block radiation does not conserve nine ingots: " + material);
        }
        helper.assertTrue(radiation(new ItemStack(ModItems.CRYSTAL_PLUTONIUM.get())) == 30f, "Plutonium concentrate is not four ingots of radiation");
        helper.assertTrue(radiation(new ItemStack(Items.IRON_INGOT)) == 0, "Third-party/vanilla hazard boundary regressed");
        helper.succeed();
    }

    private static float radiation(ItemStack stack) {
        return HazardSystem.getHazardLevelFromStack(stack, HazardRegistry.RADIATION);
    }
}
