package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;

/** Survival crafting for the working hazmat and powered armor sets. */
public final class ArmorProgressionRecipes {
    private ArmorProgressionRecipes() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BATTERY_RED_CELL.get())
                .pattern("CRC").pattern("LSL").pattern("CRC")
                .define('C', Tags.Items.INGOTS_COPPER).define('R', Tags.Items.DUSTS_REDSTONE)
                .define('L', ForgeMaterialCompat.ingredient(ModItems.PLATE_LEAD.get()))
                .define('S', ModItems.SULFUR.get()), ModItems.BATTERY_RED_CELL.get(), ModItems.SULFUR.get());

        List<Item> titanium = List.of(ModItems.TITANIUM_HELMET.get(), ModItems.TITANIUM_CHESTPLATE.get(), ModItems.TITANIUM_LEGGINGS.get(), ModItems.TITANIUM_BOOTS.get());
        ClassicArmorRecipes.generate(writer, titanium);
        dntUpgrade(writer, ModItems.DNT_HELMET.get(), ModItems.BJ_HELMET.get(), ModItems.QUANTUM_CIRCUIT.get());
        dntUpgrade(writer, ModItems.DNT_CHESTPLATE.get(), ModItems.BJ_PLATE_JETPACK.get(), ModItems.SINGULARITY_SPARK.get());
        dntUpgrade(writer, ModItems.DNT_BOOTS.get(), ModItems.BJ_BOOTS.get(), ModItems.DEMON_CORE_CLOSED.get());
        dntUpgrade(writer, ModItems.DNT_LEGGINGS.get(), ModItems.BJ_LEGS.get(), ModItems.COIN_WORM.get());
        generateScrapDineutronium(writer);
        generateBismuth(writer);
        generateHev(writer, titanium);
        generateEnvironmentSuit(writer);
        generateSteamSuit(writer);
        generateDieselSuit(writer);
        generateLunarSuit(writer);
        generateFau(writer);
        generateEuphemium(writer);
        generateSuitBatteries(writer);
        PortableJetpackRecipes.generate(writer);
        List<Item> hazmat = List.of(ModItems.HAZMAT_HELMET.get(), ModItems.HAZMAT_CHESTPLATE.get(), ModItems.HAZMAT_LEGGINGS.get(), ModItems.HAZMAT_BOOTS.get());
        String[][] patterns = {{"PPP", "P P"}, {"P P", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        for (int i = 0; i < hazmat.size(); i++) {
            var builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, hazmat.get(i))
                    .define('P', ModItems.HAZMAT_CLOTH.get());
            for (String row : patterns[i]) builder.pattern(row);
            save(writer, builder, hazmat.get(i), ModItems.HAZMAT_CLOTH.get());
        }
        generateProtectiveSuits(writer);
        RespiratorRecipes.generate(writer);
        ProtectiveEquipmentRecipes.generate(writer);
        CombineAndRobesRecipes.generate(writer);
        generateStandaloneArmor(writer);
        SecurityAndInsertsRecipes.generate(writer);
        ProtectiveArmorModRecipes.generate(writer);
        generateRemnantArmor(writer);
        NcrRocketRecipes.generate(writer);
        generateMechanicalKey(writer);
    }

    private static void generateScrapDineutronium(Consumer<FinishedRecipe> writer) {
        var ingot = ModItems.getIngot(ModIngots.DINEUTRONIUM).get();
        var pieces = List.of(ModItems.DNT_SCRAP_HELMET.get(), ModItems.DNT_SCRAP_CHESTPLATE.get(),
                ModItems.DNT_SCRAP_LEGGINGS.get(), ModItems.DNT_SCRAP_BOOTS.get());
        String[][] patterns = {{"DDD", "DD "}, {"DD ", "DDD", "DDD"},
                {"DD ", "DDD", "D D"}, {"  D", "D  ", "D D"}};
        for (int i = 0; i < pieces.size(); i++) {
            var piece = pieces.get(i);
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, piece)
                    .define('D', ForgeMaterialCompat.ingredient(ingot));
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, piece, ingot);
        }
    }

    private static void generateBismuth(Consumer<FinishedRecipe> writer) {
        var plate = ModItems.PLATE_BISMUTH.get();
        var ring = ModItems.RING_STARMETAL.get();
        var starmetal = ModItems.getIngot(ModIngots.STARMETAL).get();
        var wire = ForgeMaterialCompat.ingredient(ModItems.WIRE_GOLD.get());
        var cloth = ModItems.RAG.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ring).pattern(" S ").pattern("S S").pattern(" S ")
                .define('S', ForgeMaterialCompat.ingredient(starmetal)), ring, starmetal);
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BISMUTH_HELMET.get())
                .pattern("GPP").pattern("P  ").pattern("FPP").define('G', Tags.Items.INGOTS_GOLD)
                .define('P', plate).define('F', cloth), ModItems.BISMUTH_HELMET.get(), plate);
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BISMUTH_CHESTPLATE.get())
                .pattern("RWR").pattern("PCP").pattern("SFS").define('R', ModItems.CRYSTAL_RARE.get())
                .define('W', wire).define('P', plate).define('C', ModItems.LASER_CRYSTAL_BISMUTH.get())
                .define('S', ring).define('F', cloth), ModItems.BISMUTH_CHESTPLATE.get(), plate);
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BISMUTH_LEGGINGS.get())
                .pattern("FSF").pattern("   ").pattern("FSF").define('F', cloth).define('S', ring),
                ModItems.BISMUTH_LEGGINGS.get(), ring);
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BISMUTH_BOOTS.get())
                .pattern("W W").pattern("P P").define('W', wire).define('P', plate),
                ModItems.BISMUTH_BOOTS.get(), plate);
    }

    private static void generateRemnantArmor(Consumer<FinishedRecipe> writer) {
        Item controller = ModItems.GUN_PA_MELEE.get();
        Item motor = ModItems.MOTOR.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, controller).pattern(" C ").pattern("MWM")
                .define('C', ForgeMaterialCompat.ingredient(ModItems.INTEGRATED_CIRCUIT.get())).define('M', motor)
                .define('W', ForgeMaterialCompat.ingredient(ModItems.WIRE_DENSE_GOLD.get())), controller, motor);
        Item gemstone = ModItems.GEM_ALEXANDRITE.get();
        Item parts = ModItems.PARTS_LEGENDARY_TIER2.get();
        Item tierOne = ModItems.PARTS_LEGENDARY.get();
        var chainsteel = ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.CHAINSSTEEL).get());
        save(writer, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, parts)
                .requires(chainsteel).requires(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.BISMUTH).get()))
                .requires(gemstone, 2), parts, gemstone);
        save(writer, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, tierOne)
                .requires(chainsteel).requires(ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.ASBESTOS).get()))
                .requires(gemstone), tierOne, gemstone);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, tierOne, 3).requires(parts)
                .unlockedBy("has_tier_2_parts", InventoryChangeTrigger.TriggerInstance.hasItems(parts))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/parts_legendary_from_tier2"));
        Item plate = ModItems.PLATE_ARMOR_AJR.get();
        var suit = List.of(ModItems.RPA_HELMET.get(), ModItems.RPA_PLATE.get(), ModItems.RPA_LEGS.get(), ModItems.RPA_BOOTS.get());
        String[][] patterns = {{"KPK", "PLP", " F "}, {"P P", "MLM", "PKP"}, {"MPM", "KLK", "P P"}, {"KLK", "P P"}};
        for (int i = 0; i < suit.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, suit.get(i))
                    .define('L', parts).define('P', plate).define('K', ForgeMaterialCompat.ingredient(ModItems.PLATE_KEVLAR.get()));
            if (i == 0) recipe.define('F', ModItems.GAS_MASK_FILTER_COMBO.get());
            if (i == 1 || i == 2) recipe.define('M', ModItems.MOTOR_DESH.get());
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, suit.get(i), parts);
        }
    }

    private static void generateStandaloneArmor(Consumer<FinishedRecipe> writer) {
        var rubber = ModItems.getIngot(ModIngots.RUBBER).get();
        for (var output : List.of(ModItems.JACKT.get(), ModItems.JACKT2.get())) {
            save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, output)
                    .pattern("S S").pattern("LIL").pattern(output == ModItems.JACKT.get() ? "LIL" : "III")
                    .define('S', ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get()))
                    .define('L', Items.LEATHER).define('I', ForgeMaterialCompat.ingredient(rubber)),
                    output, ModItems.PLATE_STEEL.get());
        }
        var zirconium = ModItems.getIngot(ModIngots.ZIRCONIUM).get();
        var pants = ModItems.ZIRCONIUM_LEGS.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, pants)
                .pattern("ZZZ").pattern("Z Z").pattern("Z Z").define('Z', ForgeMaterialCompat.ingredient(zirconium)),
                pants, zirconium);
    }

    private static void generateEuphemium(Consumer<FinishedRecipe> writer) {
        var ingot = ModItems.getIngot(ModIngots.EUPHEMIUM).get();
        var plate = ModItems.PLATE_EUPHEMIUM.get();
        var watch = ModItems.WATCH.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, watch)
                .pattern("BYB").pattern("ECE").pattern("BYB")
                .define('B', Tags.Items.DYES_BLUE).define('Y', ModItems.BILLET_YHARONITE.get())
                .define('E', ForgeMaterialCompat.ingredient(ingot)).define('C', Items.CLOCK), watch, ModItems.BILLET_YHARONITE.get());
        List<Item> pieces = List.of(ModItems.EUPHEMIUM_HELMET.get(), ModItems.EUPHEMIUM_PLATE.get(),
                ModItems.EUPHEMIUM_LEGS.get(), ModItems.EUPHEMIUM_BOOTS.get());
        String[][] patterns = {{"PPP", "P P"}, {"PWP", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        for (int i = 0; i < pieces.size(); i++) {
            var piece = pieces.get(i);
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, piece).define('P', plate);
            for (String row : patterns[i]) recipe.pattern(row);
            if (i == 1) recipe.define('W', watch);
            save(writer, recipe, piece, plate);
        }
    }

    private static void generateMechanicalKey(Consumer<FinishedRecipe> writer) {
        var key = ModItems.KEY.get();
        var steel = ModItems.PLATE_STEEL.get();
        var coin = ModItems.COIN_MASKMAN.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, key)
                .pattern("  B").pattern(" B ").pattern("P  ")
                .define('B', ModItems.BOLT_STEEL.get()).define('P', ForgeMaterialCompat.ingredient(steel)), key, steel);
        var forged = ModItems.getIngot(ModIngots.METEORITE_FORGED).get();
        var largeKey = ModItems.MECH_KEY.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, largeKey)
                .pattern("MCM").pattern("MKM").pattern("MMM")
                .define('M', forged).define('C', coin).define('K', key), largeKey, coin);
    }

    private static void generateSuitBatteries(Consumer<FinishedRecipe> writer) {
        var cobalt = ModItems.getPowder(ModIngots.COBALT).get();
        var item = ModItems.SUIT_BATTERY.get();
        // plate_polymer is a published alias of the Insulator, its canonical substitute.
        for (boolean reverse : new boolean[] {false, true}) {
            ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, item, 4)
                    .pattern(" W ").pattern(reverse ? "ICI" : "IEI").pattern(reverse ? "IEI" : "ICI")
                    .define('W', ForgeMaterialCompat.ingredient(ModItems.WIRE_GOLD.get()))
                    .define('I', ModItems.INSULATOR.get()).define('E', Tags.Items.DUSTS_REDSTONE)
                    .define('C', ForgeMaterialCompat.ingredient(cobalt))
                    .unlockedBy("has_cobalt", InventoryChangeTrigger.TriggerInstance.hasItems(cobalt))
                    .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/suit_battery" + (reverse ? "_reversed" : "")));
        }
        var placed = com.hbm_m.block.ModBlocks.HEV_BATTERY.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, item)
                .requires(placed).unlockedBy("has_placed", InventoryChangeTrigger.TriggerInstance.hasItems(placed))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/suit_battery_from_block"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, placed)
                .requires(item).unlockedBy("has_battery", InventoryChangeTrigger.TriggerInstance.hasItems(item))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/suit_battery_to_block"));
    }

    private static void generateEnvironmentSuit(Consumer<FinishedRecipe> writer) {
        var pieces = List.of(ModItems.ENVSUIT_HELMET.get(), ModItems.ENVSUIT_PLATE.get(),
                ModItems.ENVSUIT_LEGS.get(), ModItems.ENVSUIT_BOOTS.get());
        var titanium = ModItems.PLATE_TITANIUM.get();
        var rubber = ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.RUBBER).get());
        String[][] patterns = {{"TCT", "TGT", "RRR"}, {"T T", "TCT", "RRR"},
                {"TCT", "R R", "T T"}, {"R R", "T T"}};
        for (int i = 0; i < pieces.size(); i++) {
            var piece = pieces.get(i);
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, piece)
                    .define('T', ForgeMaterialCompat.ingredient(titanium)).define('R', rubber);
            if (i == 0) recipe.define('C', ModItems.MICROCHIP.get()).define('G', Tags.Items.GLASS_PANES);
            if (i == 1 || i == 2) recipe.define('C', ModItems.PLATE_CAST_TITANIUM.get());
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, piece, titanium);
        }
    }

    private static void generateSteamSuit(Consumer<FinishedRecipe> writer) {
        var desh = ModItems.getIngot(ModIngots.DESH).get();
        var steel = List.of(ModItems.STEEL_HELMET.get(), ModItems.STEEL_CHESTPLATE.get(),
                ModItems.STEEL_LEGGINGS.get(), ModItems.STEEL_BOOTS.get());
        var pieces = List.of(ModItems.STEAMSUIT_HELMET.get(), ModItems.STEAMSUIT_PLATE.get(),
                ModItems.STEAMSUIT_LEGS.get(), ModItems.STEAMSUIT_BOOTS.get());
        String[][] patterns = {{"DCD", "CXC", " F "}, {"C C", "DXD", "CFC"}, {"CCC", "DXD", "C C"}, {"C C", "DXD"}};
        for (int i = 0; i < pieces.size(); i++) {
            var piece = pieces.get(i);
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, piece)
                    .define('D', ForgeMaterialCompat.ingredient(desh))
                    .define('C', ForgeMaterialCompat.ingredient(ModItems.PLATE_COPPER.get()))
                    .define('X', steel.get(i));
            if (i == 0) recipe.define('F', ModItems.GAS_MASK_FILTER.get());
            if (i == 1) recipe.define('F', ModItems.TANK_STEEL.get());
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, piece, desh);
        }
    }

    private static void generateDieselSuit(Consumer<FinishedRecipe> writer) {
        var steel = ModItems.getIngot(ModIngots.STEEL).get();
        var pieces = List.of(ModItems.DIESELSUIT_HELMET.get(), ModItems.DIESELSUIT_PLATE.get(),
                ModItems.DIESELSUIT_LEGS.get(), ModItems.DIESELSUIT_BOOTS.get());
        String[][] patterns = {{"W W", "W W", "SCS"}, {"W W", "CDC", "SWS"},
                {"M M", "S S", "W W"}, {"W W", "S S"}};
        for (int i = 0; i < pieces.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, pieces.get(i))
                    .define('S', ForgeMaterialCompat.ingredient(steel)).define('W', Items.RED_WOOL);
            if (i < 2) recipe.define('C', ModItems.ANALOG_CIRCUIT.get());
            if (i == 1) recipe.define('D', com.hbm_m.block.ModBlocks.DIESELGEN.get());
            if (i == 2) recipe.define('M', ModItems.MOTOR.get());
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, pieces.get(i), steel);
        }
    }

    private static void generateLunarSuit(Consumer<FinishedRecipe> writer) {
        var plate = ModItems.PLATE_ARMOR_LUNAR.get();
        var star = ModItems.getIngot(ModIngots.STARMETAL).get();
        var pieces = List.of(ModItems.BJ_HELMET.get(), ModItems.BJ_PLATE.get(), ModItems.BJ_LEGS.get(), ModItems.BJ_BOOTS.get());
        var advanced = ModItems.ADVANCED_CIRCUIT.get();
        var starBlock = com.hbm_m.block.ModBlocks.getIngotBlock(ModIngots.STARMETAL).get();
        for (int i = 0; i < pieces.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, pieces.get(i));
            if (i == 0) {
                recipe.pattern("SBS").pattern(" C ").pattern(" I ")
                        .define('S', Items.STRING).define('B', Items.BLACK_WOOL)
                        .define('C', advanced).define('I', ForgeMaterialCompat.ingredient(star));
            } else {
                recipe.define('N', plate);
                switch (i) {
                    case 1 -> recipe.pattern("N N").pattern("MSM").pattern("NCN")
                            .define('M', ModItems.MOTOR_DESH.get()).define('S', ModItems.STARMETAL_CHESTPLATE.get()).define('C', advanced);
                    case 2 -> recipe.pattern("MBM").pattern("NSN").pattern("N N")
                            .define('M', ModItems.MOTOR_DESH.get()).define('S', ModItems.STARMETAL_LEGGINGS.get()).define('B', starBlock);
                    case 3 -> recipe.pattern("N N").pattern("BSB").define('B', starBlock).define('S', ModItems.STARMETAL_BOOTS.get());
                    default -> throw new IllegalStateException("Unexpected Lunar armor slot: " + i);
                }
            }
            save(writer, recipe, pieces.get(i), i == 0 ? star : plate);
        }
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BJ_PLATE_JETPACK.get())
                        .pattern("NFN").pattern("TPT").pattern("ICI")
                        .define('N', plate).define('F', ModItems.FINS_QUAD_TITANIUM.get())
                        .define('T', ModItems.TANK_XENON.get()).define('P', ModItems.BJ_PLATE.get())
                        .define('I', ModItems.MISSILE_PART_ITEMS.get("mp_thruster_10_xenon").get())
                        .define('C', ModItems.CRYSTAL_PHOSPHORUS.get()),
                ModItems.BJ_PLATE_JETPACK.get(), ModItems.BJ_PLATE.get());
    }

    private static void generateFau(Consumer<FinishedRecipe> writer) {
        var plate = ModItems.PLATE_ARMOR_FAU.get();
        var pieces = List.of(ModItems.FAU_HELMET.get(), ModItems.FAU_PLATE.get(), ModItems.FAU_LEGS.get(), ModItems.FAU_BOOTS.get());
        var base = List.of(ModItems.STARMETAL_HELMET.get(), ModItems.STARMETAL_CHESTPLATE.get(),
                ModItems.STARMETAL_LEGGINGS.get(), ModItems.STARMETAL_BOOTS.get());
        String[][] patterns = {{"PWP", "PBP", "FSF"}, {"MCM", "PBP", "PSP"}, {"MPM", "PBP", "PDP"}, {"PDP", "PBP"}};
        for (int i = 0; i < pieces.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, pieces.get(i))
                    .define('P', plate).define('B', base.get(i));
            switch (i) {
                case 0 -> recipe.define('W', Items.RED_WOOL).define('F', ModItems.GAS_MASK_FILTER.get())
                        .define('S', ForgeMaterialCompat.ingredient(ModItems.PIPE_STEEL.get()));
                case 1 -> recipe.define('M', ModItems.MOTOR_DESH.get()).define('C', ModItems.DEMON_CORE_CLOSED.get())
                        .define('S', com.hbm_m.block.ModBlocks.ANCIENT_SCRAP.get());
                case 2 -> recipe.define('M', ModItems.MOTOR_DESH.get()).define('D', ModItems.BILLET_POLONIUM.get());
                case 3 -> recipe.define('D', ModItems.BILLET_POLONIUM.get());
                default -> throw new IllegalStateException("Unexpected FAU armor slot: " + i);
            }
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, pieces.get(i), plate);
        }
    }

    private static void generateHev(Consumer<FinishedRecipe> writer, List<Item> titanium) {
        var plate = ModItems.PLATE_ARMOR_HEV.get();
        var hev = List.of(ModItems.HEV_HELMET.get(), ModItems.HEV_PLATE.get(), ModItems.HEV_LEGS.get(), ModItems.HEV_BOOTS.get());
        String[][] patterns = {{"PPC", "PBP", "IFI"}, {"MPM", "IBI", "PPP"},
                {"MPM", "IBI", "P P"}, {"P P", "PBP"}};
        for (int i = 0; i < hev.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, hev.get(i))
                    .define('P', plate).define('B', titanium.get(i));
            if (i < 3) recipe.define('I', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.POLYMER).get()));
            if (i == 0) recipe.define('C', ForgeMaterialCompat.ingredient(ModItems.ANALOG_CIRCUIT.get()))
                    .define('F', ModItems.GAS_MASK_FILTER.get());
            if (i == 1 || i == 2) recipe.define('M', ModItems.MOTOR_DESH.get());
            for (String row : patterns[i]) recipe.pattern(row);
            save(writer, recipe, hev.get(i), plate);
        }
    }

    private static void generateProtectiveSuits(Consumer<FinishedRecipe> writer) {
        Item paaPlate = ModItems.PLATE_PAA.get();
        List<Item> paa = List.of(ModItems.PAA_HELMET.get(), ModItems.PAA_CHESTPLATE.get(),
                ModItems.PAA_LEGGINGS.get(), ModItems.PAA_BOOTS.get());
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, paa.get(0))
                .pattern("PPP").pattern("GPG").pattern(" I ")
                .define('P', paaPlate).define('G', Tags.Items.GLASS_PANES)
                .define('I', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get())), paa.get(0), paaPlate);
        paaBody(writer, paa.subList(1, paa.size()), paaPlate, false);
        paaBody(writer, List.of(ModItems.PAA_MINING_CHESTPLATE.get(), ModItems.PAA_MINING_LEGGINGS.get(),
                ModItems.PAA_MINING_BOOTS.get()), paaPlate, true);

        Item rubber = ModItems.getIngot(ModIngots.RUBBER).get();
        Item redCloth = ModItems.HAZMAT_CLOTH_RED.get();
        Item greyCloth = ModItems.HAZMAT_CLOTH_GREY.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, redCloth)
                .pattern("C").pattern("R").pattern("C").define('C', ModItems.HAZMAT_CLOTH.get())
                .define('R', Tags.Items.DUSTS_REDSTONE), redCloth, ModItems.HAZMAT_CLOTH.get());
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, greyCloth)
                .pattern(" I ").pattern("RCR").pattern(" L ").define('C', redCloth)
                .define('I', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get()))
                .define('L', ForgeMaterialCompat.ingredient(ModItems.PLATE_LEAD.get()))
                .define('R', ForgeMaterialCompat.ingredient(rubber)), greyCloth, redCloth);
        List<Item> redHazmat = List.of(ModItems.HAZMAT_HELMET_RED.get(), ModItems.HAZMAT_PLATE_RED.get(),
                ModItems.HAZMAT_LEGS_RED.get(), ModItems.HAZMAT_BOOTS_RED.get());
        List<Item> greyHazmat = List.of(ModItems.HAZMAT_HELMET_GREY.get(), ModItems.HAZMAT_PLATE_GREY.get(),
                ModItems.HAZMAT_LEGS_GREY.get(), ModItems.HAZMAT_BOOTS_GREY.get());
        advancedHazmat(writer, redHazmat, redCloth);
        advancedHazmat(writer, greyHazmat, greyCloth);

        Item cladding = ModItems.LEAD_CLADDING.get();
        Item tank = ModItems.GAS_EMPTY.get();
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, cladding)
                .pattern(" L ").pattern("TRT").pattern(" L ")
                .define('L', ForgeMaterialCompat.ingredient(ModItems.PLATE_LEAD.get()))
                .define('T', ModItems.DUCTTAPE.get()).define('R', ForgeMaterialCompat.ingredient(rubber)),
                cladding, ModItems.DUCTTAPE.get());
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, tank)
                .pattern(" C ").pattern("S S").pattern("SSS")
                .define('C', ModItems.PIPE_COPPER.get())
                .define('S', ForgeMaterialCompat.ingredient(ModItems.PLATE_STEEL.get())),
                tank, ModItems.PIPE_COPPER.get());

        List<Item> liquidator = List.of(ModItems.LIQUIDATOR_HELMET.get(), ModItems.LIQUIDATOR_CHESTPLATE.get(),
                ModItems.LIQUIDATOR_LEGGINGS.get(), ModItems.LIQUIDATOR_BOOTS.get());
        String[][] liquidatorPatterns = {{"RRR", "CHC", "RRR"}, {"RCR", "THT", "RCR"},
                {"RRR", "CHC", "R R"}, {"RCR", "RHR"}};
        for (int i = 0; i < liquidator.size(); i++) {
            var builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, liquidator.get(i))
                    .define('R', ForgeMaterialCompat.ingredient(rubber)).define('C', cladding).define('H', greyHazmat.get(i));
            if (i == 1) builder.define('T', tank);
            for (String row : liquidatorPatterns[i]) builder.pattern(row);
            save(writer, builder, liquidator.get(i), greyHazmat.get(i));
        }
    }

    private static void paaBody(Consumer<FinishedRecipe> writer, List<Item> pieces, Item plate, boolean mining) {
        String[][] patterns = mining ? new String[][] {{"P P", "RPR", "PRP"}, {"PPP", "R R", "P P"}, {"P P", "R R"}}
                : new String[][] {{"P P", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        for (int i = 0; i < pieces.size(); i++) {
            Item piece = pieces.get(i);
            var builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, piece).define('P', plate);
            if (mining) builder.define('R', ModItems.NEUTRON_REFLECTOR.get());
            for (String row : patterns[i]) builder.pattern(row);
            save(writer, builder, piece, plate);
        }
    }

    private static void advancedHazmat(Consumer<FinishedRecipe> writer, List<Item> set, Item cloth) {
        String[][] patterns = {{"PPP", "GPG", "PIP"}, {"P P", "PPP", "PPP"}, {"PPP", "P P", "P P"}, {"P P", "P P"}};
        for (int i = 0; i < set.size(); i++) {
            var builder = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, set.get(i)).define('P', cloth);
            if (i == 0) builder.define('G', Tags.Items.GLASS_PANES)
                    .define('I', ForgeMaterialCompat.ingredient(ModItems.PLATE_IRON.get()));
            for (String row : patterns[i]) builder.pattern(row);
            save(writer, builder, set.get(i), cloth);
        }
    }

    private static void dntUpgrade(Consumer<FinishedRecipe> writer, Item output, Item lunarPiece, Item special) {
        save(writer, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, output)
                .pattern("PCP").pattern("PBP").pattern("PSP")
                .define('P', ModItems.PLATE_ARMOR_DNT.get()).define('B', lunarPiece)
                .define('S', ModItems.getIngot(ModIngots.CHAINSSTEEL).get()).define('C', special), output, lunarPiece);
    }

    private static void save(Consumer<FinishedRecipe> writer, net.minecraft.data.recipes.RecipeBuilder builder, Item output, ItemLike input) {
        builder.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(input))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "armor/" + BuiltInRegistries.ITEM.getKey(output).getPath()));
    }
}
