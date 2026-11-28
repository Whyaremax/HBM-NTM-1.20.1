package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.armormod.item.ReactiveDefenseItem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.Tags;

final class ProtectiveArmorModRecipes {
    private ProtectiveArmorModRecipes() {}

    static void generate(Consumer<FinishedRecipe> out) {
        var rubber = ModItems.getIngot(ModIngots.RUBBER).get();
        var tape = ModItems.DUCTTAPE.get();
        var pads = ModItems.PADS_RUBBER.get();
        var slime = ModItems.PADS_SLIME.get();
        save(out, pads, rubber, gear(pads, "P P", "IDI", "P P")
                .define('P', ForgeMaterialCompat.ingredient(rubber))
                .define('I', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get())).define('D', tape));
        save(out, slime, pads, gear(slime, "SPS", "DSD", "SPS")
                .define('S', Tags.Items.SLIMEBALLS).define('P', pads).define('D', tape));
        var stat = ModItems.PADS_STATIC.get();
        save(out, stat, slime, gear(stat, "CDC", "ISI", "CDC")
                .define('C', Tags.Items.INGOTS_COPPER).define('D', tape)
                .define('I', ForgeMaterialCompat.ingredient(rubber)).define('S', slime));
        var obsidian = ModItems.OBSIDIAN_CLADDING.get();
        save(out, obsidian, Blocks.OBSIDIAN, gear(obsidian, "OOO", "PDP", "OOO")
                .define('O', Blocks.OBSIDIAN).define('P', ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get())).define('D', tape));
        var sensor = ModItems.GAS_TESTER.get();
        var tube = ModItems.VACUUM_TUBE.get();
        save(out, sensor, tube, gear(sensor, "G", "C", "I")
                .define('G', ForgeMaterialCompat.ingredient(ModItems.PLATE_GOLD.get()))
                .define('C', tube).define('I', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get())));
        var optics = ModItems.NIGHT_VISION.get();
        var polymer = ModItems.getIngot(ModIngots.POLYMER).get();
        var plastic = Ingredient.of(ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", "ingots/plastic")));
        save(out, optics, polymer, gear(optics, "P P", "GCG").define('P', plastic)
                .define('G', Tags.Items.GLASS).define('C', ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get())));

        var servos = ModItems.SERVO_SET.get();
        var advanced = ModItems.SERVO_SET_DESH.get();
        save(out, servos, ModItems.MOTOR.get(), gear(servos, "MBM", "PBP", "MBM")
                .define('M', ModItems.MOTOR.get()).define('B', ModItems.BOLT_STEEL.get())
                .define('P', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get())));
        save(out, advanced, servos, gear(advanced, "MBM", "PSP", "MBM")
                .define('M', ModItems.MOTOR_DESH.get()).define('B', ModItems.BOLT_DURA.get())
                .define('P', ForgeMaterialCompat.ingredient(ModItems.PLATE_DESH.get())).define('S', servos));

        var medal = ModItems.MEDAL_LIQUIDATOR.get();
        var debris = ModItems.DEBRIS_FUEL.get();
        var nugget = ModItems.NUGGET_AU198.get();
        var isotope = ModItems.getIngot(ModIngots.AU198).get();
        save(out, medal, debris, gear(medal, "GBG", "BFB", "GBG").define('G', nugget).define('F', debris)
                .define('B', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.BORON).get())));
        // RBMK irradiation makes an ingot. Provide the missing conserved form
        // conversion without requiring a separate Fusion Breeder to get nuggets.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, nugget, 9).requires(isotope)
                .unlockedBy("has_gold_198", InventoryChangeTrigger.TriggerInstance.hasItems(isotope))
                .save(out, RefStrings.resourceLocation("armor/au198_ingot_to_nuggets"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, isotope)
                .pattern("NNN").pattern("NNN").pattern("NNN").define('N', nugget)
                .unlockedBy("has_nugget", InventoryChangeTrigger.TriggerInstance.hasItems(nugget))
                .save(out, RefStrings.resourceLocation("armor/au198_nuggets_to_ingot"));

        var ink = ModItems.INK.get();
        save(out, ink, ModItems.ARMOR_POLISH.get(), gear(ink, "FPF", "PIP", "FPF")
                .define('F', Ingredient.of(ReactiveDefenseItem.legacyFlowers().toArray(Item[]::new)))
                .define('P', ModItems.ARMOR_POLISH.get()).define('I', Tags.Items.DYES_BLACK));
        var mercury = ModItems.NUGGET_MERCURY.get(); // The original full 125 mB drop, not a tiny nugget.
        var bottle = ModItems.BOTTLE_MERCURY.get();
        save(out, bottle, mercury, gear(bottle, "MMM", "MBM", "MMM").define('M', mercury).define('B', Items.GLASS_BOTTLE));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, mercury, 8).requires(bottle)
                .unlockedBy("has_mercury_bottle", InventoryChangeTrigger.TriggerInstance.hasItems(bottle))
                .save(out, RefStrings.resourceLocation("armor/mercury_bottle_unpack"));
        var soapy = ModItems.BATHWATER.get();
        var upgraded = ModItems.BATHWATER_MK2.get();
        save(out, upgraded, soapy, gear(upgraded, "MWM", "WBW", "MWM").define('M', bottle)
                .define('W', ModItems.NUCLEAR_WASTE.get()).define('B', soapy));

        var lodestone = ModItems.LODESTONE.get();
        var horseshoe = ModItems.HORSESHOE_MAGNET.get();
        var industrial = ModItems.INDUSTRIAL_MAGNET.get();
        save(out, horseshoe, lodestone, gear(horseshoe, "L L", "I I", "ILI")
                .define('L', lodestone).define('I', Tags.Items.INGOTS_IRON));
        var dense = ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", "wires/dense/mingrade"));
        save(out, industrial, horseshoe, gear(industrial, "SMS", " B ", "SMS")
                .define('S', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.STEEL).get()))
                .define('M', horseshoe).define('B', dense));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(lodestone), RecipeCategory.MISC, ModItems.CRYSTAL_IRON.get(), 5F, 200)
                .unlockedBy("has_lodestone", InventoryChangeTrigger.TriggerInstance.hasItems(lodestone))
                .save(out, RefStrings.resourceLocation("armor/lodestone_iron_crystal"));

        var heartPiece = ModItems.HEART_PIECE.get();
        var heartContainer = ModItems.HEART_CONTAINER.get();
        var heartBooster = ModItems.HEART_BOOSTER.get();
        var heartOfDarkness = ModItems.HEART_FAB.get();
        save(out, heartContainer, heartPiece, gear(heartContainer, "HAH", "ACA", "HAH")
                .define('H', heartPiece).define('A', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.ALUMINUM).get()))
                .define('C', ModItems.COIN_CREEPER.get()));
        save(out, heartBooster, heartContainer, gear(heartBooster, "GHG", "MCM", "GHG")
                .define('G', Tags.Items.INGOTS_GOLD).define('H', heartContainer)
                .define('M', ModItems.MORNING_GLORY.get()).define('C', ModItems.COIN_MASKMAN.get()));
        save(out, heartOfDarkness, heartBooster, gear(heartOfDarkness, "GHG", "MCM", "GHG")
                .define('G', ModItems.BILLET_POLONIUM.get()).define('H', heartBooster)
                .define('M', com.hbm_m.item.industrial.CokeItem.anyCokeIngredient()).define('C', ModItems.COIN_WORM.get()));
        var blackDiamond = ModItems.BLACK_DIAMOND.get();
        var volcanic = ModItems.GEM_VOLCANIC.get();
        save(out, blackDiamond, volcanic, gear(blackDiamond, "NIN", "IGI", "NIN")
                .define('N', nugget).define('I', ink).define('G', volcanic));
        var shackles = ModItems.SHACKLES.get();
        var chainsteel = ModItems.getIngot(ModIngots.CHAINSSTEEL).get();
        save(out, shackles, chainsteel, gear(shackles, "CIC", "C C", "I I")
                .define('I', ForgeMaterialCompat.ingredient(chainsteel)).define('C', Items.CHAIN));
        var fragments = ModItems.FRAGMENT_METEORITE.get();
        var protection = ModItems.PROTECTION_CHARM.get();
        var meteor = ModItems.METEOR_CHARM.get();
        save(out, protection, fragments, gear(protection, " M ", "MDM", " M ")
                .define('M', fragments).define('D', Tags.Items.GEMS_DIAMOND));
        save(out, meteor, fragments, gear(meteor, " M ", "MDM", " M ")
                .define('M', fragments).define('D', volcanic));
        var cutter = ModItems.DEFUSER_GOLD.get();
        var gold = ModItems.PLATE_GOLD.get();
        save(out, cutter, gold, gear(cutter, "GPG", "PRP", "GPG")
                .define('G', Items.GUNPOWDER).define('P', ForgeMaterialCompat.ingredient(gold))
                .define('R', net.minecraft.tags.ItemTags.MUSIC_DISCS));

        var denseWire = Ingredient.of(dense);
        armorBattery(out, ModItems.ARMOR_BATTERY.get(), ModItems.CAPACITOR_GOLD_PACK.get(),
                ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get()), denseWire);
        armorBattery(out, ModItems.ARMOR_BATTERY_MK2.get(), ModItems.CAPACITOR_NIOBIUM_PACK.get(), plastic, denseWire);
        armorBattery(out, ModItems.ARMOR_BATTERY_MK3.get(), ModItems.CAPACITOR_TANTALUM_PACK.get(),
                ForgeMaterialCompat.ingredient(gold), denseWire);

        var ore = com.hbm_m.block.ModBlocks.ORE_AUSTRALIUM.get();
        var australium = ModItems.getIngot(ModIngots.AUSTRALIUM).get();
        var nuggets = ModItems.NUGGET_AUSTRALIUM.get();
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ore), RecipeCategory.MISC, nuggets, 2.5f, 200)
                .unlockedBy("has_australium_ore", InventoryChangeTrigger.TriggerInstance.hasItems(ore))
                .save(out, RefStrings.resourceLocation("smelting/australium_ore"));
        SimpleCookingRecipeBuilder.blasting(Ingredient.of(ore), RecipeCategory.MISC, nuggets, 2.5f, 100)
                .unlockedBy("has_australium_ore", InventoryChangeTrigger.TriggerInstance.hasItems(ore))
                .save(out, RefStrings.resourceLocation("blasting/australium_ore"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, australium)
                .pattern("NNN").pattern("NNN").pattern("NNN").define('N', nuggets)
                .unlockedBy("has_australium_nuggets", InventoryChangeTrigger.TriggerInstance.hasItems(nuggets))
                .save(out, RefStrings.resourceLocation("crafting/australium_ingot_from_nuggets"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, nuggets, 9).requires(australium)
                .unlockedBy("has_australium", InventoryChangeTrigger.TriggerInstance.hasItems(australium))
                .save(out, RefStrings.resourceLocation("crafting/australium_ingot_to_nuggets"));
        var extender = ModItems.AUSTRALIUM_III.get();
        save(out, extender, australium, gear(extender, "WSW", "PAP", "SPS")
                .define('W', Ingredient.of(ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", "wires/dense/gold"))))
                .define('P', plastic).define('A', ForgeMaterialCompat.ingredient(australium))
                .define('S', ModItems.PLATE_WELDED_STEEL.get()));
        var lens = ModItems.NEUTRINO_LENS.get();
        var starmetal = ModItems.getIngot(ModIngots.STARMETAL).get();
        save(out, lens, starmetal, gear(lens, "PSP", "SCS", "PSP").define('P', plastic)
                .define('S', ForgeMaterialCompat.ingredient(starmetal)).define('C', ModItems.BISMOID_CIRCUIT.get()));

        // The original Photovoltaic Panel is an actual input to the Satellite Base.
        var silicon = ModItems.BILLET_SILICON.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PHOTO_PANEL.get())
                .pattern(" G ").pattern("IPI").pattern(" C ")
                .define('G', Tags.Items.GLASS_PANES).define('I', ModItems.PLATE_POLYMER.get())
                .define('P', silicon).define('C', ModItems.PCB.get())
                .unlockedBy("has_silicon_billet", InventoryChangeTrigger.TriggerInstance.hasItems(silicon))
                .save(out, RefStrings.resourceLocation("crafting/photovoltaic_panel"));

        var transformer = com.hbm_m.block.ModBlocks.MACHINE_TRANSFORMER.get().asItem();
        var tesla = com.hbm_m.block.ModBlocks.TESLA.get().asItem();
        var copperCoil = ModItems.COIL_COPPER.get();
        var redCopper = ModItems.getIngot(ModIngots.RED_COPPER).get();
        gear(transformer, "SCS", "MDM", "SCS").define('S', Tags.Items.INGOTS_IRON)
                .define('C', ModItems.CAPACITOR.get()).define('M', copperCoil).define('D', ForgeMaterialCompat.ingredient(redCopper))
                .unlockedBy("has_coil", InventoryChangeTrigger.TriggerInstance.hasItems(copperCoil))
                .save(out, RefStrings.resourceLocation("crafting/machine_transformer"));
        gear(tesla, "CCC", "PIP", "WTW").define('C', copperCoil).define('P', plastic)
                .define('I', Tags.Items.INGOTS_IRON).define('W', net.minecraft.tags.ItemTags.PLANKS).define('T', transformer)
                .unlockedBy("has_transformer", InventoryChangeTrigger.TriggerInstance.hasItems(transformer))
                .save(out, RefStrings.resourceLocation("crafting/tesla"));
        var wearable = ModItems.BACK_TESLA.get();
        save(out, wearable, tesla, gear(wearable, "DGD", "GTG", "DGD").define('D', tape)
                .define('G', ForgeMaterialCompat.ingredient(ModItems.WIRE_GOLD.get())).define('T', tesla));
        var battery = com.hbm_m.block.ModBlocks.METEOR_BATTERY.get().asItem();
        var starmetalBlock = com.hbm_m.block.ModBlocks.getIngotBlock(ModIngots.STARMETAL).get();
        gear(battery, "MSM", "MWM", "MSM").define('M', com.hbm_m.block.ModBlocks.METEOR_POLISHED.get())
                .define('S', starmetalBlock).define('W', ForgeMaterialCompat.ingredient(ModItems.WIRE_SCHRABIDIUM.get()))
                .unlockedBy("has_starmetal_block", InventoryChangeTrigger.TriggerInstance.hasItems(starmetalBlock))
                .save(out, RefStrings.resourceLocation("crafting/meteor_battery"));
    }

    private static void armorBattery(Consumer<FinishedRecipe> out, Item upgrade, Item capacitor,
                                     Ingredient shell, Ingredient denseWire) {
        save(out, upgrade, capacitor, gear(upgrade, "PWP", "PCP", "PWP")
                .define('P', shell).define('C', capacitor).define('W', denseWire));
    }

    private static ShapedRecipeBuilder gear(Item output, String... rows) {
        var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, output);
        for (String row : rows) recipe.pattern(row);
        return recipe;
    }

    private static void save(Consumer<FinishedRecipe> out, Item item, ItemLike unlock, ShapedRecipeBuilder recipe) {
        recipe.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(out, RefStrings.resourceLocation("armor/" + BuiltInRegistries.ITEM.getKey(item).getPath()));
    }
}
