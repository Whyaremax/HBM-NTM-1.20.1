"""Legacy registry helpers must not hide whole porting targets from the ledger."""
from pathlib import Path
import tempfile
import unittest

from generate_parity_ledger import registry_ids, modern_registry_ids, call_entries, CRACKING_ROW_PATTERN, COKER_ROW_PATTERN, MIXER_ROW_PATTERN, BLAST_ROW_PATTERN, PRESS_ROW_PATTERN


class RegistryDiscoveryTest(unittest.TestCase):
    def test_particle_capsule_helper_preserves_published_ids(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "src/main/java/com/hbm_m/item/ModItems.java"
            source.parent.mkdir(parents=True)
            source.write_text('public static final RegistrySupplier<Item> PARTICLE_DARK = registerParticleCapsule("dark");\n'
                              '// public static final RegistrySupplier<Item> GHOST = registerParticleCapsule("ghost");\n')
            self.assertEqual({"particle_dark"}, modern_registry_ids(root, "item"))

    def test_blast_source_constants_are_not_hidden_behind_generic_add_recipe_helper(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "BlastFurnaceRecipes.java"
            source.write_text("addRecipe(IRON, ANY_COKE, steel);\n"
                              " addRecipe(IRON.ore(), ANY_COKE, steel3);\n"
                              "addRecipe(ModItems.canister_empty, COAL, oil);\n"
                              "addRecipe(new ComparableStack(ModItems.canister_full), slime, napalm);\n"
                              "// addRecipe(GHOST, fake, item);\n"
                              "addRecipe(input1, input2, output);\n")
            self.assertEqual(4, len(call_entries(root, [source], "recipe", [BLAST_ROW_PATTERN])))

    def test_press_source_stamp_families_exclude_configured_lowercase_helper(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "PressRecipes.java"
            source.write_text("makeRecipe(StampType.FLAT, coke, graphite);\n"
                              " makeRecipe(StampType.WIRE, material, wire);\n"
                              "// makeRecipe(StampType.FLAT, ghost, fake);\n"
                              "makeRecipe(stamp, input, output);\n")
            self.assertEqual(2, len(call_entries(root, [source], "recipe", [PRESS_ROW_PATTERN])))

    def test_actual_mixer_direct_fluid_rows_exclude_comments_and_generic_helper(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "MixerRecipes.java"
            source.write_text("register(Fluids.EGG, eggRecipe);\n"
                              " register(Fluids.FISHOIL, fishRecipe);\n"
                              "// register(Fluids.GHOST, fake);\n"
                              "register(fluid, configuredRecipe);\n")
            self.assertEqual(2, len(call_entries(root, [source], "recipe", [MIXER_ROW_PATTERN])))

    def test_actual_coker_file_defaults_include_typed_helpers_not_dynamic_insertions(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "CokerRecipes.java"
            source.write_text(" registerAuto(HEAVYOIL, OIL_COKER);\n"
                              "registerSFAuto(WOODOIL, 340000L, charcoal, GAS_COKER);\n"
                              "registerRecipe(Fluids.WATZ, 4000, mud, null);\n"
                              "// registerAuto(GHOST, fake);\n"
                              "registerRecipe(fluid, amount, item, byproduct);\n"
                              "registerSFAuto(input, 820000L, coke, type);\n")
            rows = call_entries(root, [source], "recipe", [COKER_ROW_PATTERN])
            self.assertEqual(3, len(rows))
            self.assertEqual([row["legacy_source"] for row in rows], ["CokerRecipes.java"] * 3)

    def test_actual_cracking_map_rows_are_not_hidden_behind_the_nei_helper(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "CrackingRecipes.java"
            source.write_text("cracking.put(Fluids.OIL,\n new Pair(left, right));\n"
                              "// cracking.put(Fluids.GHOST, fake);\n"
                              " cracking.put(Fluids.BITUMEN, new Pair(left, right));\n"
                              "cracking.put(input, dynamicConfigValue);\n")
            rows = call_entries(root, [root], "recipe", [CRACKING_ROW_PATTERN])
            self.assertEqual(2, len(rows))
            self.assertTrue(all(row["category"] == "recipe" for row in rows))

    def discover(self, code, call="registerBlock"):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "ModBlocks.java"
            path.write_text(code)
            return registry_ids(path, call)

    def test_direct_and_helper_registrations_include_factory_not_helper_parameter(self):
        self.assertEqual(self.discover("""
            public static Block old_machine;
            public static Block machine_chemical_factory;
            void init() { GameRegistry.registerBlock(old_machine, "old"); register(machine_chemical_factory); }
            private static void register(Block b) { GameRegistry.registerBlock(b, b.getUnlocalizedName()); }
        """), ["machine_chemical_factory", "old_machine"])

    def test_comments_and_string_examples_do_not_become_registry_entries(self):
        self.assertEqual(self.discover('''
            public static Block real;
            public static Block ghost;
            // register(ghost);
            /* GameRegistry.registerBlock(ghost, "example"); */
            String example = "register(ghost); https://example.invalid";
            void init() { register(real, ItemBlockBase.class); }
        '''), ["real"])

    def test_item_direct_registration_ignores_method_local_items(self):
        self.assertEqual(self.discover('''
            public static final Item real = new Item();
            void init(Item temporary) { GameRegistry.registerItem(real, "real"); GameRegistry.registerItem(temporary, "x"); }
        ''', "registerItem"), ["real"])
