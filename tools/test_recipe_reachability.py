"""Contract tests for graph logic; python3 -m unittest discover -s tools -p 'test_recipe*.py'."""
import json
import re
from pathlib import Path
import tempfile
import unittest

from audit_recipe_reachability import Audit, Recipe, Requirement, WORKING_HEAT_SOURCES, node, strongly_connected_cycles


class ReachabilityTest(unittest.TestCase):
    def test_meteor_battery_source_requires_real_harvest_and_pickaxe(self):
        for observed, has_pick in ((True, True), (False, True), (True, False)):
            audit = self.audit(["minecraft:iron_pickaxe"] if has_pick else [], runtime={
                "items": {"minecraft:iron_pickaxe": 1, "hbm_m:meteor_polished": 64},
                "worldgen_settings": {"meteor_vault_polished_meteor": observed},
            })
            audit.collect()
            audit.solve()
            meteor = node("item", "hbm_m:meteor_polished")
            self.assertNotIn(meteor, audit.seeds)
            self.assertEqual(meteor in audit.reachable, observed and has_pick)

    def test_armor_polish_is_loot_only_when_weaponsmith_pool_is_loaded(self):
        for present in (False, True):
            audit = self.audit(runtime={
                "items": {"hbm_m:armor_polish": 1},
                "worldgen_settings": {"weaponsmith_armor_polish": present},
            })
            audit.collect()
            audit.solve()
            self.assertEqual("item:hbm_m:armor_polish" in audit.seeds, present)

    def test_ajro_recolor_requires_ajr_and_both_dyes(self):
        armor, red, black, painted = ("hbm_m:ajr_boots", "minecraft:red_dye", "minecraft:black_dye", "hbm_m:ajro_boots")
        recipe_id = "hbm_m:armor/ajro_boots"
        for missing in (None, armor, red, black):
            audit = self.audit([item for item in (armor, red, black) if item != missing], runtime={
                "items": dict.fromkeys((armor, red, black, painted), 64),
                "tags": {"forge:dyes/red": [red], "forge:dyes/black": [black]},
                "loaded_recipe_ids": [recipe_id],
            })
            audit.recipes = [audit.parse_recipe(recipe_id, {
                "type": "hbm_m:ajro_recolor",
                "ingredients": [{"item": armor}, {"tag": "forge:dyes/red"}, {"tag": "forge:dyes/black"}],
                "result": {"item": painted},
            }, "repaint-fixture")]
            audit.collect()
            audit.solve()
            self.assertEqual(node("item", painted) in audit.reachable, missing is None)

    def test_boxcars_uses_a_reusable_book_and_only_observed_vault_loot(self):
        book, stamp, pellet, ingot, output = (
            "hbm_m:book_of_", "hbm_m:stamp_book_1", "hbm_m:pellet_charged",
            "hbm_m:dineutronium_ingot", "hbm_m:electronium_ingot",
        )
        recipe_id = "hbm_m:boxcars/electronium"
        for enabled in (False, True):
            runtime = {
                "items": dict.fromkeys((book, stamp, pellet, ingot, output), 64),
                "loaded_recipe_ids": [recipe_id],
                "worldgen_settings": {"meteor_vault_loot": [book, stamp, output] if enabled else []},
            }
            audit = self.audit([pellet, ingot], runtime=runtime)
            audit.require_machines = True
            audit.manifest["machines"] = {"hbm_m:boxcars": {
                "item": book, "facility_items": {book: 1}, "item_inputs": 4, "item_outputs": 1,
            }}
            recipe = audit.parse_recipe(recipe_id, {
                "type": "hbm_m:boxcars", "ingredients": [{"item": item} for item in (pellet, pellet, ingot, ingot)],
                "result": {"item": output},
            }, "book-fixture")
            audit.recipes = [recipe]
            audit.collect()
            audit.solve()
            self.assertEqual(node("item", output) in audit.reachable, enabled)
            self.assertEqual(node("item", stamp) in audit.seeds, enabled)
            self.assertNotIn(node("item", output), audit.seeds)
            self.assertEqual([req.kind for req in recipe.inputs], ["item"] * 4 + ["facility"])

    def test_tomb_scrap_requires_registered_world_source_real_loot_and_tool(self):
        for enabled, has_loot, has_tool in ((True, True, True), (False, True, True), (True, False, True), (True, True, False)):
            runtime = {"items": {"minecraft:diamond_pickaxe": 1, "hbm_m:ancient_scrap": 64},
                       "worldgen_settings": {"ancient_tomb_harvest": enabled}, "recipes": [{
                           "id": "test:loot", "type": "hbm_m:ancient_tomb_harvest",
                           "inputs": [{"kind": "state", "alternatives": ["hbm_m:natural_ancient_tomb"]},
                                      {"kind": "facility", "alternatives": ["minecraft:diamond_pickaxe"]}],
                           "outputs": [{"kind": "item", "id": "hbm_m:ancient_scrap", "count": 1}]}]}
            audit = self.audit(["minecraft:diamond_pickaxe"] if has_tool else [], runtime=runtime)
            if has_loot:
                audit.documents = {"data/hbm_m/loot_tables/blocks/ancient_scrap.json": (
                    {"pools": [{"entries": [{"type": "minecraft:item", "name": "hbm_m:ancient_scrap"}]}]}, "tomb-fixture")}
            audit.collect()
            audit.solve()
            self.assertEqual("item:hbm_m:ancient_scrap" in audit.reachable, enabled and has_loot and has_tool)
            self.assertNotIn("item:hbm_m:ancient_scrap", audit.seeds)

    def test_world_water_bucket_requires_real_empty_bucket_and_water(self):
        for bucket, water in ((True, True), (False, True), (True, False)):
            audit = self.audit(["minecraft:bucket"] if bucket else [])
            audit.manifest["vanilla_water_bucket_action"] = True
            if water:
                audit.manifest["sources"].append({"node": "fluid:minecraft:water", "reason": "source block"})
            audit.collect()
            audit.solve()
            self.assertEqual("item:minecraft:water_bucket" in audit.reachable, bucket and water)
            self.assertNotIn("item:minecraft:water_bucket", audit.seeds)

    def test_matching_sapling_requires_actual_declared_leaf_source_and_real_loot_entry(self):
        loot = {"pools": [{"entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "minecraft:oak_leaves"},
            {"type": "minecraft:item", "name": "minecraft:oak_sapling"},
            {"type": "minecraft:item", "name": "hbm_m:wood_ash_powder"}]}]}]}
        name = "data/minecraft/loot_tables/blocks/oak_leaves.json"
        for declared, actual in ((True, True), (True, False), (False, True)):
            audit = self.audit(["minecraft:oak_leaves"] if declared else [], runtime={"items": {
                "minecraft:oak_leaves":64,"minecraft:oak_sapling":64,"hbm_m:wood_ash_powder":64}})
            audit.documents = {name: (loot if actual else {"pools": []}, "actual-leaf-fixture")}
            audit.collect()
            self.assertEqual("item:minecraft:oak_sapling" in audit.seeds, declared and actual)
            self.assertNotIn("item:hbm_m:wood_ash_powder", audit.seeds)
            self.assertNotIn("item:minecraft:spruce_sapling", audit.seeds)

    def test_mixer_separate_output_capacity_never_expands_its_real_input_tanks(self):
        manifest=json.loads((Path(__file__).parent/"recipe_audit_sources.json").read_text())
        manifest["sources"]=[{"node":n,"reason":"fixture"} for n in ("fluid:test:feed","item:hbm_m:mixer")]
        for feed,output,valid in ((16000,24000,True),(16001,24000,False),(16000,24001,False)):
            runtime={"items":{"hbm_m:mixer":64},"fluids":["test:feed","test:product"],"recipes":[
                {"id":"test:mixer","type":"hbm_m:mixer","inputs":[{"kind":"fluid","alternatives":["test:feed"],"count":feed}],
                 "outputs":[{"kind":"fluid","id":"test:product","count":output}]}]}
            audit=Audit(manifest,runtime,require_machines=True);audit.collect();audit.solve()
            self.assertEqual(not bool(audit.recipes[0].issues),valid)
            self.assertEqual("fluid:test:product" in audit.reachable,valid)

    def test_combination_compatibility_fluid_is_consumed_not_an_unpaid_output(self):
        audit=self.audit(["test:ore"])
        recipe=audit.parse_recipe("test:combo",{"type":"hbm_m:combination_oven","ingredient":{"item":"test:ore"},
            "result":{"item":"test:out"},"fluid":{"fluid":"test:acid","amount":250}},"fixture")
        audit.recipes=[recipe];audit.collect();audit.solve()
        self.assertEqual(recipe.status,"unresolved")
        self.assertNotIn("fluid:test:acid",recipe.outputs)
        self.assertTrue(any("fluid:test:acid" in requirement.choices for requirement in recipe.inputs))

    def test_combination_pyrolysis_outputs_gas_and_requires_a_physical_heat_source(self):
        for source in (None,*WORKING_HEAT_SOURCES,"test:unrelated_casing"):
            heated=source in WORKING_HEAT_SOURCES
            audit=self.audit(["test:ore"]+([source] if source else []));audit.require_machines=True
            recipe=audit.parse_recipe("test:pyrolysis",{"type":"hbm_m:combination_oven","ingredient":{"item":"test:ore"},
                "result":{"item":"test:out"},"fluid_output":{"fluid":"test:gas","amount":50},"heat":20000},"fixture")
            audit.recipes=[recipe];audit.collect();audit.solve()
            self.assertEqual(recipe.status,"reachable" if heated else "unresolved")
            self.assertEqual(recipe.outputs["fluid:test:gas"],50)
            self.assertFalse(any("fluid:test:gas" in requirement.choices for requirement in recipe.inputs))
            facility=[requirement for requirement in recipe.inputs if requirement.kind=="facility"]
            self.assertEqual(len(facility),1)
            self.assertEqual(facility[0].choices,{node("item",source) for source in WORKING_HEAT_SOURCES})
            self.assertEqual(facility[0].count,1)
            self.assertIn("supply",facility[0].label)

    def test_combination_optional_outputs_keep_explicit_thermal_heat_dependency(self):
        for solid,fluid in ((True,False),(False,True),(True,True)):
            for source in (None,*WORKING_HEAT_SOURCES):
                audit=self.audit(["test:feed"]+([source] if source else []));audit.require_machines=True
                data={"type":"hbm_m:combination_oven","mode":"thermal","ingredient":{"item":"test:feed"},"heat":20000}
                if solid:data["result"]={"item":"test:out"}
                if fluid:data["fluid_output"]={"fluid":"test:gas","amount":100}
                recipe=audit.parse_recipe("test:thermal",data,"fixture");audit.recipes=[recipe];audit.collect();audit.solve()
                self.assertEqual(recipe.status,"reachable" if source else "unresolved")
                self.assertEqual("item:test:out" in recipe.outputs,solid)
                self.assertEqual("fluid:test:gas" in recipe.outputs,fluid)
                self.assertNotIn("item:minecraft:air",recipe.outputs)
        for mode in ("unknown","fluid_input_compat"):
            audit=self.audit(["test:feed"])
            data={"type":"hbm_m:combination_oven","mode":mode,"ingredient":{"item":"test:feed"},
                  "fluid_output":{"fluid":"test:gas","amount":100}}
            self.assertTrue(audit.parse_recipe("test:bad",data,"fixture").issues)

    def test_actual_coker_profile_requires_one_physical_heat_source_not_both_or_a_process_slot(self):
        for source in (None,*WORKING_HEAT_SOURCES,"test:unrelated_casing"):
            with self.subTest(source=source):
                manifest=json.loads((Path(__file__).parent/"recipe_audit_sources.json").read_text())
                inputs=["fluid:test:feed","item:hbm_m:coker"]+([node("item",source)] if source else [])
                manifest["sources"]=[{"node":value,"reason":"finite fixture source"} for value in inputs]
                runtime={"items":{"hbm_m:coker":64,**{source:64 for source in WORKING_HEAT_SOURCES},"test:unrelated_casing":64,"test:coke":64},
                    "fluids":["test:feed","test:gas"],"recipes":[{"id":"test:coking","type":"hbm_m:coking","power":0,
                    "inputs":[{"kind":"fluid","alternatives":["test:feed"],"count":100}],
                    "outputs":[{"kind":"item","id":"test:coke","count":1},{"kind":"fluid","id":"test:gas","count":50}]}]}
                audit=Audit(manifest,runtime,require_machines=True);audit.collect();audit.solve();recipe=audit.recipes[0]
                self.assertEqual(recipe.status,"reachable" if source in WORKING_HEAT_SOURCES else "unresolved")
                self.assertFalse(recipe.issues)
                facilities=[requirement for requirement in recipe.inputs if requirement.kind=="facility"]
                self.assertEqual(len(facilities),1)
                self.assertEqual(facilities[0].choices,{node("item",source) for source in WORKING_HEAT_SOURCES})
                self.assertEqual(facilities[0].count,1)
                self.assertFalse(any(requirement.kind=="item" for requirement in recipe.inputs))

    def test_facility_alternative_does_not_waive_the_machine_or_other_required_facilities(self):
        machines={"test:thermal":{"item":"test:oven","item_inputs":1,"facility_items":{"test:shield":4},
            "facility_item_alternatives":[["hbm_m:heatex","hbm_m:electric_heater"]]}}
        for machine,shield,source in ((False,True,True),(True,False,True),(True,True,False),(True,True,True)):
            sources=["test:feed"]+(["test:oven"] if machine else [])+(["test:shield"] if shield else [])+(["hbm_m:electric_heater"] if source else [])
            audit=self.audit(sources,machines=machines);audit.require_machines=True
            recipe=Recipe("test:heat","test:thermal","fixture",inputs=[Requirement({node("item","test:feed")},"feed")],
                outputs={node("item","test:out"):1},output_slots=[(node("item","test:out"),1)])
            audit.validate(recipe);audit.recipes=[recipe];audit.collect();audit.solve()
            self.assertEqual(recipe.status,"reachable" if machine and shield and source else "unresolved")
            self.assertFalse(recipe.issues)

    def test_unregistered_heat_alternative_is_not_invented_as_a_physical_source(self):
        machines={"test:thermal":{"facility_item_alternatives":[["hbm_m:heatex","hbm_m:electric_heater"]]}}
        for registered in (False,True):
            audit=self.audit(["hbm_m:electric_heater"],machines=machines,runtime={"items":{
                "test:out":64,"hbm_m:heatex":64,**({"hbm_m:electric_heater":64} if registered else {})}})
            audit.require_machines=True;recipe=Recipe("test:thermal","test:thermal","fixture",outputs={"item:test:out":1})
            audit.validate(recipe);audit.recipes=[recipe];audit.collect();audit.solve()
            self.assertEqual(recipe.status,"reachable" if registered else "unresolved")
            self.assertEqual("item:hbm_m:electric_heater" in recipe.inputs[0].choices,registered)

    def ash_audit(self, base=9600, kind="misc", heater="hbm_m:firebox", fuel=True, ashpit=True, container=False, change=None):
        manifest=json.loads((Path(__file__).parent/"recipe_audit_sources.json").read_text())
        sources=(["item:test:fuel"] if fuel else [])+([node("item",heater)] if heater else [])+(["item:hbm_m:ashpit"] if ashpit else [])
        manifest["sources"]=[{"node":source,"reason":"actual bounded fixture source"} for source in sources]
        threshold=manifest["solid_fuel_ash_threshold"];full,remainder=divmod(base,threshold)
        ash={"coal":"hbm_m:coal_ash_powder","wood":"hbm_m:wood_ash_powder","misc":"hbm_m:misc_ash_powder"}[kind]
        outputs=[{"kind":"item","id":ash,"count":full}] if full else []
        if container:outputs.append({"kind":"item","id":"minecraft:bucket","count":1})
        row={"id":"test:ash","type":"hbm_m:solid_fuel_ash","inputs":[{"kind":"item","alternatives":["test:fuel"],"count":1}],"outputs":outputs,
             "fuel_base_time":base,"ash_kind":kind,"ash_threshold":threshold,"ash_full_items":full,"ash_remainder_units":remainder,
             "container_item":"minecraft:bucket" if container else "","container_count":1 if container else 0,
             "sequential_ashpit_recovery":True,"ash_output_is_guaranteed_minimum":True,"power":0}
        if change:change(row)
        runtime={"items":{item:64 for item in ["test:fuel",ash,"minecraft:bucket","hbm_m:ashpit",*WORKING_HEAT_SOURCES]},"recipes":[row]}
        audit=Audit(manifest,runtime,require_machines=True);audit.collect();audit.solve();return audit,audit.recipes[0]

    def test_single_fuel_ash_requires_real_fuel_ashpit_and_one_combustion_heater_not_electricity(self):
        for heater in (None,*WORKING_HEAT_SOURCES):
            for fuel,ashpit in ((True,True),(False,True),(True,False)):
                with self.subTest(heater=heater,fuel=fuel,ashpit=ashpit):
                    audit,recipe=self.ash_audit(heater=heater,fuel=fuel,ashpit=ashpit)
                    usable=heater in {"hbm_m:firebox","hbm_m:heating_oven"} and fuel and ashpit
                    self.assertEqual(recipe.status,"reachable" if usable else "unresolved")
                    self.assertFalse(recipe.issues)
                    self.assertEqual(recipe.outputs,{"item:hbm_m:misc_ash_powder":4})
                    self.assertFalse(any("ash_powder" in source for source in audit.seeds))
                    self.assertEqual(len([req for req in recipe.inputs if req.kind=="item"]),1)
                    self.assertEqual(len([req for req in recipe.inputs if req.kind=="facility"]),2)

    def test_single_fuel_ash_keeps_full_batch_one_bounded_entry_and_container(self):
        for base,kind,full,remainder,container in ((2000,"coal",1,0,False),(9600,"misc",4,1600,False),
                (20000,"misc",10,0,True),(200000,"misc",100,0,False),(2147483647,"misc",1073741,1647,False)):
            with self.subTest(base=base):
                _,recipe=self.ash_audit(base=base,kind=kind,container=container)
                self.assertEqual(recipe.status,"reachable");self.assertFalse(recipe.issues)
                self.assertEqual(recipe.outputs["item:hbm_m:"+kind+"_ash_powder"],full)
                self.assertEqual(len(recipe.output_slots),1+int(container))
                self.assertEqual(recipe.outputs.get("item:minecraft:bucket",0),int(container))
                self.assertEqual(base,full*2000+remainder)
                self.assertTrue(recipe.whole_batch_outputs)

    def test_partial_or_corrupt_ash_source_cannot_become_a_free_item_or_hide_a_container(self):
        for base,change in ((100,None),(2000,lambda row:row.update(ash_full_items=2)),(9600,lambda row:row.update(ash_remainder_units=0)),
                (9600,lambda row:row.update(ash_threshold=1000)),(9600,lambda row:row.update(ash_kind="invented")),
                (9600,lambda row:row["inputs"][0].update(count=2)),(9600,lambda row:row["outputs"][0].update(count=5)),
                (9600,lambda row:row.update(container_item="minecraft:bucket",container_count=1)),
                (9600,lambda row:row.update(ash_output_is_guaranteed_minimum=False))):
            with self.subTest(base=base,change=change):
                audit,recipe=self.ash_audit(base=base,change=change)
                self.assertEqual(recipe.status,"invalid");self.assertTrue(recipe.issues)
                self.assertNotIn("item:hbm_m:misc_ash_powder",audit.reachable)

    def test_ash_threshold_manifest_matches_actual_machine_constant_without_seeding_outputs(self):
        root=Path(__file__).resolve().parents[1]
        manifest=json.loads((root/"tools/recipe_audit_sources.json").read_text())
        source=(root/"src/main/java/com/hbm_m/blockentity/machines/MachineAshpitBlockEntity.java").read_text()
        threshold=int(re.search(r"FUEL_ASH_THRESHOLD\s*=\s*([\d_]+)",source).group(1).replace("_",""))
        self.assertEqual(manifest["solid_fuel_ash_threshold"],threshold)
        self.assertFalse(any("ash_powder" in entry["node"] for entry in manifest["sources"]))

    def test_compressor_cooling_requires_a_real_pressure_one_intermediate(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        manifest["sources"] = [{"node": value, "reason": "fixture"} for value in
                               ("fluid:hbm_m:perfluoromethyl", "item:hbm_m:compressor")]
        compression = {"id": "test:compression", "type": "hbm_m:compressor", "power": 2500,
                       "inputs": [{"kind": "fluid", "alternatives": ["hbm_m:perfluoromethyl"], "count": 1000, "pressure": 0}],
                       "outputs": [{"kind": "fluid", "id": "hbm_m:perfluoromethyl", "count": 1000, "pressure": 1}]}
        cooling = {"id": "test:cooling", "type": "hbm_m:compressor", "power": 2500,
                   "inputs": [{"kind": "fluid", "alternatives": ["hbm_m:perfluoromethyl"], "count": 1000, "pressure": 1}],
                   "outputs": [{"kind": "fluid", "id": "hbm_m:perfluoromethyl_cold", "count": 1000, "pressure": 0}]}
        for staged in (False, True):
            runtime = {"items": {"hbm_m:compressor": 64}, "fluids": ["hbm_m:perfluoromethyl", "hbm_m:perfluoromethyl_cold"],
                       "recipes": ([compression] if staged else []) + [cooling]}
            audit = Audit(manifest, runtime, require_machines=True); audit.collect(); audit.solve()
            self.assertEqual("fluid:hbm_m:perfluoromethyl_cold" in audit.reachable, staged)
            self.assertFalse(any(recipe.issues for recipe in audit.recipes))
            self.assertEqual("fluid:hbm_m:perfluoromethyl@pressure=1" in audit.reachable, staged)

    def test_pressure_nodes_keep_vanilla_equivalence_but_reject_invalid_coordinates(self):
        self.assertEqual(node("fluid", "hbm_m:water", 1), "fluid:minecraft:water@pressure=1")
        self.assertEqual(node("fluid", "hbm_m:water@pressure=1"), node("fluid", "minecraft:water", 1))
        self.assertNotEqual(node("fluid", "hbm_m:water", 1), node("fluid", "minecraft:water"))
        for invalid in (-1, 6, True, 1.5):
            with self.assertRaises(ValueError): node("fluid", "hbm_m:perfluoromethyl", invalid)
        with self.assertRaises(ValueError): node("item", "hbm_m:compressor", 1)

    def test_bedrock_drill_state_never_becomes_a_free_plain_sample(self):
        runtime = {"items": {"hbm_m:mining_drill": 64, "hbm_m:drillbit_steel": 1, "hbm_m:ore_slopper": 64,
                             "hbm_m:bedrock_ore_base": 64, "hbm_m:bedrock_ore_base_light": 64},
                   "fluids": ["minecraft:water", "hbm_m:slop"],
                   "recipes": [{"id": "test:drill", "type": "hbm_m:bedrock_drilling", "inputs": [
                       {"kind": "state", "alternatives": ["hbm_m:natural_bedrock_mineral"]},
                       {"kind": "facility", "alternatives": ["hbm_m:drillbit_steel"]}],
                       "outputs": [{"kind": "state", "id": "hbm_m:strict_sample"}]},
                       {"id": "test:slop", "type": "hbm_m:ore_slopping_sequential", "inputs": [
                           {"kind": "state", "alternatives": ["hbm_m:strict_sample"], "count": 22},
                           {"kind": "fluid", "alternatives": ["minecraft:water"], "count": 22000}],
                           "outputs": [{"kind": "item", "id": "hbm_m:bedrock_ore_base_light", "count": 1},
                                       {"kind": "fluid", "id": "hbm_m:slop", "count": 22000}]}]}
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        roots = ["state:hbm_m:natural_bedrock_mineral", "item:hbm_m:drillbit_steel", "fluid:minecraft:water", "item:hbm_m:ore_slopper"]
        for drill in (False, True):
            manifest["sources"] = [{"node": x, "reason": "fixture"} for x in roots + (["item:hbm_m:mining_drill"] if drill else [])]
            audit = Audit(manifest, runtime, require_machines=True); audit.collect(); audit.solve()
            self.assertEqual("item:hbm_m:bedrock_ore_base_light" in audit.reachable, drill)
            self.assertNotIn("item:hbm_m:bedrock_ore_base", audit.reachable)
            self.assertFalse(any(recipe.issues for recipe in audit.recipes), [(recipe.id, recipe.issues) for recipe in audit.recipes])

    def test_depth_borax_root_requires_real_placement_and_enabled_runtime_feature(self):
        docs = {
            "data/hbm_m/worldgen/configured_feature/depth_borax.json": ({"type": "hbm_m:depth_deposit", "config": {
                "radius": 5, "fill": .8, "ore": {"Name": "hbm_m:depth_borax"}}}, "fixture"),
            "data/hbm_m/worldgen/placed_feature/depth_borax_placed.json": ({"feature": "hbm_m:depth_borax"}, "fixture"),
            "data/hbm_m/forge/biome_modifier/add_depth_borax.json": ({"type": "forge:add_features", "biomes": "#minecraft:is_overworld", "features": "hbm_m:depth_borax_placed"}, "fixture"),
            "data/hbm_m/loot_tables/blocks/depth_borax.json": ({"entries": [{"type": "minecraft:item", "name": "hbm_m:borax"}]}, "fixture")}
        audit = self.audit(); audit.documents = dict(docs); audit.discover_worldgen_sources()
        self.assertIn("item:hbm_m:borax", audit.seeds)
        audit = self.audit(); audit.documents = {k:v for k,v in docs.items() if "/placed_feature/" not in k}; audit.discover_worldgen_sources()
        self.assertNotIn("item:hbm_m:borax", audit.seeds)
        runtime = {"worldgen_settings": {"enable_depth_deposits": True}, "feature_types": ["hbm_m:depth_deposit"],
                   "default_overworld_placed_features": ["hbm_m:depth_borax_placed"]}
        for disabled in ("toggle", "registry", "placement", None):
            value = json.loads(json.dumps(runtime))
            if disabled == "toggle": value["worldgen_settings"]["enable_depth_deposits"] = False
            if disabled == "registry": value["feature_types"] = []
            if disabled == "placement": value["default_overworld_placed_features"] = []
            audit = self.audit(runtime=value); audit.documents = dict(docs); audit.discover_worldgen_sources()
            self.assertEqual("item:hbm_m:borax" in audit.seeds, disabled is None)

    def test_anvil_construction_combines_hand_and_both_inventory_aliases(self):
        audit = self.audit(["test:tool", "test:stone", "test:iron", "test:copper"])
        data = {"type": "hbm_m:anvil", "input_a": {"item": "test:tool"},
                "required_items": [{"item": "test:stone", "count": 8}],
                "inventory_inputs": [{"item": "test:iron", "count": 4}, {"item": "test:copper", "count": 8}],
                "output": {"item": "test:furnace"}}
        recipe = audit.parse_recipe("test:construction", data, "fixture")
        self.assertEqual([req.count for req in recipe.inputs], [1, 8, 4, 8])
        self.assertEqual(recipe.outputs, {"item:test:furnace": 1})
        self.assertFalse(recipe.issues)

    def test_anvil_counted_alternatives_remain_one_material_requirement(self):
        audit = self.audit(["test:plastic_a", "test:plastic_b", "test:copper"])
        data = {"type": "hbm_m:anvil", "requirements": [
            {"ingredient": [{"item": "test:plastic_a"}, {"item": "test:plastic_b"}], "count": 4},
            {"ingredient": {"item": "test:copper"}, "count": 8}], "output": {"item": "test:heater"}}
        recipe = audit.parse_recipe("test:heater", data, "fixture")
        self.assertEqual([req.count for req in recipe.inputs], [4, 8])
        self.assertEqual(recipe.inputs[0].choices, {"item:test:plastic_a", "item:test:plastic_b"})
        self.assertFalse(recipe.issues)
        data["requirements"][0]["count"] = 0
        self.assertTrue(audit.parse_recipe("test:broken_heater", data, "fixture").issues)

    def test_declared_anvil_tiers_exactly_match_actual_java_enum_and_registered_items(self):
        root=Path(__file__).resolve().parents[1]
        manifest=json.loads((root/"tools/recipe_audit_sources.json").read_text())
        enum=(root/"src/main/java/com/hbm_m/block/machines/anvils/AnvilTier.java").read_text()
        blocks=(root/"src/main/java/com/hbm_m/block/ModBlocks.java").read_text()
        actual={name.lower():{"legacy_id":int(number.replace("_","")),"items":[]}
                for name,number in re.findall(r"^\s*([A-Z_]+)\(([\d_]+)\)[,;]",enum,re.MULTILINE)}
        for item,tier in re.findall(r'registerAnvil\("([^"]+)",\s*AnvilTier\.([A-Z_]+)\)',blocks):
            actual[tier.lower()]["items"].append("hbm_m:"+item)
        self.assertEqual(len(actual),9)
        self.assertEqual(sum(len(tier["items"]) for tier in actual.values()),12)
        self.assertEqual(manifest["anvil_tiers"],actual)

    def strict_anvil(self, data, source=None, registered=None):
        manifest=json.loads((Path(__file__).parent/"recipe_audit_sources.json").read_text())
        manifest["sources"]=[{"node":"item:test:material","reason":"real source fixture"}]
        if source:manifest["sources"].append({"node":node("item",source),"reason":"obtainable physical anvil fixture"})
        runtime=None if registered is None else {"items":{item:64 for item in ["test:material","test:product",*registered]},
                                               "recipes":[],"loaded_recipe_ids":[]}
        audit=Audit(manifest,runtime,require_machines=True)
        recipe=audit.parse_recipe("test:anvil",{"type":"hbm_m:anvil","required_items":[{"item":"test:material"}],
                                  "output":{"item":"test:product"},**data},"tier fixture")
        audit.recipes=[recipe];audit.collect();audit.solve();return audit,recipe

    def test_strict_oil_construction_requires_one_desh_or_higher_anvil_never_steel_or_every_anvil(self):
        for source,usable in ((None,False),("hbm_m:anvil_steel",False),("minecraft:anvil",False),
                ("hbm_m:anvil_desh",True),("hbm_m:anvil_ferrouranium",True),("hbm_m:anvil_saturnite",True),("hbm_m:anvil_murky",True)):
            with self.subTest(source=source):
                audit,recipe=self.strict_anvil({"tier":"oil"},source)
                self.assertEqual(recipe.status,"reachable" if usable else "unresolved")
                self.assertFalse(recipe.issues)
                facilities=[req for req in recipe.inputs if req.kind=="facility"]
                self.assertEqual(len(facilities),1)
                self.assertEqual(facilities[0].count,1)
                self.assertIn("item:hbm_m:anvil_desh",facilities[0].choices)
                self.assertIn("item:hbm_m:anvil_murky",facilities[0].choices)
                self.assertNotIn("item:hbm_m:anvil_steel",facilities[0].choices)
                if source is None:self.assertFalse(any("anvil_" in value for value in audit.seeds))

    def test_strict_anvil_upper_tier_is_inclusive_and_rejects_higher_anvils(self):
        for source,usable in (("hbm_m:anvil_desh",True),("hbm_m:anvil_ferrouranium",True),
                ("hbm_m:anvil_saturnite",False),("hbm_m:anvil_murky",False),("hbm_m:anvil_steel",False)):
            with self.subTest(source=source):
                _,recipe=self.strict_anvil({"tier":"OIL","tier_upper":"NUCLEAR"},source)
                self.assertEqual(recipe.status,"reachable" if usable else "unresolved")
                self.assertEqual([req.choices for req in recipe.inputs if req.kind=="facility"],
                    [{"item:hbm_m:anvil_desh","item:hbm_m:anvil_ferrouranium"}])

    def test_strict_anvil_defaults_to_iron_and_accepts_each_registered_higher_tier(self):
        manifest=json.loads((Path(__file__).parent/"recipe_audit_sources.json").read_text())
        for tier in manifest["anvil_tiers"].values():
            for source in tier["items"]:
                with self.subTest(source=source):
                    _,recipe=self.strict_anvil({},source)
                    self.assertEqual(recipe.status,"reachable")
                    self.assertEqual(len([req for req in recipe.inputs if req.kind=="facility"][0].choices),12)

    def test_strict_anvil_unknown_malformed_and_impossible_ranges_fail_with_diagnostics(self):
        for data,diagnostic in (({"tier":"desh"},"unknown anvil tier"),({"tier":" oil "},"unknown anvil tier"),
                ({"tier":3},"malformed anvil tier"),({"tier":True},"malformed anvil tier"),
                ({"tier":None},"malformed anvil tier"),({"tier":[]},"malformed anvil tier"),({"tier":{}},"malformed anvil tier"),
                ({"tier_upper":"bogus"},"unknown anvil tier_upper"),({"tier_upper":None},"malformed anvil tier_upper"),
                ({"tier":"oil","tier_upper":"steel"},"tier_upper is below required tier")):
            with self.subTest(data=data):
                _,recipe=self.strict_anvil(data,"hbm_m:anvil_murky")
                self.assertEqual(recipe.status,"unsupported")
                self.assertTrue(any(diagnostic in issue for issue in recipe.issues),recipe.issues)

    def test_strict_anvil_registration_pruning_cannot_invent_a_seeded_missing_item(self):
        for registered,usable in ((["hbm_m:anvil_steel"],False),(["hbm_m:anvil_desh"],True)):
            _,recipe=self.strict_anvil({"tier":"oil"},"hbm_m:anvil_desh",registered)
            self.assertEqual(recipe.status,"reachable" if usable else "invalid")
            self.assertEqual(recipe.inputs[-1].choices,{node("item",item) for item in registered if item.endswith("anvil_desh")})

    def test_non_strict_anvil_audit_remains_ingredient_only_without_seeding_any_anvil(self):
        for data in ({"tier":"oil"},{"tier_upper":None}):
            audit=self.audit(["test:material"])
            recipe=audit.parse_recipe("test:loose",{"type":"hbm_m:anvil","required_items":[{"item":"test:material"}],
                "output":{"item":"test:product"},**data},"fixture")
            audit.recipes=[recipe];audit.collect();audit.solve()
            self.assertEqual(recipe.status,"reachable")
            self.assertFalse(any(req.kind=="facility" for req in recipe.inputs))
            self.assertFalse(any("anvil_" in value for value in audit.seeds))

    def test_strict_anvil_missing_manifest_mapping_fails_closed(self):
        audit=self.audit(["test:material","hbm_m:anvil_murky"]);audit.require_machines=True
        recipe=audit.parse_recipe("test:missing_mapping",{"type":"hbm_m:anvil","required_items":[{"item":"test:material"}],
            "output":{"item":"test:product"},"tier":"oil"},"fixture")
        self.assertEqual(recipe.status,"unsupported")
        self.assertIn("explicit anvil_tiers registration mapping",recipe.issues[0])

    def test_physical_facility_is_required_without_using_process_inventory_slots(self):
        manifest = {"sources": [{"node": "item:test:feed", "reason": "test"}, {"node": "item:test:pump", "reason": "test"}],
                    "machines": {"test:reactor": {"item": "test:pump", "item_inputs": 1,
                                                  "facility_items": {"test:casing": 192}}}}
        runtime = {"items": {"test:feed": 64, "test:pump": 64, "test:casing": 64, "test:spent": 64},
                   "recipes": [{"id": "test:cycle", "type": "test:reactor", "inputs": [
                       {"kind": "item", "alternatives": ["test:feed"], "count": 1}],
                       "outputs": [{"kind": "item", "id": "test:spent", "count": 1}]}]}
        audit = Audit(manifest, runtime, require_machines=True)
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "unresolved")
        self.assertFalse(audit.recipes[0].issues)
        audit = Audit(manifest, runtime)
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "reachable")

    def test_purex_tagged_output_selects_only_canonical_pending_member(self):
        audit = self.audit(["test:spent"], runtime={"tags": {"forge:dusts/optional": ["z:dust", "a:dust"]}})
        data = {"type": "hbm_m:purex", "item_inputs": [{"item": "test:spent"}],
                "item_outputs": [{"output_tag": "forge:dusts/optional", "count": 4}]}
        recipe = audit.parse_recipe("test:purex", data, "fixture")
        self.assertEqual(recipe.outputs, {"item:a:dust": 4})
        self.assertFalse(recipe.issues)
        data["item_outputs"][0]["item"] = "test:ambiguous"
        # Ambiguous concrete/tagged output shapes must fail closed.
        self.assertTrue(audit.parse_recipe("test:bad", data, "fixture").issues)

    def test_reformer_requires_reusable_catalyst_without_charging_a_process_slot(self):
        manifest = {"sources": [{"node": "item:test:feed", "reason": "test"},
                                 {"node": "item:test:reformer", "reason": "test"}],
                    "machines": {"test:reforming": {"item": "test:reformer", "item_inputs": 1,
                                                     "facility_items": {"test:catalyst": 1}}}}
        runtime = {"items": {"test:feed": 64, "test:reformer": 64, "test:catalyst": 64, "test:product": 64},
                   "recipes": [{"id": "test:reform", "type": "test:reforming", "inputs": [
                       {"kind": "item", "alternatives": ["test:feed"], "count": 1}],
                       "outputs": [{"kind": "item", "id": "test:product", "count": 1}]}]}
        blocked = Audit(manifest, runtime, require_machines=True)
        blocked.collect(); blocked.solve()
        self.assertEqual(blocked.recipes[0].status, "unresolved")
        self.assertFalse(blocked.recipes[0].issues)
        manifest["sources"].append({"node": "item:test:catalyst", "reason": "actual craft fixture"})
        ready = Audit(manifest, runtime, require_machines=True)
        ready.collect(); ready.solve()
        self.assertEqual(ready.recipes[0].status, "reachable")
        self.assertEqual([r.count for r in ready.recipes[0].inputs if r.kind == "facility"], [1])

    def audit(self, sources=(), machines=None, runtime=None):
        return Audit({"sources": [{"node": node("item", x), "reason": "test source"} for x in sources],
                      "machines": machines or {}}, runtime)

    def parse(self, audit, rid, inputs, output):
        return audit.parse_recipe(rid, {"type": "minecraft:crafting_shapeless", "ingredients": inputs,
                                       "result": {"item": output}}, "fixture")

    def test_requires_all_inputs_and_accepts_one_alternative(self):
        audit = self.audit(["test:ore", "test:coal"])
        audit.recipes = [self.parse(audit, "test:smelt", [{"item": "test:ore"}, [{"item": "test:missing"}, {"item": "test:coal"}]], "test:ingot"),
                         self.parse(audit, "test:blocked", [{"item": "test:ingot"}, {"item": "test:missing"}], "test:tool")]
        audit.collect(); audit.solve()
        self.assertEqual([r.status for r in audit.recipes], ["reachable", "unresolved"])

    def test_clean_stack_nbt_ingredient_is_a_plain_survival_input(self):
        audit = self.audit(["test:helmet"])
        plain = {"type": "forge:nbt", "item": "test:helmet", "count": 1, "nbt": "{Damage:0}"}
        audit.recipes = [self.parse(audit, "test:pack_clean", [plain], "test:kit")]
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "reachable")
        with self.assertRaisesRegex(ValueError, "needs an explicit adapter"):
            audit.ingredient({**plain, "nbt": "{Damage:1}"})

    def test_ingot_dust_loop_does_not_create_a_source(self):
        audit = self.audit()
        audit.recipes = [self.parse(audit, "test:grind", [{"item": "test:ingot"}], "test:dust"),
                         self.parse(audit, "test:smelt", [{"item": "test:dust"}], "test:ingot")]
        audit.collect(); audit.solve()
        self.assertEqual(audit.report()["unseeded_cycles"], [["item:test:dust", "item:test:ingot"]])
        self.assertTrue(all(r.status == "unresolved" for r in audit.recipes))

    def test_external_input_unlocks_cycle(self):
        audit = self.audit(["test:ore"])
        audit.recipes = [self.parse(audit, "test:smelt", [{"item": "test:dust"}], "test:ingot"),
                         self.parse(audit, "test:grind", [{"item": "test:ingot"}], "test:dust"),
                         self.parse(audit, "test:mine", [{"item": "test:ore"}], "test:dust")]
        audit.collect(); audit.solve()
        self.assertTrue(all(r.status == "reachable" for r in audit.recipes))

    def test_assembler_items_wrapper_is_an_or_not_an_and(self):
        audit = self.audit(["test:a"])
        recipe = audit.parse_recipe("test:wrapper", {"type": "hbm_m:assembler", "ingredients": [{"count": 4, "items": [{"item": "test:a"}, {"item": "test:b"}]}], "output": {"item": "test:out"}}, "fixture")
        audit.recipes = [recipe]; audit.collect(); audit.solve()
        self.assertEqual(recipe.status, "reachable")
        self.assertEqual(recipe.inputs[0].count, 4)

    def test_separate_output_stacks_are_not_merged_for_capacity(self):
        audit = self.audit(machines={"hbm_m:centrifuge": {"item_outputs": 2}})
        data = {"type": "hbm_m:centrifuge", "ingredient": {"item": "test:ore"},
                "results": [{"item": "test:out", "count": 64}, {"item": "test:out", "count": 64}]}
        self.assertFalse(audit.parse_recipe("test:stacks", data, "fixture").issues)
        data["results"].append({"item": "test:out"})
        self.assertIn("too many item_outputs", audit.parse_recipe("test:slots", data, "fixture").issues)

    def test_minecraft_water_and_legacy_alias_are_the_same_resource(self):
        self.assertEqual(node("fluid", "hbm_m:water"), node("fluid", "minecraft:water"))

    def test_research_isotopes_require_a_constructible_irradiator(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        self.assertEqual(manifest["machines"]["hbm_m:rbmk_irradiation"]["item"], "hbm_m:reactor_small")
        manifest["sources"] = [{"node": node("item", "test:thorium"), "reason": "test source"}]
        audit = Audit(manifest, require_machines=True)
        recipe = audit.parse_recipe("test:breed", {"type": "hbm_m:rbmk_irradiation",
            "ingredient": {"item": "test:thorium"}, "result": {"item": "test:bred"}, "neutrons": 10000}, "fixture")
        audit.recipes = [recipe]; audit.collect(); audit.solve()
        self.assertEqual(recipe.status, "unresolved")
        audit = Audit({**manifest, "sources": manifest["sources"] + [
            {"node": node("item", "hbm_m:reactor_small"), "reason": "test reactor"}]}, require_machines=True)
        audit.recipes = [audit.parse_recipe(recipe.id, {"type": "hbm_m:rbmk_irradiation",
            "ingredient": {"item": "test:thorium"}, "result": {"item": "test:bred"}, "neutrons": 10000}, "fixture")]
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "reachable")

    def test_pwr_depletion_needs_fuel_coolant_components_and_a_controller(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        self.assertEqual(manifest["machines"]["hbm_m:pwr_depletion"]["item"], "hbm_m:pwr_controller")
        fresh, casing, coolant, controller = (node("item", "test:fresh"), node("item", "hbm_m:pwr_casing"),
                                             node("fluid", "hbm_m:coolant"), node("item", "hbm_m:pwr_controller"))
        for roots, expected in [([fresh], "unresolved"), ([fresh, casing, coolant], "unresolved"),
                                ([fresh, casing, controller], "unresolved"), ([fresh, casing, coolant, controller], "reachable")]:
            audit = Audit({**manifest, "sources": [{"node": value, "reason": "fixture"} for value in roots]}, require_machines=True)
            recipe = Recipe("test:deplete", "hbm_m:pwr_depletion", "fixture",
                            inputs=[Requirement({fresh}, "fresh"), Requirement({casing}, "reusable vessel"),
                                    Requirement({coolant}, "coolant", kind="fluid")],
                            outputs={node("item", "test:hot"): 1}, output_slots=[(node("item", "test:hot"), 1)])
            audit.validate(recipe, 0); audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, expected)

    def test_purex_tracks_all_six_coproducts_and_requires_its_own_facility(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        machine = manifest["machines"]["hbm_m:purex"]
        self.assertEqual((machine["item_inputs"], machine["fluid_inputs"], machine["item_outputs"], machine["fluid_outputs"]), (3, 3, 6, 1))
        data = {"type": "hbm_m:purex", "item_inputs": [{"item": "test:spent"}],
                "fluid_inputs": [{"fluid": "test:solvent", "amount": 500}],
                "item_outputs": [{"item": "test:product_" + str(i)} for i in range(6)]}
        for owns_machine, expected in [(False, "unresolved"), (True, "reachable")]:
            roots = [node("item", "test:spent"), node("fluid", "test:solvent")]
            if owns_machine:
                roots.append(node("item", machine["item"]))
            audit = Audit({**manifest, "sources": [{"node": v, "reason": "fixture"} for v in roots]}, require_machines=True)
            recipe = audit.parse_recipe("test:purex", data, "fixture")
            audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, expected)
            self.assertEqual(len(recipe.outputs), 6)
        audit = self.audit(machines={"hbm_m:purex": machine})
        too_many = {**data, "item_outputs": data["item_outputs"] + [{"item": "test:seventh"}]}
        overflow = audit.parse_recipe("test:overflow", too_many, "fixture")
        audit.recipes = [overflow]; audit.collect(); audit.solve()
        self.assertEqual(overflow.status, "invalid")

    def test_silex_requires_real_laser_and_compatible_crystal(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        base = ["item:test:feed", "fluid:hbm_m:peroxide", "item:hbm_m:silex"]
        data = {"type": "hbm_m:silex", "item_inputs": [{"item": "test:feed"}],
                "dissolved_amount": 900, "consumed_amount": 100, "wavelength": "UV",
                "outputs": [{"item": "test:a", "weight": 1}, {"item": "test:b", "weight": 11}]}
        for extras, expected in [([], "unresolved"), (["item:hbm_m:fel"], "unresolved"),
                                 (["item:hbm_m:fel", "item:hbm_m:laser_crystal_bismuth"], "unresolved"),
                                 (["item:hbm_m:fel", "item:hbm_m:laser_crystal_cmb"], "reachable"),
                                 (["item:hbm_m:fel", "item:hbm_m:laser_crystal_dnt"], "reachable")]:
            audit = Audit({**manifest, "sources": [{"node": n, "reason": "fixture"} for n in base + extras]}, require_machines=True)
            recipe = audit.parse_recipe("test:silex", data, "fixture")
            audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, expected, recipe.issues)
            self.assertTrue(recipe.weighted_outcomes)
            self.assertEqual(recipe.outputs, {"item:test:a": 1, "item:test:b": 1})

    def test_silex_direct_fluid_has_no_peroxide_requirement(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        audit = Audit({**manifest, "sources": [{"node": n, "reason": "fixture"} for n in
            ["fluid:test:gas", "item:hbm_m:silex", "item:hbm_m:fel", "item:hbm_m:laser_crystal_bismuth"]]}, require_machines=True)
        recipe = audit.parse_recipe("test:gas", {"type": "hbm_m:silex", "fluid_input": "test:gas",
            "dissolved_amount": 900, "consumed_amount": 100, "wavelength": "VISIBLE",
            "outputs": [{"item": "test:a", "weight": 9}]}, "fixture")
        audit.recipes = [recipe]; audit.collect(); audit.solve()
        self.assertEqual(recipe.status, "reachable", recipe.issues)
        self.assertNotIn("fluid:hbm_m:peroxide", {n for req in recipe.inputs for n in req.choices})

    def test_silex_rejects_nontraversable_weights_and_impossible_solution(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        base = {"type": "hbm_m:silex", "item_inputs": [{"item": "test:feed"}],
                "dissolved_amount": 900, "consumed_amount": 100, "wavelength": "VISIBLE",
                "outputs": [{"item": "test:a", "weight": 1}]}
        for change in [{"outputs": [{"item": "test:a", "weight": 137}]},
                       {"outputs": [{"item": "test:a", "weight": 0}]},
                       {"dissolved_amount": 16001}, {"consumed_amount": 0},
                       {"wavelength": "NULL"}, {"fluid_input": "test:gas"}]:
            audit = Audit(manifest)
            recipe = audit.parse_recipe("test:invalid", {**base, **change}, "fixture")
            audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, "invalid", recipe.issues)

    def test_rbmk_original_and_legacy_assembly_do_not_share_recovery_provenance(self):
        for mode, state in [("assemble", "proven_fresh_hep239"), ("legacy_assemble", "unmarked_hep239")]:
            audit = self.audit()
            recipe = audit.parse_recipe("test:rod", {"type": "hbm_m:rbmk_fuel_cycle", "fuel": "hep239", "mode": mode}, "fixture")
            self.assertIn("state:hbm_m:rbmk_" + state, recipe.outputs)
            self.assertEqual([n for n in recipe.outputs if n.startswith("state:")], ["state:hbm_m:rbmk_" + state])
            materials = [r for r in recipe.inputs if "rbmk_fuel_empty" not in r.label]
            self.assertEqual(materials[0].count, 8 if mode == "assemble" else 1)
            self.assertIn("item:hbm_m:rbmk_fuel_hep239", recipe.outputs)

    def test_rbmk_known_fuel_cannot_enter_generic_legacy_recycle(self):
        base = {"type": "hbm_m:rbmk_fuel_cycle", "fuel": "meu", "mode": "legacy_recycle"}
        for state, expected in [("proven_fresh_meu", "unresolved"), ("unmarked_meu", "reachable")]:
            audit = Audit({"sources": [{"node": "state:hbm_m:rbmk_" + state, "reason": "fixture"}]})
            recipe = audit.parse_recipe("test:recycle", base, "fixture")
            audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, expected)
            self.assertEqual(recipe.outputs, {"item:hbm_m:nuclear_waste_tiny": 36, "item:hbm_m:rbmk_fuel_empty": 1})

    def test_advanced_rbmk_requires_explicit_active_runtime_catalog(self):
        data = {"type": "hbm_m:rbmk_fuel_cycle", "fuel": "hep241", "mode": "assemble"}
        self.assertEqual(Audit({}).parse_recipe("test:advanced", data, "fixture").status, "unsupported")
        catalog = {"hep241": {"rod": "hbm_m:rbmk_fuel_hep241", "billet": "hbm_m:billet_pu241",
                              "legacy_pellet": "hbm_m:rbmk_pellet_hep241"}}
        runtime = {"rbmk_fuel_cycles": catalog}
        recipe = Audit({}, runtime).parse_recipe("test:advanced", data, "fixture")
        self.assertEqual(recipe.outputs, {"item:hbm_m:rbmk_fuel_hep241": 1,
                                         "state:hbm_m:rbmk_proven_fresh_hep241": 1})
        self.assertEqual(recipe.inputs[1].choices, {"item:hbm_m:billet_pu241"})
        self.assertEqual(recipe.inputs[1].count, 8)
        self.assertEqual(Audit({}, {"rbmk_fuel_cycles": {}}).parse_recipe("test:stub", data, "fixture").status, "unsupported")

    def test_drx_capsule_cannot_upgrade_an_unproven_balefire_item(self):
        capsule = node("item", "hbm_m:particle_digamma")
        old_rod = node("item", "hbm_m:rbmk_fuel_balefire")
        proven = node("state", "hbm_m:rbmk_proven_fresh_balefire")
        output = node("state", "hbm_m:rbmk_proven_fresh_drx")
        catalog = {"drx": {"rod": "hbm_m:rbmk_fuel_drx", "billet": "hbm_m:rbmk_fuel_balefire",
                           "legacy_pellet": "hbm_m:rbmk_pellet_drx"}}
        for roots, expected in (([capsule, old_rod], False), ([proven], False), ([capsule, proven], True)):
            audit = Audit({"sources": [{"node": n, "reason": "fixture"} for n in roots]},
                          {"rbmk_fuel_cycles": catalog})
            audit.recipes = [audit.parse_recipe("test:upgrade",
                             {"type": "hbm_m:rbmk_fuel_cycle", "fuel": "drx", "mode": "upgrade"}, "fixture")]
            audit.collect()
            audit.solve()
            self.assertEqual(output in audit.reachable, expected)
            self.assertNotIn("item:hbm_m:rbmk_fuel_empty", audit.recipes[0].outputs)

    def test_storage_drum_aging_requires_machine_and_source_not_generic_waste(self):
        manifest = json.loads((Path(__file__).parent / "recipe_audit_sources.json").read_text())
        source, generic, drum = (node("item", "hbm_m:nuclear_waste_short_pu241"),
                                 node("item", "hbm_m:nuclear_waste"), node("item", "hbm_m:machine_storage_drum"))
        for roots, expected in [([source], "unresolved"), ([generic, drum], "unresolved"),
                                ([source, drum], "reachable")]:
            audit = Audit({**manifest, "sources": [{"node": n, "reason": "fixture"} for n in roots]}, require_machines=True)
            recipe = Recipe("test:age", "hbm_m:storage_drum_decay", "fixture",
                            inputs=[Requirement({source}, "typed isotope source")],
                            outputs={node("item", "hbm_m:nuclear_waste_short_depleted_pu241"): 1})
            audit.validate(recipe, 0); audit.recipes = [recipe]; audit.collect(); audit.solve()
            self.assertEqual(recipe.status, expected)

    def test_rbmk_dynamic_recovery_requires_explicit_runtime_adapter(self):
        data = {"type": "hbm_m:rbmk_fuel_cycle", "fuel": "meu", "mode": "disassemble"}
        self.assertEqual(Audit({}).parse_recipe("test:recover", data, "fixture").status, "unsupported")
        self.assertEqual(Audit({}, {"mods": ["hbm_m"]}).parse_recipe("test:recover", data, "fixture").status, "unsupported")
        edges = [{"type": "hbm_m:rbmk_cycle_recovery", "inputs": [{"kind": "state", "alternatives":
                  ["hbm_m:rbmk_proven_spent_meu_" + str(stage) + suffix]}]}
                 for stage in range(5) for suffix in ("", "_xenon")]
        self.assertEqual(Audit({}, {"mods": ["hbm_m"], "recipes": edges[:-1]}).parse_recipe("test:recover", data, "fixture").status, "unsupported")
        recipe = Audit({}, {"mods": ["hbm_m"], "recipes": edges}).parse_recipe("test:recover", data, "fixture")
        self.assertEqual(recipe.status, "runtime_adapter")
        self.assertFalse(recipe.outputs)  # Never treat every ordinary rod as a fully spent isotope source.

    def test_rbmk_salvage_requires_enabled_server_and_consumes_channel_and_fuel(self):
        channel, fuel, debris = ("hbm_m:rbmk_element", "hbm_m:rbmk_fuel_leu235", "hbm_m:debris_fuel")
        for enabled, catalog, roots, expected in (
            (False, (channel, fuel, debris), (channel, fuel), False),
            (True, (channel, debris), (channel,), False),
            (True, (channel, fuel, debris), (fuel,), False),
            (True, (channel, fuel, debris), (channel, fuel), True),
        ):
            with self.subTest(enabled=enabled, catalog=catalog, roots=roots):
                audit = Audit({"sources": [{"node": node("item", item), "reason": "fixture"} for item in roots]},
                              {"items": dict.fromkeys(catalog, 1),
                               "worldgen_settings": {"rbmk_fuel_salvage": enabled}})
                audit.collect()
                audit.solve()
                self.assertNotIn(node("item", debris), audit.seeds)
                self.assertEqual(node("item", debris) in audit.reachable, expected)

    def test_wearable_medical_loot_sources_follow_live_server(self):
        bandaid, serum = "hbm_m:bandaid", "hbm_m:serum"
        for mobs, mineshaft, expected in (
            (False, True, {serum}), (True, False, {bandaid, serum}), (False, False, set()),
        ):
            audit = Audit({}, {"items": {bandaid: 1, serum: 1}, "worldgen_settings": {
                "medical_armor_mob_loot": mobs, "mineshaft_armor_serum": mineshaft}})
            audit.collect()
            self.assertEqual(set(audit.seeds).intersection({node("item", bandaid), node("item", serum)}),
                             {node("item", item) for item in expected})

    def test_soapy_water_source_requires_live_chest_pool(self):
        item = "hbm_m:bathwater"
        for flag in (False, True):
            audit = Audit({}, {"items": {item: 1}, "worldgen_settings": {"soapy_water_loot": flag}})
            audit.collect()
            self.assertEqual(node("item", item) in audit.seeds, flag)

    def test_revival_bottles_use_chest_or_paid_room_sources(self):
        scrumpy, wild, key, broadcaster = "hbm_m:scrumpy", "hbm_m:wild_p", "hbm_m:key_red_cracked", "hbm_m:broadcaster_pc"
        for chest, room, expected in ((True, False, {scrumpy}), (False, True, {scrumpy, wild, broadcaster}), (False, False, set())):
            audit = Audit({}, {"items": dict.fromkeys((scrumpy, wild, key, broadcaster), 1), "worldgen_settings": {
                "scrumpy_chest_loot": chest, "expedition_cracked_key": room, "red_room_armor_rewards": [scrumpy, wild, broadcaster]}})
            audit.collect()
            audit.solve()
            self.assertEqual({item for item in (scrumpy, wild, broadcaster) if node("item", item) in audit.reachable}, expected)
            self.assertNotIn(node("item", wild), audit.seeds)

    def test_heart_chain_sources_follow_loot_and_actual_emitter_path(self):
        heart, coin, emitter = "hbm_m:heart_piece", "hbm_m:coin_creeper", "hbm_m:polonium210_block"
        for flags, exposed, expected_heart, expected_coin in (
            ({}, True, False, False), ({"heart_piece_chest_loot": True}, False, True, False),
            ({"heart_piece_hostile_loot": True, "nuclear_creeper_coin": True}, False, True, False),
            ({"nuclear_creeper_coin": True}, True, False, True),
        ):
            audit = Audit({"sources": [{"node": node("item", emitter), "reason": "test emitter"}] if exposed else []},
                          {"items": {heart: 1, coin: 64, emitter: 64}, "worldgen_settings": flags})
            audit.collect()
            audit.solve()
            self.assertEqual(node("item", heart) in audit.reachable, expected_heart)
            self.assertEqual(node("item", coin) in audit.reachable, expected_coin)
            self.assertNotIn(node("item", coin), audit.seeds)

    def test_vt40_source_is_a_live_encounter_not_a_free_seed(self):
        item = "hbm_m:wd40"
        for available in (True, False):
            audit = Audit({}, {"items": {item: 1}, "worldgen_settings": {"meteor_vault_cyber_crab_drop": available}})
            audit.collect()
            audit.solve()
            self.assertNotIn(node("item", item), audit.seeds)
            self.assertEqual(node("item", item) in audit.reachable, available)

    def test_lodestone_needs_live_furnace_bonus_and_iron_path(self):
        furnace, ore, drop = "minecraft:furnace", "minecraft:raw_iron", "hbm_m:lodestone"
        for flag, sources, reachable in ((True, (furnace, ore), True), (False, (furnace, ore), False),
                                          (True, (ore,), False), (True, (furnace,), False)):
            with self.subTest(flag=flag, sources=sources):
                audit = Audit({"sources": [{"node": node("item", item), "reason": "test"} for item in sources]},
                              {"items": dict.fromkeys((furnace, ore, drop), 64),
                               "worldgen_settings": {"furnace_lodestone_find": flag}})
                audit.collect()
                audit.solve()
                self.assertNotIn(node("item", drop), audit.seeds)
                self.assertEqual(node("item", drop) in audit.reachable, reachable)

    def test_red_room_access_must_exist_and_only_grants_observed_named_rewards(self):
        key, glory, quartz, queen, bogus = ("hbm_m:key_red_cracked", "hbm_m:morning_glory", "hbm_m:quartz_plutonium",
                                           "hbm_m:card_qos", "other:diamond")
        for active, found_queen in [(False, True), (True, False), (True, True)]:
            rewards = [glory, bogus] + ([queen] if found_queen else [])
            audit = Audit({}, {"items": dict.fromkeys((key, glory, quartz, queen, bogus), 1), "worldgen_settings": {
                "expedition_cracked_key": active, "red_room_armor_rewards": rewards}})
            audit.collect()
            audit.solve()
            self.assertEqual(node("item", glory) in audit.reachable, active)
            self.assertEqual(node("item", queen) in audit.reachable, active and found_queen)
            self.assertNotIn(node("item", glory), audit.seeds)
            self.assertNotIn(node("item", queen), audit.seeds)
            self.assertNotIn(node("item", quartz), audit.reachable)
            self.assertNotIn(node("item", bogus), audit.reachable)

    def test_unregistered_machine_id_is_invalid_not_an_unexplained_source_gap(self):
        audit = Audit({"machines": {"hbm_m:press": {"item": "hbm_m:misspelled_machine"}}},
                      {"mods": ["hbm_m"], "items": {"test:raw": 64, "test:product": 64}})
        recipe = audit.parse_recipe("test:press", {"type": "hbm_m:press", "ingredients": [{"item": "test:raw"}],
                                                  "result": {"item": "test:product"}}, "fixture")
        self.assertIn("unregistered machine: hbm_m:misspelled_machine", recipe.issues)

    def test_tags_merge_replace_optional_and_nested_cycles(self):
        audit = self.audit()
        with tempfile.TemporaryDirectory() as tmp:
            for index, value in enumerate([{"values": ["test:ore"]}, {"values": ["test:other"]}, {"replace": True, "values": ["test:new"]}]):
                root = Path(tmp) / str(index)
                path = root / "data/forge/tags/items/ores/test.json"
                path.parent.mkdir(parents=True); path.write_text(json.dumps(value))
                audit.load_pack(root)
                self.assertEqual(audit.resolve_tag("forge:ores/test")[0], {node("item", x) for x in (["test:ore"] if index == 0 else ["test:ore", "test:other"] if index == 1 else ["test:new"])})
                audit.tag_cache.clear()
        audit.tags.update({"test:a": ["#test:b"], "test:b": ["#test:a"]})
        found, errors = audit.resolve_tag("test:a")
        self.assertFalse(found); self.assertTrue(any("cyclic" in x for x in errors))

    def test_missing_optional_mod_is_disabled_not_broken(self):
        audit = self.audit()
        recipe = audit.parse_recipe("test:optional", {"type": "unknown:recipe", "conditions": [{"type": "forge:mod_loaded", "modid": "missing"}]}, "fixture")
        self.assertEqual(recipe.status, "disabled")
        recipe = audit.parse_recipe("test:unknown", {"type": "minecraft:crafting_shapeless", "conditions": [{"type": "custom:condition"}]}, "fixture")
        self.assertEqual(recipe.status, "unsupported")

    def test_heavy_water_impossible_batch_and_multitank_limits(self):
        audit = self.audit(machines={"hbm_m:chemical_plant": {"tank_capacity": 24000, "fluid_inputs": 3}})
        data = {"type": "hbm_m:chemical_plant", "fluid_inputs": [{"fluid": "minecraft:water", "amount": 100000}],
                "fluid_outputs": [{"fluid": "hbm_m:heavywater", "amount": 2000}]}
        recipe = audit.parse_recipe("test:heavywater", data, "fixture")
        self.assertTrue(any("tank capacity" in issue for issue in recipe.issues))
        data["fluid_inputs"][0]["amount"] = 20000
        self.assertFalse(audit.parse_recipe("test:fixed", data, "fixture").issues)
        data["fluid_inputs"] *= 4
        self.assertIn("too many fluid_inputs", audit.parse_recipe("test:slots", data, "fixture").issues)

    def test_per_tick_energy_and_dynamic_buffer(self):
        audit = self.audit(machines={"hbm_m:assembler": {"energy_capacity": 100000}})
        data = {"type": "hbm_m:assembler", "ingredients": [{"item": "test:ore"}], "output": {"item": "test:item"}, "power": 100001}
        self.assertIn("per-tick power exceeds energy buffer", audit.parse_recipe("test:power", data, "fixture").issues)
        audit.manifest["machines"]["hbm_m:assembler"]["dynamic_energy"] = True
        self.assertFalse(audit.parse_recipe("test:dynamic", data, "fixture").issues)

    def test_runtime_catalog_catches_typos_and_empty_tags(self):
        runtime = {"items": {"test:ore": 64, "test:out": 64}, "tags": {"forge:ores/test": []}, "fluids": []}
        audit = self.audit(runtime=runtime)
        missing = self.parse(audit, "test:typo", [{"item": "test:ored"}], "test:out")
        empty = self.parse(audit, "test:tag", [{"tag": "forge:ores/test"}], "test:out")
        self.assertTrue(any("unregistered ingredient" in x for x in missing.issues))
        self.assertTrue(any("empty ingredient" in x for x in empty.issues))

    def test_optional_iron_gem_branch_is_quiet_when_absent_and_real_when_supplied(self):
        data = {"type": "forge:conditional", "recipes": [{
            "conditions": [{"type": "forge:not", "value": {
                "type": "forge:tag_empty", "tag": "forge:gems/iron"}}],
            "recipe": {"type": "minecraft:crafting_shapeless",
                       "ingredients": [{"tag": "forge:gems/iron"}],
                       "result": {"item": "test:out"}}}]}
        for present in (False, True):
            runtime = {"items": {"test:iron_gem": 64, "test:out": 64},
                       "tags": {"forge:gems/iron": ["test:iron_gem"]} if present else {},
                       "fluids": []}
            audit = self.audit(runtime=runtime)
            recipe = audit.parse_recipe("test:optional_iron_gem", data, "fixture")
            self.assertFalse(audit.warnings)
            self.assertFalse(recipe.issues)
            self.assertEqual(recipe.status == "disabled", not present)
            self.assertEqual([r.choices for r in recipe.inputs],
                             [{"item:test:iron_gem"}] if present else [])

    def test_machine_bootstrap_is_an_optional_dependency(self):
        audit = self.audit(["test:ore"], machines={"hbm_m:assembler": {"item": "test:assembler"}})
        audit.require_machines = True
        audit.recipes = [audit.parse_recipe("test:make_machine", {"type": "hbm_m:assembler", "ingredients": [{"item": "test:ore"}], "output": {"item": "test:assembler"}}, "fixture")]
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "unresolved")
        self.assertEqual(audit.report()["recipes"][0]["missing_machine"], "test:assembler")

    def test_shadowed_java_route_cannot_unlock_a_resource(self):
        runtime = {"recipes": [{"id": "test:shadowed", "type": "hbm_m:centrifuge", "enabled": False,
                                "disabled_reason": "shadowed", "inputs": [],
                                "outputs": [{"kind": "item", "id": "test:out"}]}]}
        audit = self.audit(runtime=runtime)
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "disabled")
        self.assertNotIn("item:test:out", audit.reachable)

    def test_recipe_rejected_by_loaded_server_is_not_a_route(self):
        audit = self.audit(["test:ore"], runtime={"loaded_recipe_ids": []})
        audit.documents["data/test/recipes/rejected.json"] = (
            {"type": "minecraft:crafting_shapeless", "ingredients": [{"item": "test:ore"}],
             "result": {"item": "test:out"}}, "fixture")
        audit.collect(); audit.solve()
        self.assertEqual(audit.recipes[0].status, "not_loaded")
        self.assertNotIn("item:test:out", audit.reachable)

    def test_unregistered_fluid_output_is_invalid(self):
        audit = self.audit(runtime={"fluids": ["minecraft:water"]})
        recipe = audit.parse_recipe("test:fluid_typo", {"type": "hbm_m:chemical_plant",
            "fluid_inputs": [{"fluid": "minecraft:water", "amount": 1000}],
            "fluid_outputs": [{"fluid": "test:missing", "amount": 100}]}, "fixture")
        self.assertIn("unregistered output fluid: fluid:test:missing", recipe.issues)

    def test_placeholder_machine_does_not_unlock_downstream_recipes(self):
        audit = self.audit(["test:ore"], machines={"hbm_m:assembler": {"functional": False}})
        audit.recipes = [audit.parse_recipe("test:stub", {"type": "hbm_m:assembler",
            "ingredients": [{"item": "test:ore"}], "output": {"item": "test:out"}}, "fixture"),
            self.parse(audit, "test:downstream", [{"item": "test:out"}], "test:tool")]
        audit.collect(); audit.solve()
        self.assertEqual([r.status for r in audit.recipes], ["invalid", "unresolved"])

    def test_crafting_only_block_loot_is_not_a_source(self):
        audit = self.audit()
        loot = {"pools": [{"entries": [{"type": "minecraft:item", "name": "test:ingot"}]}]}
        audit.documents["data/test/loot_tables/blocks/ingot_block.json"] = (loot, "fixture")
        audit.collect()
        self.assertNotIn("item:test:ingot", audit.seeds)

    def test_recipe_pack_override_is_not_a_second_route(self):
        audit = self.audit(["test:ore"])
        with tempfile.TemporaryDirectory() as tmp:
            for i, ingredient in enumerate(["test:ore", "test:missing"]):
                root = Path(tmp) / str(i)
                path = root / "data/test/recipes/same.json"
                path.parent.mkdir(parents=True); path.write_text(json.dumps({"type": "minecraft:crafting_shapeless", "ingredients": [{"item": ingredient}], "result": {"item": "test:out"}}))
                audit.load_pack(root)
        audit.collect(); audit.solve()
        self.assertEqual(len(audit.recipes), 1)
        self.assertEqual(audit.recipes[0].status, "unresolved")

    def test_long_graph_does_not_overflow_recursion(self):
        graph = {str(i): {str(i + 1)} for i in range(2500)}
        graph["2500"] = {"0"}
        self.assertEqual(len(strongly_connected_cycles(graph)[0]), 2501)


if __name__ == "__main__":
    unittest.main()
