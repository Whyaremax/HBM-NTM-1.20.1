package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.item.industrial.ResearchFuelPlateItem;
import com.hbm_m.item.industrial.ResearchSpentFuel;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.PurexRecipe;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real paid PUREX processing and original fuel blending, not registry-only acceptance. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class PurexProgressionGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private record Product(String id, int count) {}
    private static Product product(String id, int count) { return new Product(id, count); }
    // Independent transcription of PUREXRecipes.java:238-370. MEP really totals
    // eleven nuggets in the source; do not silently invent a twelfth product.
    private static final Map<String, List<Product>> PWR_PRODUCTS = Map.ofEntries(
        Map.entry("meu", List.of(product("nugget_u238", 3), product("nugget_plutonium", 4), product("nugget_technetium", 2), product("nuclear_waste_tiny", 3))),
        Map.entry("heu233", List.of(product("nugget_u235", 3), product("nugget_pu238", 3), product("nugget_technetium", 1), product("nuclear_waste_tiny", 5))),
        Map.entry("heu235", List.of(product("nugget_neptunium", 3), product("nugget_pu238", 3), product("nugget_technetium", 1), product("nuclear_waste_tiny", 5))),
        Map.entry("men", List.of(product("nugget_u238", 3), product("nugget_pu239", 4), product("nugget_technetium", 2), product("nuclear_waste_tiny", 3))),
        Map.entry("hen237", List.of(product("nugget_pu238", 2), product("nugget_pu239", 4), product("nugget_technetium", 1), product("nuclear_waste_tiny", 5))),
        Map.entry("mox", List.of(product("nugget_u238", 3), product("nugget_pu240", 4), product("nugget_technetium", 2), product("nuclear_waste_tiny", 3))),
        Map.entry("mep", List.of(product("nugget_lead", 2), product("nugget_pu_mix", 4), product("nugget_technetium", 2), product("nuclear_waste_tiny", 3))),
        Map.entry("hep239", List.of(product("nugget_pu_mix", 2), product("nugget_pu240", 4), product("nugget_technetium", 1), product("nuclear_waste_tiny", 5))),
        Map.entry("hep241", List.of(product("nugget_lead", 3), product("nugget_zirconium", 2), product("nugget_technetium", 1), product("nuclear_waste_tiny", 6))),
        Map.entry("mea", List.of(product("nugget_lead", 3), product("nugget_zirconium", 2), product("nugget_technetium", 1), product("nuclear_waste_tiny", 6))),
        Map.entry("hea242", List.of(product("nugget_lead", 3), product("nugget_zirconium", 2), product("nugget_technetium", 1), product("nuclear_waste_tiny", 6))),
        Map.entry("hes326", List.of(product("nugget_solinium", 3), product("nugget_lead", 2), product("nugget_euphemium", 1), product("nuclear_waste_tiny", 6))),
        Map.entry("hes327", List.of(product("nugget_australium", 4), product("nugget_lead", 1), product("nugget_euphemium", 1), product("nuclear_waste_tiny", 6))),
        Map.entry("bfb_am_mix", List.of(product("nugget_am_mix", 9), product("nugget_pu_mix", 2), product("nugget_bismuth", 6), product("nuclear_waste_tiny", 1))),
        Map.entry("bfb_pu241", List.of(product("nugget_pu241", 9), product("nugget_pu_mix", 2), product("nugget_bismuth", 6), product("nuclear_waste_tiny", 1)))
    );
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
    private static ItemStack item(String path, int count) {
        var key = id(path);
        if (!BuiltInRegistries.ITEM.containsKey(key)) throw new AssertionError("Unregistered PUREX material: " + key);
        return new ItemStack(BuiltInRegistries.ITEM.get(key), count);
    }
    private static PurexRecipe recipe(GameTestHelper h, String path) {
        var recipe = h.getLevel().getRecipeManager().byKey(id("purex/" + path)).orElseThrow();
        h.assertTrue(recipe instanceof PurexRecipe, "Wrong PUREX recipe type: " + path);
        return (PurexRecipe) recipe;
    }
    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
    }
    private static ItemStack craft(GameTestHelper h, String path, List<ItemStack> inputs) {
        var recipe = h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
        var grid = grid();
        for (int i = 0; i < inputs.size(); i++) grid.setItem(i, inputs.get(i).copyWithCount(1));
        h.assertTrue(recipe.getType() == RecipeType.CRAFTING, "Fuel mixing became a synthetic machine bridge: " + path);
        @SuppressWarnings("unchecked") var actual = (net.minecraft.world.item.crafting.Recipe<net.minecraft.world.inventory.CraftingContainer>) recipe;
        h.assertTrue(actual.matches(grid, h.getLevel()), "Original fuel blend does not match its exact materials: " + path);
        return actual.assemble(grid, h.getLevel().registryAccess());
    }
    private static MachinePurexBlockEntity place(GameTestHelper h, String path) {
        h.setBlock(POS, Blocks.AIR); h.setBlock(POS, ModBlocks.MACHINE_PUREX.get());
        var be = (MachinePurexBlockEntity) h.getBlockEntity(POS);
        h.assertTrue(be.setSelectedRecipeId(id("purex/" + path)), "PUREX refused its original recipe " + path);
        return be;
    }
    private static void run(GameTestHelper h, MachinePurexBlockEntity be, PurexRecipe recipe) {
        var fluids = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        for (var input : recipe.getFluidInputs()) {
            var fluid = BuiltInRegistries.FLUID.get(input.fluidId());
            h.assertTrue(fluids.fill(new FluidStack(fluid, input.amount()), IFluidHandler.FluidAction.EXECUTE) == input.amount(),
                    "PUREX rejected exact solvent via its real external fluid capability: " + input.fluidId());
        }
        var power = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < recipe.getDuration(); tick++) {
            h.assertTrue(power.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(),
                    "PUREX rejected paid FE: " + recipe.getId());
            MachinePurexBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        }
        h.assertTrue(be.getEnergyStored() == 0 && be.getProgress() == 0,
                "PUREX retained energy or failed to finish exactly on its paid tick: " + recipe.getId());
        for (var tank : be.getInputTanks()) h.assertTrue(tank.getFluidAmountMb() == 0, "PUREX did not consume exact solvents");
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression", timeoutTicks = 400)
    public static void everyPwrSpentFuelActuallyProcessesWithAllCoproductsAndExactPaidPower(GameTestHelper h) {
        for (var definition : PWRFuelDefinition.values()) {
            var r = recipe(h, "pwr_" + definition.id());
            var be = place(h, "pwr_" + definition.id());
            be.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START,
                    PWRFuels.stack(definition, PWRFuelItem.State.DEPLETED, 1));
            run(h, be, r);
            h.assertTrue(be.getInventory().getStackInSlot(MachinePurexBlockEntity.INPUT_START).isEmpty(),
                    "PUREX duplicated spent fuel: " + definition);
            var expected = PWR_PRODUCTS.get(definition.id());
            for (int output = 0; output < 6; output++) {
                var actual = be.getInventory().getStackInSlot(MachinePurexBlockEntity.OUTPUT_START + output);
                h.assertTrue(output < expected.size()
                                ? ItemStack.matches(actual, item(expected.get(output).id(), expected.get(output).count())) : actual.isEmpty(),
                        "Actual powered PUREX lost/duplicated a coproduct: " + definition + " slot " + output + ": " + actual);
            }
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression", timeoutTicks = 400)
    public static void recoveredPwrNeptuniumAndDepletedUraniumReallyCraftFreshMenAssemblies(GameTestHelper h) {
        int uranium238 = 0, neptunium = 0;
        for (var source : List.of(PWRFuelDefinition.MEU, PWRFuelDefinition.MEU, PWRFuelDefinition.MEU,
                PWRFuelDefinition.HEU235, PWRFuelDefinition.HEU235)) {
            var r = recipe(h, "pwr_" + source.id());
            var be = place(h, "pwr_" + source.id());
            be.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START, PWRFuels.stack(source, PWRFuelItem.State.DEPLETED, 1));
            run(h, be, r);
            for (int slot = MachinePurexBlockEntity.OUTPUT_START; slot < MachinePurexBlockEntity.SLOT_COUNT; slot++) {
                var product = be.getInventory().getStackInSlot(slot);
                if (product.is(item("nugget_u238", 1).getItem())) uranium238 += product.getCount();
                if (product.is(item("nugget_neptunium", 1).getItem())) neptunium += product.getCount();
            }
        }
        h.assertTrue(uranium238 == 9 && neptunium == 6, "Actual PUREX source recovery failed before MEN blending");
        ItemStack men = ItemStack.EMPTY;
        for (int i = 0; i < 2; i++) {
            men = craft(h, "purex/mix_men_nuggets", List.of(item("nugget_u238", 1), item("nugget_u238", 1),
                    item("nugget_u238", 1), item("nugget_u238", 1), item("nugget_neptunium", 1), item("nugget_neptunium", 1)));
            uranium238 -= 4; neptunium -= 2;
        }
        h.assertTrue(uranium238 == 1 && neptunium == 2 && men.is(item("billet_neptunium_fuel", 1).getItem()),
                "MEN breeding recovery fabricated extra isotope mass");
        var grid = grid(); grid.setItem(0, men.copyWithCount(1)); grid.setItem(3, new ItemStack(ModItems.PLATE_POLYMER.get())); grid.setItem(6, men.copyWithCount(1));
        var fuel = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(ItemStack.matches(fuel.assemble(grid, h.getLevel().registryAccess()),
                PWRFuels.stack(PWRFuelDefinition.MEN, PWRFuelItem.State.FRESH, 1)), "Recovered materials cannot form the real fresh MEN assembly");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression")
    public static void allPwrDefinitionsHaveExactLegacyReprocessingWithoutHotOrFreshShortcuts(GameTestHelper h) {
        for (var definition : PWRFuelDefinition.values()) {
            var r = recipe(h, "pwr_" + definition.id());
            h.assertTrue(r.getDuration() == 100 && r.getPowerConsumption() == 2500 && !r.requiresBlueprint(),
                    "PWR PUREX lost its original 100t/2500HE contract: " + definition);
            h.assertTrue(r.getItemInputs().size() == 1 && r.getItemInputs().get(0).count() == 1
                    && r.getItemInputs().get(0).ingredient().test(PWRFuels.stack(definition, PWRFuelItem.State.DEPLETED, 1))
                    && !r.getItemInputs().get(0).ingredient().test(PWRFuels.stack(definition, PWRFuelItem.State.HOT, 1))
                    && !r.getItemInputs().get(0).ingredient().test(PWRFuels.stack(definition, PWRFuelItem.State.FRESH, 1)),
                    "PUREX accepted fresh/hot fuel or lost the spent isotope: " + definition);
            h.assertTrue(r.getFluidInputs().size() == 2
                    && r.getFluidInputs().get(0).fluidId().equals(id("kerosene")) && r.getFluidInputs().get(0).amount() == 500
                    && r.getFluidInputs().get(1).fluidId().equals(id("nitric_acid")) && r.getFluidInputs().get(1).amount() == 250
                    && r.getFluidOutputs().isEmpty(), "PUREX solvent conservation changed: " + definition);
            var expected = PWR_PRODUCTS.get(definition.id());
            h.assertTrue(r.getItemOutputs().size() == expected.size(), "PUREX output count changed: " + definition);
            for (int i = 0; i < expected.size(); i++)
                h.assertTrue(ItemStack.matches(r.getItemOutputs().get(i), item(expected.get(i).id(), expected.get(i).count())),
                        "PUREX isotope recovery differs from source: " + definition + " output " + i);
        }
        // These modern research wastes intentionally lost isotope identity.
        // No purported PUREX U233/U235/Pu239 recovery may infer it back.
        for (var candidate : h.getLevel().getRecipeManager().getRecipes()) if (candidate instanceof PurexRecipe r)
            for (var ingredient : r.getItemInputs())
                h.assertTrue(!ingredient.ingredient().test(new ItemStack(ModItems.NUCLEAR_WASTE.get())),
                        "Generic waste was falsely assigned an isotope by " + r.getId());
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression")
    public static void originalMenMoxAndMeaBlendingConservesBilletAndNuggetMass(GameTestHelper h) {
        String[][] bills = {
                {"men", "billet_u238", "billet_u238", "billet_neptunium", "billet_neptunium_fuel", "nugget_u238", "nugget_neptunium"},
                {"mox", "billet_uranium_fuel", "billet_uranium_fuel", "billet_pu239", "billet_mox_fuel", "nugget_uranium_fuel", "nugget_pu239"},
                {"mea", "billet_am242", "billet_am242", "billet_am241", "billet_am_mix", "nugget_am242", "nugget_am241"}};
        for (var bill : bills) {
            h.assertTrue(ItemStack.matches(craft(h, "purex/mix_" + bill[0] + "_billets",
                    List.of(item(bill[1], 1), item(bill[2], 1), item(bill[3], 1))), item(bill[4], 3)),
                    "Three input billets did not remain three blended billets: " + bill[0]);
            h.assertTrue(ItemStack.matches(craft(h, "purex/mix_" + bill[0] + "_nuggets",
                    List.of(item(bill[5], 1), item(bill[5], 1), item(bill[5], 1), item(bill[5], 1),
                            item(bill[6], 1), item(bill[6], 1))), item(bill[4], 1)),
                    "Six nuggets did not remain one billet: " + bill[0]);
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression")
    public static void everyResearchPlateKeepsItsOwnRecoverableIsotopeAndZirnoxHasHonestDoubleBatchRecovery(GameTestHelper h) {
        String[] kinds = {"u233", "u235", "mox", "pu239", "sa326", "ra226be", "pu238be"};
        for (String kind : kinds) {
            var r = recipe(h, "plate_" + kind);
            h.assertTrue(r.getDuration() == 100 && r.getPowerConsumption() == 1500
                    && r.getItemInputs().size() == 1
                    && r.getItemInputs().get(0).ingredient().test(item("waste_plate_" + kind, 1)),
                    "Research plate lost its distinct source or exact processing cost: " + kind);
        }
        String[][] unpacks = {{"uranium", "uranium_fuel"}, {"thorium", "thorium_fuel"}, {"mox", "mox_fuel"},
                {"plutonium", "plutonium_fuel"}, {"schrabidium", "les_fuel"}, {"zfb_mox", "zfb_mox"}};
        for (var pair : unpacks) {
            h.assertTrue(ItemStack.matches(craft(h, "purex/unpack_zirnox_" + pair[0],
                    List.of(item("rod_zirnox_" + pair[1] + "_depleted", 1))), item("waste_" + pair[0], 2)),
                    "Zirnox unpacking lost the source's two waste units: " + pair[0]);
            var r = recipe(h, "zirnox_" + pair[0]);
            h.assertTrue(r.getDuration() == 100 && r.getPowerConsumption() == 1000, "Wrong Zirnox PUREX cost");
        }
        for (String kind : List.of("u233", "u235")) {
            var r = recipe(h, "zirnox_" + kind);
            h.assertTrue(r.getDuration() == 200 && r.getPowerConsumption() == 1000
                    && r.getFluidInputs().get(0).amount() == 1000 && r.getFluidInputs().get(1).amount() == 500
                    && r.getItemOutputs().stream().mapToInt(ItemStack::getCount).sum() == 12,
                    "Direct isotope-specific spent Zirnox rod did not pay for both original waste batches: " + kind);
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression", timeoutTicks = 400)
    public static void allSevenHotResearchPlatesMustReallyCoolBeforePaidPurexRecovery(GameTestHelper h) {
        for (var kind : ResearchFuelPlateItem.Kind.values()) {
            String name = kind.name().toLowerCase(java.util.Locale.ROOT);
            var hot = new ItemStack(ResearchSpentFuel.getHot(kind));
            var plate = (ResearchFuelPlateItem) item("plate_fuel_" + name, 1).getItem();
            h.assertTrue(hot.getMaxStackSize() == 1 && ItemStack.matches(plate.depleted(), hot),
                    "Research reactor skipped legacy hot waste state: " + kind);
            var recovery = recipe(h, "plate_" + name);
            h.assertTrue(!recovery.getItemInputs().get(0).ingredient().test(hot), "PUREX directly accepted hot Research waste: " + kind);
            var purex = place(h, "plate_" + name);
            var items = purex.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(ItemStack.matches(items.insertItem(0, hot.copy(), false), hot), "PUREX automation inserted hot waste before cooling");
            // Even a stale/corrupt inventory must not bypass the actual machine's ingredient matcher.
            purex.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START, hot.copy());
            var liquids = purex.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            for (var input : recovery.getFluidInputs())
                h.assertTrue(liquids.fill(new FluidStack(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount()),
                        IFluidHandler.FluidAction.EXECUTE) == input.amount(), "PUREX rejected test solvents");
            purex.setEnergyStored(1500);
            for (int tick = 0; tick < 100; tick++) MachinePurexBlockEntity.tick(h.getLevel(), purex.getBlockPos(), purex.getBlockState(), purex);
            h.assertTrue(purex.getEnergyStored() == 1500 && purex.getProgress() == 0
                    && ItemStack.matches(purex.getInventory().getStackInSlot(MachinePurexBlockEntity.INPUT_START), hot),
                    "Hot Research waste started an actual PUREX cycle");
            for (int output = MachinePurexBlockEntity.OUTPUT_START; output < MachinePurexBlockEntity.SLOT_COUNT; output++)
                h.assertTrue(purex.getInventory().getStackInSlot(output).isEmpty(), "Hot Research waste produced free PUREX coproducts");

            h.setBlock(POS, Blocks.AIR); h.setBlock(POS, ModBlocks.CHEMICAL_PLANT.get());
            var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(POS);
            var cooling = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("purex/cool_plate_" + name)).orElseThrow();
            h.assertTrue(cooling.getDuration() == 1200 && cooling.getPowerConsumption() == 20
                    && cooling.getFluidInputs().get(0).fluidId().equals(ResourceLocation.fromNamespaceAndPath("minecraft", "water"))
                    && cooling.getFluidInputs().get(0).amount() == 1000, "Research cooling bridge diverged from the existing spent-fuel policy");
            plant.setSelectedRecipe(cooling.getId()); plant.getInventory().setStackInSlot(4, hot.copy());
            h.assertTrue(plant.getInputTanks()[0].fillMb(net.minecraft.world.level.material.Fluids.WATER, 1000) == 1000,
                    "Research waste cooling rejected vanilla water");
            var power = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for (int tick = 0; tick < 1200; tick++) {
                h.assertTrue(power.receiveEnergy(20, false) == 20, "Research cooling rejected external FE");
                MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
            }
            var cooled = plant.getInventory().getStackInSlot(7).copy();
            h.assertTrue(plant.getInventory().getStackInSlot(4).isEmpty() && plant.getEnergyStored() == 0
                    && ItemStack.matches(cooled, item("waste_plate_" + name, 1)) && plant.getInputTanks()[0].getFill() == 0
                    && plant.getOutputTanks()[0].getFill() == 1000
                    && plant.getOutputTanks()[0].getStoredFluid() == BuiltInRegistries.FLUID.get(id("steam")),
                    "Actual Research hot-waste cooling lost item, steam, water or power conservation: " + kind);
            purex = place(h, "plate_" + name); purex.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START, cooled);
            run(h, purex, recovery);
            h.assertTrue(purex.getInventory().getStackInSlot(MachinePurexBlockEntity.INPUT_START).isEmpty(), "PUREX duplicated cooled Research waste");
            for (int output = 0; output < recovery.getItemOutputs().size(); output++)
                h.assertTrue(ItemStack.matches(purex.getInventory().getStackInSlot(MachinePurexBlockEntity.OUTPUT_START + output),
                        recovery.getItemOutputs().get(output)), "Cooled Research waste failed actual isotope recovery: " + kind);
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "purex_progression", timeoutTicks = 400)
    public static void survivalConstructionUsesPaidAssemblerAndOriginalMaterialMass(GameTestHelper h) {
        var r = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id("purex/construction")).orElseThrow();
        h.assertTrue(r.getDuration() == 300 && r.getPowerConsumption() == 100
                && r.getInputDisplaySlots().stream().mapToInt(AssemblerRecipe.AssemblerInputSlot::count).sum() == 45,
                "PUREX construction lost original bill or documented 3-ingot pipe/cast-plate substitutions");
        // Legacy pipes8 * 3 ingots =24 rubber, castplates4 *3 ingots =12
        // ordinary lead plates (the actual modern press makes1plate/ingot).
        h.setBlock(POS, Blocks.AIR); h.setBlock(POS, ModBlocks.MACHINE_ASSEMBLER.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(POS);
        var output = new ItemStack(ModBlocks.MACHINE_PUREX.get());
        var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get()); ItemAssemblyTemplate.writeRecipeOutput(template, output);
        assembler.getInventory().setStackInSlot(4, template);
        int slot = 6;
        for (var input : r.getInputDisplaySlots()) {
            h.assertTrue(input.ingredient().getItems().length > 0, "PUREX construction has an empty compatibility tag");
            assembler.getInventory().setStackInSlot(slot++, input.ingredient().getItems()[0].copyWithCount(input.count()));
        }
        var energy = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 300; tick++) {
            h.assertTrue(energy.receiveEnergy(100, false) == 100, "PUREX assembler rejected FE");
            MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
        }
        h.assertTrue(ItemStack.matches(assembler.getInventory().getStackInSlot(5), output) && assembler.getEnergyStored() == 0,
                "Actual PUREX construction failed or inherited free progress: " + assembler.getCurrentRecipeId());
        for (int i = 6; i < 18; i++) h.assertTrue(assembler.getInventory().getStackInSlot(i).isEmpty(), "PUREX bill was not consumed");
        h.succeed();
    }
}

