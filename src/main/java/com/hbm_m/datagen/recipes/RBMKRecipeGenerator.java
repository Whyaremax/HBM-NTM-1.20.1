package com.hbm_m.datagen.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import com.hbm_m.recipe.RBMKFuelCycleRecipe;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import java.util.function.Consumer;

/** Complete baseline reactor construction; advanced legacy fuels remain quarantined. */
public final class RBMKRecipeGenerator {
    public static void generate(Consumer<FinishedRecipe> out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.RBMK_BLANK.get())
                .pattern("SCS").pattern("CPC").pattern("SCS")
                .define('S', tag("ingots/steel")).define('C', Blocks.STONE_BRICKS).define('P', ModItems.PLATE_COPPER.get())
                .unlockedBy("has_iron", InventoryChangeTrigger.TriggerInstance.hasItems(Items.IRON_INGOT)).save(out, id("blank"));
        upgrade(out, ModBlocks.RBMK_ROD.get(), ModBlocks.RBMK_BLANK.get(), ModItems.PIPE_STEEL.get(), 4);
        upgrade(out, ModBlocks.RBMK_ROD_MOD.get(), ModBlocks.RBMK_ROD.get(), ingot(ModIngots.GRAPHITE), 4);
        upgrade(out, ModBlocks.RBMK_MODERATOR.get(), ModBlocks.RBMK_BLANK.get(), ingot(ModIngots.GRAPHITE), 4);
        upgrade(out, ModBlocks.RBMK_ABSORBER.get(), ModBlocks.RBMK_BLANK.get(), ingot(ModIngots.BORON), 4);
        upgrade(out, ModBlocks.RBMK_REFLECTOR.get(), ModBlocks.RBMK_BLANK.get(), ingot(ModIngots.BERYLLIUM), 4);
        upgrade(out, ModBlocks.RBMK_BOILER.get(), ModBlocks.RBMK_BLANK.get(), ModItems.PLATE_COPPER.get(), 4);
        // Source CraftingManager992: four 3-ingot copper pipes, two 4-ingot
        // steel shells, two plastic ingots and a blank column. Current cast
        // pipes/shells are ONE ingot each. Counted steel-anvil construction
        // preserves all 12 copper/8 steel units instead of a cheap 4/2 recipe.
        com.hbm_m.datagen.recipes.custom.AnvilRecipeBuilder.anvilRecipe(ItemStack.EMPTY, ItemStack.EMPTY,
                        new ItemStack(ModBlocks.RBMK_HEATER.get()), com.hbm_m.block.machines.anvils.AnvilTier.STEEL)
                .withOverlay(com.hbm_m.recipe.AnvilRecipe.OverlayType.CONSTRUCTION)
                .addInventoryRequirement(new ItemStack(ModBlocks.RBMK_BLANK.get()))
                .addInventoryRequirement(new ItemStack(ModItems.PIPE_COPPER.get(), 12))
                .addInventoryRequirement(new ItemStack(ModItems.SHELL_STEEL.get(), 8))
                .addInventoryRequirement(net.minecraft.world.item.crafting.Ingredient.of(tag("ingots/plastic")), 2)
                .save(out, id("rbmk_heater"));
        // Original CraftingManager458/465/993. Keep beam/grate mass exact:
        // three steel ingots -> eight beams; four beams -> four grates.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.STEEL_BEAM.get(), 8)
                .pattern("S").pattern("S").pattern("S").define('S', tag("ingots/steel"))
                .unlockedBy("has_steel", InventoryChangeTrigger.TriggerInstance.hasItems(ingot(ModIngots.STEEL)))
                .save(out, id("steel_beam"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STEEL_GRATE.get(), 4)
                .pattern("SS").pattern("SS").define('S', ModItems.STEEL_BEAM.get())
                .unlockedBy("has_beam", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.STEEL_BEAM.get()))
                .save(out, id("steel_grate"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.RBMK_COOLER.get())
                .pattern("IGI").pattern("GCG").pattern("IGI")
                .define('C', ModBlocks.RBMK_BLANK.get()).define('I', ModItems.PLATE_POLYMER.get()).define('G', ModBlocks.STEEL_GRATE.get())
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get()))
                .save(out, id("rbmk_cooler"));
        upgrade(out, ModBlocks.RBMK_OUTGASSER.get(), ModBlocks.RBMK_BLANK.get(), ModItems.PIPE_STEEL.get(), 2);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModBlocks.RBMK_CONTROL.get())
                .requires(ModBlocks.RBMK_ABSORBER.get()).requires(ModItems.MOTOR.get()).requires(Items.REDSTONE)
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get())).save(out, id("control"));
        upgrade(out, ModBlocks.RBMK_CONTROL_MOD.get(), ModBlocks.RBMK_CONTROL.get(), ingot(ModIngots.GRAPHITE), 4);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModBlocks.RBMK_CONTROL_AUTO.get())
                .requires(ModBlocks.RBMK_CONTROL.get()).requires(ModItems.CONTROLLER_ADVANCED.get()).requires(Items.COMPARATOR)
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_CONTROL.get())).save(out, id("control_auto"));
        upgrade(out, ModBlocks.RBMK_CONTROL_MOD_AUTO.get(), ModBlocks.RBMK_CONTROL_AUTO.get(), ingot(ModIngots.GRAPHITE), 4);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModBlocks.RBMK_CONSOLE.get())
                .requires(net.minecraft.world.item.crafting.Ingredient.of(tag("ingots/steel")), 4).requires(Items.COMPARATOR).requires(Items.REDSTONE, 2).requires(Blocks.GLASS)
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get())).save(out, id("console"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.DECO_RBMK.get(), 8)
                .requires(ModBlocks.RBMK_BLANK.get()).unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get()))
                .save(out, id("deco_rbmk"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.RBMK_CRANE_CONSOLE.get())
                .pattern("BCD").pattern("DDD").define('B', tag("ingots/boron"))
                .define('C', ModItems.ANALOG_CIRCUIT.get()).define('D', ModBlocks.DECO_RBMK.get())
                .unlockedBy("has_rbmks", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.DECO_RBMK.get())).save(out, id("crane_console"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.RBMK_TOOL.get())
                .pattern(" A ").pattern(" IA").pattern("I  ").define('A', tag("ingots/lead")).define('I', Items.IRON_INGOT)
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get())).save(out, id("survey_tool"));
        // Original CraftingManager: boron and asbestos concrete make eight instrument bases;
        // a CRT on one base makes one working map display.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.RBMK_DISPLAY_BLANK.get(), 8)
                .pattern("B").pattern("D").define('B', tag("ingots/boron")).define('D', ModBlocks.CONCRETE_ASBESTOS.get())
                .unlockedBy("has_concrete", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.CONCRETE_ASBESTOS.get()))
                .save(out, id("display_blank"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.RBMK_DISPLAY.get())
                .pattern("C").pattern("B").define('C', ModItems.CRT_DISPLAY.get()).define('B', ModBlocks.RBMK_DISPLAY_BLANK.get())
                .unlockedBy("has_base", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_DISPLAY_BLANK.get()))
                .save(out, id("display"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.RADIO_TORCH_RECEIVER.get(), 4)
                .pattern("G").pattern("R").pattern("I")
                .define('G', Items.GLOWSTONE_DUST).define('R', Blocks.REDSTONE_TORCH).define('I', Items.IRON_INGOT)
                .unlockedBy("has_torch", InventoryChangeTrigger.TriggerInstance.hasItems(Blocks.REDSTONE_TORCH))
                .save(out, id("radio_receiver"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.RADIO_TORCH_READER.get(), 4)
                .pattern(" G ").pattern("IRI").define('G', Items.GLOWSTONE_DUST)
                .define('R', Blocks.REDSTONE_TORCH).define('I', ModItems.VACUUM_TUBE.get())
                .unlockedBy("has_tube", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.VACUUM_TUBE.get()))
                .save(out, id("radio_reader"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.RBMK_GAUGE.get())
                .pattern("R").pattern("C").pattern("B")
                .define('R', ModBlocks.RADIO_TORCH_RECEIVER.get()).define('C', ModItems.VACUUM_TUBE.get())
                .define('B', ModBlocks.RBMK_DISPLAY_BLANK.get())
                .unlockedBy("has_receiver", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RADIO_TORCH_RECEIVER.get()))
                .save(out, id("gauge"));
        radioReadout(out, ModBlocks.RBMK_INDICATOR.get(), ModItems.COIL_TUNGSTEN.get(), false, "indicator");
        radioReadout(out, ModBlocks.RBMK_GRAPH.get(), ModItems.CRT_DISPLAY.get(), false, "graph");
        radioReadout(out, ModBlocks.RBMK_NUMITRON.get(), ModItems.CIRCUIT_NUMITRON.get(), true, "numitron");
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CIRCUIT_NUMITRON.get(), 3)
                .pattern("G").pattern("W").pattern("C")
                .define('G', tag("glass_panes")).define('W', ModItems.COIL_TUNGSTEN.get())
                .define('C', ModItems.PLATE_COPPER.get())
                .unlockedBy("has_coil", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.COIL_TUNGSTEN.get()))
                .save(out, id("numitron_circuit"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.RADIO_TORCH_SENDER.get(), 4)
                .pattern("G").pattern("R").pattern("Q")
                .define('G', Items.GLOWSTONE_DUST).define('R', Blocks.REDSTONE_TORCH).define('Q', Items.QUARTZ)
                .unlockedBy("has_torch", InventoryChangeTrigger.TriggerInstance.hasItems(Blocks.REDSTONE_TORCH))
                .save(out, id("radio_sender"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.RBMK_LEVER.get())
                .pattern("R").pattern("C").pattern("B")
                .define('R', ModBlocks.RADIO_TORCH_SENDER.get()).define('C', tag("ingots/copper"))
                .define('B', ModBlocks.RBMK_DISPLAY_BLANK.get())
                .unlockedBy("has_sender", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RADIO_TORCH_SENDER.get()))
                .save(out, id("radio_lever"));
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.RBMK_KEYPAD.get())
                .pattern("R").pattern("C").pattern("B")
                .define('R', ModBlocks.RADIO_TORCH_SENDER.get()).define('C', ModItems.VACUUM_TUBE.get())
                .define('B', ModBlocks.RBMK_DISPLAY_BLANK.get())
                .unlockedBy("has_sender", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RADIO_TORCH_SENDER.get()))
                .save(out, id("radio_keypad"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModBlocks.RBMK_STORAGE.get())
                .requires(ModBlocks.RBMK_BLANK.get()).requires(ModItems.CRATE_STEEL.get(), 2)
                .unlockedBy("has_column", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RBMK_BLANK.get())).save(out, id("storage"));
        upgrade(out, ModItems.RBMK_LID.get(), Blocks.STONE_BRICKS, Items.IRON_INGOT, 4);
        upgrade(out, ModItems.RBMK_LID_GLASS.get(), ModItems.RBMK_LID.get(), Blocks.GLASS, 1);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.RBMK_FUEL_EMPTY.get())
                .pattern("S S").pattern("S S").pattern(" S ").define('S', tag("ingots/zirconium"))
                .unlockedBy("has_iron", InventoryChangeTrigger.TriggerInstance.hasItems(Items.IRON_INGOT)).save(out, id("empty_rod"));
        fuel(out, ModItems.RBMK_PELLET_LEU235.get(), ModItems.RBMK_FUEL_LEU235.get(), ingot(ModIngots.URANIUM235), 1, ingot(ModIngots.URANIUM238), 3);
        fuel(out, ModItems.RBMK_PELLET_HEU235.get(), ModItems.RBMK_FUEL_HEU235.get(), ingot(ModIngots.URANIUM235), 3, ingot(ModIngots.URANIUM238), 1);
        fuel(out, ModItems.RBMK_PELLET_LEP.get(), ModItems.RBMK_FUEL_LEP.get(), ingot(ModIngots.PLUTONIUM239), 1, ingot(ModIngots.URANIUM238), 3);
        fuel(out, ModItems.RBMK_PELLET_HEP.get(), ModItems.RBMK_FUEL_HEP.get(), ingot(ModIngots.PLUTONIUM239), 3, ingot(ModIngots.URANIUM238), 1);
        fuel(out, ModItems.RBMK_PELLET_MOX.get(), ModItems.RBMK_FUEL_MOX.get(), ingot(ModIngots.PLUTONIUM239), 2, ingot(ModIngots.URANIUM238), 2);
        // Complete original Pu241 cycle: source billets are obtained from real
        // typed Pu239/Pu240 waste separation, never an old ambiguous pellet.
        provenCycle(out, RBMKFuelCycle.Kind.HEP241);
        provenCycle(out, RBMKFuelCycle.Kind.MEP);
        provenCycle(out, RBMKFuelCycle.Kind.BALEFIRE);
        provenCycle(out, RBMKFuelCycle.Kind.DRX);
        for (int stage = 0; stage < 5; stage++) {
            mepSeparation(out, stage, false);
            mepSeparation(out, stage, true);
            balefireSeparation(out, stage);
        }
        spentFuelHandling(out);
        // Recycled rods yield tiny waste portions. Without packing, those
        // portions could never supply the existing Custom Nuke dirty module.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.NUCLEAR_WASTE.get())
                .requires(ModItems.NUCLEAR_WASTE_TINY.get(), 9)
                .unlockedBy("has_waste", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUCLEAR_WASTE_TINY.get())).save(out, id("pack_waste"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.NUCLEAR_WASTE_TINY.get(), 9)
                .requires(ModItems.NUCLEAR_WASTE.get())
                .unlockedBy("has_waste", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUCLEAR_WASTE.get())).save(out, id("unpack_waste"));
        irradiation(out, "lithium_dust", "dusts/lithium", null, 1000);
        irradiation(out, "lithium_tiny", "hbm_m:lithium_powder_tiny", null, 100);
        irradiation(out, "gold", "ingots/gold", ingot(ModIngots.AU198), 0);
        irradiation(out, "thorium", "ingots/thorium", ingot(ModIngots.THORIUM_FUEL), 0);
    }
    private static void radioReadout(Consumer<FinishedRecipe> out, ItemLike block, ItemLike component, boolean triple, String key) {
        var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, block);
        if (triple) recipe.pattern(" R ").pattern("CCC").pattern(" B ");
        else recipe.pattern("R").pattern("C").pattern("B");
        recipe.define('R', ModBlocks.RADIO_TORCH_RECEIVER.get()).define('C', component)
                .define('B', ModBlocks.RBMK_DISPLAY_BLANK.get())
                .unlockedBy("has_receiver", InventoryChangeTrigger.TriggerInstance.hasItems(ModBlocks.RADIO_TORCH_RECEIVER.get()))
                .save(out, id(key));
    }

    private static Item ingot(ModIngots material) { return ModItems.getIngot(material).get(); }
    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path)); }
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/" + name); }
    private static String name(ItemLike item) { return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath(); }
    private static void upgrade(Consumer<FinishedRecipe> out, ItemLike output, ItemLike base, ItemLike component, int count) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, output).requires(base).requires(component, count)
                .unlockedBy("has_base", InventoryChangeTrigger.TriggerInstance.hasItems(base)).save(out, id(name(output)));
    }
    private static void fuel(Consumer<FinishedRecipe> out, Item pellet, Item rod, Item fissile, int a, Item fertile, int b) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, pellet).requires(fissile, a).requires(fertile, b)
                .unlockedBy("has_fissile", InventoryChangeTrigger.TriggerInstance.hasItems(fissile)).save(out, id(name(pellet)));
        var kind = java.util.Arrays.stream(RBMKFuelCycle.Kind.values()).filter(k -> k.rod.equals(name(rod))).findFirst().orElseThrow();
        // Preserve old mixed/raw-pellet inventory as an explicitly unproven
        // alternative, never reinterpret it as original pure isotope fuel.
        fuelCycle(out, kind, RBMKFuelCycleRecipe.Mode.LEGACY_ASSEMBLE, "legacy_assemble_" + name(rod));
        provenCycle(out, kind);
    }
    private static void provenCycle(Consumer<FinishedRecipe> out, RBMKFuelCycle.Kind kind) {
        fuelCycle(out, kind, kind.upgradesFromRod() ? RBMKFuelCycleRecipe.Mode.UPGRADE : RBMKFuelCycleRecipe.Mode.ASSEMBLE, kind.rod);
        if (kind != RBMKFuelCycle.Kind.BALEFIRE && kind != RBMKFuelCycle.Kind.DRX)
            fuelCycle(out, kind, RBMKFuelCycleRecipe.Mode.LEGACY_RECYCLE, "recycle_" + kind.rod);
        fuelCycle(out, kind, RBMKFuelCycleRecipe.Mode.DISASSEMBLE, "disassemble_" + kind.rod);
    }
    private static void spentFuelHandling(Consumer<FinishedRecipe> out) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ROD_EMPTY.get(), 16)
                .pattern("SSS").pattern("L L").pattern("SSS")
                .define('S', tag("plates/steel")).define('L', tag("plates/lead"))
                .unlockedBy("has_lead", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PLATE_LEAD.get()))
                .save(out, id("rod_empty"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ROD_QUAD_EMPTY.get())
                .requires(ModItems.ROD_EMPTY.get(), 4)
                .unlockedBy("has_rod", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.ROD_EMPTY.get()))
                .save(out, id("rod_quad_empty"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MACHINE_WASTE_DRUM.get())
                .pattern("LRL").pattern("BRB").pattern("LRL")
                .define('L', tag("ingots/lead")).define('R', ModItems.ROD_QUAD_EMPTY.get()).define('B', Blocks.IRON_BARS)
                .unlockedBy("has_rod", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.ROD_QUAD_EMPTY.get()))
                .save(out, id("spent_fuel_pool"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.REACHER.get())
                .pattern("BIB").pattern("P P").pattern("B B")
                .define('B', ModItems.BOLT_TUNGSTEN.get()).define('I', tag("ingots/tungsten")).define('P', tag("ingots/rubber"))
                .unlockedBy("has_tungsten", InventoryChangeTrigger.TriggerInstance.hasItems(ingot(ModIngots.TUNGSTEN)))
                .save(out, id("reacher"));
    }
    private static void balefireSeparation(Consumer<FinishedRecipe> out, int stage) {
        out.accept(new FinishedRecipe() {
            public void serializeRecipeData(JsonObject json) {
                JsonArray inputs = new JsonArray();
                inputs.add(itemEntry(RBMKFuelCycle.pelletPath(RBMKFuelCycle.Kind.BALEFIRE, stage, false)));
                json.add("item_inputs", inputs);
                json.addProperty("dissolved_amount", 400);
                json.addProperty("consumed_amount", 100);
                json.addProperty("wavelength", "UV");
                JsonArray outputs = new JsonArray();
                outputs.add(weighted("balefire_powder", 90 - 20 * stage));
                outputs.add(weighted("nuclear_waste_tiny", 10 + 20 * stage));
                json.add("outputs", outputs);
            }
            public ResourceLocation getId() { return ResourceLocation.fromNamespaceAndPath("hbm_m", "silex/pellet_balefire_" + stage); }
            public RecipeSerializer<?> getType() { return SilexRecipe.Serializer.INSTANCE; }
            public JsonObject serializeAdvancement() { return null; }
            public ResourceLocation getAdvancementId() { return null; }
        });
    }
    private static void mepSeparation(Consumer<FinishedRecipe> out, int stage, boolean xenon) {
        // Original MEP separation recovers reactor-grade mix or typed Pu-239/Pu-240 waste.
        out.accept(new FinishedRecipe() {
            public void serializeRecipeData(JsonObject json) {
                JsonArray inputs = new JsonArray();
                inputs.add(itemEntry(RBMKFuelCycle.pelletPath(RBMKFuelCycle.Kind.MEP, stage, xenon)));
                json.add("item_inputs", inputs);
                json.addProperty("dissolved_amount", 600);
                json.addProperty("consumed_amount", 100);
                json.addProperty("wavelength", "IR");
                JsonArray outputs = new JsonArray();
                if (xenon) outputs.add(weighted("xe135_powder_tiny", 1));
                outputs.add(weighted("nugget_pu_mix", 85 - 20 * stage - (xenon ? 1 : 0)));
                outputs.add(weighted("nuclear_waste_short_tiny_pu239", 10 + 10 * stage));
                outputs.add(weighted("nuclear_waste_short_tiny_pu240", 5 + 5 * stage));
                json.add("outputs", outputs);
            }
            public ResourceLocation getId() { return ResourceLocation.fromNamespaceAndPath("hbm_m", "silex/pellet_mep_" + stage + (xenon ? "_xenon" : "")); }
            public RecipeSerializer<?> getType() { return SilexRecipe.Serializer.INSTANCE; }
            public JsonObject serializeAdvancement() { return null; }
            public ResourceLocation getAdvancementId() { return null; }
        });
    }
    private static JsonObject itemEntry(String path) {
        JsonObject json = new JsonObject();
        json.addProperty("item", "hbm_m:" + path);
        json.addProperty("count", 1);
        return json;
    }
    private static JsonObject weighted(String path, int weight) {
        JsonObject json = itemEntry(path);
        json.addProperty("weight", weight);
        return json;
    }
    private static void fuelCycle(Consumer<FinishedRecipe> out, RBMKFuelCycle.Kind kind, RBMKFuelCycleRecipe.Mode mode, String path) {
        out.accept(new FinishedRecipe() {
            public void serializeRecipeData(JsonObject json) { json.addProperty("fuel", kind.id()); json.addProperty("mode", mode.name().toLowerCase(java.util.Locale.ROOT)); }
            public ResourceLocation getId() { return id(path); }
            public RecipeSerializer<?> getType() { return RBMKFuelCycleRecipe.Serializer.INSTANCE; }
            public JsonObject serializeAdvancement() { return null; }
            public ResourceLocation getAdvancementId() { return null; }
        });
    }
    private static void irradiation(Consumer<FinishedRecipe> out, String name, String tag, Item result, int gas) {
        out.accept(new FinishedRecipe() {
            public void serializeRecipeData(JsonObject json) {
                JsonObject input = new JsonObject();
                input.addProperty(tag.contains(":") ? "item" : "tag", tag.contains(":") ? tag : "forge:" + tag);
                json.add("ingredient", input);
                json.addProperty("neutrons", 10000);
                if (result != null) { JsonObject r = new JsonObject(); r.addProperty("item", BuiltInRegistries.ITEM.getKey(result).toString()); json.add("result", r); }
                if (gas > 0) { JsonObject f = new JsonObject(); f.addProperty("fluid", "hbm_m:tritium"); f.addProperty("amount", gas); json.add("fluid", f); }
            }
            public ResourceLocation getId() { return id("irradiation/" + name); }
            public RecipeSerializer<?> getType() { return RBMKIrradiationRecipe.Serializer.INSTANCE; }
            public JsonObject serializeAdvancement() { return null; }
            public ResourceLocation getAdvancementId() { return null; }
        });
    }
}
