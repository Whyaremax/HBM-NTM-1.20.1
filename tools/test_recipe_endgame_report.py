import unittest
from report_endgame_reachability import BOMBS, FUSION_STARTER_FLUIDS, FUSION_STARTER_ITEMS, summarize


class EndgameReportTest(unittest.TestCase):
    def fixture(self):
        runtime = {"generated_at": "same", "mods": ["hbm_m"], "items": {"hbm_m:" + s: 1 for s in BOMBS.values()}}
        report = {"runtime_snapshot": "same", "assumptions": ["machine construction required"],
                  "obtainable_via": {"item:hbm_m:" + s: "test" for s in BOMBS.values()}, "recipes": []}
        definitions = {name: {"components": [["hbm_m:missing", "hbm_m:available"]]} for name in BOMBS}
        return report, runtime, definitions

    def test_rejects_stale_or_machine_assumed_reports(self):
        report, runtime, definitions = self.fixture()
        report["runtime_snapshot"] = "old"
        with self.assertRaises(ValueError): summarize(report, runtime, definitions)
        report["runtime_snapshot"] = "same"
        report["assumptions"] = []
        with self.assertRaises(ValueError): summarize(report, runtime, definitions)

    def test_shell_is_not_a_complete_loadout_and_alternatives_are_or(self):
        report, runtime, definitions = self.fixture()
        result = summarize(report, runtime, definitions)
        self.assertTrue(result["bombs"]["fat_man"]["shell_obtainable"])
        self.assertFalse(result["bombs"]["fat_man"]["complete_dependency_path"])
        report["obtainable_via"]["item:hbm_m:available"] = "source"
        result = summarize(report, runtime, definitions)
        self.assertTrue(all(b["complete_dependency_path"] for b in result["bombs"].values()))

    def test_plasma_facility_is_separate_from_unresolved_endgame_inputs(self):
        report, runtime, definitions = self.fixture()
        for name in ("plasma_forge", "quantum_computer", "heavy_duty_element", "plate_cast_schrabidate"):
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:plasma_forge"] = "paid-construction"
        report["recipes"].append({"status": "unresolved", "outputs": ["item:hbm_m:heavy_duty_element"]})
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:plasma_forge"]["status"])
        self.assertEqual("blocked", rows["hbm_m:heavy_duty_element"]["status"])
        self.assertEqual("no_audited_recipe", rows["hbm_m:quantum_computer"]["status"])

    def test_fusion_starter_requires_plumbing_and_pressure_one_coolant(self):
        report, runtime, definitions = self.fixture()
        nodes = {"item:hbm_m:" + name for name in FUSION_STARTER_ITEMS}
        nodes |= {"fluid:hbm_m:" + name for name in FUSION_STARTER_FLUIDS}
        missing = {"item:hbm_m:fluid_duct", "fluid:hbm_m:perfluoromethyl@pressure=1"}
        report["obtainable_via"].update(dict.fromkeys(nodes - missing, "test-path"))
        report["recipes"].append({"status": "unresolved", "outputs": ["fluid:hbm_m:perfluoromethyl@pressure=1"]})
        fusion = summarize(report, runtime, definitions)["fusion_starter"]
        self.assertFalse(fusion["complete_dependency_path"])
        self.assertEqual("no_audited_recipe", fusion["resources"]["item:hbm_m:fluid_duct"]["status"])
        self.assertEqual("blocked", fusion["resources"]["fluid:hbm_m:perfluoromethyl@pressure=1"]["status"])
        report["obtainable_via"].update(dict.fromkeys(missing, "test-path"))
        self.assertTrue(summarize(report, runtime, definitions)["fusion_starter"]["complete_dependency_path"])

    def test_reformer_and_required_converter_have_separate_actual_producer_paths(self):
        report, runtime, definitions = self.fixture()
        for name in ("catalytic_reformer", "catalytic_converter"):
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:catalytic_reformer"] = "actual-paid-assembler"
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:catalytic_reformer"]["status"])
        self.assertEqual("no_audited_recipe", rows["hbm_m:catalytic_converter"]["status"])

    def test_smoke_and_solidifier_bootstrap_are_visible_not_assumed_sources(self):
        report, runtime, definitions = self.fixture()
        for name in ("solidifier", "chimney_industrial", "ashpit", "piston_pneumatic", "mud_ingot", "combine_steel_ingot"):
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:solidifier"] = "actual-construction"
        report["recipes"].append({"status": "unresolved", "outputs": ["item:hbm_m:mud_ingot"]})
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:solidifier"]["status"])
        self.assertEqual("blocked", rows["hbm_m:mud_ingot"]["status"])
        for name in ("chimney_industrial", "ashpit", "piston_pneumatic", "combine_steel_ingot"):
            self.assertEqual("no_audited_recipe", rows["hbm_m:" + name]["status"])

    def test_completed_solidifier_outputs_still_require_real_producer_paths(self):
        report, runtime, definitions = self.fixture()
        names = ("ore_oil_sand", "crude_tar", "crack_tar", "wood_tar", "paraffin_tar",
                 "solid_fuel", "solid_fuel_bf", "nugget_mercury", "nugget_mercury_tiny")
        for name in names:
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:crude_tar"] = "actual-solidifier-route"
        report["recipes"].append({"status": "unresolved", "outputs": ["item:hbm_m:solid_fuel_bf"]})
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:crude_tar"]["status"])
        self.assertEqual("blocked", rows["hbm_m:solid_fuel_bf"]["status"])
        for name in set(names) - {"crude_tar", "solid_fuel_bf"}:
            self.assertEqual("no_audited_recipe", rows["hbm_m:" + name]["status"])

    def test_coke_families_are_separate_targets_not_assumed_coal_aliases(self):
        report, runtime, definitions = self.fixture()
        for name in ("coke_coal", "coke_lignite", "coke_petroleum", "combination_oven"):
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:coke_petroleum"] = "actual-thermal-coker"
        report["recipes"].append({"status": "unresolved", "outputs": ["item:hbm_m:coke_coal"]})
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:coke_petroleum"]["status"])
        self.assertEqual("blocked", rows["hbm_m:coke_coal"]["status"])
        self.assertEqual("no_audited_recipe", rows["hbm_m:coke_lignite"]["status"])
        self.assertEqual("no_audited_recipe", rows["hbm_m:combination_oven"]["status"])

    def test_heater_facilities_and_ash_need_actual_audited_producers(self):
        report, runtime, definitions = self.fixture()
        names = ("electric_heater", "firebox", "heating_oven", "wood_ash_powder",
                 "coal_ash_powder", "misc_ash_powder")
        for name in names:
            runtime["items"]["hbm_m:" + name] = 1
        report["obtainable_via"]["item:hbm_m:firebox"] = "actual-tier-two-anvil"
        report["obtainable_via"]["item:hbm_m:coal_ash_powder"] = "actual-fuel-and-ashpit"
        report["recipes"].append({"status": "unresolved", "outputs": ["item:hbm_m:heating_oven"]})
        rows = {row["item"]: row for row in summarize(report, runtime, definitions)["targets"]
                if row["group"] == "nuclear_engineering"}
        self.assertEqual("reachable", rows["hbm_m:firebox"]["status"])
        self.assertEqual("reachable", rows["hbm_m:coal_ash_powder"]["status"])
        self.assertEqual("blocked", rows["hbm_m:heating_oven"]["status"])
        for name in ("electric_heater", "wood_ash_powder", "misc_ash_powder"):
            self.assertEqual("no_audited_recipe", rows["hbm_m:" + name]["status"])


if __name__ == "__main__": unittest.main()
