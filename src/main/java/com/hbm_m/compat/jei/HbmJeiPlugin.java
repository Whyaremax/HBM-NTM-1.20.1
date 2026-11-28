package com.hbm_m.compat.jei;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.BlockAbsorber;
import com.hbm_m.inventory.gui.GUIAnvil;
import com.hbm_m.inventory.gui.GUIMachineAdvancedAssembler;
import com.hbm_m.inventory.gui.GUIMachineAssembler;
import com.hbm_m.inventory.gui.GUIMachineCentrifuge;
import com.hbm_m.inventory.gui.GUIMachineChemicalPlant;
import com.hbm_m.inventory.gui.GUIMachineCyclotron;
import com.hbm_m.inventory.gui.GUIMachineCrucible;
import com.hbm_m.inventory.gui.GUIMachineArcWelder;
import com.hbm_m.inventory.gui.GUIMachineSolderingStation;
import com.hbm_m.inventory.gui.GUIMachineCrystallizer;
import com.hbm_m.inventory.gui.GUIMachinePress;
import com.hbm_m.inventory.gui.GUIMachineShredder;
import com.hbm_m.inventory.gui.GUIBlastFurnace;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.BlockAbsorberItem;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.AnvilRecipeManager;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.PressRecipe;
import com.hbm_m.recipe.ShredderRecipe;
import com.hbm_m.recipe.BlastFurnaceRecipe;
import com.hbm_m.recipe.CrucibleAlloyingRecipe;
import com.hbm_m.recipe.CrucibleAlloyingRecipes;
import com.hbm_m.recipe.CrucibleMoldRecipes;
import com.hbm_m.recipe.CrucibleRecipes;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.item.liquids.FluidDuctItem;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CentrifugeRecipes.RecipeInput;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CyclotronRecipes;
import com.hbm_m.recipe.ParticleAcceleratorProcess;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.recipe.SolidificationRecipes;
import com.hbm_m.platform.PlatformHooks;

import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

//? if forge {
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.constants.VanillaTypes;

import javax.annotation.Nonnull;

@JeiPlugin
public class HbmJeiPlugin implements IModPlugin {

    private static volatile IJeiRuntime jeiRuntime;
    static boolean verifyTungstenBeamDraw, tungstenBeamDrawn;
    static boolean verifyDemonCoreDraw, demonCoreDrawn;
    static boolean verifyAlbionCollisionDraw, albionCollisionDrawn;
    static boolean verifyExposureDraw, exposureDrawn;

    public static boolean verifyMaskOfInfamyRecipe() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.MASK_OF_INFAMY.get()));
        if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("armor/mask_of_infamy"))
                        && r.getIngredients().stream().filter(i -> i.test(new ItemStack(ModItems.PLATE_IRON.get()))).count() == 7))
            throw new AssertionError("JEI omitted the seven-plate Mask of Infamy crafting grid");
        return true;
    }

    public static boolean verifyAshGogglesRecipes() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        var output = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        var goggles = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.ASHGLASSES.get()));
        var crystal = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.LASER_CRYSTAL_DIGAMMA.get()));
        var glass = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.GLASS_ASH.get()));
        var undefined = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.UNDEFINED.get()));
        var digamma = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PARTICLE_DIGAMMA.get()));
        var rod = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.RBMK_FUEL_DRX.get()));
        var cooledPellet = com.hbm_m.item.rbmk.RBMKFuelCycle.pellet(com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.DRX, 0, false, 1);
        var pellet = factory.createFocus(output, VanillaTypes.ITEM_STACK, cooledPellet);
        var pool = factory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.MACHINE_WASTE_DRUM.get()));
        var crafting = mezz.jei.api.constants.RecipeTypes.CRAFTING;
        if (manager.createRecipeLookup(crafting).limitFocus(List.of(goggles)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("armor/ashglasses")))
                || manager.createRecipeLookup(crafting).limitFocus(List.of(crystal)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("fel/crystal_drx")))
                || manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.SMELTING).limitFocus(List.of(glass)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("smelting/glass_ash")))
                || manager.createRecipeLookup(SilexJeiCategory.RECIPE_TYPE).limitFocus(List.of(undefined)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("silex/drx_undefined"))
                            && r.getWavelength() == com.hbm_m.recipe.SilexWavelength.GAMMA && r.getItemInput().test(cooledPellet))
                || manager.createRecipeLookup(AlbionCollisionJeiCategory.TYPE).limitFocus(List.of(digamma)).get()
                    .noneMatch(r -> r.id().equals(RefStrings.resourceLocation("digamma")) && r.requiredMomentum() == 70_000)
                || manager.createRecipeLookup(RBMKFuelCycleJeiCategory.RECIPE_TYPE).limitFocus(List.of(rod)).get()
                    .noneMatch(r -> r.source().mode == com.hbm_m.recipe.RBMKFuelCycleRecipe.Mode.UPGRADE)
                || manager.createRecipeLookup(RBMKFuelCycleJeiCategory.RECIPE_TYPE).limitFocus(List.of(pellet)).get()
                    .noneMatch(r -> r.output().getCount() == 8 && r.remainder().is(ModItems.RBMK_FUEL_EMPTY.get()))
                || manager.createRecipeLookup(crafting).limitFocus(List.of(pool)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("rbmk/spent_fuel_pool"))))
            throw new AssertionError("JEI omitted a native Ash Goggles material stage");
        return true;
    }

    public static boolean verifyLegacyMetalPpeRecipes(List<List<Item>> tiers) {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        var mode = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        for (int tier = 0; tier < tiers.size(); tier++) for (int slot = 0; slot < tiers.get(tier).size(); slot++) {
            var item = tiers.get(tier).get(slot);
            var focus = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(item));
            var expected = RefStrings.resourceLocation((tier == 2 ? "armor/" : "crafting/") + BuiltInRegistries.ITEM.getKey(item).getPath());
            var previous = tier == 0 ? ItemStack.EMPTY : new ItemStack(tiers.get(tier - 1).get(slot));
            boolean needsPellet = tier == 2;
            var pellet = new ItemStack(ModItems.PELLET_CHARGED.get());
            if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                    .noneMatch(r -> r.getId().equals(expected)
                            && (previous.isEmpty() || r.getIngredients().stream().anyMatch(i -> i.test(previous)))
                            && (!needsPellet || r.getIngredients().stream().anyMatch(i -> i.test(pellet)))))
                throw new AssertionError("Missing legacy armor upgrade in JEI: " + expected);
        }
        return true;
    }

    public static boolean verifyCombineAndRobesRecipes(List<Item> pieces) {
        var outputs = new java.util.ArrayList<>(pieces);
        outputs.addAll(List.of(ModItems.FIVE_HTP.get(), ModItems.CANTEEN_VODKA.get(), ModItems.IRON_CLADDING.get(),
                ModItems.INJECTOR_5HTP.get(), ModItems.INJECTOR_KNIFE.get()));
        return verifyArmorRecipes(outputs, "armor");
    }

    public static boolean verifyArmorRecipes(List<Item> outputs, String folder) {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var recipes = jei.getRecipeManager();
        var focuses = jei.getJeiHelpers().getFocusFactory();
        for (var item : outputs) {
            var output = focuses.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(item));
            var expected = RefStrings.resourceLocation(folder + "/" + BuiltInRegistries.ITEM.getKey(item).getPath());
            if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(output)).get()
                    .noneMatch(r -> r.getId().equals(expected))) {
                throw new AssertionError("Missing survival armor recipe in JEI: " + expected);
            }
        }
        return true;
    }

    public static boolean verifyNcrRocketRecipes() {
        if (!verifyArmorRecipes(List.of(ModItems.GUN_PA_RANGED.get()), "armor")) return false;
        var jei = jeiRuntime;
        var manager = jei.getRecipeManager();
        var focuses = jei.getJeiHelpers().getFocusFactory();
        for (var ammo : com.hbm_m.powerarmor.NcrRocketAmmo.values()) {
            var focus = focuses.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(ammo.item()));
            var shown = ammo == com.hbm_m.powerarmor.NcrRocketAmmo.INCENDIARY
                    ? manager.createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus))
                            .get().map(com.hbm_m.recipe.ChemicalPlantRecipe::getId).toList()
                    : manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus))
                            .get().map(com.hbm_m.recipe.AssemblerRecipe::getId).toList();
            for (var suffix : List.of("", "_solid")) {
                var id = RefStrings.resourceLocation("ncr_rocket/" + ammo.id + suffix);
                if (!shown.contains(id)) throw new AssertionError("Missing NCR rocket recipe in JEI: " + id);
            }
        }
        return true;
    }

    public static boolean verifyBismuthArmorRecipes() {
        if (!verifyArmorRecipes(List.of(ModItems.BISMUTH_HELMET.get(), ModItems.BISMUTH_CHESTPLATE.get(),
                ModItems.BISMUTH_LEGGINGS.get(), ModItems.BISMUTH_BOOTS.get(), ModItems.RING_STARMETAL.get()), "armor"))
            return false;
        var jei = jeiRuntime;
        var manager = jei.getRecipeManager();
        var output = jei.getJeiHelpers().getFocusFactory().createFocus(
                mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PLATE_BISMUTH.get()));
        if (manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(output)).get().noneMatch(
                recipe -> recipe.getId().equals(RefStrings.resourceLocation("armor/bismuth_plate_composite")))
                || manager.createRecipeLookup(AnvilJeiCategory.RECIPE_TYPE).limitFocus(List.of(output)).get().noneMatch(
                recipe -> recipe.getId().equals(RefStrings.resourceLocation("anvil/nuclear/craft_plate_bismuth_composite"))))
            throw new AssertionError("Missing the two Bismuth composite production recipes in JEI");
        return true;
    }

    public static boolean verifyClassicArmorRecipes(List<Item> armor) {
        if (!verifyArmorRecipes(armor, "armor")) return false;
        var jei = jeiRuntime;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        for (var plate : List.of(ModItems.PLATE_ARMOR_TITANIUM.get(), ModItems.PLATE_ARMOR_AJR.get())) {
            var focus = factory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(plate));
            var id = RefStrings.resourceLocation("armor/" + BuiltInRegistries.ITEM.getKey(plate).getPath());
            if (manager.createRecipeLookup(AnvilJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus)).get()
                    .noneMatch(recipe -> recipe.getId().equals(id)))
                throw new AssertionError("Missing classic plating construction recipe in JEI: " + id);
        }
        return true;
    }

    public static boolean verifyFireProximityRecipes() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        var mode = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        for (Item item : List.of(ModItems.ASBESTOS_HELMET.get(), ModItems.ASBESTOS_CHESTPLATE.get(),
                ModItems.ASBESTOS_LEGGINGS.get(), ModItems.ASBESTOS_BOOTS.get())) {
            var focus = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(item));
            var expected = RefStrings.resourceLocation("crafting/" + BuiltInRegistries.ITEM.getKey(item).getPath());
            if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                    .noneMatch(r -> r.getId().equals(expected) && r.getIngredients().stream().anyMatch(
                            i -> i.test(new ItemStack(ModItems.ASBESTOS_CLOTH.get())))))
                throw new AssertionError("Missing Fire Proximity cloth recipe: " + expected);
        }
        var cloth = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.ASBESTOS_CLOTH.get()));
        if (manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(cloth)).get()
                .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("firecloth"))))
            throw new AssertionError("Missing Fire Proximity cloth Assembler recipe in JEI");
        return true;
    }

    public static boolean openEuphemiumArmorClientSmoke() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var crafting = mezz.jei.api.constants.RecipeTypes.CRAFTING;
        var factory = jei.getJeiHelpers().getFocusFactory();
        var mode = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        for (Item item : List.of(ModItems.EUPHEMIUM_HELMET.get(), ModItems.EUPHEMIUM_PLATE.get(), ModItems.EUPHEMIUM_LEGS.get(),
                ModItems.EUPHEMIUM_BOOTS.get(), ModItems.WATCH.get())) {
            var focus = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(item));
            var expected = RefStrings.resourceLocation("armor/" + BuiltInRegistries.ITEM.getKey(item).getPath());
            if (manager.createRecipeLookup(crafting).limitFocus(List.of(focus)).get().noneMatch(r -> r.getId().equals(expected)))
                throw new AssertionError("Missing Euphemium crafting recipe: " + expected);
        }
        var plates = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PLATE_EUPHEMIUM.get()));
        if (manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(plates)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("plate_euphemium_from_ingots")))
                || manager.createRecipeLookup(PlasmaForgeJeiCategory.RECIPE_TYPE).limitFocus(List.of(plates)).get()
                    .noneMatch(r -> r.getId().equals(RefStrings.resourceLocation("plasma_forge/plateeuphemium"))))
            throw new AssertionError("Missing Euphemium plating route in JEI");
        var impure = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.POWDER_IMPURE_OSMIRIDIUM.get()));
        var crystal = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.CRYSTAL_OSMIRIDIUM.get()));
        if (manager.createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE).get().noneMatch(r -> r.getId().equals(
                    RefStrings.resourceLocation("chemplant/chem_osmiridiumdeath")) && r.getFluidInputs().get(0).pressure() == 5)
                || manager.createRecipeLookup(SilexJeiCategory.RECIPE_TYPE).limitFocus(List.of(impure)).get().noneMatch(r -> r.getId().equals(
                    RefStrings.resourceLocation("silex/death")) && r.getWavelength() == com.hbm_m.recipe.SilexWavelength.GAMMA)
                || manager.createRecipeLookup(CrystallizerJeiCategory.RECIPE_TYPE).limitFocus(List.of(crystal)).get().noneMatch(r -> r.getAcid().getAmount() == 1_000
                    && r.getAcid().getFluid() == com.hbm_m.inventory.fluid.ModFluids.SCHRABIDIC.getSource()))
            throw new AssertionError("Missing pressurized chemistry, Gamma separation or Osmiridium acidizing in JEI");
        var chest = factory.createFocus(mode, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.EUPHEMIUM_PLATE.get()));
        var chestRows = manager.createRecipeLookup(crafting).limitFocus(List.of(chest)).get()
                .filter(r -> r.getId().equals(RefStrings.resourceLocation("armor/euphemium_plate"))).toList();
        if (chestRows.size() != 1 || chestRows.get(0).getIngredients().stream().filter(i -> i.test(new ItemStack(ModItems.WATCH.get()))).count() != 1
                || chestRows.get(0).getIngredients().stream().filter(i -> i.test(new ItemStack(ModItems.PLATE_EUPHEMIUM.get()))).count() != 8)
            throw new AssertionError("JEI chestplate omitted the eight plates or Pocket Watch");
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(crafting), chestRows, List.of(chest));
        return true;
    }

    public static boolean openExposureChamberClientSmoke() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var type = ExposureChamberJeiCategory.TYPE;
        for (var row : com.hbm_m.recipe.ExposureChamberProcess.REACTIONS) {
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, row.output());
            var rows = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
            if (!rows.equals(List.of(row)) || manager.createRecipeCatalystLookup(type).getItemStack()
                    .noneMatch(s -> s.is(ModBlocks.EXPOSURE_CHAMBER.get().asItem()))) throw new AssertionError("Missing Exposure Chamber JEI recipe: " + row.id());
            if (row.id().equals("dineutronium")) {
                verifyExposureDraw = true;
                jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), rows, List.of(focus));
            }
        }
        return true;
    }

    public static boolean hasDrawnExposureChamberClientSmoke() { return exposureDrawn; }

    public static boolean verifyAcceleratorFeedstock() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var focus = jei.getJeiHelpers().getFocusFactory();
        var output = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        var crafting = java.util.Map.of("energy_powder", ModItems.POWDER_POWER.get(), "crystal_xen", ModItems.CRYSTAL_XEN.get(),
                "particle_empty", ModItems.PARTICLE_EMPTY.get(), "particle_copper", ModItems.PARTICLE_COPPER.get(),
                "particle_lead", ModItems.PARTICLE_LEAD.get());
        for (var row : crafting.entrySet()) {
            var recipeFocus = focus.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(row.getValue()));
            if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(recipeFocus)).get()
                    .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("accelerator/" + row.getKey())))) {
                throw new AssertionError("JEI lost the accelerator feedstock recipe for " + row.getKey());
            }
        }
        var filling = java.util.Map.of("hydrogen", ModItems.PARTICLE_HYDROGEN.get(), "antimatter", ModItems.PARTICLE_AMAT.get());
        for (var row : filling.entrySet()) {
            var fillFocus = focus.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(row.getValue()));
            if (manager.createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE).limitFocus(List.of(fillFocus)).get()
                    .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("accelerator/fill_" + row.getKey() + "_capsule")))) {
                throw new AssertionError("JEI lost paid capsule filling for " + row.getKey());
            }
        }
        var plateFocus = focus.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PLATE_CAST_LEAD.get()));
        if (manager.createRecipeLookup(CrucibleCastingJeiCategory.RECIPE_TYPE).limitFocus(List.of(plateFocus)).get().noneMatch(
                recipe -> recipe.getMold().is(ModItems.MOLD_PLATE_CAST.get()) && recipe.getMolten() != null
                        && recipe.getMolten().material() == com.hbm_m.inventory.material.MaterialType.LEAD
                        && recipe.getMolten().amount() == 2_000)) {
            throw new AssertionError("JEI lost the actual 2,000 mB cast lead plate");
        }
        MainRegistry.LOGGER.info("HBM_ACCELERATOR_FEEDSTOCK_JEI_PASS crafting=5 fills=2 castLead=true");
        return true;
    }

    public static boolean verifyDntSingularity() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var expected = java.util.Map.of(
                "accelerator/singularity", ModItems.SINGULARITY.get(),
                "accelerator/singularity_counter_resonant", ModItems.SINGULARITY_COUNTER_RESONANT.get(),
                "accelerator/singularity_super_heated", ModItems.SINGULARITY_SUPER_HEATED.get(),
                "accelerator/black_hole", ModItems.BLACK_HOLE.get(),
                "accelerator/singularity_spark", ModItems.SINGULARITY_SPARK.get(),
                "accelerator/singularity_spark_reversed", ModItems.SINGULARITY_SPARK.get(),
                "armor/dnt_chestplate", ModItems.DNT_CHESTPLATE.get());
        for (var entry : expected.entrySet()) {
            var stack = new ItemStack(entry.getValue());
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, stack);
            if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get()
                    .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation(entry.getKey())))) {
                throw new AssertionError("JEI does not display the original DNT chestplate chain: " + entry.getKey());
            }
            if (client.getItemRenderer().getModel(stack, client.level, client.player, 0) == client.getModelManager().getMissingModel())
                throw new AssertionError("Missing DNT chestplate chain model: " + entry.getKey());
        }
        MainRegistry.LOGGER.info("HBM_DNT_SINGULARITY_JEI_PASS originalSparkPatterns=2 originalChest=true bakedComponents=true");
        return true;
    }

    public static boolean verifyWormPrimeProgression() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory();
        var role = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        var recipes = jei.getRecipeManager();
        var summoner = focus.createFocus(role, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.SPAWN_WORM.get()));
        var leggings = focus.createFocus(role, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.DNT_LEGGINGS.get()));
        if (recipes.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(summoner)).get().noneMatch(
                entry -> entry.getId().equals(RefStrings.resourceLocation("ballsotron")) && entry.getInputDisplaySlots().size() == 6)
                || recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(leggings)).get().noneMatch(
                entry -> entry.getId().equals(RefStrings.resourceLocation("armor/dnt_leggings")) && entry.getIngredients().stream()
                        .anyMatch(ingredient -> ingredient.test(new ItemStack(ModItems.COIN_WORM.get()))))) {
            throw new AssertionError("JEI lost the paid Balls-O-Tron assembly bill or original DNT leggings recipe");
        }
        MainRegistry.LOGGER.info("HBM_WORM_PRIME_JEI_PASS summonerInputs=6 wormCoinLeggings=true");
        return true;
    }

    public static boolean verifyDntMetallurgy() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory();
        var manager = jei.getRecipeManager();
        var role = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        for (int fold = 1; fold <= ModItems.CHAINSTEEL_FOLDS; fold++) {
            var hot = fold == ModItems.CHAINSTEEL_FOLDS
                    ? ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.CHAINSTEEL_HOT).get()
                    : ModItems.dustedSteel(fold, true).get();
            var heated = focus.createFocus(role, VanillaTypes.ITEM_STACK, new ItemStack(hot));
            var coolingInput = (com.hbm_m.item.special.HotForgingIngot) hot;
            var cooled = focus.createFocus(role, VanillaTypes.ITEM_STACK, new ItemStack(coolingInput.getCooledItem()));
            var forgePath = RefStrings.resourceLocation("anvil/oil/combine_chainsteel_fold_" + fold);
            if (manager.createRecipeLookup(AnvilJeiCategory.RECIPE_TYPE).limitFocus(List.of(heated)).get()
                    .noneMatch(recipe -> recipe.getId().equals(forgePath))
                    || manager.createRecipeLookup(HotIngotCoolingJeiCategory.TYPE).limitFocus(List.of(cooled)).get()
                    .noneMatch(row -> row == coolingInput)) {
                throw new AssertionError("JEI cannot trace reheatable Chainsteel fold " + fold);
            }
        }
        var plate = focus.createFocus(role, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PLATE_ARMOR_DNT.get()));
        if (manager.createRecipeLookup(AnvilJeiCategory.RECIPE_TYPE).limitFocus(List.of(plate)).get().noneMatch(
                recipe -> recipe.getId().equals(RefStrings.resourceLocation("anvil/particle/craft_plate_armor_dnt"))
                        && recipe.getRequiredTier() == com.hbm_m.block.machines.anvils.AnvilTier.PARTICLE)) {
            throw new AssertionError("JEI cannot find the tier-seven DNT plating recipe");
        }
        MainRegistry.LOGGER.info("HBM_DNT_METALLURGY_JEI_PASS folds=10 cooldownLinks=10 tierSevenAnvil=true");
        return true;
    }

    public static boolean verifyWingedLunarRecipes() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var recipes = jei.getRecipeManager();
        var focusFactory = jei.getJeiHelpers().getFocusFactory();
        var output = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        var wing = focusFactory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.BJ_PLATE_JETPACK.get()));
        var tank = focusFactory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.TANK_XENON.get()));
        var crystal = focusFactory.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.CRYSTAL_PHOSPHORUS.get()));
        var fluids = com.hbm_m.inventory.fluid.ModFluids.PEROXIDE;
        if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(wing)).get()
                    .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("armor/bj_plate_jetpack")))
                || recipes.createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE).limitFocus(List.of(tank)).get()
                    .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("chemplant/fill_tank_xenon")))
                || recipes.createRecipeLookup(CrystallizerJeiCategory.RECIPE_TYPE).limitFocus(List.of(crystal)).get()
                    .noneMatch(recipe -> recipe.getAcid().getFluid() == fluids.getSource() && recipe.getAcid().getAmount() == 500
                            && recipe.getInputs().stream().anyMatch(stack -> stack.is(ModBlocks.ORE_NETHER_FIRE.get().asItem())))) {
            throw new AssertionError("JEI lookup lost the Lunar jetpack, xenon filling or phosphorus acidizer recipe");
        }
        MainRegistry.LOGGER.info("HBM_LUNAR_WINGED_JEI_PASS crafting=true xenonPlant=true phosphorusAcidizer=true");
        return true;
    }

    private static final String PAA_BATTLE_HAZMAT_SEARCH = "paa battle hazmat suit";

    public static boolean verifyMedicalArmorJei() {
        var jei = jeiRuntime;
        var client = Minecraft.getInstance();
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        for (var item : List.of(ModItems.BANDAID.get(), ModItems.SERUM.get(), ModItems.QUARTZ_PLUTONIUM.get(),
                ModItems.MORNING_GLORY.get(), ModItems.SPIDER_MILK.get())) {
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(item));
            var manager = jei.getRecipeManager();
            if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION).limitFocus(List.of(focus))
                    .get().noneMatch(info -> info.getDescription().size() > 1)
                    || manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus))
                            .get().findAny().isPresent()) {
                throw new AssertionError("Missing information or fictitious crafting recipe for " + item);
            }
        }
        return true;
    }

    public static boolean verifyReactiveDefenseJei() {
        if (!verifyArmorRecipes(List.of(ModItems.INK.get(), ModItems.BATHWATER_MK2.get(), ModItems.BOTTLE_MERCURY.get()), "armor"))
            return false;
        var jei = jeiRuntime;
        if (jei == null) return false;
        var manager = jei.getRecipeManager();
        for (var item : List.of(ModItems.INK.get(), ModItems.BATHWATER.get(), ModItems.BATHWATER_MK2.get(), ModItems.BOTTLE_MERCURY.get())) {
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(item));
            if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION).limitFocus(List.of(focus)).get().findAny().isEmpty())
                throw new AssertionError("Missing JEI use/source notes for " + item);
            if (item == ModItems.BATHWATER.get() && manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING)
                    .limitFocus(List.of(focus)).get().findAny().isPresent()) throw new AssertionError("Loot-only Soapy Water has a fake recipe");
        }
        return true;
    }

    public static boolean verifyArmorMagnetJei() {
        if (!verifyArmorRecipes(List.of(ModItems.HORSESHOE_MAGNET.get(), ModItems.INDUSTRIAL_MAGNET.get()), "armor"))
            return false;
        var jei = jeiRuntime;
        var manager = jei.getRecipeManager();
        var foci = jei.getJeiHelpers().getFocusFactory();
        var output = mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;
        var lodestone = foci.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.LODESTONE.get()));
        var wire = foci.createFocus(output, VanillaTypes.ITEM_STACK, new ItemStack(ModItems.WIRE_DENSE_MINGRADE.get()));
        if (manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION).limitFocus(List.of(lodestone)).get().findAny().isEmpty()
                || manager.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(lodestone)).get().findAny().isPresent()
                || manager.createRecipeLookup(CrucibleCastingJeiCategory.RECIPE_TYPE).limitFocus(List.of(wire)).get()
                        .noneMatch(r -> r.getMold().is(ModItems.MOLD_WIRE_DENSE.get()))) {
            throw new AssertionError("JEI lost the Lodestone furnace note or the dense Red Copper wire mold");
        }
        return true;
    }

    public static boolean verifyLubricantJei() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.WD40.get()));
        var recipes = jei.getRecipeManager();
        if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION).limitFocus(List.of(focus)).get().findAny().isEmpty()
                || recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get().findAny().isPresent())
            throw new AssertionError("Missing VT-40 crab source note or found a fictitious recipe");
        return true;
    }

    public static boolean verifyHeartUpgradeJei() {
        if (!verifyArmorRecipes(List.of(ModItems.HEART_CONTAINER.get(), ModItems.HEART_BOOSTER.get(),
                ModItems.HEART_FAB.get(), ModItems.BLACK_DIAMOND.get()), "armor")) return false;
        var jei = jeiRuntime;
        for (var item : List.of(ModItems.HEART_PIECE.get(), ModItems.COIN_CREEPER.get())) {
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(item));
            if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION)
                    .limitFocus(List.of(focus)).get().findAny().isEmpty()
                    || jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING)
                            .limitFocus(List.of(focus)).get().findAny().isPresent())
                throw new AssertionError("Missing heart upgrade loot notes or found a fake crafting recipe: " + item);
        }
        return true;
    }

    public static boolean verifyRevivalJei() {
        if (!verifyArmorRecipes(List.of(ModItems.SHACKLES.get()), "armor")) return false;
        var jei = jeiRuntime;
        for (var item : List.of(ModItems.SCRUMPY.get(), ModItems.WILD_P.get())) {
            var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(item));
            if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION)
                    .limitFocus(List.of(focus)).get().findAny().isEmpty()
                    || jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING)
                            .limitFocus(List.of(focus)).get().findAny().isPresent())
                throw new AssertionError("Missing revival upgrade loot notes or found a fake recipe: " + item);
        }
        return true;
    }

    public static boolean verifyQueenOfSpadesJei() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.CARD_QOS.get()));
        var recipes = jei.getRecipeManager();
        if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION).limitFocus(List.of(focus)).get().findAny().isEmpty()
                || recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus)).get().findAny().isPresent())
            throw new AssertionError("Missing Queen of Spades Red Room guide or found a fake crafting recipe");
        return true;
    }

    public static boolean verifyPortableJetpackJei() {
        if (!verifyArmorRecipes(List.of(ModItems.JETPACK_FLY.get(), ModItems.JETPACK_BREAK.get(), ModItems.JETPACK_VECTOR.get(),
                ModItems.JETPACK_BOOST.get(), ModItems.TANK_STEEL.get()), "armor")) return false;
        var jei = jeiRuntime;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.JETPACK_TANK.get()));
        if (jei.getRecipeManager().createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus)).get()
                .noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("chemplant/fill_jetpack_reserve"))))
            throw new AssertionError("JEI did not show the paid reserve-tank fill");
        return true;
    }

    public static boolean verifyModularJetpackJei() {
        var results = new java.util.ArrayList<Item>();
        results.add(ModItems.JETPACK_MODULAR.get());
        ModItems.JETPACK_PARTS.values().forEach(part -> results.add(part.get()));
        return verifyArmorRecipes(results, "armor");
    }

    public static boolean verifyWeatherCharmJei() {
        var pedestal = ModBlocks.PEDESTAL.get().asItem();
        if (!verifyArmorRecipes(List.of(ModItems.PROTECTION_CHARM.get(), ModItems.METEOR_CHARM.get()), "armor")
                || !verifyArmorRecipes(List.of(pedestal), "crafting")) return false;
        var jei = jeiRuntime;
        var pedestalFocus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(pedestal));
        if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION)
                .limitFocus(List.of(pedestalFocus)).get().noneMatch(info -> info.getIngredients().size() == 3))
            throw new AssertionError("Missing shared weather charm pedestal guide");
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.BROADCASTER_PC.get()));
        if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION)
                .limitFocus(List.of(focus)).get().findAny().isEmpty()) throw new AssertionError("Missing Corrupted Broadcaster loot note");
        return true;
    }

    public static boolean verifyArmorBatteryJei() {
        if (!verifyArmorRecipes(List.of(ModItems.ARMOR_BATTERY.get(), ModItems.ARMOR_BATTERY_MK2.get(),
                ModItems.ARMOR_BATTERY_MK3.get()), "armor")) return false;
        var jei = jeiRuntime;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        for (var part : List.of(ModItems.CAPACITOR_GOLD_PACK, ModItems.CAPACITOR_NIOBIUM_PACK, ModItems.CAPACITOR_TANTALUM_PACK)) {
            var focus = factory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(part.get()));
            if (manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus)).get()
                    .noneMatch(recipe -> recipe.getId().equals(part.getId())))
                throw new AssertionError("Missing original capacitor-pack assembly in JEI: " + part.getId());
        }
        return true;
    }

    public static boolean verifyLifeExtenderJei() {
        if (!verifyArmorRecipes(List.of(ModItems.AUSTRALIUM_III.get()), "armor")) return false;
        if (!hasAustraliumIngotRecipe()) throw new AssertionError("JEI lost the nine-to-one Australium ingot recipe");
        var jei = jeiRuntime;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.INPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModBlocks.ORE_AUSTRALIUM.get()));
        if (jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.BLASTING).limitFocus(List.of(focus))
                .get().noneMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("blasting/australium_ore"))))
            throw new AssertionError("JEI lost the ore-to-nugget recipe");
        return true;
    }

    private static boolean hasAustraliumIngotRecipe() {
        var jei = jeiRuntime;
        var ingot = ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.AUSTRALIUM).get();
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ingot));
        return jei.getRecipeManager().createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING).limitFocus(List.of(focus))
                .get().anyMatch(recipe -> recipe.getId().equals(RefStrings.resourceLocation("crafting/australium_ingot_from_nuggets")));
    }

    private static List<Item> paaBattleHazmatPieces() {
        return List.of(ModItems.PAA_HELMET.get(), ModItems.PAA_CHESTPLATE.get(),
                ModItems.PAA_LEGGINGS.get(), ModItems.PAA_BOOTS.get());
    }

    public static Optional<String> openPaABattleHazmatClientSearch() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()
                || !jei.getIngredientListOverlay().isListDisplayed()) return Optional.empty();

        verifyPaABattleHazmatRecipes(jei);
        var filter = jei.getIngredientFilter();
        var previousSearch = filter.getFilterText();
        filter.setFilterText(PAA_BATTLE_HAZMAT_SEARCH);
        var matches = filter.getFilteredIngredients(VanillaTypes.ITEM_STACK).stream().map(ItemStack::getItem).toList();
        if (matches.size() != 4 || !matches.containsAll(paaBattleHazmatPieces())) {
            filter.setFilterText(previousSearch);
            throw new AssertionError("JEI Battle Hazmat search did not find exactly the four suit pieces: " + matches);
        }
        return Optional.of(previousSearch);
    }

    public static boolean isPaABattleHazmatSearchVisible() {
        var jei = jeiRuntime;
        if (jei == null || !PAA_BATTLE_HAZMAT_SEARCH.equals(jei.getIngredientFilter().getFilterText())) return false;
        var overlay = jei.getIngredientListOverlay();
        if (!overlay.isListDisplayed()) return false;
        var visible = overlay.getVisibleIngredients(VanillaTypes.ITEM_STACK).stream().map(ItemStack::getItem).toList();
        return visible.size() == 4 && visible.containsAll(paaBattleHazmatPieces());
    }

    public static void closePaABattleHazmatClientSearch(String previousSearch) {
        var jei = jeiRuntime;
        if (jei != null) jei.getIngredientFilter().setFilterText(previousSearch);
        MainRegistry.LOGGER.info("HBM_PAA_JEI_PASS exactSearch=4 visible=4 craftingRecipes=4 hbmBlastFurnace=true unquotedSearch=true setGuide=true");
    }

    private static void verifyPaABattleHazmatRecipes(IJeiRuntime jei) {
        var focusFactory = jei.getJeiHelpers().getFocusFactory();
        var recipes = jei.getRecipeManager();
        var plate = new ItemStack(ModItems.PLATE_PAA.get());
        for (var armor : paaBattleHazmatPieces()) {
            var focus = focusFactory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                    VanillaTypes.ITEM_STACK, new ItemStack(armor));
            var path = "armor/" + BuiltInRegistries.ITEM.getKey(armor).getPath();
            if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.CRAFTING)
                    .limitFocus(List.of(focus)).get().noneMatch(recipe -> recipe.getId().equals(
                            ResourceLocation.fromNamespaceAndPath("hbm_m", path))
                            && recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(plate)))) {
                throw new AssertionError("JEI cannot find the PaA plate crafting recipe for " + armor);
            }
            if (recipes.createRecipeLookup(mezz.jei.api.constants.RecipeTypes.INFORMATION)
                    .limitFocus(List.of(focus)).get().noneMatch(info -> {
                        var members = info.getIngredients().stream()
                                .flatMap(ingredient -> ingredient.getItemStack().stream())
                                .map(ItemStack::getItem).toList();
                        return members.size() == 4 && members.containsAll(paaBattleHazmatPieces());
                    })) {
                throw new AssertionError("JEI lacks a shared four-piece Battle Hazmat guide on " + armor);
            }
        }
        var plateFocus = focusFactory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, plate);
        var blastFurnace = BlastFurnaceJeiCategory.RECIPE_TYPE;
        if (recipes.createRecipeLookup(blastFurnace).limitFocus(List.of(plateFocus)).get().noneMatch(
                recipe -> recipe.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m", "blast_furnace/plate_paa")))
                || recipes.createRecipeCatalystLookup(blastFurnace).getItemStack()
                        .noneMatch(stack -> stack.is(ModBlocks.BLAST_FURNACE.get().asItem()))) {
            throw new AssertionError("JEI cannot find the HBM Blast Furnace route to PaA plate");
        }
    }

    public static boolean openDemonCoreClientSmoke() {
        var jei = jeiRuntime;
        if (jei == null) return false;
        var manager = jei.getRecipeManager();
        var type = DemonCoreDropJeiCategory.TYPE;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
        var rows = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        if (!rows.equals(List.of(DemonCoreDropJeiCategory.Row.LANDING))) throw new AssertionError("Closed core is absent from JEI");
        verifyDemonCoreDraw = true;
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), rows, List.of(focus));
        return true;
    }

    public static boolean hasDrawnDemonCoreClientSmoke() { return demonCoreDrawn; }

    public static boolean openAlbionCollisionClientSmoke() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var type = AlbionCollisionJeiCategory.TYPE;
        var target = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.PARTICLE_SPARKTICLE.get()));
        var rows = manager.createRecipeLookup(type).limitFocus(List.of(target)).get().toList();
        if (rows.size() != 1 || !rows.get(0).id().equals(RefStrings.resourceLocation("sparkticle"))
                || manager.createRecipeCatalystLookup(type).getItemStack().noneMatch(item -> item.is(ModBlocks.DETECTOR.get().asItem()))
                || manager.createRecipeLookup(AssemblerJeiCategory.RECIPE_TYPE).limitFocus(List.of(target)).get()
                        .anyMatch(entry -> entry.getId().equals(RefStrings.resourceLocation("bomb_ionized_particle")))) {
            throw new AssertionError("JEI does not show the genuine Sparkticle collision or still shows the obsolete shortcut");
        }
        verifyAlbionCollisionDraw = true;
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), rows, List.of(target));
        return true;
    }

    public static boolean hasDrawnAlbionCollisionClientSmoke() { return albionCollisionDrawn; }

    public static boolean openBoxcarsClientSmoke() {
        var client = Minecraft.getInstance();
        var jei = jeiRuntime;
        if (jei == null || client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        var manager = jei.getRecipeManager();
        var factory = jei.getJeiHelpers().getFocusFactory();
        var output = com.hbm_m.item.ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.ELECTRONIUM).get();
        var focus = factory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(output));
        var type = BoxcarsJeiCategory.TYPE;
        var rows = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        if (rows.size() != 1 || !rows.get(0).getId().equals(RefStrings.resourceLocation("boxcars/electronium"))
                || manager.createRecipeCatalystLookup(type).getItemStack().noneMatch(item -> item.is(ModItems.BOOK_OF_.get()))) {
            throw new AssertionError("JEI did not find the original Electronium recipe and Book catalyst");
        }
        for (int i = 0; i < ModItems.BOXCAR_PAGES.size(); i++) {
            var page = factory.createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK,
                    new ItemStack(ModItems.BOXCAR_PAGES.get(i).get()));
            var expected = RefStrings.resourceLocation("press/boxcars_page_" + (i + 1));
            if (manager.createRecipeLookup(PressJeiCategory.RECIPE_TYPE).limitFocus(List.of(page)).get()
                    .noneMatch(recipe -> recipe.getId().equals(expected))) {
                throw new AssertionError("JEI did not find printing recipe " + expected);
            }
        }
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), rows, List.of(focus));
        return true;
    }

    public static boolean openTungstenBeamClientSmoke() {
        var jei = jeiRuntime;
        if (jei == null) return false;
        var manager = jei.getRecipeManager();
        var type = TungstenBeamJeiCategory.TYPE;
        var focus = jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,
                VanillaTypes.ITEM_STACK, new ItemStack(ModItems.BILLET_YHARONITE.get()));
        var rows = manager.createRecipeLookup(type).limitFocus(List.of(focus)).get().toList();
        var catalysts = manager.createRecipeCatalystLookup(type).getItemStack().map(ItemStack::getItem).toList();
        if (!rows.equals(List.of(TungstenBeamJeiCategory.YHARONITE)) || !catalysts.contains(ModItems.CRATE_TUNGSTEN.get())
                || !catalysts.contains(ModBlocks.FEL.get().asItem())) {
            throw new AssertionError("JEI cannot discover the real Tungsten Beam result or equipment");
        }
        verifyTungstenBeamDraw = true;
        jei.getRecipesGui().showRecipes(manager.getRecipeCategory(type), rows, List.of(focus));
        return true;
    }

    public static boolean hasDrawnTungstenBeamClientSmoke() { return tungstenBeamDrawn; }
    private static RecipeManager synchronizedRecipeManager;
    private static RuntimeRecipeSnapshot synchronizedRecipes = RuntimeRecipeSnapshot.empty();
    private static final Map<String, ItemStack> extraRecipeProducts = new LinkedHashMap<>();
    private static List<com.hbm_m.recipe.RotaryFurnaceRecipes.Entry> synchronizedRotary=List.of();
    private static List<CrucibleCastingJeiRecipe> synchronizedCasting=List.of();
    private static List<CrucibleSmeltingJeiRecipe> synchronizedSmelting=List.of();
    private static List<com.hbm_m.recipe.CombinationOvenRecipe> synchronizedOven=List.of();
    private static List<FusionBreederJeiCategory.Display> synchronizedFusionBreeder=List.of();
    private static List<com.hbm_m.recipe.PlasmaForgeRecipe> synchronizedPlasmaForge=List.of();
    private static List<SolderingStationJeiRecipe> synchronizedSoldering=List.of();
    private static List<com.hbm_m.recipe.IcfPressRecipes.Entry> synchronizedIcf=List.of();
    private static List<com.hbm_m.recipe.MixerRecipes.MixerRecipe> synchronizedMixer=List.of();
    private static List<com.hbm_m.recipe.PyroOvenRecipes.Entry> synchronizedPyro=List.of();
    private static List<com.hbm_m.recipe.CokerRecipes.Entry> synchronizedCoker=List.of();
    private static List<SolidFuelHeaterJeiCategory.Display> synchronizedSolidHeater=List.of();
    private static com.hbm_m.recipe.SolidFuelHeaterProfiles.Profile synchronizedSolidFirebox,synchronizedSolidOven;
    private static long solidHeaterCatalogRevision;
    /** Read-only runtime proof counter; increments only when the real live JEI catalog is replaced. */
    public static long solidHeaterCatalogRevision(){return solidHeaterCatalogRevision;}
    private static boolean tickHookRegistered;

    private static final ResourceLocation PLUGIN_UID =
            //? if fabric && < 1.21.1 {
            /*new ResourceLocation(RefStrings.MODID, "jei_plugin");
            *///?} else {
                        ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "jei_plugin");
            //?}


    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override public void registerIngredients(mezz.jei.api.registration.IModIngredientRegistration registration){
        registration.register(PressureFluidJeiIngredient.TYPE,CompressorJeiCategory.ingredients(),new PressureFluidJeiIngredient.Helper(),new PressureFluidJeiIngredient.Renderer());
        registration.register(MoltenMaterialJeiIngredient.TYPE,java.util.Arrays.stream(com.hbm_m.inventory.material.MaterialType.values()).map(material->new MoltenMaterialJeiIngredient(material,1000)).toList(),new MoltenMaterialJeiIngredient.Helper(),new MoltenMaterialJeiIngredient.Renderer());
    }

    @Override
    public void registerCategories(@Nonnull IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AnvilJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AssemblerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CentrifugeJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ChemicalPlantJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new PurexJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SilexJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new StorageDrumDecayJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SteamFacilityJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SolarBoilerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new WatzJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new RotaryFurnaceJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new OreSlopperJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CompressorJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FusionJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FusionBoilerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CombinationOvenJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FusionBreederJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new FusionMhdtJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new PlasmaForgeJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new IcfPressJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new IcfJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new MixerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new PyroOvenJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AshCaptureJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SolidificationJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrackingTowerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CatalyticReformerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CokerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SolidFuelHeaterJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new VacuumDistillJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new HydrotreaterJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new RBMKFuelCycleJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new OilProcessingJeiCategory(registration.getJeiHelpers().getGuiHelper(), true));
        registration.addRecipeCategories(new OilProcessingJeiCategory(registration.getJeiHelpers().getGuiHelper(), false));
        registration.addRecipeCategories(new CyclotronJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new AlbionCollisionJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ExposureChamberJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrucibleCastingJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrucibleAlloyingJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrucibleSmeltingJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ArcWelderJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new SolderingStationJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new CrystallizerJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new RBMKIrradiationJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new PressJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new BoxcarsJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new TungstenBeamJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new DemonCoreDropJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new HotIngotCoolingJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new TemplateFolderJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ShredderJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new BlastFurnaceJeiCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new GasCentrifugeJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(@Nonnull IRecipeRegistration registration) {
        CrucibleRecipes.INSTANCE.registerDefaults();
        ensureCrucibleFallbackRecipes();
        RuntimeRecipeSnapshot runtimeRecipes = captureRuntimeRecipes();
        registration.addRecipes(AnvilJeiCategory.RECIPE_TYPE, runtimeRecipes.anvil());
        registration.addRecipes(AssemblerJeiCategory.RECIPE_TYPE, runtimeRecipes.assembler());
        registration.addRecipes(ExposureChamberJeiCategory.TYPE, com.hbm_m.recipe.ExposureChamberProcess.REACTIONS);
        registration.addRecipes(AlbionCollisionJeiCategory.TYPE, com.hbm_m.recipe.ParticleAcceleratorProcess.collisions().stream()
                .filter(com.hbm_m.recipe.ParticleAcceleratorProcess.Collision::available).toList());
        registration.addRecipes(CentrifugeJeiCategory.RECIPE_TYPE, runtimeRecipes.centrifuge());
        registration.addRecipes(ChemicalPlantJeiCategory.RECIPE_TYPE, runtimeRecipes.chemicalPlant());
        registration.addRecipes(PurexJeiCategory.RECIPE_TYPE, runtimeRecipes.purex());
        registration.addRecipes(SilexJeiCategory.RECIPE_TYPE, runtimeRecipes.silex());
        registration.addRecipes(StorageDrumDecayJeiCategory.RECIPE_TYPE, runtimeRecipes.storageDrum());
        registration.addRecipes(SteamFacilityJeiCategory.RECIPE_TYPE, runtimeRecipes.steamFacility());
        registration.addRecipes(SolarBoilerJeiCategory.RECIPE_TYPE, SolarBoilerJeiCategory.recipes());
        registration.addRecipes(WatzJeiCategory.RECIPE_TYPE,WatzJeiCategory.recipes());
        synchronizedRotary=RotaryFurnaceJeiCategory.recipes();
        registration.addRecipes(RotaryFurnaceJeiCategory.RECIPE_TYPE,synchronizedRotary);
        registration.addRecipes(OreSlopperJeiCategory.RECIPE_TYPE,OreSlopperJeiCategory.recipes());
        registration.addRecipes(CompressorJeiCategory.RECIPE_TYPE,CompressorJeiCategory.recipes());
        registration.addRecipes(FusionJeiCategory.RECIPE_TYPE,com.hbm_m.recipe.FusionRecipes.all());
        registration.addRecipes(FusionBoilerJeiCategory.RECIPE_TYPE,FusionBoilerJeiCategory.RECIPES);
        synchronizedOven=CombinationOvenJeiCategory.recipes();
        registration.addRecipes(CombinationOvenJeiCategory.RECIPE_TYPE,synchronizedOven);
        synchronizedFusionBreeder=FusionBreederJeiCategory.recipes();
        registration.addRecipes(FusionBreederJeiCategory.RECIPE_TYPE,synchronizedFusionBreeder);
        registration.addRecipes(FusionMhdtJeiCategory.RECIPE_TYPE,FusionMhdtJeiCategory.RECIPES);
        synchronizedPlasmaForge=PlasmaForgeJeiCategory.recipes();
        registration.addRecipes(PlasmaForgeJeiCategory.RECIPE_TYPE,synchronizedPlasmaForge);
        synchronizedIcf=IcfPressJeiCategory.recipes();
        registration.addRecipes(IcfPressJeiCategory.RECIPE_TYPE,synchronizedIcf);
        registration.addRecipes(IcfJeiCategory.RECIPE_TYPE,synchronizedIcf);
        synchronizedMixer=MixerJeiCategory.recipes();synchronizedPyro=PyroOvenJeiCategory.recipes();
        registration.addRecipes(MixerJeiCategory.RECIPE_TYPE,synchronizedMixer);
        registration.addRecipes(PyroOvenJeiCategory.RECIPE_TYPE,synchronizedPyro);
        registration.addRecipes(AshCaptureJeiCategory.RECIPE_TYPE,AshCaptureJeiCategory.recipes());
        registration.addRecipes(SolidificationJeiCategory.RECIPE_TYPE,com.hbm_m.recipe.SolidificationRecipes.all());
        registration.addRecipes(CrackingTowerJeiCategory.RECIPE_TYPE,com.hbm_m.recipe.CrackingRecipes.all());
        registration.addRecipes(CatalyticReformerJeiCategory.RECIPE_TYPE,com.hbm_m.recipe.ReformingRecipes.all());
        synchronizedCoker=com.hbm_m.recipe.CokerRecipes.all();registration.addRecipes(CokerJeiCategory.RECIPE_TYPE,synchronizedCoker);
        synchronizedSolidFirebox=com.hbm_m.recipe.SolidFuelHeaterProfiles.current(false);synchronizedSolidOven=com.hbm_m.recipe.SolidFuelHeaterProfiles.current(true);
        synchronizedSolidHeater=SolidFuelHeaterJeiCategory.recipes(synchronizedSolidFirebox,synchronizedSolidOven);registration.addRecipes(SolidFuelHeaterJeiCategory.RECIPE_TYPE,synchronizedSolidHeater);
        solidHeaterCatalogRevision++;
        registration.addRecipes(VacuumDistillJeiCategory.TYPE,com.hbm_m.recipe.VacuumDistillRecipes.all());
        registration.addRecipes(HydrotreaterJeiCategory.TYPE,com.hbm_m.recipe.HydrotreatingRecipes.all());
        registration.addIngredientInfo(new ItemStack(ModBlocks.STRUCT_TORUS_CORE.get()),VanillaTypes.ITEM_STACK,Component.translatable("jei.hbm_m.fusion.assembly"));
        registration.addIngredientInfo(new ItemStack(ModItems.NOSSY_HAT.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.nossy_hat.source"),
                Component.translatable("tooltip.hbm_m.no9.threshold", 2));
        registration.addIngredientInfo(new ItemStack(ModItems.ARMOR_POLISH.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.armor_polish"));
        registration.addIngredientInfo(new ItemStack(ModItems.BANDAID.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.bandaid"), Component.translatable("jei.hbm_m.bandaid_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.SERUM.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.serum"), Component.translatable("jei.hbm_m.serum_source"));
        for (var item : List.of(ModItems.QUARTZ_PLUTONIUM.get(), ModItems.MORNING_GLORY.get(), ModItems.SPIDER_MILK.get())) {
            var upgrade = (com.hbm_m.armormod.item.ReactiveArmorModItem) item;
            registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK,
                    upgrade.getEffectTooltipLines().toArray(Component[]::new));
        }
        for (var item : List.of(ModItems.INK.get(), ModItems.BATHWATER.get(), ModItems.BATHWATER_MK2.get())) {
            var upgrade = (com.hbm_m.armormod.item.ReactiveDefenseItem) item;
            registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK,
                    upgrade.getEffectTooltipLines().toArray(Component[]::new));
        }
        registration.addIngredientInfo(new ItemStack(ModItems.BOTTLE_MERCURY.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.mercury_bottle"));
        registration.addIngredientInfo(new ItemStack(ModItems.LODESTONE.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.armor_lodestone"));
        registration.addIngredientInfo(new ItemStack(ModItems.WD40.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.vt40_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.HEART_PIECE.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.heart_piece_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.COIN_CREEPER.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.coin_creeper_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.SCRUMPY.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.scrumpy_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.WILD_P.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.wild_p_source"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.BROADCASTER_PC.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.corrupted_broadcaster"));
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.PEDESTAL.get()), new ItemStack(ModItems.PROTECTION_CHARM.get()),
                        new ItemStack(ModItems.METEOR_CHARM.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.charm_pedestal", com.hbm_m.handler.WeatherPedestals.COVERAGE));
        registration.addIngredientInfo(paaBattleHazmatPieces().stream().map(ItemStack::new).toList(),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.hbm_m.paa_battle_guide"),
                Component.translatable("tooltip.hbm_m.paa_plate_source"));
        registration.addIngredientInfo(new ItemStack(ModItems.DEBRIS_FUEL.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.rbmk_fuel_debris"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.PARTICLE_ASCHRAB.get()),
                        new ItemStack(ModItems.CELL_ANTI_SCHRABIDIUM.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.accelerator.antischrabidium"));
        registration.addRecipes(RBMKFuelCycleJeiCategory.RECIPE_TYPE, runtimeRecipes.fuelCycle());
        registration.addRecipes(OilProcessingJeiCategory.FRACTIONATION, runtimeRecipes.fractionation());
        registration.addRecipes(OilProcessingJeiCategory.REFINERY, runtimeRecipes.refinery());
        registration.addRecipes(CyclotronJeiCategory.RECIPE_TYPE, getCyclotronRecipes());
        registration.addRecipes(BoxcarsJeiCategory.TYPE, runtimeRecipes.boxcars());
        registration.addIngredientInfo(new ItemStack(ModItems.BOOK_OF_.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.boxcars_order"), Component.translatable("jei.hbm_m.boxcars_vault"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.MACHINE_WASTE_DRUM.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.spent_fuel_pool"));
        registration.addIngredientInfo(ModItems.BOXCAR_STAMPS.stream().map(stamp -> new ItemStack(stamp.get())).toList(),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.hbm_m.boxcars_vault"));
        synchronizedCasting=getCrucibleCastingRecipes();
        registration.addRecipes(CrucibleCastingJeiCategory.RECIPE_TYPE,synchronizedCasting);
        registration.addRecipes(CrucibleAlloyingJeiCategory.RECIPE_TYPE, getCrucibleAlloyingRecipes());
        synchronizedSmelting=getCrucibleSmeltingRecipes();
        registration.addRecipes(CrucibleSmeltingJeiCategory.RECIPE_TYPE,synchronizedSmelting);
        registration.addRecipes(ArcWelderJeiCategory.RECIPE_TYPE, ArcWelderJeiRecipe.fromRecipes());
        synchronizedSoldering=SolderingStationJeiRecipe.fromRecipes();
        registration.addRecipes(SolderingStationJeiCategory.RECIPE_TYPE,synchronizedSoldering);
        registration.addRecipes(CrystallizerJeiCategory.RECIPE_TYPE, runtimeRecipes.crystallizer());
        registration.addRecipes(RBMKIrradiationJeiCategory.RECIPE_TYPE, runtimeRecipes.irradiation());
        registration.addRecipes(PressJeiCategory.RECIPE_TYPE, runtimeRecipes.press());
        registration.addRecipes(TungstenBeamJeiCategory.TYPE, List.of(TungstenBeamJeiCategory.YHARONITE));
        registration.addRecipes(DemonCoreDropJeiCategory.TYPE, List.of(DemonCoreDropJeiCategory.Row.LANDING));
        registration.addRecipes(HotIngotCoolingJeiCategory.TYPE, HotIngotCoolingJeiCategory.rows());
        registration.addIngredientInfo(new ItemStack(ModBlocks.ANCIENT_SCRAP.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.ancient_scrap"));
        registration.addIngredientInfo(new ItemStack(ModBlocks.ASH_DIGAMMA.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.drx_ash"));
        registration.addRecipes(TemplateFolderJeiCategory.RECIPE_TYPE, runtimeRecipes.templateFolder());
        registration.addRecipes(ShredderJeiCategory.RECIPE_TYPE, runtimeRecipes.shredder());
        registration.addRecipes(BlastFurnaceJeiCategory.RECIPE_TYPE, runtimeRecipes.blastFurnace());
        registration.addRecipes(GasCentrifugeJeiCategory.RECIPE_TYPE, GasCentrifugeJeiCategory.getDefaultRecipes());
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.INTAKE.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.air_intake"));
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.STRUCT_WATZ_CORE.get()),new ItemStack(ModBlocks.WATZ_ELEMENT.get()),new ItemStack(ModBlocks.WATZ_COOLER.get()),new ItemStack(ModBlocks.WATZ_END.get()),new ItemStack(ModBlocks.WATZ_PUMP.get())),VanillaTypes.ITEM_STACK,Component.translatable("jei.hbm_m.watz.structure"),Component.translatable("jei.hbm_m.watz.power"));
        registration.addIngredientInfo(List.of(new net.minecraftforge.fluids.FluidStack(com.hbm_m.inventory.fluid.ModFluids.AIR.getSource(), 1000)),
                mezz.jei.api.forge.ForgeTypes.FLUID_STACK, Component.translatable("jei.hbm_m.air_intake"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.DEFUSER.get()),
                        new ItemStack(ModBlocks.DUD_NUKE.get()), new ItemStack(ModBlocks.DUD_SALTED.get()),
                        new ItemStack(ModBlocks.DUD_CONVENTIONAL.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.dud_salvage"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.DEFUSER_GOLD.get()),
                        new ItemStack(ModItems.SAFETY_FUSE.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.gold_cutter.worn", com.hbm_m.armormod.item.GoldenWireCutterItem.WORN_RANGE),
                Component.translatable("tooltip.hbm_m.gold_cutter.pedestal", com.hbm_m.armormod.item.GoldenWireCutterItem.PEDESTAL_RANGE),
                Component.translatable("tooltip.hbm_m.creeper_defuser.hand"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.ARMOR_BATTERY.get()), new ItemStack(ModItems.ARMOR_BATTERY_MK2.get()),
                        new ItemStack(ModItems.ARMOR_BATTERY_MK3.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.armor_battery_install"));
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.ORE_AUSTRALIUM.get()), new ItemStack(ModItems.NUGGET_AUSTRALIUM.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.hbm_m.australium_deposit"));
        registration.addIngredientInfo(new ItemStack(ModItems.AUSTRALIUM_III.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.life_extender.shield", com.hbm_m.armormod.item.LifeExtenderItem.CAPACITY),
                Component.translatable("tooltip.hbm_m.life_extender.recharge", com.hbm_m.armormod.item.LifeExtenderItem.RECHARGE_DELAY / 20));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.NEUTRINO_LENS.get()), new ItemStack(ModItems.SAT_DEPTH_SCANNER.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("tooltip.hbm_m.neutrino_lens.link"),
                Component.translatable("tooltip.hbm_m.neutrino_lens.use"));
        registration.addIngredientInfo(new ItemStack(ModItems.BACK_TESLA.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("tooltip.hbm_m.back_tesla.set"), Component.translatable("tooltip.hbm_m.back_tesla.range"));
        registration.addIngredientInfo(new ItemStack(ModItems.CARD_QOS.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.queen_of_spades.source"),
                Component.translatable("tooltip.hbm_m.queen_of_spades.effect"),
                Component.translatable("tooltip.hbm_m.queen_of_spades.fit"));
        registration.addIngredientInfo(List.of(new ItemStack(ModBlocks.TESLA.get()), new ItemStack(ModBlocks.METEOR_BATTERY.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.hbm_m.tesla_coil"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.BILLET_PLUTONIUM.get()),
                        new ItemStack(ModItems.BALL_TNT.get()), new ItemStack(ModBlocks.NUKE_CUSTOM.get())),
                VanillaTypes.ITEM_STACK, Component.translatable("jei.hbm_m.salvaged_nuclear_fuel"));
        registration.addIngredientInfo(List.of(new ItemStack(ModItems.LIMESTONE.get()),
                        new ItemStack(ModBlocks.RESOURCE_LIMESTONE.get()), new ItemStack(ModBlocks.STONE_RESOURCE_LIMESTONE.get()),
                        new ItemStack(ModBlocks.BLOCK_SLAG.get())), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.limestone_uses"));
        registration.addIngredientInfo(com.hbm_m.datagen.recipes.CommonResourceRecipeGenerator.strata().entrySet().stream()
                        .filter(e -> List.of("hematite", "malachite", "bauxite").contains(e.getKey()))
                        .flatMap(e -> e.getValue().stream()).map(ItemStack::new).toList(), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.hbm_m.mineral_uses"));

        Minecraft minecraft = Minecraft.getInstance();
        synchronizedRecipeManager = minecraft.level == null ? null : minecraft.level.getRecipeManager();
        synchronizedRecipes = runtimeRecipes;
        logRuntimeRecipeSnapshot(runtimeRecipes);
    }

    /**
     * JEI constructs plugins before a client has joined a world. Datapack-backed
     * machine recipes therefore cannot be read reliably in {@link #registerRecipes}.
     * Synchronize those categories as soon as the client RecipeManager exists,
     * and replace the previous world's entries when joining another server.
     */
    @Override
    public void onRuntimeAvailable(@Nonnull IJeiRuntime runtime) {
        jeiRuntime = runtime;
        if (!tickHookRegistered) {
            tickHookRegistered = true;
            ClientTickEvent.CLIENT_POST.register(client -> synchronizeRuntimeRecipes());
        }
        var level = Minecraft.getInstance().level;
        if (level != null && synchronizedRecipeManager == level.getRecipeManager()) {
            synchronizeRecipeProducts(runtime, level, synchronizedRecipes);
        }
        synchronizeRuntimeRecipes();
    }

    @Override
    public void onRuntimeUnavailable() {
        jeiRuntime = null;
        synchronizedRecipeManager = null;
        synchronizedRecipes = RuntimeRecipeSnapshot.empty();
        extraRecipeProducts.clear();
    }

    @Override
    public void registerRecipeCatalysts(@Nonnull IRecipeCatalystRegistration registration) {
        for (var anvil : ModBlocks.getAnvilBlocks()) {
            registration.addRecipeCatalyst(new ItemStack(anvil.get()), AnvilJeiCategory.RECIPE_TYPE);
        }
        registration.addRecipeCatalyst(new ItemStack(ModItems.MACHINE_ASSEMBLER.get()), AssemblerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.ADVANCED_ASSEMBLY_MACHINE.get()), AssemblerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CENTRIFUGE.get()), CentrifugeJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHEMICAL_PLANT.get()), ChemicalPlantJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHEMICAL_FACTORY.get()), ChemicalPlantJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MACHINE_PUREX.get()), PurexJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SILEX.get()), SilexJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MACHINE_STORAGE_DRUM.get()), StorageDrumDecayJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOLAR_BOILER.get()), SolarBoilerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WATZ_POWERPLANT.get()),WatzJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.STRUCT_WATZ_CORE.get()),WatzJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.WATZ_PUMP.get()),WatzJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ROTARY_FURNACE.get()),RotaryFurnaceJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ORE_SLOPPER.get()),OreSlopperJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.COMPRESSOR.get()),CompressorJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.TORUS.get()),FusionJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BOILER_FUSION.get()),FusionBoilerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.COMBINATION_OVEN.get()),CombinationOvenJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BREEDER_FUSION.get()),FusionBreederJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MHDT.get()),FusionMhdtJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PLASMA_FORGE.get()),PlasmaForgeJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MACHINE_ICF_PRESS.get()),IcfPressJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ICF.get()),IcfJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.STRUCT_ICF_CORE.get()),IcfJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ICF_CONTROLLER.get()),IcfJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.MIXER.get()),MixerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.PYROOVEN.get()),PyroOvenJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CHIMNEY_INDUSTRIAL.get()),AshCaptureJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ASHPIT.get()),AshCaptureJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOLIDIFIER.get()),SolidificationJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRACKING_TOWER.get()),CrackingTowerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CATALYTIC_REFORMER.get()),CatalyticReformerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.COKER.get()),CokerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FIREBOX.get()),SolidFuelHeaterJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.HEATING_OVEN.get()),SolidFuelHeaterJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.VACUUM_DISTILL.get()),VacuumDistillJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.HYDROTREATER.get()),HydrotreaterJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOLAR_MIRRORS.get()), SolarBoilerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(com.hbm_m.item.ModItems.MIRROR_TOOL.get()), SolarBoilerJeiCategory.RECIPE_TYPE);
        for (var machine : List.of(ModBlocks.STEAM_TURBINE, ModBlocks.TURBINE, ModBlocks.INDUSTRIAL_TURBINE, ModBlocks.STEAM_CONDENSER, ModBlocks.CONDENSER_POWERED, ModBlocks.MACHINE_LARGE_TURBINE))
            registration.addRecipeCatalyst(new ItemStack(machine.get()), SteamFacilityJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FEL.get()), SilexJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE), RBMKFuelCycleJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FRACTION_TOWER.get()), OilProcessingJeiCategory.FRACTIONATION);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.REFINERY.get()), OilProcessingJeiCategory.REFINERY);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CYCLOTRON.get()), CyclotronJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOURCE.get()), AlbionCollisionJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DETECTOR.get()), AlbionCollisionJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.EXPOSURE_CHAMBER.get()), ExposureChamberJeiCategory.TYPE);
        // Foundry basin is the primary catalyst; mold and strand caster are registered once those blocks are ported
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FOUNDRY_BASIN.get()), CrucibleCastingJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRUCIBLE.get()), CrucibleAlloyingJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRUCIBLE.get()), CrucibleSmeltingJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ARC_WELDER.get()), ArcWelderJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SOLDERING_STATION.get()), SolderingStationJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRYSTALLIZER.get()), CrystallizerJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.RBMK_OUTGASSER.get()), RBMKIrradiationJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.REACTOR_SMALL.get()), RBMKIrradiationJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.PRESS.get()), PressJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BOOK_OF_.get()), BoxcarsJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.CRATE_TUNGSTEN.get()), TungstenBeamJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.FEL.get()), TungstenBeamJeiCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.TEMPLATE_FOLDER.get()), TemplateFolderJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SHREDDER.get()), ShredderJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BLAST_FURNACE.get()), BlastFurnaceJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.GAS_CENTRIFUGE.get()), GasCentrifugeJeiCategory.RECIPE_TYPE);
    }

    @Override
    public void registerGuiHandlers(@Nonnull IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(GUIAnvil.class, 11, 42, 36, 18, AnvilJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(GUIAnvil.class, 65, 42, 36, 18, AnvilJeiCategory.RECIPE_TYPE);
        // Assembler recipe click area around the progress bar
        registration.addRecipeClickArea(GUIMachineAssembler.class, 45, 82, 83, 32, AssemblerJeiCategory.RECIPE_TYPE);
        // Advanced assembler: JEI on progress arrow only (7,125 is recipe selector → GUIScreenRecipeSelector)
        registration.addRecipeClickArea(GUIMachineAdvancedAssembler.class, 62, 126, 70, 16, AssemblerJeiCategory.RECIPE_TYPE);
        // Matches the old NEI transfer rect: new Rectangle(56, 0, 80, 38)
        registration.addRecipeClickArea(GUIMachineCentrifuge.class, 56, 0, 80, 38, CentrifugeJeiCategory.RECIPE_TYPE);
        // Chemical Plant click area around the progress bar
        registration.addRecipeClickArea(GUIMachineChemicalPlant.class, 62, 126, 70, 16, ChemicalPlantJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachinePurex.class, 62, 126, 70, 16, PurexJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineSilex.class, 45, 82, 69, 43, SilexJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIStorageDrum.class, 16, 23, 9, 108, StorageDrumDecayJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineTurbine.class, 99, 18, 14, 14, SteamFacilityJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineLargeTurbine.class, 99, 18, 14, 14, SteamFacilityJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIWatz.class,143,8,16,16,WatzJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineRotaryFurnace.class,63,30,33,10,RotaryFurnaceJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineOreSlopper.class,62,18,34,34,OreSlopperJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineCompressor.class,42,26,55,17,CompressorJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIFusionTorus.class,98,81,70,16,FusionJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIFusionBreeder.class,67,46,42,14,FusionBreederJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIFusionPlasmaForge.class,62,81,70,16,PlasmaForgeJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIIcf.class,72,36,112,15,IcfJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIIcfPress.class,83,33,30,15,IcfPressJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineMixer.class,com.hbm_m.inventory.menu.MixerLayout.PROGRESS.x(),com.hbm_m.inventory.menu.MixerLayout.PROGRESS.y(),com.hbm_m.inventory.menu.MixerLayout.PROGRESS.width(),com.hbm_m.inventory.menu.MixerLayout.PROGRESS.height(),MixerJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachinePyroOven.class,57,47,27,12,PyroOvenJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIAshpit.class,23,46,130,10,AshCaptureJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIHeatingOven.class,80,27,71,16,SolidFuelHeaterJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUISolidifier.class,42,17,42,18,SolidificationJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineSteamTurbine.class, 99, 18, 14, 14, SteamFacilityJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineFractionTower.class, 72, 83, 32, 14, OilProcessingJeiCategory.FRACTIONATION);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineCrackingTower.class,60,24,24,52,CrackingTowerJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineCatalyticReformer.class,54,16,48,50,CatalyticReformerJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineCoker.class,60,45,54,16,CokerJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineVacuumDistill.class,62,18,14,52,VacuumDistillJeiCategory.TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineHydrotreater.class,74,18,44,52,HydrotreaterJeiCategory.TYPE);
        for (int lane = 0; lane < 4; lane++)
            registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIMachineChemicalFactory.class,
                    113, 19 + lane * 22, 22, 18, ChemicalPlantJeiCategory.RECIPE_TYPE);
        // Cyclotron click area around the main accelerator progress
        registration.addRecipeClickArea(GUIMachineCyclotron.class, 48, 27, 79, 34, CyclotronJeiCategory.RECIPE_TYPE);
        // Crucible casting — matches the legacy NEI transfer rect: new Rectangle(65, 23, 36, 18)
        registration.addRecipeClickArea(GUIMachineCrucible.class, 65, 23, 36, 18, CrucibleCastingJeiCategory.RECIPE_TYPE);
        // Crucible alloying — same click zone on the crucible GUI
        registration.addRecipeClickArea(GUIMachineCrucible.class, 65, 23, 36, 18, CrucibleAlloyingJeiCategory.RECIPE_TYPE);
        // Crucible smelting — same click zone on the crucible GUI
        registration.addRecipeClickArea(GUIMachineCrucible.class, 65, 23, 36, 18, CrucibleSmeltingJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(GUIMachineArcWelder.class, 72, 37, 33, 14, ArcWelderJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(GUIMachineSolderingStation.class, 72, 28, 33, 14, SolderingStationJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(GUIMachineCrystallizer.class, 80, 39, 33, 14, CrystallizerJeiCategory.RECIPE_TYPE);
        // Press — matches legacy NEI transfer rect: new Rectangle(74 + 6 + 18, 23, 24, 18)
        registration.addRecipeClickArea(GUIMachinePress.class, 98, 23, 24, 18, PressJeiCategory.RECIPE_TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUIBoxcars.class, 90, 30, 28, 25, BoxcarsJeiCategory.TYPE);
        registration.addRecipeClickArea(com.hbm_m.inventory.gui.GUITungstenCrate.class, 130, 6, 38, 8, TungstenBeamJeiCategory.TYPE);
        // Shredder: progress arrow area
        registration.addRecipeClickArea(GUIMachineShredder.class, 63, 89, 34, 18, ShredderJeiCategory.RECIPE_TYPE);
        // Blast Furnace: progress arrow area
        registration.addRecipeClickArea(GUIBlastFurnace.class, 101, 35, 24, 17, BlastFurnaceJeiCategory.RECIPE_TYPE);
    }

    @Override
    public void registerItemSubtypes(@Nonnull ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.ICF_PELLET.get(),(stack,ctx)->com.hbm_m.item.industrial.IcfPelletItem.read(stack).map(state->state.primary().id()+":"+state.secondary().id()+":"+state.muon()).orElse("invalid"));
        registration.registerSubtypeInterpreter(
            ModItems.FLUID_BARREL.get(),
            (stack, ctx) -> {
                dev.architectury.fluid.FluidStack fluid = FluidBarrelItem.getFluid(stack);
                if (fluid.isEmpty()) return "empty";
                ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(fluid.getFluid());
                return (fluidId != null ? fluidId.toString() : "unknown") + ":" + fluid.getAmount();
            }
        );

        registration.registerSubtypeInterpreter(
            ModItems.FLUID_IDENTIFIER.get(),
            (stack, ctx) -> {
                String f1 = FluidIdentifierItem.getTypeName(stack, true);
                String f2 = FluidIdentifierItem.getTypeName(stack, false);
                return f1 + ";" + f2;
            }
        );

        registration.registerSubtypeInterpreter(
            ModItems.ASSEMBLY_TEMPLATE.get(),
            (stack, ctx) -> {
                ItemStack output = ItemAssemblyTemplate.getRecipeOutput(stack);
                if (output.isEmpty()) return "empty";
                ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(output.getItem());
                return (itemId != null ? itemId.toString() : "unknown") +
                    (PlatformHooks.hasItemTag(output) ? PlatformHooks.getItemTag(output).toString() : "");
            }
        );

        // Rad Absorber subtypes by tier
        registration.registerSubtypeInterpreter(
            ModBlocks.RAD_ABSORBER.get().asItem(),
            (stack, ctx) -> {
                BlockAbsorber.EnumAbsorberTier tier = BlockAbsorberItem.readTier(stack);
                return tier != null ? tier.getSerializedName() : "base";
            }
        );

        // Регистрация для труб
        registerDuctSubtype(registration, ModItems.FLUID_DUCT);
        registerDuctSubtype(registration, ModItems.FLUID_DUCT_COLORED);
        registerDuctSubtype(registration, ModItems.FLUID_DUCT_SILVER);
    }

    private void registerDuctSubtype(ISubtypeRegistration registration, RegistrySupplier<Item> ductSupplier) {
        registration.registerSubtypeInterpreter(
            ductSupplier.get(),
            (stack, ctx) -> {
                dev.architectury.fluid.FluidStack fluid = FluidDuctItem.getFluidType(stack);
                if (fluid.isEmpty()) return "empty";
                ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(fluid.getFluid());
                return fluidId != null ? fluidId.toString() : "unknown";
            }
        );
    }

    private static void synchronizeRuntimeRecipes() {
        IJeiRuntime runtime = jeiRuntime;
        Minecraft minecraft = Minecraft.getInstance();
        if (runtime == null || minecraft.level == null) return;

        RecipeManager recipeManager = minecraft.level.getRecipeManager();
        var liveCoker=com.hbm_m.recipe.CokerRecipes.all();
        if(!liveCoker.equals(synchronizedCoker)){runtime.getRecipeManager().hideRecipes(CokerJeiCategory.RECIPE_TYPE,synchronizedCoker);synchronizedCoker=liveCoker;runtime.getRecipeManager().addRecipes(CokerJeiCategory.RECIPE_TYPE,synchronizedCoker);}
        var firebox=com.hbm_m.recipe.SolidFuelHeaterProfiles.current(false);var oven=com.hbm_m.recipe.SolidFuelHeaterProfiles.current(true);
        if(recipeManager!=synchronizedRecipeManager||!firebox.equals(synchronizedSolidFirebox)||!oven.equals(synchronizedSolidOven)){
            var previous=synchronizedSolidHeater;var replacement=SolidFuelHeaterJeiCategory.recipes(firebox,oven);
            runtime.getRecipeManager().hideRecipes(SolidFuelHeaterJeiCategory.RECIPE_TYPE,previous);
            runtime.getRecipeManager().addRecipes(SolidFuelHeaterJeiCategory.RECIPE_TYPE,replacement);
            synchronizedSolidHeater=replacement;synchronizedSolidFirebox=firebox;synchronizedSolidOven=oven;solidHeaterCatalogRevision++;
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_JEI_PROFILE_REFRESH revision={} quotes={} sameRecipeManager={} fireboxCap={} ovenCap={}",solidHeaterCatalogRevision,replacement.size(),recipeManager==synchronizedRecipeManager,firebox.heatCap(),oven.heatCap());
        }
        if (recipeManager == synchronizedRecipeManager) return;

        var jeiRecipes = runtime.getRecipeManager();
        jeiRecipes.hideRecipes(RotaryFurnaceJeiCategory.RECIPE_TYPE,synchronizedRotary);
        jeiRecipes.hideRecipes(CrucibleCastingJeiCategory.RECIPE_TYPE,synchronizedCasting);
        jeiRecipes.hideRecipes(CrucibleSmeltingJeiCategory.RECIPE_TYPE,synchronizedSmelting);
        jeiRecipes.hideRecipes(CombinationOvenJeiCategory.RECIPE_TYPE,synchronizedOven);
        jeiRecipes.hideRecipes(FusionBreederJeiCategory.RECIPE_TYPE,synchronizedFusionBreeder);
        jeiRecipes.hideRecipes(PlasmaForgeJeiCategory.RECIPE_TYPE,synchronizedPlasmaForge);
        jeiRecipes.hideRecipes(IcfPressJeiCategory.RECIPE_TYPE,synchronizedIcf);
        jeiRecipes.hideRecipes(IcfJeiCategory.RECIPE_TYPE,synchronizedIcf);
        jeiRecipes.hideRecipes(MixerJeiCategory.RECIPE_TYPE,synchronizedMixer);
        jeiRecipes.hideRecipes(PyroOvenJeiCategory.RECIPE_TYPE,synchronizedPyro);
        synchronizedMixer=MixerJeiCategory.recipes();synchronizedPyro=PyroOvenJeiCategory.recipes();
        jeiRecipes.addRecipes(MixerJeiCategory.RECIPE_TYPE,synchronizedMixer);
        jeiRecipes.addRecipes(PyroOvenJeiCategory.RECIPE_TYPE,synchronizedPyro);
        synchronizedIcf=IcfPressJeiCategory.recipes();
        jeiRecipes.addRecipes(IcfPressJeiCategory.RECIPE_TYPE,synchronizedIcf);
        jeiRecipes.addRecipes(IcfJeiCategory.RECIPE_TYPE,synchronizedIcf);
        synchronizedPlasmaForge=PlasmaForgeJeiCategory.recipes();
        jeiRecipes.addRecipes(PlasmaForgeJeiCategory.RECIPE_TYPE,synchronizedPlasmaForge);
        jeiRecipes.hideRecipes(SolderingStationJeiCategory.RECIPE_TYPE,synchronizedSoldering);
        synchronizedSoldering=SolderingStationJeiRecipe.fromRecipes();
        jeiRecipes.addRecipes(SolderingStationJeiCategory.RECIPE_TYPE,synchronizedSoldering);
        synchronizedFusionBreeder=FusionBreederJeiCategory.recipes();
        jeiRecipes.addRecipes(FusionBreederJeiCategory.RECIPE_TYPE,synchronizedFusionBreeder);
        synchronizedOven=CombinationOvenJeiCategory.recipes();
        jeiRecipes.addRecipes(CombinationOvenJeiCategory.RECIPE_TYPE,synchronizedOven);
        synchronizedRotary=RotaryFurnaceJeiCategory.recipes();
        synchronizedCasting=getCrucibleCastingRecipes();
        synchronizedSmelting=getCrucibleSmeltingRecipes();
        jeiRecipes.addRecipes(RotaryFurnaceJeiCategory.RECIPE_TYPE,synchronizedRotary);
        jeiRecipes.addRecipes(CrucibleCastingJeiCategory.RECIPE_TYPE,synchronizedCasting);
        jeiRecipes.addRecipes(CrucibleSmeltingJeiCategory.RECIPE_TYPE,synchronizedSmelting);
        RuntimeRecipeSnapshot oldRecipes = synchronizedRecipes;
        if (synchronizedRecipeManager != null || oldRecipes.hasAny()) {
            jeiRecipes.hideRecipes(AnvilJeiCategory.RECIPE_TYPE, oldRecipes.anvil());
            jeiRecipes.hideRecipes(AssemblerJeiCategory.RECIPE_TYPE, oldRecipes.assembler());
            jeiRecipes.hideRecipes(ChemicalPlantJeiCategory.RECIPE_TYPE, oldRecipes.chemicalPlant());
            jeiRecipes.hideRecipes(PurexJeiCategory.RECIPE_TYPE, oldRecipes.purex());
            jeiRecipes.hideRecipes(SilexJeiCategory.RECIPE_TYPE, oldRecipes.silex());
            jeiRecipes.hideRecipes(StorageDrumDecayJeiCategory.RECIPE_TYPE, oldRecipes.storageDrum());
            jeiRecipes.hideRecipes(SteamFacilityJeiCategory.RECIPE_TYPE, oldRecipes.steamFacility());
            jeiRecipes.hideRecipes(RBMKFuelCycleJeiCategory.RECIPE_TYPE, oldRecipes.fuelCycle());
            jeiRecipes.hideRecipes(OilProcessingJeiCategory.FRACTIONATION, oldRecipes.fractionation());
            jeiRecipes.hideRecipes(OilProcessingJeiCategory.REFINERY, oldRecipes.refinery());
            jeiRecipes.hideRecipes(PressJeiCategory.RECIPE_TYPE, oldRecipes.press());
            jeiRecipes.hideRecipes(BoxcarsJeiCategory.TYPE, oldRecipes.boxcars());
            jeiRecipes.hideRecipes(TemplateFolderJeiCategory.RECIPE_TYPE, oldRecipes.templateFolder());
            jeiRecipes.hideRecipes(ShredderJeiCategory.RECIPE_TYPE, oldRecipes.shredder());
            jeiRecipes.hideRecipes(BlastFurnaceJeiCategory.RECIPE_TYPE, oldRecipes.blastFurnace());
            jeiRecipes.hideRecipes(CentrifugeJeiCategory.RECIPE_TYPE, oldRecipes.centrifuge());
            jeiRecipes.hideRecipes(CrystallizerJeiCategory.RECIPE_TYPE, oldRecipes.crystallizer());
            jeiRecipes.hideRecipes(RBMKIrradiationJeiCategory.RECIPE_TYPE, oldRecipes.irradiation());
        }

        RuntimeRecipeSnapshot current = captureRuntimeRecipes();
        synchronizeRecipeProducts(runtime, minecraft.level, current);
        jeiRecipes.addRecipes(AnvilJeiCategory.RECIPE_TYPE, current.anvil());
        jeiRecipes.addRecipes(AssemblerJeiCategory.RECIPE_TYPE, current.assembler());
        jeiRecipes.addRecipes(ChemicalPlantJeiCategory.RECIPE_TYPE, current.chemicalPlant());
        jeiRecipes.addRecipes(PurexJeiCategory.RECIPE_TYPE, current.purex());
        jeiRecipes.addRecipes(SilexJeiCategory.RECIPE_TYPE, current.silex());
        jeiRecipes.addRecipes(StorageDrumDecayJeiCategory.RECIPE_TYPE, current.storageDrum());
        jeiRecipes.addRecipes(SteamFacilityJeiCategory.RECIPE_TYPE, current.steamFacility());
        jeiRecipes.addRecipes(RBMKFuelCycleJeiCategory.RECIPE_TYPE, current.fuelCycle());
        jeiRecipes.addRecipes(OilProcessingJeiCategory.FRACTIONATION, current.fractionation());
        jeiRecipes.addRecipes(OilProcessingJeiCategory.REFINERY, current.refinery());
        jeiRecipes.addRecipes(PressJeiCategory.RECIPE_TYPE, current.press());
        jeiRecipes.addRecipes(BoxcarsJeiCategory.TYPE, current.boxcars());
        jeiRecipes.addRecipes(TemplateFolderJeiCategory.RECIPE_TYPE, current.templateFolder());
        jeiRecipes.addRecipes(ShredderJeiCategory.RECIPE_TYPE, current.shredder());
        jeiRecipes.addRecipes(BlastFurnaceJeiCategory.RECIPE_TYPE, current.blastFurnace());
        jeiRecipes.addRecipes(CentrifugeJeiCategory.RECIPE_TYPE, current.centrifuge());
        jeiRecipes.addRecipes(CrystallizerJeiCategory.RECIPE_TYPE, current.crystallizer());
        jeiRecipes.addRecipes(RBMKIrradiationJeiCategory.RECIPE_TYPE, current.irradiation());

        synchronizedRecipeManager = recipeManager;
        synchronizedRecipes = current;
        logRuntimeRecipeSnapshot(current);
    }

    /** Fill gaps in JEI's creative-tab ingredient list using the current recipe outputs. */
    private static void synchronizeRecipeProducts(IJeiRuntime runtime, Level level, RuntimeRecipeSnapshot recipes) {
        var ingredients = runtime.getIngredientManager();
        var helper = ingredients.getIngredientHelper(VanillaTypes.ITEM_STACK);
        var products = new LinkedHashMap<String, ItemStack>();
        Consumer<ItemStack> collect = stack -> {
            if (!stack.isEmpty() && stack.getItem().isEnabled(level.enabledFeatures())
                    && RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
                var product = stack.copyWithCount(1);
                products.putIfAbsent(helper.getUniqueId(product, UidContext.Ingredient), product);
            }
        };
        for (var recipe : level.getRecipeManager().getRecipes()) {
            // The Chemical Plant and PUREX can return a display icon from getResultItem.
            if (recipe instanceof ChemicalPlantRecipe || recipe instanceof PurexRecipe || recipe.isIncomplete()) continue;
            collect.accept(recipe.getResultItem(level.registryAccess()));
        }
        collectMachineProducts(recipes, collect);

        var removed = new ArrayList<ItemStack>();
        extraRecipeProducts.entrySet().removeIf(entry -> {
            if (products.containsKey(entry.getKey())) return false;
            removed.add(entry.getValue());
            return true;
        });
        if (!removed.isEmpty()) ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, removed);

        var known = new HashSet<String>();
        // Includes deliberately hidden entries, so adding missing products preserves player hide settings.
        for (var stack : ingredients.getAllItemStacks()) known.add(helper.getUniqueId(stack, UidContext.Ingredient));
        var added = new ArrayList<ItemStack>();
        products.forEach((uid, stack) -> {
            if (known.add(uid)) {
                extraRecipeProducts.put(uid, stack);
                added.add(stack);
            }
        });
        if (!added.isEmpty()) ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, added);
    }

    /** Read extra output slots and code-defined machine recipes from the sources JEI displays. */
    private static void collectMachineProducts(RuntimeRecipeSnapshot recipes, Consumer<ItemStack> collect) {
        for (var recipe : recipes.anvil()) {
            for (var output : recipe.getOutputs()) {
                if (output.chance() > 0) collect.accept(output.stack());
            }
        }
        for (var recipe : recipes.chemicalPlant()) recipe.getItemOutputs().forEach(collect);
        for (var recipe : recipes.purex()) recipe.getItemOutputs().forEach(collect);
        for (var recipe : recipes.silex()) recipe.getOutputs().forEach(output -> collect.accept(output.stack()));
        for (var recipe : recipes.centrifuge()) {
            for (var output : recipe.outputs()) collect.accept(output);
        }
        for (var recipe : recipes.crystallizer()) collect.accept(recipe.getOutput());
        for (var recipe : synchronizedCasting) collect.accept(recipe.getOutput());
        for (var recipe : synchronizedFusionBreeder) collect.accept(recipe.itemOutput());
        for (var recipe : synchronizedIcf) collect.accept(recipe.output());
        if (!synchronizedIcf.isEmpty()) collect.accept(new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
        for (var recipe : synchronizedPyro) collect.accept(recipe.output());
        for (var recipe : SolidificationRecipes.all()) collect.accept(recipe.output());
        for (var recipe : ArcWelderJeiRecipe.fromRecipes()) collect.accept(recipe.getOutput());
        for (var collision : ParticleAcceleratorProcess.collisions()) {
            if (collision.available()) collision.result().orElseThrow().forEach(collect);
        }
        collect.accept(new ItemStack(ModItems.BILLET_YHARONITE.get()));
        collect.accept(new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
    }

    private static void logRuntimeRecipeSnapshot(RuntimeRecipeSnapshot recipes) {
        MainRegistry.LOGGER.info(
                "HBM_JEI_RUNTIME_SYNC anvil={} assembler={} chemical={} press={} shredder={} blast={} centrifuge={} acidizer={}",
                recipes.anvil().size(), recipes.assembler().size(), recipes.chemicalPlant().size(),
                recipes.press().size(), recipes.shredder().size(), recipes.blastFurnace().size(),
                recipes.centrifuge().size(), recipes.crystallizer().size());
    }

    private static RuntimeRecipeSnapshot captureRuntimeRecipes() {
        var assembler = List.copyOf(getAssemblerRecipes());
        return new RuntimeRecipeSnapshot(
                List.copyOf(getAnvilRecipes()),
                assembler,
                List.copyOf(getChemicalPlantRecipes()),
                List.copyOf(getPressRecipes()),
                TemplateFolderJeiRecipe.collect(assembler),
                List.copyOf(getShredderRecipes()),
                List.copyOf(getBlastFurnaceRecipes()),
                List.copyOf(getCentrifugeRecipes()),
                Minecraft.getInstance().level == null ? List.of() : CrystallizerJeiRecipe.fromAll(),
                Minecraft.getInstance().level == null ? List.of() : Minecraft.getInstance().level.getRecipeManager()
                        .getAllRecipesFor(com.hbm_m.recipe.RBMKIrradiationRecipe.Type.INSTANCE),
                Minecraft.getInstance().level == null ? List.of() : Minecraft.getInstance().level.getRecipeManager()
                        .getAllRecipesFor(com.hbm_m.recipe.PurexRecipe.Type.INSTANCE),
                Minecraft.getInstance().level == null ? List.of() : OilProcessingJeiRecipe.fractionation(),
                Minecraft.getInstance().level == null ? List.of() : OilProcessingJeiRecipe.refinery(),
                Minecraft.getInstance().level == null ? List.of() : Minecraft.getInstance().level.getRecipeManager()
                        .getAllRecipesFor(com.hbm_m.recipe.SilexRecipe.Type.INSTANCE),
                RBMKFuelCycleJeiRecipe.fromAll(),
                Minecraft.getInstance().level == null ? List.of() : StorageDrumDecayJeiCategory.recipes(),
                Minecraft.getInstance().level == null ? List.of() : SteamFacilityJeiCategory.recipes(),
                Minecraft.getInstance().level == null ? List.of() : Minecraft.getInstance().level.getRecipeManager()
                        .getAllRecipesFor(com.hbm_m.recipe.ModRecipes.BOXCARS_TYPE.get()));
    }

    private record RuntimeRecipeSnapshot(
            List<AnvilRecipe> anvil,
            List<AssemblerRecipe> assembler,
            List<ChemicalPlantRecipe> chemicalPlant,
            List<PressRecipe> press,
            List<TemplateFolderJeiRecipe> templateFolder,
            List<ShredderRecipe> shredder,
            List<BlastFurnaceRecipe> blastFurnace,
            List<CentrifugeJeiCategory.Recipe> centrifuge,
            List<CrystallizerJeiRecipe> crystallizer,
            List<com.hbm_m.recipe.RBMKIrradiationRecipe> irradiation,
            List<com.hbm_m.recipe.PurexRecipe> purex,
            List<OilProcessingJeiRecipe> fractionation,
            List<OilProcessingJeiRecipe> refinery,
            List<com.hbm_m.recipe.SilexRecipe> silex,
            List<RBMKFuelCycleJeiRecipe> fuelCycle,
            List<com.hbm_m.recipe.StorageDrumDecay.Definition> storageDrum,
            List<SteamFacilityJeiCategory.Process> steamFacility,
            List<com.hbm_m.recipe.BoxcarsRecipe> boxcars) {
        private static RuntimeRecipeSnapshot empty() {
            return new RuntimeRecipeSnapshot(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        }

        private boolean hasAny() {
            return !anvil.isEmpty() || !assembler.isEmpty() || !chemicalPlant.isEmpty()
                    || !press.isEmpty() || !templateFolder.isEmpty() || !shredder.isEmpty() || !blastFurnace.isEmpty()
                    || !purex.isEmpty() || !silex.isEmpty() || !storageDrum.isEmpty() || !steamFacility.isEmpty() || !boxcars.isEmpty();
        }
    }

    private static List<AnvilRecipe> getAnvilRecipes() {
        return AnvilRecipeManager.getClientRecipes();
    }

    private static List<AssemblerRecipe> getAssemblerRecipes() {
        if (net.minecraft.client.Minecraft.getInstance().level == null) {
            return List.of();
        }

        return net.minecraft.client.Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(AssemblerRecipe.Type.INSTANCE);
    }

    private static List<PressRecipe> getPressRecipes() {
        if (net.minecraft.client.Minecraft.getInstance().level == null) {
            return List.of();
        }

        return net.minecraft.client.Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(PressRecipe.Type.INSTANCE);
    }

    private static List<CentrifugeJeiCategory.Recipe> getCentrifugeRecipes() {
        List<CentrifugeJeiCategory.Recipe> recipes = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        if (level == null) return recipes;
        var active = level.getRecipeManager().getAllRecipesFor(com.hbm_m.recipe.CentrifugeRecipe.Type.INSTANCE);
        for (var recipe : active) {
            List<ItemStack> inputs = java.util.Arrays.stream(recipe.getInput().getItems())
                    .filter(stack -> !stack.is(net.minecraft.world.item.Items.BARRIER))
                    .filter(recipe.getInput()::test).toList();
            if (!inputs.isEmpty()) recipes.add(new CentrifugeJeiCategory.Recipe(displayInput(inputs), recipe.getOutputs()));
        }

        Map<RecipeInput, ItemStack[]> allRecipes = CentrifugeRecipes.getAllRecipes();

        for (Map.Entry<RecipeInput, ItemStack[]> entry : allRecipes.entrySet()) {
            RecipeInput input = entry.getKey();
            List<ItemStack> inputs = input.getDisplayStacks().stream()
                    .filter(stack -> !stack.isEmpty() && !stack.is(net.minecraft.world.item.Items.BARRIER) && input.matches(stack))
                    .filter(stack -> active.stream().noneMatch(recipe -> recipe.getInput().test(stack))).toList();
            if (!inputs.isEmpty()) {
                recipes.add(new CentrifugeJeiCategory.Recipe(displayInput(inputs), entry.getValue()));
            }
        }

        return recipes;
    }

    private static RecipeInput displayInput(List<ItemStack> inputs) {
        return new RecipeInput() {
            @Override public boolean matches(ItemStack stack) {
                return inputs.stream().anyMatch(input -> input.is(stack.getItem()));
            }
            @Override public List<ItemStack> getDisplayStacks() { return inputs; }
        };
    }

    private static int acidizerSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean acidizerScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();

    public static boolean verifyFluidAppearanceClientSmoke() {
        return FluidAppearanceClientSmoke.verify(Minecraft.getInstance(), jeiRuntime);
    }

    public static boolean verifyTemplateFolderClientSmoke() {
        var client = Minecraft.getInstance();
        if (client.level == null || synchronizedRecipeManager != client.level.getRecipeManager()) return false;
        return TemplateFolderJeiClientSmoke.verify(client, jeiRuntime);
    }

    /** Exercised only by the headed client smoke harness with JEI installed. */
    public static boolean verifyAcidizerClientSmoke() {
        if (acidizerSmokeTicks >= 14 && acidizerScreenshotSaved.get()) return true;
        Minecraft client = Minecraft.getInstance();
        if (jeiRuntime == null || synchronizedRecipes.crystallizer().isEmpty()) return false;
        if (acidizerSmokeTicks == 0) {
            var recipes = jeiRuntime.getRecipeManager().createRecipeLookup(CrystallizerJeiCategory.RECIPE_TYPE)
                    .get().filter(recipe -> recipe.getOutput().is(ModItems.CRYSTAL_PLUTONIUM.get())).toList();
            if (recipes.isEmpty() || recipes.stream().noneMatch(recipe -> recipe.getInputs().stream().anyMatch(stack ->
                    stack.is(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.PLUTONIUM).get()) && stack.getCount() == 4))) {
                throw new AssertionError("JEI did not register the four-ingot plutonium Acidizer recipe");
            }
            for (var recipe : synchronizedRecipes.crystallizer()) {
                if (recipe.getInputs().isEmpty() || recipe.getInputs().stream().anyMatch(stack -> stack.is(net.minecraft.world.item.Items.BARRIER))) {
                    throw new AssertionError("JEI Acidizer recipe still contains an empty-tag barrier");
                }
            }
            if (synchronizedRecipes.centrifuge().stream().noneMatch(recipe -> java.util.Arrays.stream(recipe.outputs())
                    .anyMatch(stack -> stack.is(ModItems.NUGGET_U235.get())))) {
                throw new AssertionError("JEI is missing the runtime uranium-isotope recipe");
            }
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(CrystallizerJeiCategory.RECIPE_TYPE),
                    recipes, List.of());
        }
        acidizerSmokeTicks++;
        if (acidizerSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open the Acidizer recipe screen");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-client-smoke-acidizer-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_ACIDIZER_JEI_SMOKE_PASS {}", message.getString());
                acidizerScreenshotSaved.set(true);
            });
        }
        if (!acidizerScreenshotSaved.get()) return false;
        if (acidizerSmokeTicks == 13 || client.screen != null) client.setScreen(null);
        return true;
    }

    public static void verifyRbmkJeiRecipes() {
        var recipes = jeiRuntime.getRecipeManager().createRecipeLookup(RBMKIrradiationJeiCategory.RECIPE_TYPE).get().toList();
        if (recipes.size() < 4 || recipes.stream().noneMatch(r -> r.fluid().getAmount() == 1000))
            throw new AssertionError("JEI is missing the RBMK irradiation/tritium recipes");
    }

    private static int chemicalSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean chemicalScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();

    /** Actual JEI rendering, not just recipe-registration assertions, in the disposable client. */
    public static boolean verifyChemicalClientSmoke() {
        if (chemicalSmokeTicks >= 14 && chemicalScreenshotSaved.get()) return true;
        Minecraft client = Minecraft.getInstance();
        if (jeiRuntime == null || synchronizedRecipes.chemicalPlant().isEmpty()) return false;
        if (chemicalSmokeTicks == 0) {
            var recipes = jeiRuntime.getRecipeManager().createRecipeLookup(ChemicalPlantJeiCategory.RECIPE_TYPE)
                    .get().filter(recipe -> recipe.getId().getPath().equals("chemplant/bomb_crude_oil_fractionation")).toList();
            if (recipes.size() != 1 || recipes.get(0).getFluidInputs().size() != 1
                    || recipes.get(0).getFluidOutputs().size() != 3) {
                throw new AssertionError("JEI lost the usable crude-oil fractionation recipe");
            }
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(ChemicalPlantJeiCategory.RECIPE_TYPE),
                    recipes, List.of());
        }
        chemicalSmokeTicks++;
        if (chemicalSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open the chemical plant recipe screen");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-chemical-plant-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_CHEMICAL_JEI_SMOKE_PASS {}", message.getString());
                chemicalScreenshotSaved.set(true);
            });
        }
        if (!chemicalScreenshotSaved.get()) return false;
        if (chemicalSmokeTicks == 13 || client.screen != null) client.setScreen(null);
        return true;
    }

    private static int purexSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean purexScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();

    /** Exercises the actual six-output-capable category after client recipe synchronization. */
    public static boolean verifyPurexClientSmoke() {
        if (purexSmokeTicks >= 14 && purexScreenshotSaved.get()) return true;
        Minecraft client = Minecraft.getInstance();
        if (jeiRuntime == null || synchronizedRecipes.purex().isEmpty()) return false;
        if (purexSmokeTicks == 0) {
            var all = jeiRuntime.getRecipeManager().createRecipeLookup(PurexJeiCategory.RECIPE_TYPE).get().toList();
            long pwr = all.stream().filter(recipe -> recipe.getId().getPath().startsWith("purex/pwr_")).count();
            long plates = all.stream().filter(recipe -> recipe.getId().getPath().startsWith("purex/plate_")).count();
            var recipes = all.stream().filter(recipe -> recipe.getId().getPath().equals("purex/pwr_heu235")).toList();
            if (pwr != 15 || plates != 7 || recipes.size() != 1 || recipes.get(0).getFluidInputs().size() != 2
                    || recipes.get(0).getItemOutputs().size() != 4)
                throw new AssertionError("JEI lost actual PUREX isotope recovery recipes: pwr=" + pwr + ", plates=" + plates);
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(PurexJeiCategory.RECIPE_TYPE), recipes, List.of());
        }
        if (++purexSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open PUREX processing recipes");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-purex-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_PUREX_JEI_SMOKE_PASS {}", message.getString()); purexScreenshotSaved.set(true);
            });
        }
        if (!purexScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static int fractionSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean fractionScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifyFractionTowerClientSmoke() {
        if (fractionSmokeTicks >= 14 && fractionScreenshotSaved.get()) return true;
        var client = Minecraft.getInstance();
        if (jeiRuntime == null || synchronizedRecipes.fractionation().isEmpty()) return false;
        if (fractionSmokeTicks == 0) {
            var all = jeiRuntime.getRecipeManager().createRecipeLookup(OilProcessingJeiCategory.FRACTIONATION).get().toList();
            var recipe = all.stream().filter(r -> r.input().getFluid() == com.hbm_m.inventory.fluid.ModFluids.LIGHTOIL.getSource()).toList();
            var refineries = jeiRuntime.getRecipeManager().createRecipeLookup(OilProcessingJeiCategory.REFINERY).get().toList();
            if (all.size() != 19 || recipe.size() != 1 || recipe.get(0).power() != 0 || recipe.get(0).duration() != 10
                    || recipe.get(0).input().getAmount() != 100 || recipe.get(0).outputs().get(0).getAmount() != 40
                    || recipe.get(0).outputs().get(1).getAmount() != 60
                    || refineries.stream().noneMatch(r -> r.input().getFluid() == com.hbm_m.inventory.fluid.ModFluids.CRUDE_OIL.getSource()
                        && r.outputs().size() == 4 && r.solid().is(com.hbm_m.item.ModItems.SULFUR.get())))
                throw new AssertionError("JEI lost actual passive fractionation or complete refinery coproducts");
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(OilProcessingJeiCategory.FRACTIONATION), recipe, List.of());
        }
        if (++fractionSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open fractionation recipes");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-fraction-tower-jei.png", client.getMainRenderTarget(), m -> {
                MainRegistry.LOGGER.info("HBM_FRACTION_TOWER_JEI_SMOKE_PASS {}", m.getString()); fractionScreenshotSaved.set(true);
            });
        }
        if (!fractionScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static int silexSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean silexScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();
    private static final java.util.concurrent.atomic.AtomicBoolean fuelCycleScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();

    /** Verifies actual synchronized weighted recipes; no fake simultaneous isotope outputs. */
    public static boolean verifySilexClientSmoke() {
        if (silexSmokeTicks >= 26 && silexScreenshotSaved.get() && fuelCycleScreenshotSaved.get()) return true;
        Minecraft client = Minecraft.getInstance();
        if (jeiRuntime == null || synchronizedRecipes.silex().isEmpty()) return false;
        if (silexSmokeTicks == 0) {
            var all = jeiRuntime.getRecipeManager().createRecipeLookup(SilexJeiCategory.RECIPE_TYPE).get().toList();
            var uranium = com.hbm_m.item.ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.URANIUM).get();
            var u235 = com.hbm_m.item.ModItems.NUGGET_U235.get();
            var pu241 = com.hbm_m.item.ModItems.NUGGET_PU241.get();
            if (all.size() != synchronizedRecipes.silex().size() || all.stream().map(r -> r.getId()).distinct().count() != all.size()
                    || all.stream().noneMatch(r -> r.getFluidInput() == null && r.getItemInput().test(new ItemStack(uranium))
                        && r.getDissolvedAmount() == 900 && r.getConsumedAmount() == 100 && r.getTotalWeight() == 12
                        && r.getOutputs().stream().anyMatch(o -> o.stack().is(u235) && o.weight() == 1)))
                throw new AssertionError("JEI lost synchronized original SILEX uranium separation or duplicated recipe identities");
            var six = all.stream().filter(r -> r.getOutputs().size() == 6
                    && r.getOutputs().stream().anyMatch(o -> o.stack().is(pu241) && o.weight() == 25)).limit(1).toList();
            if (six.isEmpty()) throw new AssertionError("JEI lost six-outcome typed plutonium waste recovery");
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(SilexJeiCategory.RECIPE_TYPE), six, List.of());
        }
        if (++silexSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open weighted SILEX recipes");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-silex-jei.png", client.getMainRenderTarget(), m -> {
                MainRegistry.LOGGER.info("HBM_SILEX_JEI_SMOKE_PASS {}", m.getString()); silexScreenshotSaved.set(true);
            });
        }
        if (silexSmokeTicks == 14) {
            var cycles = jeiRuntime.getRecipeManager().createRecipeLookup(RBMKFuelCycleJeiCategory.RECIPE_TYPE).get().toList();
            var recovery = cycles.stream().filter(r -> r.source().mode == com.hbm_m.recipe.RBMKFuelCycleRecipe.Mode.DISASSEMBLE).toList();
            var sources = client.level.getRecipeManager().getRecipes().stream().filter(r -> r instanceof com.hbm_m.recipe.RBMKFuelCycleRecipe)
                    .map(r -> (com.hbm_m.recipe.RBMKFuelCycleRecipe) r).toList();
            long recoverySources = sources.stream().filter(r -> r.mode == com.hbm_m.recipe.RBMKFuelCycleRecipe.Mode.DISASSEMBLE).count();
            long expectedRecovery = recoverySources * 5 * 2; // Original five burnup states, with/without xenon.
            long expectedAll = sources.size() - recoverySources + expectedRecovery;
            var sourceIds = sources.stream().map(com.hbm_m.recipe.RBMKFuelCycleRecipe::getId).collect(java.util.stream.Collectors.toSet());
            var displayedIds = cycles.stream().map(r -> r.source().getId()).collect(java.util.stream.Collectors.toSet());
            var recoveryCounts = recovery.stream().collect(java.util.stream.Collectors.groupingBy(r -> r.source().getId(), java.util.stream.Collectors.counting()));
            if (cycles.size() != expectedAll || recovery.size() != expectedRecovery || !sourceIds.equals(displayedIds)
                    || recoveryCounts.size() != recoverySources || recoveryCounts.values().stream().anyMatch(count -> count != 10L)
                    || recovery.stream().anyMatch(r -> r.output().getCount() != 8
                    || !r.remainder().is(ModItems.RBMK_FUEL_EMPTY.get()) || !com.hbm_m.item.rbmk.RBMKFuelCycle.proven(r.example(), r.source().fuel)))
                throw new AssertionError("JEI lost exact provenance/burnup/Xe recovery or its casing remainder");
            var display = recovery.stream().filter(r -> r.source().fuel == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.HEP239
                    && r.output().getItem() instanceof com.hbm_m.item.rbmk.RBMKFuelCycle.SpentPellet pellet && pellet.stage == 4 && pellet.xenon).toList();
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(RBMKFuelCycleJeiCategory.RECIPE_TYPE), display, List.of());
        }
        if (silexSmokeTicks == 24) {
            if (client.screen == null) throw new AssertionError("JEI failed to open stateful RBMK fuel recovery");
            var cycles = jeiRuntime.getRecipeManager().createRecipeLookup(RBMKFuelCycleJeiCategory.RECIPE_TYPE).get().toList();
            long variants = cycles.stream().filter(r -> r.source().mode == com.hbm_m.recipe.RBMKFuelCycleRecipe.Mode.DISASSEMBLE).count();
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-rbmk-fuel-cycle-jei.png", client.getMainRenderTarget(), m -> {
                MainRegistry.LOGGER.info("HBM_RBMK_FUEL_CYCLE_JEI_SMOKE_PASS variants={} all={} casing=true provenance=true {}", variants, cycles.size(), m.getString()); fuelCycleScreenshotSaved.set(true);
            });
        }
        if (silexSmokeTicks < 26 || !silexScreenshotSaved.get() || !fuelCycleScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static int storageDrumSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean storageDrumScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();
    /** Real JEI aging display sourced from the same typed-decay table as the drum. */
    public static boolean verifyStorageDrumClientSmoke() {
        if (storageDrumSmokeTicks >= 14 && storageDrumScreenshotSaved.get()) return true;
        if (jeiRuntime == null || synchronizedRecipes.storageDrum().isEmpty()) return false;
        Minecraft client = Minecraft.getInstance();
        if (storageDrumSmokeTicks == 0) {
            var all = jeiRuntime.getRecipeManager().createRecipeLookup(StorageDrumDecayJeiCategory.RECIPE_TYPE).get().toList();
            var source = com.hbm_m.item.industrial.TypedNuclearWaste.stack(com.hbm_m.item.industrial.TypedNuclearWaste.Family.SHORT,
                    com.hbm_m.item.industrial.TypedNuclearWaste.Isotope.NP237, false, false, 1);
            var selected = all.stream().filter(rule -> net.minecraft.world.item.ItemStack.isSameItemSameTags(rule.input(), source)).toList();
            if (all.size() != com.hbm_m.recipe.StorageDrumDecay.all().size() || selected.size() != 1 || selected.get(0).liquid() != 150 || selected.get(0).gas() != 500
                    || all.stream().map(rule -> BuiltInRegistries.ITEM.getKey(rule.input().getItem())).distinct().count() != all.size())
                throw new AssertionError("JEI lost a genuine typed/isotope aging rule or its simultaneous fluid coproducts");
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(StorageDrumDecayJeiCategory.RECIPE_TYPE), selected, List.of());
        }
        storageDrumSmokeTicks++;
        if (storageDrumSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open actual drum aging recipes");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-storage-drum-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_STORAGE_DRUM_JEI_SMOKE_PASS {}", message.getString()); storageDrumScreenshotSaved.set(true);
            });
        }
        if (storageDrumSmokeTicks < 14 || !storageDrumScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static int steamFacilitySmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean steamFacilityScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifySteamFacilityClientSmoke() {
        if (steamFacilitySmokeTicks >= 14 && steamFacilityScreenshotSaved.get()) return true;
        if (jeiRuntime == null || synchronizedRecipes.steamFacility().isEmpty()) return false;
        Minecraft client = Minecraft.getInstance();
        if (steamFacilitySmokeTicks == 0) {
            var all = jeiRuntime.getRecipeManager().createRecipeLookup(SteamFacilityJeiCategory.RECIPE_TYPE).get().toList();
            var expected = SteamFacilityJeiCategory.recipes();
            if (all.size() != expected.size() || !new java.util.HashSet<>(all).equals(new java.util.HashSet<>(expected)))
                throw new AssertionError("JEI steam facilities lost one of the four real cooling stages, efficiencies or condenser costs");
            var powered = all.stream().filter(rule -> rule.machine() == ModBlocks.CONDENSER_POWERED.get()).toList();
            if (powered.size() != 1 || powered.get(0).inputAmount() != 1 || powered.get(0).outputAmount() != 1 || powered.get(0).output() != net.minecraft.world.level.material.Fluids.WATER)
                throw new AssertionError("JEI powered condenser lost its vanilla-water closed-loop recipe");
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(SteamFacilityJeiCategory.RECIPE_TYPE), powered, List.of());
        }
        steamFacilitySmokeTicks++;
        if (steamFacilitySmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open actual steam facility recipes");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-steam-facility-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_JEI_SMOKE_PASS stages=4 machines={} recipes={} {}", 6, SteamFacilityJeiCategory.recipes().size(), message.getString()); steamFacilityScreenshotSaved.set(true);
            });
        }
        if (steamFacilitySmokeTicks < 14 || !steamFacilityScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static int solarLargeSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean solarLargeScreenshotSaved = new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifySolarLargeClientSmoke() {
        if (solarLargeSmokeTicks >= 14 && solarLargeScreenshotSaved.get()) return true;
        if (jeiRuntime == null) return false;
        var client = Minecraft.getInstance();
        if (solarLargeSmokeTicks == 0) {
            var solar = jeiRuntime.getRecipeManager().createRecipeLookup(SolarBoilerJeiCategory.RECIPE_TYPE).get().toList();
            var large = jeiRuntime.getRecipeManager().createRecipeLookup(SteamFacilityJeiCategory.RECIPE_TYPE).get().filter(rule -> rule.machine() == ModBlocks.MACHINE_LARGE_TURBINE.get()).toList();
            if (!solar.equals(SolarBoilerJeiCategory.recipes()) || solar.size() != 1 || solar.get(0).heat() != 50 || solar.get(0).steam() != 100 || solar.get(0).mirrors() != 13 || large.size() != 4)
                throw new AssertionError("JEI lost the real solar heat requirement or one of the four large-turbine stage ratios");
            for (var rule : large) { var source = com.hbm_m.recipe.SteamTurbineProcess.resolve(rule.input(), com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity.LARGE_EFFICIENCY);
                if (source == null || rule.inputAmount() != source.inputAmount() || rule.outputAmount() != source.outputAmount() || rule.energy() != source.energyForOperations(1)) throw new AssertionError("JEI large turbine disagrees with its actual trait processor"); }
            verifySolarNotesBounds(client);
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(SolarBoilerJeiCategory.RECIPE_TYPE), solar, List.of());
            // Move the actual window cursor, allowing normal GLFW/mouse callbacks
            // to dismiss the catalyst tooltip before the evidence frame is captured.
            org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(), 4, 4);
        }
        solarLargeSmokeTicks++;
        if (solarLargeSmokeTicks == 12) {
            if (client.screen == null) throw new AssertionError("JEI failed to open the real solar boiler process");
            net.minecraft.client.Screenshot.grab(client.gameDirectory, "hbm-solar-large-jei.png", client.getMainRenderTarget(), message -> {
                MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_JEI_SMOKE_PASS solar50heat=true mirrors13=true steam100=true largeStages=4 {}", message.getString()); solarLargeScreenshotSaved.set(true);
            });
        }
        if (solarLargeSmokeTicks < 14 || !solarLargeScreenshotSaved.get()) return false;
        client.setScreen(null); return true;
    }

    private static void verifySolarNotesBounds(Minecraft client) {
        int available = JeiNeiTextures.RECIPE_WIDTH - 6;
        var keys = List.of("jei.hbm_m.solar.heat", "jei.hbm_m.solar.mirrors", "jei.hbm_m.solar.sunlight");
        for (var locale : List.of("en_us", "ru_ru")) {
            var resource = ResourceLocation.fromNamespaceAndPath("hbm_m", "lang/" + locale + ".json");
            try (var reader = client.getResourceManager().getResource(resource).orElseThrow(() -> new AssertionError("Missing canonical solar JEI locale " + locale)).openAsReader()) {
                var translations = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject(); var widths = new java.util.ArrayList<Integer>();
                var process = SolarBoilerJeiCategory.recipes().get(0);
                for (int line = 0; line < keys.size(); line++) {
                    var entry = translations.get(keys.get(line)); if (entry == null) throw new AssertionError("Missing solar JEI note " + locale + " " + keys.get(line));
                    String template = entry.getAsString(); String text = line == 0 ? String.format(java.util.Locale.ROOT, template, process.heat()) : line == 1 ? String.format(java.util.Locale.ROOT, template, process.mirrors()) : template;
                    int width = client.font.width(text), bottom = 65 + line * 12 + client.font.lineHeight; widths.add(width);
                    if (width > available || bottom > 102) throw new AssertionError("Solar JEI notes escape the usable category canvas: " + locale + " " + keys.get(line) + " width=" + width + "/" + available + " bottom=" + bottom + "/102");
                }
                MainRegistry.LOGGER.info("HBM_SOLAR_LARGE_JEI_TEXT_BOUNDS_PASS locale={} actualFontWidths={} available={} bottom={}/102", locale, widths, available, 89 + client.font.lineHeight);
            } catch (java.io.IOException error) { throw new AssertionError("Cannot inspect canonical solar JEI notes " + locale, error); }
        }
    }

    private static int watzSmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean watzScreenshotSaved=new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifyWatzClientSmoke(){
        if(watzSmokeTicks>=14&&watzScreenshotSaved.get())return true;if(jeiRuntime==null)return false;var client=Minecraft.getInstance();
        if(watzSmokeTicks==0){verifyWatzNotesBounds(client);var all=jeiRuntime.getRecipeManager().createRecipeLookup(WatzJeiCategory.RECIPE_TYPE).get().toList();if(all.size()!=12||!new java.util.HashSet<>(all).equals(new java.util.HashSet<>(WatzJeiCategory.recipes())))throw new AssertionError("JEI lost a source WATZ pellet kind");
            for(var kind:all){var fresh=com.hbm_m.item.industrial.WatzPellets.stack(kind,com.hbm_m.item.industrial.WatzPelletItem.State.FRESH,1);var spent=com.hbm_m.item.industrial.WatzPellets.stack(kind,com.hbm_m.item.industrial.WatzPelletItem.State.DEPLETED,1);if(fresh.hasTag()||spent.hasTag()||((com.hbm_m.item.industrial.WatzPelletItem)spent.getItem()).definition()!=kind)throw new AssertionError("WATZ recipe display lost pellet kind or polluted default NBT");}
            var selected=all.stream().filter(kind->kind==com.hbm_m.item.industrial.WatzFuelDefinition.HES).toList();jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(WatzJeiCategory.RECIPE_TYPE),selected,List.of());org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4,4);
        }
        if(watzSmokeTicks>0&&watzSmokeTicks<12)org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4+(watzSmokeTicks&1),4);
        watzSmokeTicks++;if(watzSmokeTicks==12){if(client.screen==null)throw new AssertionError("JEI failed to open original WATZ pellet conversion");net.minecraft.client.Screenshot.grab(client.gameDirectory,"hbm-watz-jei.png",client.getMainRenderTarget(),message->{MainRegistry.LOGGER.info("HBM_WATZ_JEI_SMOKE_PASS kinds12=true preservesKind=true noDirectFE=true wrappedNotes=true {}",message.getString());watzScreenshotSaved.set(true);});}
        if(watzSmokeTicks<14||!watzScreenshotSaved.get())return false;client.setScreen(null);return true;
    }

    private static void verifyWatzNotesBounds(Minecraft client){
        var keys=List.of("jei.hbm_m.watz.yield","jei.hbm_m.watz.passive","jei.hbm_m.watz.heat","jei.hbm_m.watz.no_fe");
        for(var locale:List.of("en_us","ru_ru")){
            var resource=ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json");int worstBottom=0;
            try(var reader=client.getResourceManager().getResource(resource).orElseThrow(()->new AssertionError("Missing WATZ canonical locale "+locale)).openAsReader()){
                var translations=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                for(var kind:WatzJeiCategory.recipes()){
                    Object[] arguments={JeiNeiRendering.formatShortNumber((long)kind.yield()),kind.passive(),kind.heatEmission()};int y=65;
                    for(int i=0;i<keys.size();i++){
                        var value=translations.get(keys.get(i));if(value==null)throw new AssertionError("Missing WATZ required JEI note "+locale+" "+keys.get(i));
                        String text=i<3?String.format(java.util.Locale.ROOT,value.getAsString(),arguments[i]):value.getAsString();
                        for(var line:client.font.split(Component.literal(text),160)){if(client.font.width(line)>160)throw new AssertionError("WATZ required JEI note exceeds usable width "+locale+" "+kind);y+=12;}
                    }
                    int bottom=y-3;worstBottom=Math.max(worstBottom,bottom);if(bottom>140)throw new AssertionError("WATZ required JEI notes escape140px category "+locale+" "+kind+" bottom="+bottom);
                }
            }catch(java.io.IOException error){throw new AssertionError("Cannot inspect WATZ canonical JEI notes "+locale,error);}
            MainRegistry.LOGGER.info("HBM_WATZ_JEI_TEXT_BOUNDS_PASS locale={} kinds=12 usableWidth=160 worstBottom={}/140 actualFont=true",locale,worstBottom);
        }
    }

    private static int rotarySmokeTicks;
    private static final java.util.concurrent.atomic.AtomicBoolean rotaryScreenshotSaved=new java.util.concurrent.atomic.AtomicBoolean(),rotaryCastingSaved=new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifyRotaryClientSmoke(){
        if(rotarySmokeTicks>=28&&rotaryScreenshotSaved.get()&&rotaryCastingSaved.get())return true;if(jeiRuntime==null)return false;var client=Minecraft.getInstance();
        if(rotarySmokeTicks==0){for(var title:List.of(jeiRuntime.getRecipeManager().getRecipeCategory(RotaryFurnaceJeiCategory.RECIPE_TYPE).getTitle(),jeiRuntime.getRecipeManager().getRecipeCategory(CrucibleCastingJeiCategory.RECIPE_TYPE).getTitle()))if(title.getString().startsWith("jei.")||title.getString().startsWith("container."))throw new AssertionError("Rotary/foundry JEI title is not translated: "+title.getString());var rows=jeiRuntime.getRecipeManager().createRecipeLookup(RotaryFurnaceJeiCategory.RECIPE_TYPE).get().toList();if(!new java.util.HashSet<>(rows).equals(new java.util.HashSet<>(RotaryFurnaceJeiCategory.recipes())))throw new AssertionError("JEI lost a real Rotary source bill");var selected=rows.stream().filter(r->r.id().getPath().equals("rotary/saturnite")).toList();if(selected.size()!=1||selected.get(0).amountMb()!=2000||selected.get(0).fluidAmount()!=250||selected.get(0).duration()!=200||selected.get(0).steamPerTick()!=400)throw new AssertionError("JEI replaced actual molten Saturnite with a direct ingot shortcut");jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(RotaryFurnaceJeiCategory.RECIPE_TYPE),selected,List.of());org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4,4);}
        if(rotarySmokeTicks>0&&rotarySmokeTicks<26)org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4+(rotarySmokeTicks&1),4);
        rotarySmokeTicks++;
        if(rotarySmokeTicks==12)net.minecraft.client.Screenshot.grab(client.gameDirectory,"hbm-rotary-jei.png",client.getMainRenderTarget(),message->rotaryScreenshotSaved.set(true));
        if(rotarySmokeTicks==14){var rows=jeiRuntime.getRecipeManager().createRecipeLookup(CrucibleCastingJeiCategory.RECIPE_TYPE).get().filter(r->r.getMolten()!=null&&r.getMolten().material()==com.hbm_m.inventory.material.MaterialType.SATURNITE&&r.getMolten().amount()==1000&&r.getMold().is(ModItems.MOLD_INGOT.get())).toList();if(rows.size()!=1||!rows.get(0).getOutput().is(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.SATURNITE).get()))throw new AssertionError("JEI cannot follow molten Saturnite to its real reusable ingot mold");jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(CrucibleCastingJeiCategory.RECIPE_TYPE),rows,List.of());org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4,4);}
        if(rotarySmokeTicks==26)net.minecraft.client.Screenshot.grab(client.gameDirectory,"hbm-rotary-casting-jei.png",client.getMainRenderTarget(),message->{MainRegistry.LOGGER.info("HBM_ROTARY_JEI_SMOKE_PASS sourceBills=true actualMoltenOutput=true actualBasinInput=true reusableMold=true {}",message.getString());rotaryCastingSaved.set(true);});
        if(rotarySmokeTicks<28||!rotaryScreenshotSaved.get()||!rotaryCastingSaved.get())return false;client.setScreen(null);return true;
    }

    private static int slopperSmokeTicks;
    public static boolean verifyCompressorClientSmoke(){return CompressorJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyFusionClientSmoke(){return FusionJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyFusionConversionClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return FusionConversionJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyDarkFusionClientSmoke() {
        var client = Minecraft.getInstance();
        if (client.level == null || synchronizedRecipeManager != client.level.getRecipeManager() || jeiRuntime == null) return false;
        return DarkFusionJeiClientSmoke.verify(jeiRuntime);
    }
    public static boolean verifyPlasmaForgeClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return PlasmaForgeJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyIcfClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return IcfJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyAshFacilityClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return AshFacilityJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifySolidifierClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return SolidifierJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifySolidifierCompletionClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return SolidifierCompletionJeiSmoke.verify(jeiRuntime);}
    public static boolean verifyCrackingTowerClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return CrackingTowerJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyCatalyticReformerClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return CatalyticReformerJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyCokerClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return CokerJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifySolidFuelHeaterClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return SolidFuelHeaterJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifySolidFuelHeaterProfileClientSmoke(boolean restore){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return SolidFuelHeaterProfileJeiClientSmoke.verify(jeiRuntime,restore);}
    public static boolean verifyOilProcessingClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return OilProcessingJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyOilMixerClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return OilMixerJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyCokeFoundationClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return CokeFoundationJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyCombinationFacilityClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return CombinationFacilityJeiClientSmoke.verify(jeiRuntime);}
    public static boolean verifyElectricHeaterClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return com.hbm_m.gametest.ElectricHeaterClientSmoke.verifyAnvilJei(jeiRuntime);}
    public static boolean verifyCokerMixerFeedstockClientSmoke(){var client=Minecraft.getInstance();if(client.level==null||synchronizedRecipeManager!=client.level.getRecipeManager())return false;return MixerFeedstockJeiClientSmoke.verify(jeiRuntime);}
    private static final java.util.concurrent.atomic.AtomicBoolean slopperScreenshotSaved=new java.util.concurrent.atomic.AtomicBoolean(),slopperSmeltingSaved=new java.util.concurrent.atomic.AtomicBoolean();
    public static boolean verifyOreSlopperClientSmoke(){
        if(slopperSmokeTicks>=28&&slopperScreenshotSaved.get()&&slopperSmeltingSaved.get())return true;if(jeiRuntime==null)return false;var client=Minecraft.getInstance();
        if(slopperSmokeTicks==0){
            verifyOreProcessingNotesBounds(client);
            var rows=jeiRuntime.getRecipeManager().createRecipeLookup(OreSlopperJeiCategory.RECIPE_TYPE).get().toList();if(!rows.equals(OreSlopperJeiCategory.recipes())||rows.size()!=1)throw new AssertionError("JEI lost the actual density-source example");
            var sample=rows.get(0).input();var composition=com.hbm_m.item.industrial.ItemBedrockOreBase.decode(sample).orElseThrow(()->new AssertionError("JEI uses an invalid generic bedrock ore"));if(java.util.Arrays.stream(composition).anyMatch(value->value!=2)||rows.get(0).wholeOutputs().size()!=6||rows.get(0).wholeOutputs().stream().anyMatch(stack->stack.getCount()!=2))throw new AssertionError("JEI replaced density-dependent yields with invented fixed outputs");
            for(var resource:List.of("textures/gui/fluids/water.png","textures/gui/fluids/slop.png"))if(client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m",resource)).isEmpty())throw new AssertionError("Missing original source-fluid GUI image "+resource);
            jeiRuntime.getRecipesGui().showRecipes(jeiRuntime.getRecipeManager().getRecipeCategory(OreSlopperJeiCategory.RECIPE_TYPE),rows,List.of());
        }
        if(slopperSmokeTicks>0&&slopperSmokeTicks<26)org.lwjgl.glfw.GLFW.glfwSetCursorPos(client.getWindow().getWindow(),4+(slopperSmokeTicks&1),4);
        slopperSmokeTicks++;
        if(slopperSmokeTicks==10||slopperSmokeTicks==24)verifyOreProcessingJeiViewport(client);
        if(slopperSmokeTicks==12)net.minecraft.client.Screenshot.grab(client.gameDirectory,"hbm-ore-slopper-jei.png",client.getMainRenderTarget(),message->slopperScreenshotSaved.set(true));
        if(slopperSmokeTicks==14){
            var iron=com.hbm_m.item.industrial.BedrockOreFragments.stack(com.hbm_m.item.industrial.BedrockOreFragments.Kind.IRON,1);
            var focus=jeiRuntime.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.INPUT,VanillaTypes.ITEM_STACK,iron);
            var rows=jeiRuntime.getRecipeManager().createRecipeLookup(CrucibleSmeltingJeiCategory.RECIPE_TYPE).limitFocus(List.of(focus)).get().filter(row->row.getMolten()!=null&&row.getMolten().material()==com.hbm_m.inventory.material.MaterialType.IRON&&row.getInputs().stream().anyMatch(stack->stack.is(iron.getItem()))).toList();
            if(rows.size()!=1||rows.get(0).getInputs().stream().anyMatch(stack->stack.getCount()!=9)||rows.get(0).getMolten().amount()!=1000)throw new AssertionError("Actual JEI fragment focus did not resolve exact9→1000mB smelting");
            var category=jeiRuntime.getRecipeManager().getRecipeCategory(CrucibleSmeltingJeiCategory.RECIPE_TYPE);if(category.getTitle().getString().startsWith("jei."))throw new AssertionError("Missing exact-smelting category translation");
            jeiRuntime.getRecipesGui().showRecipes(category,rows,List.of(focus));
        }
        if(slopperSmokeTicks==26)net.minecraft.client.Screenshot.grab(client.gameDirectory,"hbm-bedrock-fragment-smelting-jei.png",client.getMainRenderTarget(),message->{MainRegistry.LOGGER.info("HBM_ORE_SLOPPER_JEI_SMOKE_PASS sourceNBT=true exampleNotFixedRecipe=true sixTypes=true nativeWater=true slop=true fractionNotes=true exactFragmentFocus9to1000=true {}",message.getString());slopperSmeltingSaved.set(true);});
        if(slopperSmokeTicks<28||!slopperScreenshotSaved.get()||!slopperSmeltingSaved.get())return false;client.setScreen(null);return true;
    }
    private static void verifyOreProcessingNotesBounds(Minecraft client){
        for(var locale:List.of("en_us","ru_ru")){
            var resource=ResourceLocation.fromNamespaceAndPath("hbm_m","lang/"+locale+".json");
            try(var reader=client.getResourceManager().getResource(resource).orElseThrow(()->new AssertionError("Missing canonical ore-processing locale "+locale)).openAsReader()){
                var translations=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();int y=65;
                var compactTitle=translations.get("gui.hbm_m.slopper.short_title");if(compactTitle==null||client.font.width(compactTitle.getAsString())>44)throw new AssertionError("Slopper compact header exceeds original44px panel "+locale);
                for(var key:OreSlopperJeiCategory.NOTE_KEYS){var value=translations.get(key);if(value==null)throw new AssertionError("Missing required Slopper JEI note "+locale+" "+key);for(var line:client.font.split(Component.literal(value.getAsString()),160)){if(client.font.width(line)>160)throw new AssertionError("Slopper note exceeds usable width");y+=OreSlopperJeiCategory.NOTE_LINE_HEIGHT;}}
                int slopperBottom=y-OreSlopperJeiCategory.NOTE_LINE_HEIGHT+client.font.lineHeight;if(slopperBottom>OreSlopperJeiCategory.HEIGHT)throw new AssertionError("Slopper required notes exceed compact canvas "+locale+" bottom="+slopperBottom);y=65;
                for(var key:List.of("jei.hbm_m.crucible_smelting.batch","jei.hbm_m.crucible_smelting.fractions")){var value=translations.get(key);if(value==null)throw new AssertionError("Missing exact-smelting JEI note "+locale+" "+key);String text=key.endsWith(".batch")?String.format(java.util.Locale.ROOT,value.getAsString(),9,1000):value.getAsString();for(var line:client.font.split(Component.literal(text),150)){if(client.font.width(line)>150)throw new AssertionError("Exact-smelting note exceeds usable width");y+=12;}}
                if(y-3>110)throw new AssertionError("Exact-smelting notes exceed110px canvas "+locale+" bottom="+(y-3));
                MainRegistry.LOGGER.info("HBM_ORE_SLOPPER_JEI_TEXT_BOUNDS_PASS locale={} slopperBottom={}/{} smeltingBottom={}/110 compactHeader=true actualFont=true",locale,slopperBottom,OreSlopperJeiCategory.HEIGHT,y-3);
            }catch(java.io.IOException error){throw new AssertionError("Cannot inspect canonical ore-processing notes "+locale,error);}
        }
    }
    /** Inspect JEI's actual laid-out window, not merely our category-local drawing bounds. */
    private static void verifyOreProcessingJeiViewport(Minecraft client){
        if(client.screen==null||!client.screen.getClass().getName().equals("mezz.jei.gui.recipes.RecipesGui"))throw new AssertionError("Ore-processing JEI window is not actually open");
        try{
            var field=client.screen.getClass().getDeclaredField("area");field.setAccessible(true);var area=field.get(client.screen);var type=area.getClass();
            int x=(Integer)type.getMethod("getX").invoke(area),y=(Integer)type.getMethod("getY").invoke(area),w=(Integer)type.getMethod("getWidth").invoke(area),h=(Integer)type.getMethod("getHeight").invoke(area);
            int viewportWidth=client.getWindow().getGuiScaledWidth(),viewportHeight=client.getWindow().getGuiScaledHeight();
            if(w<=0||h<=0||x<0||y<0||x+w>viewportWidth||y+h>viewportHeight)throw new AssertionError("Actual ore-processing JEI window escapes viewport: "+x+","+y+" "+w+"x"+h+" / "+viewportWidth+"x"+viewportHeight);
            MainRegistry.LOGGER.info("HBM_ORE_PROCESSING_JEI_VIEWPORT_PASS phase={} window={}x{}+{},{} viewport={}x{} actualJEI=true",slopperSmokeTicks,w,h,x,y,viewportWidth,viewportHeight);
        }catch(ReflectiveOperationException error){throw new AssertionError("Cannot inspect actual JEI window bounds",error);}
    }

    private static List<ChemicalPlantRecipe> getChemicalPlantRecipes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return List.of();
        }
        return mc.level.getRecipeManager().getAllRecipesFor(ChemicalPlantRecipe.Type.INSTANCE);
    }

    private static List<CyclotronJeiRecipe> getCyclotronRecipes() {
        CyclotronRecipes.registerRecipes();
        List<CyclotronJeiRecipe> recipes = new ArrayList<>();
        for (CyclotronRecipes.JeiRecipe recipe : CyclotronRecipes.getJeiRecipes()) {
            ItemStack output = recipe.output();
            if (output.isEmpty()) {
                continue;
            }

            ItemStack[] targets = recipe.target().getItems();
            ItemStack[] inputs = recipe.input().getItems();
            if (targets.length == 0 || inputs.length == 0) {
                continue;
            }

            recipes.add(CyclotronJeiRecipe.of(recipe.target(), recipe.input(), output, recipe.amatProduced()));
        }
        return recipes;
    }

    private static List<CrucibleCastingJeiRecipe> getCrucibleCastingRecipes() {
        List<CrucibleCastingJeiRecipe> recipes = new ArrayList<>();
        for(var item:BuiltInRegistries.ITEM)if(item instanceof com.hbm_m.item.material.ItemCastMold mold){int cost=com.hbm_m.recipe.MoldCastingRecipes.getCost(mold.getMoldType());if(cost<=0)continue;for(var material:com.hbm_m.inventory.material.MaterialType.values()){var output=com.hbm_m.recipe.MoldCastingRecipes.getOutput(mold.getMoldType(),material);if(!output.isEmpty())recipes.add(new CrucibleCastingJeiRecipe(new MoltenMaterialJeiIngredient(material,cost),new ItemStack(item),output));}}
        return recipes;
    }

    private static List<CrucibleAlloyingJeiRecipe> getCrucibleAlloyingRecipes() {
        List<CrucibleAlloyingJeiRecipe> recipes = new ArrayList<>();
        for (com.hbm_m.recipe.MoltenAlloyRecipe r : com.hbm_m.recipe.MoltenAlloyRecipes.getRecipes()) {
            recipes.add(new CrucibleAlloyingJeiRecipe(r));
        }
        return recipes;
    }

    private static List<CrucibleSmeltingJeiRecipe> getCrucibleSmeltingRecipes() {
        List<CrucibleSmeltingJeiRecipe> result = new ArrayList<>();
        for (CrucibleSmeltingRecipes.SmeltingEntry e : CrucibleSmeltingRecipes.getRecipes()) {
            // Exact common-source batch: a ninth-ingot fragment is9inputs→1000mB,
            // never a floored111mB or a fictitious complete cast plate per fragment.
            var inputs=java.util.Arrays.stream(e.input().getItems()).map(stack->stack.copyWithCount(e.exactInputCount())).toList();
            if(!inputs.isEmpty())result.add(new CrucibleSmeltingJeiRecipe(inputs,new MoltenMaterialJeiIngredient(e.output(),e.exactOutputMb())));
        }
        return result;
    }

    private static List<ShredderRecipe> getShredderRecipes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return List.of();
        }
        return mc.level.getRecipeManager().getAllRecipesFor(ShredderRecipe.Type.INSTANCE);
    }

    private static List<BlastFurnaceRecipe> getBlastFurnaceRecipes() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return List.of();
        }
        return mc.level.getRecipeManager().getAllRecipesFor(BlastFurnaceRecipe.Type.INSTANCE);
    }

    private static void ensureCrucibleFallbackRecipes() {
        // Initialization must never invent recipes when a runtime catalog is
        // unavailable. JEI consumes the same exact alloy definitions as the BE.
        com.hbm_m.recipe.CrucibleRecipes.INSTANCE.registerDefaults();
    }
}
//?} else {
/*public final class HbmJeiPlugin {
    private HbmJeiPlugin() {}
}*///?}
