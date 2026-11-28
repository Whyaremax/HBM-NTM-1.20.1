package com.hbm_m.inventory.menu;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.lib.RefStrings;

import dev.architectury.registry.menu.MenuRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(RefStrings.MODID, Registries.MENU);

    public static final RegistrySupplier<MenuType<BoxcarsMenu>> BOXCARS_MENU =
            MENUS.register("boxcars_menu", () -> new MenuType<>(BoxcarsMenu::new, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    public static final RegistrySupplier<MenuType<ResearchReactorMenu>> RESEARCH_REACTOR_MENU =
            MENUS.register("research_reactor_menu", () -> MenuRegistry.ofExtended(ResearchReactorMenu::new));

    public static final RegistrySupplier<MenuType<PWRMenu>> PWR_MENU = MENUS.register("pwr_menu", () -> MenuRegistry.ofExtended(PWRMenu::new));
    public static final RegistrySupplier<MenuType<MachinePurexMenu>> PUREX_MENU = MENUS.register("purex_menu", () -> MenuRegistry.ofExtended(MachinePurexMenu::new));
    public static final RegistrySupplier<MenuType<MachineStorageDrumMenu>> STORAGE_DRUM_MENU = MENUS.register("storage_drum_menu", () -> MenuRegistry.ofExtended(MachineStorageDrumMenu::new));
    public static final RegistrySupplier<MenuType<SpentFuelPoolMenu>> SPENT_FUEL_POOL = MENUS.register("spent_fuel_pool_menu",
            () -> MenuRegistry.ofExtended(SpentFuelPoolMenu::new));
    public static final RegistrySupplier<MenuType<WatzMenu>> WATZ_MENU = MENUS.register("watz_menu", () -> MenuRegistry.ofExtended(WatzMenu::new));
    public static final RegistrySupplier<MenuType<MachineRotaryFurnaceMenu>> ROTARY_FURNACE_MENU = MENUS.register("rotary_furnace_menu", () -> MenuRegistry.ofExtended(MachineRotaryFurnaceMenu::new));
    public static final RegistrySupplier<MenuType<MachineCompressorMenu>> COMPRESSOR_MENU = MENUS.register("compressor_menu", () -> MenuRegistry.ofExtended(MachineCompressorMenu::new));
    public static final RegistrySupplier<MenuType<FusionTorusMenu>> FUSION_TORUS_MENU = MENUS.register("fusion_torus_menu", () -> MenuRegistry.ofExtended(FusionTorusMenu::new));
    public static final RegistrySupplier<MenuType<FusionPlasmaForgeMenu>> FUSION_PLASMA_FORGE_MENU = MENUS.register("fusion_plasma_forge_menu", () -> MenuRegistry.ofExtended(FusionPlasmaForgeMenu::new));
    public static final RegistrySupplier<MenuType<DarkFusionMenu>> DARK_FUSION_MENU = MENUS.register("dark_fusion_menu", () -> MenuRegistry.ofExtended(DarkFusionMenu::new));
    public static final RegistrySupplier<MenuType<IcfMenu>> ICF_MENU = MENUS.register("icf_menu", () -> MenuRegistry.ofExtended(IcfMenu::new));
    public static final RegistrySupplier<MenuType<AshpitMenu>> ASHPIT_MENU = MENUS.register("ashpit_menu", () -> MenuRegistry.ofExtended(AshpitMenu::new));
    public static final RegistrySupplier<MenuType<SolidifierMenu>> SOLIDIFIER_MENU = MENUS.register("solidifier_menu", () -> MenuRegistry.ofExtended(SolidifierMenu::new));
    public static final RegistrySupplier<MenuType<ParticleAcceleratorMenu>> PARTICLE_ACCELERATOR_MENU =
            MENUS.register("particle_accelerator_menu", () -> MenuRegistry.ofExtended(ParticleAcceleratorMenu::new));
    public static final RegistrySupplier<MenuType<ExposureChamberMenu>> EXPOSURE_CHAMBER_MENU =
            MENUS.register("exposure_chamber_menu", () -> MenuRegistry.ofExtended(ExposureChamberMenu::new));
    public static final RegistrySupplier<MenuType<MachineCatalyticReformerMenu>> CATALYTIC_REFORMER_MENU = MENUS.register("catalytic_reformer_menu", () -> MenuRegistry.ofExtended(MachineCatalyticReformerMenu::new));
    public static final RegistrySupplier<MenuType<MachineCokerMenu>> COKER_MENU = MENUS.register("coker_menu", () -> MenuRegistry.ofExtended(MachineCokerMenu::new));
    public static final RegistrySupplier<MenuType<MachineVacuumDistillMenu>> VACUUM_DISTILL_MENU = MENUS.register("vacuum_distill_menu", () -> MenuRegistry.ofExtended(MachineVacuumDistillMenu::new));
    public static final RegistrySupplier<MenuType<MachineHydrotreaterMenu>> HYDROTREATER_MENU = MENUS.register("hydrotreater_menu", () -> MenuRegistry.ofExtended(MachineHydrotreaterMenu::new));
    public static final RegistrySupplier<MenuType<IcfPressMenu>> ICF_PRESS_MENU = MENUS.register("icf_press_menu", () -> MenuRegistry.ofExtended(IcfPressMenu::new));
    public static final RegistrySupplier<MenuType<MachinePyroOvenMenu>> PYROOVEN_MENU = MENUS.register("pyrooven_menu", () -> MenuRegistry.ofExtended(MachinePyroOvenMenu::new));
    public static final RegistrySupplier<MenuType<FusionKlystronMenu>> FUSION_KLYSTRON_MENU = MENUS.register("fusion_klystron_menu", () -> MenuRegistry.ofExtended(FusionKlystronMenu::new));
    public static final RegistrySupplier<MenuType<FusionBreederMenu>> FUSION_BREEDER_MENU = MENUS.register("fusion_breeder_menu", () -> MenuRegistry.ofExtended(FusionBreederMenu::new));
    public static final RegistrySupplier<MenuType<HeatExMenu>> HEATEX_MENU = MENUS.register("heatex_menu", () -> MenuRegistry.ofExtended(HeatExMenu::new));
    public static final RegistrySupplier<MenuType<IndustrialBoilerMenu>> INDUSTRIAL_BOILER_MENU = MENUS.register("industrial_boiler_menu", () -> MenuRegistry.ofExtended(IndustrialBoilerMenu::new));

    public static final RegistrySupplier<MenuType<MachineChemicalFactoryMenu>> CHEMICAL_FACTORY_MENU =
            MENUS.register("chemical_factory_menu", () -> MenuRegistry.ofExtended(MachineChemicalFactoryMenu::new));

    public static final RegistrySupplier<MenuType<MachineCrystallizerMenu>> CRYSTALLIZER_MENU =
            MENUS.register("crystallizer_menu", () -> MenuRegistry.ofExtended(MachineCrystallizerMenu::new));

    public static final RegistrySupplier<MenuType<ArmorTableMenu>> ARMOR_TABLE_MENU =
            MENUS.register("armor_table_menu", () -> MenuRegistry.ofExtended(ArmorTableMenu::new));

    public static final RegistrySupplier<MenuType<MachineBreederMenu>> BREEDER_MENU =
            MENUS.register("breeder_menu", () -> MenuRegistry.ofExtended(MachineBreederMenu::new));

    public static final RegistrySupplier<MenuType<MachineLargePylonMenu>> LARGE_PYLON_MENU =
            MENUS.register("large_pylon_menu", () -> MenuRegistry.ofExtended(MachineLargePylonMenu::new));

    public static final RegistrySupplier<MenuType<MachineAssemblerMenu>> MACHINE_ASSEMBLER_MENU =
            MENUS.register("machine_assembler_menu", () -> MenuRegistry.ofExtended(MachineAssemblerMenu::new));

    public static final RegistrySupplier<MenuType<MachineAdvancedAssemblerMenu>> ADVANCED_ASSEMBLY_MACHINE_MENU =
            MENUS.register("advanced_assembly_machine_menu", () -> MenuRegistry.ofExtended(MachineAdvancedAssemblerMenu::new));

    public static final RegistrySupplier<MenuType<MachineBatteryMenu>> MACHINE_BATTERY_MENU =
            MENUS.register("machine_battery_menu", () -> MenuRegistry.ofExtended(MachineBatteryMenu::new));

    public static final RegistrySupplier<MenuType<BatterySocketMenu>> BATTERY_SOCKET_MENU =
            MENUS.register("battery_socket_menu", () -> MenuRegistry.ofExtended(BatterySocketMenu::new));

    public static final RegistrySupplier<MenuType<BlastFurnaceMenu>> BLAST_FURNACE_MENU =
            MENUS.register("blast_furnace_menu", () -> MenuRegistry.ofExtended(BlastFurnaceMenu::new));

    public static final RegistrySupplier<MenuType<MachinePressMenu>> PRESS_MENU =
            MENUS.register("press_menu", () -> MenuRegistry.ofExtended(MachinePressMenu::new));

    public static final RegistrySupplier<MenuType<AnvilMenu>> ANVIL_MENU =
            MENUS.register("anvil_menu", () -> MenuRegistry.ofExtended(AnvilMenu::new));

    public static final RegistrySupplier<MenuType<MachineWoodBurnerMenu>> WOOD_BURNER_MENU =
            MENUS.register("wood_burner_menu", () -> MenuRegistry.ofExtended(MachineWoodBurnerMenu::new));

    public static final RegistrySupplier<MenuType<MachineShredderMenu>> SHREDDER_MENU =
            MENUS.register("shredder_menu", () -> MenuRegistry.ofExtended(MachineShredderMenu::new));

    public static final RegistrySupplier<MenuType<MachineOreSlopperMenu>> ORE_SLOPPER_MENU =
            MENUS.register("ore_slopper_menu", () -> MenuRegistry.ofExtended(MachineOreSlopperMenu::new));

    public static final RegistrySupplier<MenuType<MachineCombinationOvenMenu>> COMBINATION_OVEN_MENU =
            MENUS.register("combination_oven_menu", () -> MenuRegistry.ofExtended(MachineCombinationOvenMenu::new));

    public static final RegistrySupplier<MenuType<MachineArcFurnaceMenu>> ARC_FURNACE_MENU =
            MENUS.register("arc_furnace_menu", () -> MenuRegistry.ofExtended(MachineArcFurnaceMenu::new));

    public static final RegistrySupplier<MenuType<MachineCentrifugeMenu>> CENTRIFUGE_MENU =
            MENUS.register("centrifuge_menu", () -> MenuRegistry.ofExtended(MachineCentrifugeMenu::new));

    public static final RegistrySupplier<MenuType<MachineCrucibleMenu>> CRUCIBLE_MENU =
            MENUS.register("crucible_menu", () -> MenuRegistry.ofExtended(MachineCrucibleMenu::new));

    public static final RegistrySupplier<MenuType<MachineGasCentrifugeMenu>> GAS_CENTRIFUGE_MENU =
            MENUS.register("gas_centrifuge_menu", () -> MenuRegistry.ofExtended(MachineGasCentrifugeMenu::new));

    public static final RegistrySupplier<MenuType<IronCrateMenu>> IRON_CRATE_MENU =
            MENUS.register("iron_crate_menu", () -> MenuRegistry.ofExtended(IronCrateMenu::new));

    public static final RegistrySupplier<MenuType<IronCrateMenu>> PORTABLE_IRON_CRATE_MENU =
            MENUS.register("portable_iron_crate_menu", () -> MenuRegistry.ofExtended(IronCrateMenu::new));

    public static final RegistrySupplier<MenuType<SteelCrateMenu>> STEEL_CRATE_MENU =
            MENUS.register("steel_crate_menu", () -> MenuRegistry.ofExtended(SteelCrateMenu::new));

    public static final RegistrySupplier<MenuType<DeshCrateMenu>> DESH_CRATE_MENU =
            MENUS.register("desh_crate_menu", () -> MenuRegistry.ofExtended(DeshCrateMenu::new));

    public static final RegistrySupplier<MenuType<TungstenCrateMenu>> TUNGSTEN_CRATE_MENU =
            MENUS.register("tungsten_crate_menu", () -> MenuRegistry.ofExtended(TungstenCrateMenu::new));

    public static final RegistrySupplier<MenuType<TemplateCrateMenu>> TEMPLATE_CRATE_MENU =
            MENUS.register("template_crate_menu", () -> MenuRegistry.ofExtended(TemplateCrateMenu::new));

    public static final RegistrySupplier<MenuType<MachineFluidTankMenu>> FLUID_TANK_MENU =
            MENUS.register("fluid_tank_menu", () -> MenuRegistry.ofExtended(MachineFluidTankMenu::new));

    public static final RegistrySupplier<MenuType<Bat9000Menu>> BAT9000_MENU =
            MENUS.register("bat9000_menu", () -> MenuRegistry.ofExtended(Bat9000Menu::new));

    public static final RegistrySupplier<MenuType<BarrelIronMenu>> BARREL_IRON_MENU =
            MENUS.register("barrel_iron_menu", () -> MenuRegistry.ofExtended(BarrelIronMenu::new));

    public static final RegistrySupplier<MenuType<BarrelSteelMenu>> BARREL_STEEL_MENU =
            MENUS.register("barrel_steel_menu", () -> MenuRegistry.ofExtended(BarrelSteelMenu::new));

    public static final RegistrySupplier<MenuType<MachineChemicalPlantMenu>> CHEMICAL_PLANT_MENU =
            MENUS.register("chemical_plant_menu", () -> MenuRegistry.ofExtended(MachineChemicalPlantMenu::new));

    public static final RegistrySupplier<MenuType<SoyuzLauncherMenu>> SOYUZ_LAUNCHER_MENU =
            MENUS.register("soyuz_launcher_menu", () -> MenuRegistry.ofExtended(SoyuzLauncherMenu::new));

    public static final RegistrySupplier<MenuType<MachineSatLinkerMenu>> MACHINE_SATLINKER_MENU =
            MENUS.register("machine_satlinker_menu", () -> MenuRegistry.ofExtended(MachineSatLinkerMenu::new));

    public static final RegistrySupplier<MenuType<SatDockMenu>> SAT_DOCK_MENU =
            MENUS.register("sat_dock_menu", () -> MenuRegistry.ofExtended(SatDockMenu::new));

    public static final RegistrySupplier<MenuType<SoyuzCapsuleMenu>> SOYUZ_CAPSULE_MENU =
            MENUS.register("soyuz_capsule_menu", () -> MenuRegistry.ofExtended(SoyuzCapsuleMenu::new));

    public static final RegistrySupplier<MenuType<MachineCyclotronMenu>> CYCLOTRON_MENU =
            MENUS.register("cyclotron_menu", () -> MenuRegistry.ofExtended(MachineCyclotronMenu::new));

    public static final RegistrySupplier<MenuType<MachineZirnoxMenu>> ZIRNOX_MENU =
            MENUS.register("zirnox_menu", () -> MenuRegistry.ofExtended(MachineZirnoxMenu::new));

    public static final RegistrySupplier<MenuType<MachineArcWelderMenu>> ARC_WELDER_MENU =
            MENUS.register("arc_welder_menu", () -> MenuRegistry.ofExtended(MachineArcWelderMenu::new));

    public static final RegistrySupplier<MenuType<MachineSolderingStationMenu>> SOLDERING_STATION_MENU =
            MENUS.register("soldering_station_menu", () -> MenuRegistry.ofExtended(MachineSolderingStationMenu::new));

    public static final RegistrySupplier<MenuType<MachineMixerMenu>> MIXER_MENU =
            MENUS.register("mixer_menu", () -> MenuRegistry.ofExtended(MachineMixerMenu::new));

    public static final RegistrySupplier<MenuType<MachineDerrickMenu>> DERRICK_MENU =
            MENUS.register("derrick_menu", () -> MenuRegistry.ofExtended(MachineDerrickMenu::new));

    public static final RegistrySupplier<MenuType<MachineRbmkConsoleMenu>> RBMK_CONSOLE_MENU =
            MENUS.register("rbmk_console_menu", () -> MenuRegistry.ofExtended(MachineRbmkConsoleMenu::new));

    public static final RegistrySupplier<MenuType<MachineFlareStackMenu>> FLARE_STACK_MENU =
            MENUS.register("flare_stack_menu", () -> MenuRegistry.ofExtended(MachineFlareStackMenu::new));

    public static final RegistrySupplier<MenuType<MachinePumpjackMenu>> PUMPJACK_MENU =
            MENUS.register("pumpjack_menu", () -> MenuRegistry.ofExtended(MachinePumpjackMenu::new));

    public static final RegistrySupplier<MenuType<MachineRadarMenu>> RADAR_MENU =
            MENUS.register("radar_menu", () -> MenuRegistry.ofExtended(MachineRadarMenu::new));

    public static final RegistrySupplier<MenuType<MachineRadarSlotsMenu>> RADAR_SLOTS_MENU =
            MENUS.register("radar_slots_menu", () -> MenuRegistry.ofExtended(MachineRadarSlotsMenu::new));

    public static final RegistrySupplier<MenuType<MachineCrackingTowerMenu>> CRACKING_TOWER_MENU =
            MENUS.register("cracking_tower_menu", () -> MenuRegistry.ofExtended(MachineCrackingTowerMenu::new));

    public static final RegistrySupplier<MenuType<MachineFractionTowerMenu>> FRACTION_TOWER_MENU =
            MENUS.register("fraction_tower_menu", () -> MenuRegistry.ofExtended(MachineFractionTowerMenu::new));

    public static final RegistrySupplier<MenuType<MachineMiningDrillMenu>> MINING_DRILL_MENU =
            MENUS.register("mining_drill_menu", () -> MenuRegistry.ofExtended(MachineMiningDrillMenu::new));

    public static final RegistrySupplier<MenuType<MachineFelMenu>> FEL_MENU =
            MENUS.register("fel_menu", () -> MenuRegistry.ofExtended(MachineFelMenu::new));

    public static final RegistrySupplier<MenuType<MachineSilexMenu>> SILEX_MENU =
            MENUS.register("silex_menu", () -> MenuRegistry.ofExtended(MachineSilexMenu::new));

    public static final RegistrySupplier<MenuType<MachineTurbineMenu>> TURBINE_MENU =
            MENUS.register("turbine_menu", () -> MenuRegistry.ofExtended(MachineTurbineMenu::new));
    public static final RegistrySupplier<MenuType<MachineLargeTurbineMenu>> LARGE_TURBINE_MENU =
            MENUS.register("large_turbine_menu", () -> MenuRegistry.ofExtended(MachineLargeTurbineMenu::new));

    public static final RegistrySupplier<MenuType<MachineSteamTurbineMenu>> STEAM_TURBINE_MENU =
            MENUS.register("steam_turbine_menu", () -> MenuRegistry.ofExtended(MachineSteamTurbineMenu::new));

    public static final RegistrySupplier<MenuType<MachineSubstationMenu>> SUBSTATION_MENU =
            MENUS.register("substation_menu", () -> MenuRegistry.ofExtended(MachineSubstationMenu::new));

    public static final RegistrySupplier<MenuType<MachineFrackingTowerMenu>> FRACTURING_TOWER_MENU =
            MENUS.register("fracking_tower_menu", () -> MenuRegistry.ofExtended(MachineFrackingTowerMenu::new));

    public static final RegistrySupplier<MenuType<MachineRefineryMenu>> REFINERY_MENU =
            MENUS.register("refinery_menu", () -> MenuRegistry.ofExtended(MachineRefineryMenu::new));

    public static final RegistrySupplier<MenuType<LaunchPadLargeMenu>> LAUNCH_PAD_LARGE_MENU =
            MENUS.register("launch_pad_large_menu", () -> MenuRegistry.ofExtended(LaunchPadLargeMenu::new));

    public static final RegistrySupplier<MenuType<LaunchPadRustedMenu>> LAUNCH_PAD_RUSTED_MENU =
            MENUS.register("launch_pad_rusted_menu", () -> MenuRegistry.ofExtended(LaunchPadRustedMenu::new));

    public static final RegistrySupplier<MenuType<NukeFatManMenu>> NUKE_FAT_MAN_MENU =
            MENUS.register("nuke_fat_man_menu", () -> MenuRegistry.ofExtended(NukeFatManMenu::new));

    public static final RegistrySupplier<MenuType<NukePrototypeMenu>> NUKE_PROTOTYPE_MENU =
            MENUS.register("nuke_prototype_menu", () -> MenuRegistry.ofExtended(NukePrototypeMenu::new));

    public static final RegistrySupplier<MenuType<DataDrivenBombMenu>> DATA_DRIVEN_BOMB_MENU =
            MENUS.register("data_driven_bomb_menu", () -> MenuRegistry.ofExtended(DataDrivenBombMenu::new));

    public static final RegistrySupplier<MenuType<HeatingOvenMenu>> HEATING_OVEN_MENU =
            MENUS.register("heating_oven_menu", () -> MenuRegistry.ofExtended(HeatingOvenMenu::new));

    // ─── RBMK Column Menus ───────────────────────────────────────────────────

    public static final RegistrySupplier<MenuType<RBMKRodMenu>> RBMK_ROD_MENU =
            MENUS.register("rbmk_rod_menu", () -> MenuRegistry.ofExtended(RBMKRodMenu::new));

    public static final RegistrySupplier<MenuType<RBMKControlMenu>> RBMK_CONTROL_MENU =
            MENUS.register("rbmk_control_menu", () -> MenuRegistry.ofExtended(RBMKControlMenu::new));
    public static final RegistrySupplier<MenuType<RadioInstrumentMenu>> RADIO_INSTRUMENT_MENU =
            MENUS.register("radio_instrument_menu", () -> MenuRegistry.ofExtended(RadioInstrumentMenu::new));

    public static final RegistrySupplier<MenuType<RBMKBoilerMenu>> RBMK_BOILER_MENU =
            MENUS.register("rbmk_boiler_menu", () -> MenuRegistry.ofExtended(RBMKBoilerMenu::new));

    public static final RegistrySupplier<MenuType<RBMKCoolerMenu>> RBMK_COOLER_MENU =
            MENUS.register("rbmk_cooler_menu", () -> MenuRegistry.ofExtended(RBMKCoolerMenu::new));

    public static final RegistrySupplier<MenuType<RBMKHeaterMenu>> RBMK_HEATER_MENU =
            MENUS.register("rbmk_heater_menu", () -> MenuRegistry.ofExtended(RBMKHeaterMenu::new));

    public static final RegistrySupplier<MenuType<RBMKStorageMenu>> RBMK_STORAGE_MENU =
            MENUS.register("rbmk_storage_menu", () -> MenuRegistry.ofExtended(RBMKStorageMenu::new));
    public static final RegistrySupplier<MenuType<RBMKCraneMenu>> RBMK_CRANE_MENU =
            MENUS.register("rbmk_crane_menu", () -> MenuRegistry.ofExtended(RBMKCraneMenu::new));

    public static final RegistrySupplier<MenuType<RBMKOutgasserMenu>> RBMK_OUTGASSER_MENU =
            MENUS.register("rbmk_outgasser_menu", () -> MenuRegistry.ofExtended(RBMKOutgasserMenu::new));

    /** Ein gemeinsamer MenuType fuer alle Turret-Varianten - siehe {@link TurretMenu}. */
    public static final RegistrySupplier<MenuType<TurretMenu>> TURRET_MENU =
            MENUS.register("turret_menu", () -> MenuRegistry.ofExtended(TurretMenu::new));

    public static final RegistrySupplier<MenuType<MissileAssemblyMenu>> MISSILE_ASSEMBLY_MENU =
            MENUS.register("missile_assembly_menu", () -> MenuRegistry.ofExtended(MissileAssemblyMenu::new));

    public static void init() {
        MENUS.register();
    }
}
