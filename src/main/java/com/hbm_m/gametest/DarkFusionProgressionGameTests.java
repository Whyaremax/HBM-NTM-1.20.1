package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionPlasmaForgeBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialStack;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import com.hbm_m.recipe.ShredderRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_dfc")
@PrefixGameTestTemplate(false)
public final class DarkFusionProgressionGameTests {
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final List<String> COMPONENT_RECIPES = List.of(
            "dfccore", "dfcemitter", "dfcreceiver", "dfcinjector", "dfcstabilizer");
    private static final List<String> CRAFTING_RECIPES = List.of(
            "rune_blank", "rune_isa", "rune_dagaz", "rune_hagalaz", "rune_jera", "rune_thurisaz",
            "ams_catalyst_blank", "ams_catalyst_aluminium", "ams_catalyst_beryllium", "ams_catalyst_caesium",
            "ams_catalyst_cerium", "ams_catalyst_cobalt", "ams_catalyst_copper", "ams_catalyst_dineutronium",
            "ams_catalyst_euphemium", "ams_catalyst_iron", "ams_catalyst_lithium", "ams_catalyst_niobium",
            "ams_catalyst_schrabidium", "ams_catalyst_strontium", "ams_catalyst_thorium", "ams_catalyst_tungsten",
            "ams_core_eyeofharmony", "ams_core_sing", "ams_core_thingy", "ams_core_wormhole", "ams_lens");
    private static final int ISOTOPE_MULTIPLIER = 4;
    private static final int STELLAR_IGNITION = 1_000_000;
    private static final int SOLENOID_RUNNING_COST = 25_000;

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", "dfc/" + name);
    }

    @GameTest(template = "empty", batch = "dfc_progression")
    public static void allCatalystsInsertsAndLensCraftUsingLoadedRecipes(GameTestHelper h) {
        var level = h.getLevel();
        var recipes = level.getRecipeManager();
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);

        for (String name : CRAFTING_RECIPES) {
            var recipe = (CraftingRecipe) recipes.byKey(id(name)).orElseThrow();
            grid.clearContent();
            for (int slot = 0; slot < recipe.getIngredients().size(); slot++) {
                var ingredient = recipe.getIngredients().get(slot);
                if (ingredient.isEmpty()) continue;
                var items = PlasmaForgeRecipes.boundInputs(ingredient);
                h.assertTrue(!items.isEmpty(), name + " has an unavailable crafting ingredient in slot " + slot);
                grid.setItem(slot, items.get(0).copy());
            }
            var matched = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
            h.assertTrue(matched.getId().equals(id(name)), "Crafting grid selected the wrong recipe for " + name);
            var result = matched.assemble(grid, level.registryAccess());
            h.assertTrue(result.getCount() == 1 && ItemStack.matches(result, recipe.getResultItem(level.registryAccess())),
                    "Incorrect crafting result for " + name);

            if (name.equals("ams_core_eyeofharmony")) {
                var remainder = matched.getRemainingItems(grid);
                for (int slot : new int[]{1, 3, 5, 7}) {
                    h.assertTrue(FluidBarrelItem.getFluid(grid.getItem(slot)).getAmount() == FluidBarrelItem.CAPACITY
                                    && remainder.get(slot).is(ModItems.FLUID_BARREL.get())
                                    && FluidBarrelItem.getFluid(remainder.get(slot)).isEmpty(),
                            "Eye of Harmony must consume full lava and return its barrel");
                }
                var underfilled = new ItemStack(ModItems.FLUID_BARREL.get());
                FluidBarrelItem.setFluid(underfilled, dev.architectury.fluid.FluidStack.create(Fluids.LAVA, 15_999));
                grid.setItem(1, underfilled);
                h.assertTrue(!matched.matches(grid, level), "An underfilled lava barrel crafted the Eye of Harmony");
            }
        }
        h.assertTrue(new ItemStack(ModItems.AMS_LENS.get()).getMaxDamage() == 432_000_000,
                "The stabilizer lens lost its source durability");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "dfc_progression")
    public static void cryogelAndStarmetalUseWorkingSurvivalMachines(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.MIXER.get());
        var mixer = (MachineMixerBlockEntity) h.getBlockEntity(pos);
        var recipes = h.getLevel().getRecipeManager();
        var ice = (ShredderRecipe) recipes.byKey(id("powder_ice")).orElseThrow();
        h.assertTrue(ice.getIngredients().get(0).test(new ItemStack(Items.PACKED_ICE)),
                "The shredder can no longer supply powdered ice from packed ice");

        FluidStack coolant = mix(h, mixer, Fluids.WATER, new ItemStack(ModItems.SALTPETER.get()), ModFluids.COOLANT.getSource());
        mix(h, mixer, coolant.getFluid(), ice.getResultItem(h.getLevel().registryAccess()),
                ModFluids.CRYOGEL.getSource());

        var star = ModItems.getIngot(ModIngots.STARMETAL).get();
        var molten = CrucibleSmeltingRecipes.smelt(new ItemStack(star, 2));
        h.assertTrue(molten != null && molten.type == MaterialType.STAR_METAL && molten.amount == 2 * MaterialStack.MB_PER_INGOT,
                "Reachable Starmetal ingots cannot be melted");
        for (var mold : new ItemCastMold.MoldType[]{ItemCastMold.MoldType.WIRE_DENSE, ItemCastMold.MoldType.PLATE_CAST}) {
            var cast = MoldCastingRecipes.getOutput(mold, MaterialType.STAR_METAL);
            var remelt = CrucibleSmeltingRecipes.smelt(cast);
            var expected = mold == ItemCastMold.MoldType.WIRE_DENSE
                    ? ModItems.WIRE_DENSE_STAR_METAL.get() : ModItems.PLATE_CAST_STAR_METAL.get();
            h.assertTrue(cast.is(expected) && remelt != null
                            && remelt.type == MaterialType.STAR_METAL && remelt.amount == MoldCastingRecipes.getCost(mold),
                    "Starmetal casting lost material, produced the wrong item, or failed to remelt");
        }
        var quantumBattery = (ChemicalPlantRecipe) recipes.byKey(id("battery_quantum")).orElseThrow();
        h.assertTrue(quantumBattery.getResultItem(h.getLevel().registryAccess()).is(ModItems.BATTERY_QUANTUM.get())
                        && quantumBattery.getDuration() == 100 && quantumBattery.getFluidInputs().get(0).amount() == 8_000
                        && quantumBattery.getItemInputs().stream().allMatch(input -> input.ingredient().getItems().length > 0),
                "Quantum battery Chemical Plant inputs or output did not bind");
        h.assertTrue(SolderingRecipes.recipes.stream().anyMatch(recipe -> recipe.output.is(ModItems.CRYSTAL_CIRCUIT.get())),
                "The working Soldering Station has no Crystal Circuit production");
        h.succeed();
    }

    private static FluidStack mix(GameTestHelper h, MachineMixerBlockEntity mixer, Fluid fluid, ItemStack solid, Fluid product) {
        var power = mixer.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var fluids = mixer.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var items = mixer.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluids.fill(new FluidStack(fluid, 1_800), EXECUTE) == 1_800
                        && items.insertItem(MachineMixerBlockEntity.SLOT_SOLID, solid, false).isEmpty(),
                "The Mixer rejected the survival inputs");
        for (int tick = 0; tick < 50; tick++) {
            h.assertTrue(power.receiveEnergy(50, false) == 50, "Mixer rejected its finite energy payment");
            MachineMixerBlockEntity.tick(h.getLevel(), mixer.getBlockPos(), mixer.getBlockState(), mixer);
        }
        var result = fluids.drain(new FluidStack(product, 2_000), EXECUTE);
        h.assertTrue(result.getAmount() == 2_000 && mixer.getEnergyStored() == 0
                        && mixer.getTanks()[0].isEmpty() && mixer.getTanks()[1].isEmpty()
                        && items.getStackInSlot(MachineMixerBlockEntity.SLOT_SOLID).isEmpty(),
                "The Mixer did not pay for a complete coolant batch");
        return result;
    }

    @GameTest(template = "fusion_facility", batch = "dfc_progression_long", timeoutTicks = 4_400)
    public static void realStellarPlasmaForgesAllFiveDarkFusionBlocks(GameTestHelper h) {
        var sourcePos = FusionFacilityGameTests.CORE;
        var stellarPos = sourcePos.east(18);
        var source = FusionFacilityGameTests.buildTorus(h, sourcePos);
        var stellar = FusionFacilityGameTests.buildTorus(h, stellarPos);
        var klystron = FusionFacilityGameTests.buildKlystron(h, FusionFacilityGameTests.KLY, Direction.NORTH);
        var forge = PlasmaForgeGameTests.build(h, stellarPos.east(13), Direction.SOUTH);
        h.setBlock(sourcePos.east(9), ModBlocks.COUPLER.get().defaultBlockState()
                .setValue(FusionAttachmentBlock.FACING, Direction.SOUTH));
        FusionFacilityGameTests.cool(h, source);
        FusionFacilityGameTests.cool(h, stellar);
        var ignitionPower = FusionFacilityGameTests.klyPower(klystron);
        var ignitionAir = FusionFacilityGameTests.klyAir(klystron);
        var forgePower = forge.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        boolean[] running = {false};
        int[] current = {0};
        int[] paidEpochs = {0};

        h.runAfterDelay(37, () -> {
            FusionFacilityGameTests.fuel(h, source, "bf");
            FusionFacilityGameTests.fuel(h, stellar, "stellar");
            FusionFacilityGameTests.ignite(h, klystron, STELLAR_IGNITION, 75_000_000, 100_000);
            // Eight Gold-198 dusts cover all 4,200 paid processing epochs.
            forge.getInventory().setStackInSlot(MachineFusionPlasmaForgeBlockEntity.SLOT_BOOSTER,
                    new ItemStack(ModItems.getPowder(ModIngots.AU198).get(), 8));
            prepareForge(h, forge, current[0]);
            running[0] = true;
        });
        h.onEachTick(() -> {
            if (!running[0]) return;
            if (forge.didProcess()) {
                paidEpochs[0]++;
                h.assertTrue(forge.getPlasmaEnergySync() == 50_000_000L && forge.getEnergyStored() == 0,
                        "The Forge advanced without a full paid Stellar Torus pulse");
            }
            var recipe = forge.getCurrentRecipe();
            var output = forge.getInventory().getStackInSlot(MachineFusionPlasmaForgeBlockEntity.SLOT_OUTPUT);
            if (!output.isEmpty()) {
                h.assertTrue(ItemStack.matches(output, recipe.getOutput()) && forge.getInputTank().isEmpty()
                                && paidEpochs[0] == recipe.getDuration() / ISOTOPE_MULTIPLIER,
                        "The Forge did not convert the finite source bill into exactly one " + recipe.getId());
                for (int slot = 0; slot < recipe.getItemInputs().size(); slot++) {
                    h.assertTrue(forge.getInventory().getStackInSlot(MachineFusionPlasmaForgeBlockEntity.FIRST_INPUT + slot).isEmpty(),
                            "A completed DFC recipe left an unpaid input");
                }
                forge.getInventory().extractItem(MachineFusionPlasmaForgeBlockEntity.SLOT_OUTPUT, 1, false);
                if (++current[0] == COMPONENT_RECIPES.size()) {
                    running[0] = false;
                    source.setRecoveryPaused(true);
                    stellar.setRecoveryPaused(true);
                    klystron.setOutputTarget(0);
                    h.succeed();
                    return;
                }
                prepareForge(h, forge, current[0]);
                paidEpochs[0] = 0;
                recipe = forge.getCurrentRecipe();
            }
            supplyTorus(h, source);
            supplyTorus(h, stellar);
            ignitionPower.receiveEnergy(STELLAR_IGNITION, false);
            ignitionAir.fill(new FluidStack(ModFluids.AIR.getSource(), 2_500), EXECUTE);
            int needed = (int) (recipe.getPowerConsumption() - forge.getEnergyStored());
            h.assertTrue(forgePower.receiveEnergy(needed, false) == needed
                            && forge.getEnergyStored() == recipe.getPowerConsumption(),
                    "The Forge could not hold the next finite electricity payment");
        });
    }

    private static void prepareForge(GameTestHelper h, MachineFusionPlasmaForgeBlockEntity forge, int index) {
        var id = PlasmaForgeGameTests.recipe(COMPONENT_RECIPES.get(index));
        h.assertTrue(forge.setSelectedRecipeId(id), "The Plasma Forge cannot select " + id);
        PlasmaForgeRecipe recipe = forge.getCurrentRecipe();
        boolean core = index == 0;
        h.assertTrue(recipe != null && recipe.getIgnitionPlasma() == 50_000_000L
                        && recipe.getPowerConsumption() == (core ? 100_000_000L : 10_000_000L)
                        && recipe.getDuration() == (core ? 12_000 : 1_200) && recipe.getBlueprintPool() == null,
                "DFC Forge recipe lost the source plasma requirement, paid work, or availability");
        var fluid = forge.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.STELLAR_FLUX.getSource(), recipe.getFluidInput().amount()), EXECUTE)
                        == (core ? 12_000 : 4_000),
                "The Forge did not accept the DFC Stellar Flux construction charge");
        int slot = MachineFusionPlasmaForgeBlockEntity.FIRST_INPUT;
        for (var ingredient : recipe.getItemInputs()) {
            var input = PlasmaForgeRecipes.boundInputs(ingredient.ingredient()).get(0).copyWithCount(ingredient.count());
            h.assertTrue(forge.getInventory().insertItem(slot++, input, false).isEmpty(),
                    "The Forge did not accept the source ingredient " + input);
        }
    }

    private static void supplyTorus(GameTestHelper h, MachineFusionTorusBlockEntity torus) {
        var fluids = torus.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new);
        var power = torus.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
        power.receiveEnergy(SOLENOID_RUNNING_COST, false);
        for (var input : torus.getCurrentRecipe().inputs()) {
            fluids.fill(new FluidStack(input.fluid(), input.amount()), EXECUTE);
        }
        fluids.drain(new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(), 20), EXECUTE);
        fluids.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 20), EXECUTE);
        if (!torus.getInventory().getStackInSlot(2).isEmpty()) torus.getInventory().extractItem(2, 64, false);
        h.assertTrue(torus.getEnergyStored() >= 5_000_000L, "The test ran out of paid solenoid power");
    }
}
