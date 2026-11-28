package com.hbm_m.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.item.ModItemAliases;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.CreativeModeTabEventHandler;
import com.hbm_m.main.ForgeItemAliasHandler;
import com.hbm_m.recipe.AssemblerRecipe;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ItemAliasGameTests {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("hbm_m", path); }

    @GameTest(template = "empty", batch = "item_aliases")
    public static void legacyStacksAndRecipeInputsResolveWithoutDuplicatedEntries(GameTestHelper h) {
        h.assertTrue(ModItemAliases.entries().size() == 46, "Expected 44 retired duplicates and two old spellings");
        for (var alias : ModItemAliases.entries().entrySet()) {
            var item = alias.getValue().get();
            h.assertTrue(!BuiltInRegistries.ITEM.keySet().contains(alias.getKey()), "Alias is still a separately registered item: " + alias.getKey());
            h.assertTrue(BuiltInRegistries.ITEM.get(alias.getKey()) == item, "Legacy registry lookup failed: " + alias.getKey());
            var stack = new ItemStack(item, 7);
            stack.getOrCreateTag().putLong("energy", 123456789012L);
            stack.getOrCreateTag().putString("migration_marker", "preserve custom data");
            if (item instanceof ArmorItem) stack.setDamageValue(17);
            var saved = stack.save(new net.minecraft.nbt.CompoundTag());
            saved.putString("id", alias.getKey().toString());
            var restored = ItemStack.of(saved);
            h.assertTrue(ItemStack.matches(restored, stack), "Alias migration lost count/damage/NBT: " + alias.getKey());
            h.assertTrue(restored.save(new net.minecraft.nbt.CompoundTag()).getString("id").equals(alias.getValue().getId().toString()), "Saved stack did not normalize to canonical ID");
            var input = new JsonObject(); input.addProperty("item", alias.getKey().toString());
            h.assertTrue(Ingredient.fromJson(input).test(stack), "Old datapack item ingredient no longer matches: " + alias.getKey());
        }
        h.assertTrue(ModItems.MAN_CORE.get() == ModItems.FAT_MAN_CORE.get()
                && ModItems.MAN_IGNITER.get() == ModItems.FAT_MAN_IGNITER.get(), "Bomb fields still return different items");
        h.assertTrue(ModItems.DNS_HELMET.get() instanceof ArmorItem, "Retired armor placeholder did not become usable armor");
        h.assertTrue(ModItems.RBMK_FUEL_HEP_ALT.get() == ModItems.RBMK_FUEL_HEP.get(),
                "Legacy HEP-239 did not resolve to the craftable reactor rod");
        h.assertTrue(ModItems.PLATE_POLYMER.get() == ModItems.INSULATOR.get()
                && ModItems.INGOT_ALUMINIUM.get() == ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.ALUMINUM).get(),
                "Published material duplicates did not collapse to the working recipe items");
        var polymerPlates = net.minecraft.tags.ItemTags.create(ResourceLocation.fromNamespaceAndPath("forge", "plates/polymer"));
        h.assertTrue(new ItemStack(ModItems.INSULATOR.get()).is(polymerPlates),
                "Consolidation emptied the material tag used by the Solinium assembler recipe");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "item_aliases")
    public static void savedWorldMappingsRemapOnlyExplicitOwnedNames(GameTestHelper h) throws Exception {
        List<MissingMappingsEvent.Mapping<?>> mappings = new ArrayList<>();
        for (var old : ModItemAliases.entries().keySet()) mappings.add(new MissingMappingsEvent.Mapping<Item>(ForgeRegistries.ITEMS, ForgeRegistries.ITEMS, old, 50000));
        mappings.add(new MissingMappingsEvent.Mapping<Item>(ForgeRegistries.ITEMS, ForgeRegistries.ITEMS, id("unrelated_missing"), 50001));
        mappings.add(new MissingMappingsEvent.Mapping<Item>(ForgeRegistries.ITEMS, ForgeRegistries.ITEMS, ResourceLocation.fromNamespaceAndPath("another_mod", "man_core"), 50002));
        ForgeItemAliasHandler.remapMissingItems(new MissingMappingsEvent(Registries.ITEM, ForgeRegistries.ITEMS, mappings));
        // Forge exposes remap() but no public getters for its resulting action.
        // Inspect the Forge 47.4.20 fixture here only; production code uses public APIs.
        var action = MissingMappingsEvent.Mapping.class.getDeclaredField("action"); action.setAccessible(true);
        var target = MissingMappingsEvent.Mapping.class.getDeclaredField("target"); target.setAccessible(true);
        for (var mapping : mappings) {
            var canonical = ModItemAliases.entries().get(mapping.getKey());
            h.assertTrue(action.get(mapping) == (canonical == null ? MissingMappingsEvent.Action.DEFAULT : MissingMappingsEvent.Action.REMAP), "Wrong mapping action: " + mapping.getKey());
            if (canonical != null) h.assertTrue(target.get(mapping) == canonical.get(), "Wrong save migration target");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "item_aliases")
    public static void bombRecipesDefinitionsAndCreativeEntriesUseCanonicalComponents(GameTestHelper h) {
        var legacyDefinition = new JsonObject();
        legacyDefinition.addProperty("format_version", 1);
        legacyDefinition.addProperty("radius_config", "manRadius");
        var legacyComponents = new JsonArray();
        legacyComponents.add("hbm_m:man_core");
        legacyDefinition.add("components", legacyComponents);
        var normalized = BombDefinition.fromJson(id("legacy_alias_fixture"), legacyDefinition);
        h.assertTrue(normalized.fixedComponents().get(0).get(0).equals(id("fat_man_core")), "Old bomb datapack component ID was not normalized");
        h.assertTrue(normalized.evaluate(new SimpleContainer(new ItemStack(ModItems.FAT_MAN_CORE.get()))).ready(), "Old bomb datapack no longer accepts the canonical core");
        for (var path : List.of("man_core", "mancore", "manigniter", "fat_man_igniter")) {
            var recipe = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();
            var expected = path.contains("igniter") ? ModItems.FAT_MAN_IGNITER.get() : ModItems.FAT_MAN_CORE.get();
            h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(expected), "Assembler still produces obsolete bomb component: " + path);
        }
        for (var name : List.of("fat_man", "ivy_mike", "tsar_bomba")) {
            var definition = BombDefinitionManager.require(id(name));
            var inventory = new SimpleContainer(definition.slotCount());
            for (int slot = 0; slot < definition.slotCount(); slot++) {
                var required = definition.fixedComponents().get(slot).get(0);
                var stack = new ItemStack(BuiltInRegistries.ITEM.get(required));
                if (stack.is(ModItems.FAT_MAN_CORE.get())) {
                    var saved = stack.save(new net.minecraft.nbt.CompoundTag()); saved.putString("id", "hbm_m:man_core"); stack = ItemStack.of(saved);
                }
                inventory.setItem(slot, stack);
            }
            h.assertTrue(definition.evaluate(inventory).ready(), "Migrated core cannot assemble bomb: " + name);
        }
        var seen = new HashSet<String>();
        CreativeModeTabEventHandler.populateNukeTab((stack, visibility) -> {
            var key = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + stack.getTag();
            h.assertTrue(seen.add(key), "Duplicate nuclear creative-tab entry: " + key);
        });
        h.succeed();
    }
}
