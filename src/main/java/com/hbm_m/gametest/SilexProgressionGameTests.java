package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.industrial.TypedNuclearWaste;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.RBMKFuelCycleRecipe;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_reactor_materials") @PrefixGameTestTemplate(false)
public final class SilexProgressionGameTests {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }
    private static ItemStack item(String path, int count) {
        hbmKnown(path); return new ItemStack(BuiltInRegistries.ITEM.get(id(path)), count);
    }
    private static void hbmKnown(String path) {
        if (!BuiltInRegistries.ITEM.containsKey(id(path))) throw new AssertionError("Unknown SILEX progression material: " + path);
    }
    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
    }
    private static RBMKFuelCycleRecipe cycle(GameTestHelper h, RBMKFuelCycle.Kind kind, RBMKFuelCycleRecipe.Mode mode) {
        return h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r -> r instanceof RBMKFuelCycleRecipe c && c.fuel == kind && c.mode == mode)
                .map(r -> (RBMKFuelCycleRecipe) r).findFirst().orElseThrow();
    }
    private static ItemStack assembleOriginal(GameTestHelper h, RBMKFuelCycle.Kind kind) {
        var grid = grid(); grid.setItem(0, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
        for (int slot = 1; slot < 9; slot++) grid.setItem(slot, item(kind.billet, 1));
        // Typed assignment deliberately exercises vanilla's CraftingRecipe cast.
        CraftingRecipe selected = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(selected instanceof RBMKFuelCycleRecipe c && c.mode == RBMKFuelCycleRecipe.Mode.ASSEMBLE,
                "Real recipe manager did not select original-composition assembly");
        var rod = selected.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(RBMKFuelCycle.proven(rod, kind), "Actual crafting did not stamp fuel provenance");
        return rod;
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void originalAssembliesPreserveProvenanceWhileOldMixedFuelNeverBecomesPureSpentMaterial(GameTestHelper h) {
        for (var kind : RBMKFuelCycle.Kind.values()) {
            if (kind == RBMKFuelCycle.Kind.BALEFIRE || kind == RBMKFuelCycle.Kind.DRX) continue;
            var rod = assembleOriginal(h, kind);
            var reloaded = ItemStack.of(rod.save(new CompoundTag()));
            h.assertTrue(RBMKFuelCycle.proven(reloaded, kind), "Fuel source disappeared on save/reload");
            var disassembly = cycle(h, kind, RBMKFuelCycleRecipe.Mode.DISASSEMBLE);
            var legacy = cycle(h, kind, RBMKFuelCycleRecipe.Mode.LEGACY_RECYCLE);
            var grid = grid(); grid.setItem(0, reloaded);
            h.assertTrue(!disassembly.matches(grid, h.getLevel()) && !legacy.matches(grid, h.getLevel()),
                    "A brand-new proven rod was converted into earned spent waste");
            var old = new ItemStack(RBMKFuelCycle.item(kind.rod)); grid.setItem(0, old);
            h.assertTrue(!disassembly.matches(grid, h.getLevel()) && legacy.matches(grid, h.getLevel())
                    && ItemStack.matches(legacy.assemble(grid, h.getLevel().registryAccess()), new ItemStack(ModItems.NUCLEAR_WASTE_TINY.get(), 36)),
                    "Unmarked old mixed fuel was reinterpreted as a pure-isotope source");
            if (kind.supportsLegacyAssembly()) {
                var compatibility = cycle(h, kind, RBMKFuelCycleRecipe.Mode.LEGACY_ASSEMBLE);
                grid.setItem(0, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get())); grid.setItem(1, item(kind.legacyPellet, 1));
                h.assertTrue(compatibility.matches(grid, h.getLevel()) && !RBMKFuelCycle.proven(compatibility.assemble(grid, h.getLevel().registryAccess()), kind),
                        "Old raw-pellet compatibility silently promoted unproven fuel");
            }
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void reactorGradePlutoniumCraftsAndLoadsMepRod(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        var mix = grid();
        for (int slot = 0; slot < 4; slot++) mix.setItem(slot, item("nugget_pu239", 1));
        for (int slot = 4; slot < 6; slot++) mix.setItem(slot, item("nugget_pu240", 1));
        var billet = manager.getRecipeFor(RecipeType.CRAFTING, mix, h.getLevel()).orElseThrow()
                .assemble(mix, h.getLevel().registryAccess());
        h.assertTrue(billet.is(ModItems.BILLET_PU_MIX.get()) && billet.getCount() == 1,
                "Reactor-grade mix doesn't have a playable source recipe");
        var fuel = assembleOriginal(h, RBMKFuelCycle.Kind.MEP);
        var at = new BlockPos(2, 24, 2);
        h.setBlock(at, ModBlocks.RBMK_ROD.get());
        var column = (com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity) h.getBlockEntity(at);
        h.assertTrue(column.canLoad(fuel), "RBMK fuel column rejects the crafted MEP rod");
        column.load(fuel);
        h.assertTrue(ItemStack.matches(column.provideNext(), fuel) && !column.canLoad(fuel),
                "RBMK fuel column failed to retain crafted MEP or accepted a duplicate rod");
        MainRegistry.LOGGER.info("HBM_RBMK_MEP_CRAFT_PASS");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void disassemblyUsesOriginalBurnupBoundariesXenonAndColdLimitsWithoutMutatingInputs(GameTestHelper h) {
        for (var kind : RBMKFuelCycle.Kind.values()) for (int stage = 0; stage < 5; stage++) for (boolean xe : new boolean[]{false, true}) {
            if (xe && !kind.supportsXenon()) continue;
            var rod = RBMKFuelCycle.fresh(kind); var def = (RBMKRodItem) rod.getItem();
            RBMKRodItem.setYield(rod, def.yield * (.99 - stage * .2)); RBMKRodItem.setPoison(rod, xe ? 50 : 49.999);
            var grid = grid(); grid.setItem(4, rod);
            var recipe = cycle(h, kind, RBMKFuelCycleRecipe.Mode.DISASSEMBLE);
            var before = rod.save(new CompoundTag());
            h.assertTrue(recipe.matches(grid, h.getLevel()) && ItemStack.matches(recipe.assemble(grid, h.getLevel().registryAccess()),
                    RBMKFuelCycle.pellet(kind, stage, xe, 8)) && before.equals(rod.save(new CompoundTag())),
                    "Original stage/Xe disassembly changed source state or the eight-pellet bill: " + kind + "/" + stage + "/" + xe);
            h.assertTrue(recipe.getRemainingItems(grid).get(4).is(ModItems.RBMK_FUEL_EMPTY.get()), "Disassembly lost its reusable casing");
            RBMKRodItem.setCoreHeat(rod, 50); h.assertTrue(!recipe.matches(grid, h.getLevel()), "Exactly50-degree core bypassed the original cold limit");
            RBMKRodItem.setCoreHeat(rod, 20); RBMKRodItem.setHullHeat(rod, 50);
            h.assertTrue(!recipe.matches(grid, h.getLevel()), "Exactly50-degree hull bypassed the original cold limit");
        }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void typedWastePackingAndEveryBurnupRecipeKeepExactBatchAndSourceIdentity(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (var family : TypedNuclearWaste.Family.values()) for (var isotope : TypedNuclearWaste.isotopes(family))
            for (boolean aged : new boolean[]{false, true}) {
                var tiny = TypedNuclearWaste.stack(family, isotope, aged, true, 1);
                var whole = TypedNuclearWaste.stack(family, isotope, aged, false, 1);
                var grid = grid(); for (int slot = 0; slot < 9; slot++) grid.setItem(slot, tiny.copy());
                var packed = manager.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().assemble(grid, h.getLevel().registryAccess());
                h.assertTrue(ItemStack.matches(packed, whole), "Typed9→1packing lost isotope or age");
                grid.clearContent(); grid.setItem(0, whole);
                var unpacked = manager.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().assemble(grid, h.getLevel().registryAccess());
                h.assertTrue(ItemStack.matches(unpacked, tiny.copyWithCount(9)), "Typed1→9unpacking changed material mass");
            }
        var recipes = manager.getAllRecipesFor(SilexRecipe.Type.INSTANCE);
        for (var recipe : recipes) {
            if (recipe.getFluidInput() != null) continue;
            h.assertTrue(!recipe.getItemInput().test(new ItemStack(ModItems.NUCLEAR_WASTE.get()))
                    && !recipe.getItemInput().test(new ItemStack(ModItems.NUCLEAR_WASTE_SHORT.get()))
                    && !recipe.getItemInput().test(new ItemStack(ModItems.NUCLEAR_WASTE_LONG.get())),
                    "SILEX guessed an isotope for generic legacy waste: " + recipe.getId());
        }
        for (var kind : RBMKFuelCycle.Kind.values()) for (int stage = 0; stage < 5; stage++) for (boolean xe : new boolean[]{false, true}) {
            if (kind == RBMKFuelCycle.Kind.BALEFIRE || kind == RBMKFuelCycle.Kind.DRX) continue;
            var pellet = RBMKFuelCycle.pellet(kind, stage, xe, 1);
            var recipe = recipes.stream().filter(r -> r.getFluidInput() == null && r.getItemInput().test(pellet)).findFirst().orElseThrow();
            // Legacy MEP uses relative weights totaling 100, 95, 90, 85 and 80.
            int originalWeight = kind == RBMKFuelCycle.Kind.MEP ? 100 - 5 * stage : 100;
            h.assertTrue(recipe.getDissolvedAmount() == 600 && recipe.getConsumedAmount() == 100
                    && recipe.getWavelength() == (kind == RBMKFuelCycle.Kind.HEP241 ? SilexWavelength.VISIBLE : SilexWavelength.IR)
                    && recipe.getTotalWeight() == originalWeight, "RBMK pellet batching or original distribution changed");
            h.assertTrue(recipe.getOutputs().stream().anyMatch(o -> o.stack().is(item("xe135_powder_tiny", 1).getItem())) == xe,
                    "Xenon metadata was lost from an actual source recipe");
            h.assertTrue(!recipe.getItemInput().test(item(kind.legacyPellet, 1)), "Unproven legacy raw pellet entered typed separation");
            if (kind == RBMKFuelCycle.Kind.HEP241) {
                var actual = new HashMap<Item, Integer>();
                for (var output : recipe.getOutputs()) {
                    h.assertTrue(output.stack().getCount() == 1, "Original HEP241 weighted draw changed its one-unit mass");
                    actual.merge(output.stack().getItem(), output.weight(), Integer::sum);
                }
                var expected = new HashMap<Item, Integer>();
                expected.put(item("nugget_pu241", 1).getItem(), (xe ? 84 : 85) - 20 * stage);
                expected.put(item("nuclear_waste_short_tiny_pu241", 1).getItem(), 15 + 20 * stage);
                if (xe) expected.put(item("xe135_powder_tiny", 1).getItem(), 1);
                h.assertTrue(actual.equals(expected), "HEP241 isotope weights differ from original SILEXRecipes239-246: " + recipe.getId());
            }
            if (kind == RBMKFuelCycle.Kind.MEP) {
                var actual = new HashMap<Item, Integer>();
                for (var output : recipe.getOutputs()) {
                    h.assertTrue(output.stack().getCount() == 1, "MEP separation changed the recovered mass");
                    actual.merge(output.stack().getItem(), output.weight(), Integer::sum);
                }
                var expected = new HashMap<Item, Integer>();
                expected.put(ModItems.NUGGET_PU_MIX.get(), (xe ? 84 : 85) - 20 * stage);
                expected.put(item("nuclear_waste_short_tiny_pu239", 1).getItem(), 10 + 10 * stage);
                expected.put(item("nuclear_waste_short_tiny_pu240", 1).getItem(), 5 + 5 * stage);
                if (xe) expected.put(item("xe135_powder_tiny", 1).getItem(), 1);
                h.assertTrue(actual.equals(expected), "MEP separation lost its original mix or isotope weights");
            }
        }
        h.succeed();
    }

    record Rig(MachineFelBlockEntity laser, MachineSilexBlockEntity chamber) {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "silex_beam", batch = "ppe_ghiorsium")
    public static void spentWatzPelletsProduceRealGhiorsiumThroughPoweredSilex(GameTestHelper h) {
        var rig = rig(h, item("laser_crystal_co2", 1));
        var spent = item("watz_pellet_depleted_schrabidium", 1);
        var fresh = item("watz_pellet_schrabidium", 1);
        var recipe = (SilexRecipe) h.getLevel().getRecipeManager().byKey(id("silex/waste_spent_watz_schrabidium")).orElseThrow();
        h.assertTrue(recipe.getItemInput().test(spent) && !recipe.getItemInput().test(fresh)
                && recipe.getWavelength() == SilexWavelength.IR && recipe.getTotalWeight() == 100,
                "Cladding material must use depleted fuel and the defined IR recipe");
        int ghiorsium = 0;
        for (int i = 0; i < 12; i++) {
            var output = separate(h, rig, spent, 900);
            h.assertTrue(output.values().stream().mapToInt(Integer::intValue).sum() == 9,
                    "Paid separation did not conserve the nine one-unit draws per spent pellet");
            ghiorsium += output.getOrDefault(ModItems.NUGGET_GH336.get(), 0);
        }
        h.assertTrue(ghiorsium >= 16, "A full weighted period did not yield Ghiorsium: " + ghiorsium);
        MainRegistry.LOGGER.info("HBM_PPE_GHIORSIUM_PASS actualPaidSilex=true recoveredNuggets={}", ghiorsium);
        h.succeed();
    }

    static Rig rig(GameTestHelper h, ItemStack crystal) {
        var laserPos = new BlockPos(6, 1, 4); var chamberPos = laserPos.east(8);
        h.setBlock(laserPos, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
        h.setBlock(chamberPos, ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING, Direction.EAST));
        var laser = (MachineFelBlockEntity) h.getBlockEntity(laserPos);
        laser.getInventory().setStackInSlot(1, crystal); laser.setOn(true);
        return new Rig(laser, (MachineSilexBlockEntity) h.getBlockEntity(chamberPos));
    }
    static Map<Item, Integer> separate(GameTestHelper h, Rig rig, ItemStack input, int solution) {
        h.assertTrue(rig.chamber.getInventory().getStackInSlot(0).isEmpty() && rig.chamber.getCurrentFill() == 0,
                "SILEX chain retained an incompatible source");
        rig.chamber.getInventory().setStackInSlot(0, input.copy());
        h.assertTrue(rig.chamber.getTank().fillMb(ModFluids.PEROXIDE.getSource(), solution) == solution, "SILEX rejected exact peroxide");
        var energy = rig.laser.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var automation = rig.chamber.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var result = new HashMap<Item, Integer>();
        int consumedTicks = 0;
        for (int tick = 0; tick < 12000; tick++) {
            long cost = SilexWavelength.forCrystal(rig.laser.getInventory().getStackInSlot(1)).energyPerTick();
            h.assertTrue(energy.receiveEnergy((int) cost, false) == cost, "Actual FEL rejected exact paid energy");
            MachineFelBlockEntity.tick(h.getLevel(), rig.laser.getBlockPos(), rig.laser.getBlockState(), rig.laser);
            MachineSilexBlockEntity.tick(h.getLevel(), rig.chamber.getBlockPos(), rig.chamber.getBlockState(), rig.chamber);
            consumedTicks++;
            for (int slot = 1; slot < automation.getSlots(); slot++) {
                var extracted = automation.extractItem(slot, 64, false);
                if (!extracted.isEmpty()) result.merge(extracted.getItem(), extracted.getCount(), Integer::sum);
            }
            if (tick > 21 && rig.chamber.getInventory().getStackInSlot(0).isEmpty() && rig.chamber.getCurrentFill() == 0) break;
        }
        h.assertTrue(consumedTicks < 12000 && rig.chamber.getTank().getFill() == 0 && rig.laser.getEnergyStored() == 0,
                "Actual powered SILEX chain did not finish its exact input/peroxide/FE batch");
        return result;
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void hep241UsesItsOriginalPhysicsAndNeverPromotesOldPlaceholderPellets(GameTestHelper h) {
        var stack = assembleOriginal(h, RBMKFuelCycle.Kind.HEP241);
        var rod = (RBMKRodItem) stack.getItem();
        h.assertTrue(Math.abs(HazardSystem.getHazardLevelFromStack(stack, HazardRegistry.RADIATION) - 100F) < 1E-5,
                "Fresh HEP241 rod lost the original Pu24125 × rod4 radiation tier");
        var depletedHazard = stack.copy(); RBMKRodItem.setYield(depletedHazard, 0);
        h.assertTrue(Math.abs(HazardSystem.getHazardLevelFromStack(depletedHazard, HazardRegistry.RADIATION) - 2100F) < 1E-5,
                "Depleted HEP241 rod lost the original waste15 × rod4 ×35 endpoint");
        for (int stage = 0; stage < 5; stage++) for (boolean xenon : new boolean[]{false, true}) {
            var pellet = RBMKFuelCycle.pellet(RBMKFuelCycle.Kind.HEP241, stage, xenon, 1);
            float expected = 12.5F + (262.5F - 12.5F) * (stage / 4F) + (xenon ? 125F : 0F);
            h.assertTrue(Math.abs(HazardSystem.getHazardLevelFromStack(pellet, HazardRegistry.RADIATION) - expected) < 1E-5,
                    "HEP241 spent-pellet radiation lost original burnup/Xe: " + stage + "/" + xenon);
        }
        h.assertTrue(rod.yield == 100_000_000D && rod.reactivity == 40 && rod.selfRate == 0
                && rod.function == RBMKRodItem.EnumBurnFunc.LINEAR && rod.depFunc == RBMKRodItem.EnumDepleteFunc.GENTLE_SLOPE
                && rod.heat == 1.75 && rod.meltingPoint == 2744 && rod.diffusion == .02 && rod.colorTint == 0x656E6B
                && rod.xGen == .5 && rod.xBurn == 50
                && rod.nType == com.hbm_m.blockentity.machines.rbmk.IRBMKFluxReceiver.NType.SLOW
                && rod.rType == com.hbm_m.blockentity.machines.rbmk.IRBMKFluxReceiver.NType.FAST
                && Math.abs(rod.reactivityFunc(100, 1) - 40) < 1E-9,
                "HEP241 physics differs from original ModItems3131-3137/default rod contracts");
        rod.burn(h.getLevel(), stack, 100);
        h.assertTrue(RBMKFuelCycle.proven(stack, RBMKFuelCycle.Kind.HEP241)
                && Math.abs(RBMKRodItem.getYield(stack) - 99_999_900D) < 1E-6
                && Math.abs(RBMKRodItem.getCoreHeat(stack) - 90D) < 1E-6,
                "Real HEP241 burn lost fuel yield, heat or isotope provenance");
        var oldGrid = grid(); oldGrid.setItem(0, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
        oldGrid.setItem(1, new ItemStack(ModItems.RBMK_PELLET_HEP241.get()));
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, oldGrid, h.getLevel()).isEmpty(),
                "Old unproven HEP241 placeholder pellet gained a new material/isotope assembly route");
        h.succeed();
    }

    private static ItemStack craftFromLedger(GameTestHelper h, Map<Item, Integer> ledger, List<String> slots, String expected, int count) {
        var grid = grid(); var charged = new HashMap<Item, Integer>();
        for (int slot = 0; slot < slots.size(); slot++) if (!slots.get(slot).isEmpty()) {
            var input = item(slots.get(slot), 1); grid.setItem(slot, input);
            charged.merge(input.getItem(), 1, Integer::sum);
        }
        charged.forEach((input, amount) -> h.assertTrue(ledger.getOrDefault(input, 0) >= amount,
                "Advanced fuel recipe requested unrecovered or duplicated isotope material: " + input));
        var actual = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        var result = actual.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(ItemStack.matches(result, item(expected, count)), "Recovered material selected the wrong recipe: " + actual.getId());
        charged.forEach((input, amount) -> ledger.merge(input, -amount, Integer::sum));
        ledger.merge(result.getItem(), result.getCount(), Integer::sum);
        return result;
    }

    @GameTest(template = "silex_beam", batch = "silex_progression", timeoutTicks = 400)
    public static void realHep241DepletionAndPaidTypedSeparationSupplyAllRemainingPwrFuelRecipes(GameTestHelper h) {
        ItemStack pellets = ItemStack.EMPTY;
        for (int cycle = 0; cycle < 2; cycle++) {
            var stack = assembleOriginal(h, RBMKFuelCycle.Kind.HEP241); var rod = (RBMKRodItem) stack.getItem();
            rod.burn(h.getLevel(), stack, 100); // Actual original full-enrichment response produces90-degree core.
            // A disposable saved-state regression positions an authentic100M
            // lifetime rod near depletion; it does not change the definition,
            // fabricate isotope outputs, heat, power or a separation result.
            RBMKRodItem.setYield(stack, 10);
            stack = ItemStack.of(stack.save(new CompoundTag())); rod = (RBMKRodItem) stack.getItem();
            rod.burn(h.getLevel(), stack, 100);
            h.assertTrue(RBMKRodItem.getYield(stack) == 0 && !RBMKFuelCycle.canDisassemble(stack, RBMKFuelCycle.Kind.HEP241),
                    "Real advanced fuel did not deplete or its heated core bypassed cold disassembly");
            for (int tick = 0; tick < 20000 && !RBMKFuelCycle.canDisassemble(stack, RBMKFuelCycle.Kind.HEP241); tick++) {
                rod.updateHeat(h.getLevel(), stack, 1); rod.provideHeat(h.getLevel(), stack, 20, 1);
            }
            var grid = grid(); grid.setItem(0, stack);
            var disassembly = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
            var recovered = disassembly.assemble(grid, h.getLevel().registryAccess());
            h.assertTrue(recovered.getCount() == 8 && recovered.getItem() instanceof RBMKFuelCycle.SpentPellet p
                    && p.kind == RBMKFuelCycle.Kind.HEP241 && p.stage == 4
                    && disassembly.getRemainingItems(grid).get(0).is(ModItems.RBMK_FUEL_EMPTY.get()),
                    "Actual cold HEP241 recovery lost provenance, burnup or its reusable casing");
            if (pellets.isEmpty()) pellets = recovered; else {
                h.assertTrue(ItemStack.isSameItemSameTags(pellets, recovered), "Identical real advanced cycles lost deterministic Xe state");
                pellets.grow(recovered.getCount());
            }
        }
        var rig = rig(h, item("laser_crystal_bismuth", 1));
        var first = separate(h, rig, pellets, 9600);
        h.assertTrue(first.values().stream().mapToInt(Integer::intValue).sum() == 96, "Advanced16pellet separation did not retain96material units");
        var tiny = TypedNuclearWaste.stack(TypedNuclearWaste.Family.SHORT, TypedNuclearWaste.Isotope.PU241, false, true, 1);
        int recoveredTiny = first.getOrDefault(tiny.getItem(), 0), wholeCount = recoveredTiny / 9;
        h.assertTrue(wholeCount >= 9, "Actual advanced spent fuel did not supply sufficient typed Pu241 waste");
        var tinyNames = java.util.Collections.nCopies(9, BuiltInRegistries.ITEM.getKey(tiny.getItem()).getPath());
        var wholeName = "nuclear_waste_short_pu241";
        for (int batch = 0; batch < wholeCount; batch++) craftFromLedger(h, first, tinyNames, wholeName, 1);
        h.assertTrue(first.getOrDefault(tiny.getItem(), 0) == recoveredTiny % 9,
                "Typed advanced waste packing manufactured extra material");
        var second = separate(h, rig, item(wholeName, wholeCount), wholeCount * 900);
        h.assertTrue(second.values().stream().mapToInt(Integer::intValue).sum() == wholeCount * 9
                && second.getOrDefault(item("nugget_am241", 1).getItem(), 0) >= 6
                && second.getOrDefault(item("nugget_am242", 1).getItem(), 0) >= 24,
                "Actual visible Pu241-specific recovery did not supply its original Am241/Am242 distribution");
        // Other finite bill-of-materials inputs already have independent
        // survival routes. All americium below comes only from the real loop.
        second.put(ModItems.PLATE_POLYMER.get(), 4); second.put(ModItems.BILLET_BISMUTH.get(), 2);
        second.put(ModItems.BILLET_PU241.get(), 1); second.put(ModItems.NUGGET_PLUTONIUM_FUEL.get(), 6);
        second.put(ModItems.NUGGET_URANIUM_FUEL.get(), 6);
        for (int billet = 0; billet < 2; billet++)
            craftFromLedger(h, second, java.util.Collections.nCopies(6, "nugget_am242"), "billet_am242", 1);
        for (int billet = 0; billet < 3; billet++)
            craftFromLedger(h, second, List.of("nugget_am241", "nugget_am241", "nugget_am242", "nugget_am242", "nugget_am242", "nugget_am242"), "billet_am_mix", 1);
        craftFromLedger(h, second, List.of("billet_am242", "", "", "plate_polymer", "", "", "billet_am242"), "pwr_fuel_hea242", 1);
        craftFromLedger(h, second, List.of("billet_am_mix", "", "", "plate_polymer", "", "", "billet_am_mix"), "pwr_fuel_mea", 1);
        craftFromLedger(h, second, List.of("nugget_plutonium_fuel", "billet_am_mix", "nugget_plutonium_fuel", "nugget_plutonium_fuel", "plate_polymer", "nugget_plutonium_fuel", "nugget_plutonium_fuel", "billet_bismuth", "nugget_plutonium_fuel"), "pwr_fuel_bfb_am_mix", 1);
        craftFromLedger(h, second, List.of("nugget_uranium_fuel", "billet_pu241", "nugget_uranium_fuel", "nugget_uranium_fuel", "plate_polymer", "nugget_uranium_fuel", "nugget_uranium_fuel", "billet_bismuth", "nugget_uranium_fuel"), "pwr_fuel_bfb_pu241", 1);
        h.assertTrue(second.getOrDefault(ModItems.PLATE_POLYMER.get(), 0) == 0 && second.getOrDefault(ModItems.BILLET_BISMUTH.get(), 0) == 0,
                "Advanced bomb/reactor fuel construction did not consume its complete ordinary component bill");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "silex_progression", timeoutTicks = 400)
    public static void realBurnedOriginalPlutoniumRodProducesTypedWasteThenActualPu241ThroughPaidFel(GameTestHelper h) {
        var rod = assembleOriginal(h, RBMKFuelCycle.Kind.HEP239);
        var physics = (RBMKRodItem) rod.getItem(); physics.burn(h.getLevel(), rod, physics.yield);
        h.assertTrue(RBMKFuelCycle.proven(rod, RBMKFuelCycle.Kind.HEP239) && RBMKRodItem.getYield(rod) == 0
                && RBMKRodItem.getCoreHeat(rod) > 50, "Real rod burn did not retain provenance or produce actual hot spent state");
        h.assertTrue(!RBMKFuelCycle.canDisassemble(rod, RBMKFuelCycle.Kind.HEP239), "Actual hot burned rod bypassed cooling");
        for (int tick = 0; tick < 20000 && !RBMKFuelCycle.canDisassemble(rod, RBMKFuelCycle.Kind.HEP239); tick++) {
            physics.updateHeat(h.getLevel(), rod, 1); physics.provideHeat(h.getLevel(), rod, 20, 1);
        }
        var pellets = RBMKFuelCycle.disassemble(rod, RBMKFuelCycle.Kind.HEP239);
        h.assertTrue(pellets.getCount() == 8 && pellets.getItem() instanceof RBMKFuelCycle.SpentPellet,
                "Real diffusion/cooling never allowed source-preserving disassembly");
        // The IR source can be supplied administratively; its separate CO2
        // survival source remains honestly documented until gas collection.
        var rig = rig(h, item("laser_crystal_co2", 1));
        var first = separate(h, rig, pellets, 4800);
        h.assertTrue(first.values().stream().mapToInt(Integer::intValue).sum() == 48, "Eight original pellets did not retain48nugget-units");
        var typed = TypedNuclearWaste.stack(TypedNuclearWaste.Family.SHORT, TypedNuclearWaste.Isotope.PU239, false, true, 1);
        int recovered = first.getOrDefault(typed.getItem(), 0);
        h.assertTrue(recovered >= 9, "Original spent plutonium did not produce its typed short-lived waste");
        var grid = grid(); for (int i = 0; i < 9; i++) grid.setItem(i, typed.copy());
        var packed = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow()
                .assemble(grid, h.getLevel().registryAccess());
        var second = separate(h, rig, packed, 900);
        h.assertTrue(second.values().stream().mapToInt(Integer::intValue).sum() == 9
                && second.getOrDefault(item("nugget_pu241", 1).getItem(), 0) > 0,
                "Actual isotope-specific waste separation failed to supply Pu241 without a generic-waste guess");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "silex_progression", timeoutTicks = 400)
    public static void defaultOriginalOreByproductActuallyBuildsAVisibleCrystalAndDrivesRealSeparation(GameTestHelper h) {
        if (!ModClothConfig.get().enableSimpleCentrifugeByproducts) { h.succeed(); return; }
        var pos = new BlockPos(6, 1, 9); h.setBlock(pos, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) h.getBlockEntity(pos);
        machine.getInventory().setStackInSlot(1, new ItemStack(Items.GOLD_ORE, 2));
        var energy = machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 290; tick++) {
            h.assertTrue(energy.receiveEnergy(25, false) == 25, "Centrifuge rejected actual paid power");
            MachineCentrifugeBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        }
        int bi = 0, gold = 0, gravel = 0;
        for (int slot = 2; slot < 6; slot++) {
            var stack = machine.getInventory().getStackInSlot(slot);
            if (stack.is(ModItems.NUGGET_BISMUTH.get())) bi += stack.getCount();
            if (stack.is(item("gold_powder", 1).getItem())) gold += stack.getCount();
            if (stack.is(Items.GRAVEL)) gravel += stack.getCount();
        }
        h.assertTrue(bi == 2 && gold == 6 && gravel == 2 && machine.getEnergyStored() == 0,
                "Actual default LBSM centrifuging lost bismuth or existing ore coproducts: bi=" + bi + ",gold=" + gold
                        + ",gravel=" + gravel + ",energy=" + machine.getEnergyStored() + ",input=" + machine.getInventory().getStackInSlot(1)
                        + ",configured=" + ModClothConfig.get().enableSimpleCentrifugeByproducts
                        + ",actualRecipe=" + java.util.Arrays.toString(com.hbm_m.recipe.CentrifugeRecipes.getOutput(h.getLevel(), new ItemStack(Items.GOLD_ORE))));
        var grid = grid();
        grid.setItem(0, item("glass_quartz", 1)); grid.setItem(2, item("glass_quartz", 1));
        grid.setItem(6, item("glass_quartz", 1)); grid.setItem(8, item("glass_quartz", 1));
        grid.setItem(1, item("uranium_ingot", 1)); grid.setItem(7, item("th232_ingot", 1));
        grid.setItem(3, new ItemStack(ModItems.NUGGET_BISMUTH.get())); grid.setItem(5, new ItemStack(ModItems.NUGGET_BISMUTH.get()));
        grid.setItem(4, item("crystal_rare", 1));
        var crystal = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow()
                .assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(crystal.is(ModItems.LASER_CRYSTAL_BISMUTH.get()) && SilexWavelength.forCrystal(crystal) == SilexWavelength.VISIBLE,
                "Survival bismuth did not build its original visible crystal");
        var separated = separate(h, rig(h, crystal), item("uranium_ingot", 1), 900);
        h.assertTrue(separated.values().stream().mapToInt(Integer::intValue).sum() == 9,
                "Crafted visible crystal did not drive actual registered uranium separation");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression")
    public static void explicitCentrifugeProfileHonorsServerSettingAndTransmitsOnlyResolvedOutputs(GameTestHelper h) {
        var json = com.google.gson.JsonParser.parseString("""
                {"ingredient":{"item":"minecraft:gold_ore"},
                 "results":[{"item":"hbm_m:gold_powder"},{"item":"hbm_m:gold_powder"},{"item":"hbm_m:gold_powder"},{"item":"minecraft:gravel"}],
                 "simple_byproduct_results":[{"item":"hbm_m:gold_powder","count":2},{"item":"hbm_m:gold_powder"},{"item":"hbm_m:nugget_bismuth"},{"item":"minecraft:gravel"}]}
                """).getAsJsonObject();
        var config = ModClothConfig.get(); boolean old = config.enableSimpleCentrifugeByproducts;
        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            config.enableSimpleCentrifugeByproducts = true;
            var enabled = com.hbm_m.recipe.CentrifugeRecipe.Serializer.INSTANCE.fromJson(id("test/centrifuge_profile"), json);
            h.assertTrue(enabled.getOutputs()[0].getCount() == 2 && enabled.getOutputs()[2].is(ModItems.NUGGET_BISMUTH.get()),
                    "Actual datapack centrifuge serializer ignored the enabled original byproduct profile");
            com.hbm_m.recipe.CentrifugeRecipe.Serializer.INSTANCE.toNetwork(buffer, enabled);
            config.enableSimpleCentrifugeByproducts = false;
            var disabled = com.hbm_m.recipe.CentrifugeRecipe.Serializer.INSTANCE.fromJson(id("test/centrifuge_profile"), json);
            h.assertTrue(disabled.getOutputs()[0].getCount() == 1 && disabled.getOutputs()[2].is(item("gold_powder", 1).getItem()),
                    "Disabling original byproducts did not preserve the existing standard ore recipe");
            var synced = com.hbm_m.recipe.CentrifugeRecipe.Serializer.INSTANCE.fromNetwork(id("test/centrifuge_profile"), buffer);
            h.assertTrue(synced != null && synced.getOutputs()[0].getCount() == 2 && synced.getOutputs()[2].is(ModItems.NUGGET_BISMUTH.get()),
                    "Client-local config replaced the authoritative server-selected centrifuge outputs");
            config.enableSimpleCentrifugeByproducts = true; json.remove("simple_byproduct_results");
            var override = com.hbm_m.recipe.CentrifugeRecipe.Serializer.INSTANCE.fromJson(id("test/ordinary_datapack_override"), json);
            h.assertTrue(override.getOutputs()[2].is(item("gold_powder", 1).getItem()),
                    "HBM forced byproducts onto an ordinary datapack override without explicit opt-in");
        } finally { config.enableSimpleCentrifugeByproducts = old; buffer.release(); }
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "silex_progression", timeoutTicks = 400)
    public static void realLithiumBatteryAndPoweredMachineAssemblyUseOriginalConstructionBills(GameTestHelper h) {
        var pos = new BlockPos(3, 1, 3); h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var battery = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(id("silex_progression/battery_lithium")).orElseThrow();
        plant.setSelectedRecipe(battery.getId());
        for (int i = 0; i < 3; i++) {
            var input = battery.getItemInputs().get(i);
            h.assertTrue(input.ingredient().getItems().length > 0, "Lithium battery retained an empty original material tag");
            plant.getInventory().setStackInSlot(4 + i, input.ingredient().getItems()[0].copyWithCount(input.count()));
        }
        h.assertTrue(plant.getInputTanks()[0].fillMb(ModFluids.OXYGEN.getSource(), 2000) == 2000, "Actual battery route rejected oxygen");
        var power = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 100; tick++) {
            h.assertTrue(power.receiveEnergy(1000, false) == 1000, "Battery processing rejected paid power");
            MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
        }
        h.assertTrue(plant.getEnergyStored() == 0 && plant.getInventory().getStackInSlot(7).is(ModItems.BATTERY_LITHIUM.get())
                && plant.getInputTanks()[0].getFill() == 0, "Original lithium battery route did not process");
        for (String path : List.of("silex_progression/construction_fel", "silex")) {
            h.setBlock(pos, Blocks.AIR); h.setBlock(pos, ModBlocks.MACHINE_ASSEMBLER.get());
            var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(pos);
            var recipe = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            var template = new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get()); ItemAssemblyTemplate.writeRecipeOutput(template, result);
            assembler.getInventory().setStackInSlot(4, template);
            int slot = 6;
            for (var input : recipe.getInputDisplaySlots()) {
                h.assertTrue(input.ingredient().getItems().length > 0, "SILEX/FEL construction retained an empty tag");
                assembler.getInventory().setStackInSlot(slot++, input.ingredient().getItems()[0].copyWithCount(input.count()));
            }
            var energy = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            for (int tick = 0; tick < recipe.getDuration(); tick++) {
                h.assertTrue(energy.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(), "Machine assembly rejected paid power");
                MachineAssemblerBlockEntity.tick(h.getLevel(), assembler.getBlockPos(), assembler.getBlockState(), assembler);
            }
            h.assertTrue(ItemStack.matches(assembler.getInventory().getStackInSlot(5), result) && assembler.getEnergyStored() == 0,
                    "Actual SILEX/FEL assembly failed: " + path);
        }
        h.succeed();
    }
}

