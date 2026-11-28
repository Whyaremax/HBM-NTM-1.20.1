package com.hbm_m.datagen.recipes;

import com.hbm_m.armormod.item.ModularJetpackItem.Part;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;

final class PortableJetpackRecipes {
    private PortableJetpackRecipes() {}

    static void generate(Consumer<FinishedRecipe> writer) {
        var tanks = ModItems.TANK_STEEL.get();
        var lift = ModItems.JETPACK_FLY.get();
        var builder = ModItems.JETPACK_BREAK.get();
        var vectored = ModItems.JETPACK_VECTOR.get();
        var steel = ModItems.PLATE_STEEL.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, tanks, 2)
                .pattern("STS").pattern("S S").pattern("STS")
                .define('S', ForgeMaterialCompat.ingredient(steel))
                .define('T', ForgeMaterialCompat.ingredient(ModItems.PLATE_TITANIUM.get()))
                .unlockedBy("has_steel_plates", InventoryChangeTrigger.TriggerInstance.hasItems(steel))
                .save(writer, RefStrings.resourceLocation("armor/tank_steel"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, lift)
                .pattern("ACA").pattern("TLT").pattern("D D")
                .define('A', ForgeMaterialCompat.ingredient(ModItems.PLATE_ALUMINUM.get()))
                .define('C', ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get()))
                .define('T', tanks).define('L', Items.LEATHER).define('D', ModItems.THRUSTER_SMALL.get())
                .unlockedBy("has_steel_tank", InventoryChangeTrigger.TriggerInstance.hasItems(tanks))
                .save(writer, RefStrings.resourceLocation("armor/jetpack_fly"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, builder)
                .pattern("ICI").pattern("TJT").pattern("I I")
                .define('I', ModItems.INSULATOR.get()).define('C', ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get()))
                .define('T', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.DURA_STEEL).get())).define('J', lift)
                .unlockedBy("has_jetpack", InventoryChangeTrigger.TriggerInstance.hasItems(lift))
                .save(writer, RefStrings.resourceLocation("armor/jetpack_break"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, vectored)
                .pattern("TCT").pattern("MJM").pattern("B B")
                .define('T', tanks).define('C', ForgeMaterialCompat.ingredient(ModItems.INTEGRATED_CIRCUIT.get()))
                .define('M', ModItems.MOTOR.get()).define('J', builder).define('B', ModItems.BOLT_DURA.get())
                .unlockedBy("has_builder_jetpack", InventoryChangeTrigger.TriggerInstance.hasItems(builder))
                .save(writer, RefStrings.resourceLocation("armor/jetpack_vector"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.JETPACK_BOOST.get())
                .pattern("PCP").pattern("DJD").pattern("PAP")
                .define('P', ForgeMaterialCompat.ingredient(ModItems.PLATE_SATURNITE.get()))
                .define('C', ForgeMaterialCompat.ingredient(ModItems.INTEGRATED_CIRCUIT.get()))
                .define('D', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.DESH).get()))
                .define('J', vectored).define('A', ModItems.PLATE_CAST_COPPER.get())
                .unlockedBy("has_vectored_jetpack", InventoryChangeTrigger.TriggerInstance.hasItems(vectored))
                .save(writer, RefStrings.resourceLocation("armor/jetpack_boost"));
        generateModular(writer);
    }

    /** The prototype had no recipes. Use only established industrial ingredients and tag substitutions. */
    private static void generateModular(Consumer<FinishedRecipe> writer) {
        var frame = ModItems.JETPACK_MODULAR.get();
        var tanks = ModItems.TANK_STEEL.get();
        var al = ForgeMaterialCompat.ingredient(ModItems.PLATE_ALUMINUM.get());
        var ti = ForgeMaterialCompat.ingredient(ModItems.PLATE_TITANIUM.get());
        var steel = ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get());
        var basic = ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get());
        var advanced = ForgeMaterialCompat.ingredient(ModItems.INTEGRATED_CIRCUIT.get());
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, frame).pattern("ALA").pattern("ACA").pattern("ALA")
                .define('A', al).define('L', Items.LEATHER).define('C', basic)
                .unlockedBy("has_frame_material", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PLATE_ALUMINUM.get()))
                .save(writer, RefStrings.resourceLocation("armor/jetpack_modular"));
        var unlock = InventoryChangeTrigger.TriggerInstance.hasItems(frame);
        save(writer, Part.TANK_COALGAS, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.TANK_COALGAS))
                .pattern(" S ").pattern(" T ").pattern(" S ").define('S', steel).define('T', tanks), unlock);
        save(writer, Part.TANK_KEROSENE, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.TANK_KEROSENE))
                .pattern(" A ").pattern("TAT").define('A', al).define('T', tanks), unlock);
        save(writer, Part.TANK_JETFUEL, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.TANK_JETFUEL))
                .pattern("CIC").pattern("TAT").define('C', ti).define('I', ModItems.INSULATOR.get()).define('T', tanks).define('A', advanced), unlock);
        save(writer, Part.EXTENSION_TANKS, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.EXTENSION_TANKS))
                .pattern("STS").pattern(" T ").define('S', steel).define('T', tanks), unlock);
        var thruster = ModItems.THRUSTER_SMALL.get();
        save(writer, Part.THRUSTERS, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.THRUSTERS))
                .pattern("ACA").pattern("D D").define('A', al).define('C', basic).define('D', thruster), unlock);
        save(writer, Part.THRUSTER_LARGE, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.THRUSTER_LARGE))
                .pattern("PAP").pattern("DDD").define('P', ForgeMaterialCompat.ingredient(ModItems.PLATE_SATURNITE.get()))
                .define('A', advanced).define('D', thruster), unlock);
        save(writer, Part.STABILIZER, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.STABILIZER))
                .pattern(" A ").pattern("MCM").define('A', al).define('M', ModItems.MOTOR.get()).define('C', basic), unlock);
        save(writer, Part.WINGS, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, module(Part.WINGS))
                .pattern("AL ").pattern("ACA").pattern(" LA").define('A', al).define('L', Items.LEATHER).define('C', advanced), unlock);
    }

    private static Item module(Part part) { return ModItems.JETPACK_PARTS.get(part).get(); }
    private static void save(Consumer<FinishedRecipe> writer, Part part, ShapedRecipeBuilder builder, InventoryChangeTrigger.TriggerInstance unlock) {
        builder.unlockedBy("has_modular_jetpack", unlock).save(writer, RefStrings.resourceLocation("armor/" + part.registryPath()));
    }
}
