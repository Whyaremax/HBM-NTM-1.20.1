#!/usr/bin/env python3
"""Inspect the exact distributable Forge JAR produced by the release build."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import struct
from pathlib import Path
from zipfile import BadZipFile, ZipFile


MINIMUM_COUNTS = {
    "data/hbm_m/recipes/": 900,
    "data/hbm_m/loot_tables/": 900,
    "data/hbm_m/tags/": 20,
    "assets/hbm_m/blockstates/": 850,
    "assets/hbm_m/models/": 4_000,
}
REQUIRED_FILES = {
    "META-INF/ATTRIBUTION.md",
    "META-INF/LICENSE",
    "META-INF/LICENSE.LESSER",
    "com/hbm_m/network/RBMKControlCurvePacket.class",
    "com/hbm_m/client/render/implementations/RBMKWallDisplayRenderer.class",
    "com/hbm_m/client/render/implementations/RBMKControlCapMotion.class",
    "com/hbm_m/radio/RadioBus.class",
    "com/hbm_m/blockentity/machines/rbmk/RadioTorchBlockEntity.class",
    "com/hbm_m/client/render/implementations/RBMKGaugeRenderer.class",
    "com/hbm_m/client/render/implementations/RBMKRadioControlRenderer.class",
    "com/hbm_m/blockentity/machines/rbmk/RadioControlState.class",
    "assets/hbm_m/textures/gui/machine/gui_rbmk_lever.png",
    "assets/hbm_m/textures/gui/machine/gui_rbmk_keypad.png",
    "assets/hbm_m/models/rbmk/models/lever.obj",
    "assets/hbm_m/models/rbmk/models/button.obj",
    *(f"assets/hbm_m/sounds/block/rbmk/{sound}.ogg"
      for sound in ("lever_start", "lever_stop", *(f"spark{i}" for i in range(1, 7)))),
    *(f"data/hbm_m/recipes/rbmk/radio_{name}.json" for name in ("sender", "lever", "keypad")),
    "assets/hbm_m/models/rbmk/models/gauge.obj",
    "assets/hbm_m/models/block/rbmk/radio_torch.obj",
    "assets/hbm_m/textures/block/rbmk/rtty_gauge.png",
    "assets/hbm_m/textures/gui/machine/gui_rbmk_gauge.png",
    *(f"data/hbm_m/recipes/rbmk/{name}.json" for name in ("radio_reader", "radio_receiver", "gauge")),
    "com/hbm_m/client/render/implementations/RBMKRadioReadoutRenderer.class",
    "com/hbm_m/blockentity/machines/rbmk/RadioReadoutState.class",
    *(f"assets/hbm_m/textures/gui/machine/gui_rbmk_{name}.png" for name in ("indicator", "numitron", "graph")),
    *(f"assets/hbm_m/textures/models/rbmk/{name}.png" for name in ("indicator", "numitron", "numitron_lights")),
    *(f"assets/hbm_m/models/rbmk/models/{name}.obj" for name in ("indicator", "numitron")),
    "assets/hbm_m/textures/item/circuit_numitron.png",
    "assets/hbm_m/models/item/circuit_numitron.json",
    *(f"data/hbm_m/recipes/rbmk/{name}.json" for name in ("indicator", "numitron", "graph", "numitron_circuit")),
    "assets/hbm_m/models/rbmk/models/rbmk_rods.obj",
    *(f"assets/hbm_m/textures/block/rbmk/rbmk_control{suffix}.png"
      for suffix in ("", "_auto", "_red", "_yellow", "_green", "_blue", "_purple")),
    "assets/hbm_m/textures/gui/reactors/gui_rbmk_control.png",
    "assets/hbm_m/textures/gui/reactors/gui_rbmk_control_auto.png",
    "assets/hbm_m/models/block/rbmk/rbmk_panel_casing.json",
    "assets/hbm_m/textures/block/rbmk/rbmk_display.png",
    "data/hbm_m/recipes/rbmk/display.json",
    "data/hbm_m/recipes/rbmk/display_blank.json",
    "com/hbm_m/armormod/item/ItemModServos.class",
    "com/hbm_m/armormod/item/LiquidatorMedalItem.class",
    "com/hbm_m/armormod/item/MedicalArmorModItem.class",
    "com/hbm_m/armormod/item/ReactiveArmorModItem.class",
    "com/hbm_m/armormod/item/ReactiveDefenseItem.class",
    "com/hbm_m/armormod/item/ArmorMagnetItem.class",
    "com/hbm_m/armormod/item/ArmorLubricantItem.class",
    "com/hbm_m/armormod/item/ItemModHealth.class",
    "com/hbm_m/armormod/item/ArmorRevivalItem.class",
    "com/hbm_m/mixin/ArmorRevivalMixin.class",
    "com/hbm_m/armormod/item/WeatherCharmItem.class",
    "com/hbm_m/armormod/item/LifeExtenderItem.class",
    "com/hbm_m/network/LifeExtenderHudPacket.class",
    "com/hbm_m/client/overlay/LifeExtenderOverlay.class",
    "com/hbm_m/armormod/item/NeutrinoLensItem.class",
    "com/hbm_m/satellite/NeutrinoLensScanner.class",
    "com/hbm_m/network/NeutrinoMarkersPacket.class",
    "com/hbm_m/client/NeutrinoMarkerRenderer.class",
    "com/hbm_m/armormod/item/BackTeslaItem.class",
    "com/hbm_m/armormod/item/QueenOfSpadesItem.class",
    "assets/hbm_m/models/item/card_qos.json",
    "assets/hbm_m/textures/item/card_qos.png",
    "com/hbm_m/armormod/item/PortableJetpackItem.class",
    "com/hbm_m/armormod/item/JetpackReserveItem.class",
    "com/hbm_m/powerarmor/PortableJetpackFlight.class",
    "com/hbm_m/client/model/PortableJetpackLayer.class",
    "com/hbm_m/network/PortableJetpackInputPacket.class",
    "com/hbm_m/explosion/service/BlastLayers.class",
    "assets/hbm_m/sounds/tool/jetpack_tank.ogg",
    "assets/hbm_m/sounds/weapon/jetpack_thrust.ogg",
    "data/hbm_m/recipes/armor/tank_steel.json",
    "data/hbm_m/recipes/chemplant/fill_jetpack_reserve.json",
    *(f"assets/hbm_m/textures/models/jetpack_{profile}.png" for profile in ("fly", "break", "vector", "boost")),
    *(f"data/hbm_m/recipes/armor/jetpack_{profile}.json" for profile in ("fly", "break", "vector", "boost")),
    "com/hbm_m/blockentity/machines/TeslaCoilBlockEntity.class",
    "com/hbm_m/network/TeslaArcPacket.class",
    "assets/hbm_m/models/entity/back_tesla.obj",
    "assets/hbm_m/models/block/tesla_coil.obj",
    "assets/hbm_m/textures/block/back_tesla_model.png",
    "assets/hbm_m/textures/block/tesla_coil.png",
    "assets/hbm_m/sounds/weapon/tesla1.ogg",
    "data/hbm_m/recipes/armor/back_tesla.json",
    "data/hbm_m/recipes/crafting/tesla.json",
    "data/hbm_m/recipes/crafting/machine_transformer.json",
    "data/hbm_m/recipes/crafting/meteor_battery.json",
    "assets/hbm_m/models/item/neutrino_lens.json",
    "assets/hbm_m/textures/item/neutrino_lens.png",
    "data/hbm_m/recipes/armor/neutrino_lens.json",
    "data/hbm_m/recipes/crafting/photovoltaic_panel.json",
    "com/hbm_m/worldgen/AustraliumDepositFilter.class",
    "assets/hbm_m/textures/misc/overlay_misc.png",
    "assets/hbm_m/textures/block/ore_australium.png",
    "assets/hbm_m/models/item/australium_iii.json",
    "assets/hbm_m/textures/item/australium_iii.png",
    "data/hbm_m/recipes/armor/australium_iii.json",
    "data/hbm_m/recipes/crafting/australium_ingot_from_nuggets.json",
    "data/hbm_m/recipes/smelting/australium_ore.json",
    "data/hbm_m/worldgen/placed_feature/ore_australium_placed.json",
    "data/hbm_m/worldgen/configured_feature/ore_australium.json",
    "data/hbm_m/forge/biome_modifier/add_ore_australium.json",
    "com/hbm_m/armormod/item/ItemModBattery.class",
    *(f"data/hbm_m/recipes/armor/{recipe}.json" for recipe in ("armor_battery", "armor_battery_mk2", "armor_battery_mk3")),
    *(f"data/hbm_m/recipes/{recipe}_pack.json" for recipe in ("capacitor_gold", "capacitor_niobium", "capacitor_tantalum")),
    *(f"assets/hbm_m/models/item/{model}_pack.json" for model in ("capacitor_gold", "capacitor_niobium", "capacitor_tantalum")),
    *(f"assets/hbm_m/textures/block/machine/{texture}.png" for texture in ("capacitor_gold", "capacitor_niobium", "capacitor_tantalum")),
    "com/hbm_m/armormod/item/GoldenWireCutterItem.class",
    "com/hbm_m/handler/CreeperDisarm.class",
    "com/hbm_m/handler/CreeperDisarm$FuseAccess.class",
    "com/hbm_m/mixin/CreeperMixin.class",
    "data/hbm_m/recipes/armor/defuser_gold.json",
    "assets/hbm_m/sounds/tool/creeper_pin_pull.ogg",
    "assets/hbm_m/models/item/defuser_gold.json",
    "assets/hbm_m/textures/item/defuser_gold.png",
    "com/hbm_m/block/generic/PedestalBlock.class",
    "com/hbm_m/blockentity/PedestalBlockEntity.class",
    "com/hbm_m/handler/WeatherPedestals.class",
    "com/hbm_m/client/render/implementations/PedestalRenderer.class",
    "assets/hbm_m/blockstates/pedestal.json",
    "assets/hbm_m/models/block/pedestal.json",
    "assets/hbm_m/models/item/pedestal.json",
    "data/hbm_m/loot_tables/blocks/pedestal.json",
    "data/hbm_m/recipes/crafting/pedestal.json",
    "com/hbm_m/entity/projectile/NaturalMeteorEntity.class",
    "com/hbm_m/block/generic/CorruptedBroadcasterBlock.class",
    "com/hbm_m/client/render/projectile/NaturalMeteorRenderer.class",
    "assets/hbm_m/textures/block/block_meteor_molten.png",
    "assets/hbm_m/sounds/world/natural_meteor_fall.ogg",
    *(f"assets/hbm_m/sounds/world/corrupted_broadcast{i}.ogg" for i in range(1, 4)),
    *(f"data/hbm_m/recipes/armor/{name}.json" for name in ("protection_charm", "meteor_charm")),
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("protection_charm", "meteor_charm")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    "data/hbm_m/recipes/armor/shackles.json",
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("scrumpy", "wild_p", "shackles")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    *(f"data/hbm_m/recipes/armor/{name}.json" for name in ("heart_container", "heart_booster", "heart_fab", "black_diamond")),
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("heart_piece", "heart_container", "heart_booster", "heart_fab", "black_diamond", "coin_creeper")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    "com/hbm_m/mixin/ItemStackArmorLubricationMixin.class",
    "com/hbm_m/entity/mob/CyberCrabEntity.class",
    "com/hbm_m/block/generic/CyberCrabAssemblerBlock.class",
    "com/hbm_m/client/render/entity/CyberCrabRenderer.class",
    "assets/hbm_m/textures/entity/cyber_crab.png",
    "assets/hbm_m/textures/item/wd40.png",
    "assets/hbm_m/models/item/wd40.json",
    "assets/hbm_m/sounds/mob/cyber_crab_shot.ogg",
    *(f"assets/hbm_m/sounds/mob/cyber_crab_radio{sample}.ogg" for sample in range(1, 16)),
    "com/hbm_m/network/ArmorMagnetC2SPacket.class",
    "assets/hbm_m/models/item/wire_dense_mingrade.json",
    "assets/hbm_m/textures/item/fusion_wire_dense_template.png",
    "assets/minecraft/atlases/blocks.json",
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("lodestone", "horseshoe_magnet", "industrial_magnet")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    *(f"data/hbm_m/recipes/armor/{part}.json" for part in
      ("horseshoe_magnet", "industrial_magnet", "lodestone_iron_crystal")),
    "com/hbm_m/mixin/FurnaceResultSlotMixin.class",
    "com/hbm_m/compat/FirstAidHealing.class",
    "com/hbm_m/handler/MedicalArmorLoot.class",
    "data/hbm_m/loot_tables/chests/red_room_pedestal.json",
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("bandaid", "serum", "quartz_plutonium", "morning_glory",
      "spider_milk", "ink", "bathwater", "bathwater_mk2", "bottle_mercury")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    *(f"data/hbm_m/recipes/armor/{part}.json" for part in
      ("servo_set", "servo_set_desh", "medal_liquidator", "au198_ingot_to_nuggets", "au198_nuggets_to_ingot",
       "ink", "bathwater_mk2", "bottle_mercury", "mercury_bottle_unpack")),
    *(f"assets/hbm_m/{path.format(item=item)}"
      for item in ("servo_set", "servo_set_desh", "medal_liquidator", "debris_fuel")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    "com/hbm_m/armormod/item/GasSensorItem.class",
    "com/hbm_m/armormod/item/NightVisionModItem.class",
    "com/hbm_m/network/HelmetOpticsC2SPacket.class",
    "com/hbm_m/client/HelmetNightVisionOptics.class",
    "assets/hbm_m/sounds/techboop.ogg",
    *(f"data/hbm_m/recipes/armor/{part}.json" for part in ("gas_tester", "night_vision")),
    *(f"assets/hbm_m/{path.format(item=item)}" for item in ("gas_tester", "night_vision")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    "com/hbm_m/armormod/item/ArmorPadItem.class",
    "com/hbm_m/armormod/item/ArmorPolishItem.class",
    "com/hbm_m/armormod/item/ObsidianCladdingItem.class",
    "com/hbm_m/handler/ArmorPolishLoot.class",
    "com/hbm_m/mixin/ItemEntityCladdingMixin.class",
    *(f"data/hbm_m/recipes/armor/{part}.json" for part in ("pads_rubber", "pads_slime", "pads_static", "cladding_obsidian")),
    *(f"assets/hbm_m/{path.format(item=item)}"
      for item in ("pads_rubber", "pads_slime", "pads_static", "cladding_obsidian", "armor_polish")
      for path in ("models/item/{item}.json", "textures/item/{item}.png")),
    "com/hbm_m/powerarmor/ClassicPowerArmor.class",
    "com/hbm_m/recipe/AjroRecolorRecipe.class",
    "com/hbm_m/recipe/AjroRecolorRecipe$Serializer.class",
    *(f"data/hbm_m/recipes/armor/plate_armor_{grade}.json" for grade in ("titanium", "ajr")),
    *(f"data/hbm_m/recipes/armor/{suit}_{part}.json" for suit in ("t51", "ajr", "ajro")
      for part in ("helmet", "chestplate", "leggings", "boots")),
    "com/hbm_m/powerarmor/ExpeditionArmor.class",
    "com/hbm_m/powerarmor/RemnantArmor.class",
    "com/hbm_m/powerarmor/RemnantMelee.class",
    "com/hbm_m/powerarmor/render/RemnantMeleeClient.class",
    "com/hbm_m/network/RemnantMeleeInputPacket.class",
    "com/hbm_m/network/RemnantMeleeMotionPacket.class",
    "data/hbm_m/recipes/armor/gun_pa_melee.json",
    "assets/hbm_m/models/item/gun_pa_melee.json",
    "com/hbm_m/entity/projectile/NcrRocketEntity.class",
    "com/hbm_m/network/NcrRangedInputPacket.class",
    "data/hbm_m/recipes/armor/gun_pa_ranged.json",
    "assets/hbm_m/models/item/gun_pa_ranged.json",
    "assets/hbm_m/textures/item/gun_pa_ranged.png",
    "assets/hbm_m/textures/block/ncr_rocket.png",
    "assets/hbm_m/sounds/weapon/ncr_launch.ogg",
    "assets/hbm_m/sounds/weapon/ncr_dry.ogg",
    "com/hbm_m/powerarmor/BismuthArmor.class",
    "com/hbm_m/powerarmor/SuitDash.class",
    "com/hbm_m/armormod/item/BottledCloudItem.class",
    "com/hbm_m/network/SuitDashInputPacket.class",
    "assets/hbm_m/textures/misc/overlay_suit_dash.png",
    "assets/hbm_m/sounds/weapon/suit_dash.ogg",
    "data/hbm_m/recipes/armor/ring_starmetal.json",
    "data/hbm_m/recipes/armor/bismuth_plate_composite.json",
    "data/hbm_m/recipes/anvil/nuclear/craft_plate_bismuth_composite.json",
    *(f"data/hbm_m/recipes/armor/bismuth_{part}.json" for part in ("helmet", "chestplate", "leggings", "boots")),
    *(f"assets/hbm_m/models/entity/ncr_rocket.{suffix}" for suffix in ("json", "obj", "mtl")),
    *(f"assets/hbm_m/{template.format(ammo=ammo)}"
      for ammo in ("he", "heat", "demo", "inc", "phosphorus")
      for template in ("models/item/ammo_rocket_{ammo}.json", "textures/item/ammo_rocket_{ammo}.png")),
    *(f"data/hbm_m/recipes/ncr_rocket/{ammo}{suffix}.json"
      for ammo in ("he", "heat", "demo", "inc", "phosphorus") for suffix in ("", "_solid")),
    *(f"assets/hbm_m/sounds/weapon/fire/{sound}.ogg" for sound in ("smack", "stab1", "stab2")),
    "com/hbm_m/client/RangerSuitOptics.class",
    "data/hbm_m/loot_tables/blocks/ore_alexandrite.json",
    "data/hbm_m/worldgen/configured_feature/ore_alexandrite.json",
    "data/hbm_m/worldgen/placed_feature/ore_alexandrite_placed.json",
    "data/hbm_m/forge/biome_modifier/add_ore_alexandrite.json",
    *(f"data/hbm_m/recipes/armor/{item}.json" for item in (
        "rpa_helmet", "rpa_plate", "rpa_legs", "rpa_boots", "parts_legendary", "parts_legendary_tier2", "parts_legendary_from_tier2")),
    "com/hbm_m/worldgen/ExpeditionSiteStructure$SitePiece.class",
    "com/hbm_m/block/generic/RedRoomLockBlock.class",
    *(f"data/hbm_m/worldgen/{folder}/{site}.json" for folder in ("structure", "structure_set")
      for site in ("expedition_gear_cache", "red_room")),
    *(f"data/hbm_m/loot_tables/chests/{table}.json" for table in ("expedition_gear", "red_room", "trenchmaster_set", "ncrpa_set", "red_room_pedestal")),
    *(f"assets/hbm_m/models/armor/{suit}.{ext}" for suit in ("taurun", "trenchmaster", "rpa", "ncrpa") for ext in ("obj", "mtl")),
    *(f"assets/hbm_m/models/item/{suit}_{piece}.json" for suit in ("taurun", "trenchmaster", "rpa", "ncrpa")
      for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/{suit}_{piece}.png" for suit in ("taurun", "trenchmaster", "rpa", "ncrpa")
      for piece in ("helmet", "chest", "arm", "leg")),
    "com/hbm_m/armormod/item/ArmorInsertItem.class",
    "com/hbm_m/armormod/item/ArmorInsertItem$Profile.class",
    "assets/hbm_m/textures/item/ingot_gh336.png",
    *(f"assets/hbm_m/textures/models/armor/security_layer_{layer}.png" for layer in (1, 2)),
    *(f"data/hbm_m/recipes/armor/{part}.json" for part in (
        "security_helmet", "security_chestplate", "security_leggings", "security_boots", "polonium210_block", "ingot_gh336",
        "ghiorsium_unpacked", "polonium_unpacked", "insert_kevlar", "insert_sapi", "insert_esapi", "insert_xsapi", "insert_steel",
        "insert_du", "insert_polonium", "insert_ghiorsium", "insert_era", "insert_yharonite")),
    *(f"data/hbm_m/recipes/armor/{item}.json" for item in ("jackt", "jackt2", "zirconium_legs")),
    *(f"assets/hbm_m/models/item/{item}.json" for item in ("jackt", "jackt2", "zirconium_legs")),
    *(f"assets/hbm_m/textures/models/armor/{layer}.png" for layer in ("jackt_layer_1", "jackt2_layer_1", "zirconium_layer_2")),
    "com/hbm_m/item/protection/CombineSteelArmorItem.class",
    "com/hbm_m/item/protection/DigammaRobesItem.class",
    "com/hbm_m/item/protection/EnteramineItem.class",
    "com/hbm_m/armormod/item/IronCladdingItem.class",
    "com/hbm_m/armormod/item/DigammaInjectorItem.class",
    "assets/hbm_m/textures/mob_effect/stability.png",
    "assets/hbm_m/textures/item/5htp.png",
    *(f"assets/hbm_m/textures/models/armor/{armor}_layer_{layer}.png" for armor in ("cmb", "robes") for layer in (1, 2)),
    *(f"data/hbm_m/recipes/armor/{armor}_{piece}.json" for armor in ("cmb", "robes")
      for piece in ("helmet", "plate", "legs", "boots")),
    *(f"data/hbm_m/recipes/armor/{item}.json" for item in (
        "five_htp", "canteen_vodka", "cladding_iron", "injector_5htp", "injector_knife")),
    "com/hbm_m/powerarmor/EnvironmentSuitArmor.class",
    "com/hbm_m/powerarmor/SealedPowerArmorItem.class",
    "com/hbm_m/powerarmor/render/EnvironmentSuitModels.class",
    "com/hbm_m/powerarmor/render/EnvironmentSuitModels$Layer.class",
    "com/hbm_m/powerarmor/render/LegacySuitModelSet.class",
    "com/hbm_m/client/EnvironmentSuitOptics.class",
    "assets/hbm_m/models/armor/envsuit.obj",
    "assets/hbm_m/models/armor/envsuit.mtl",
    *(f"data/hbm_m/recipes/armor/envsuit_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/models/item/envsuit_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/envsuit_{piece}.png" for piece in ("helmet", "chest", "arm", "leg", "lamps")),
    "com/hbm_m/powerarmor/SteamSuitArmor.class",
    "com/hbm_m/powerarmor/FluidFueledArmor$Cell.class",
    "com/hbm_m/powerarmor/DieselSuitArmor.class",
    "com/hbm_m/powerarmor/LunarArmor.class",
    "com/hbm_m/item/special/HotForgingIngot.class",
    "com/hbm_m/recipe/ParticleAcceleratorProcess.class",
    "com/hbm_m/compat/jei/AlbionCollisionJeiCategory.class",
    "com/hbm_m/item/liquids/FixedFluidContainerItem.class",
    "com/hbm_m/item/special/SingularityComponentItem.class",
    "com/hbm_m/entity/mob/MaskManEntity.class",
    "com/hbm_m/entity/projectile/BossShotEntity.class",
    "com/hbm_m/handler/MaskManEncounters.class",
    "com/hbm_m/client/render/mob/MaskManRenderer.class",
    "assets/hbm_m/models/entity/maskman.obj",
    "assets/hbm_m/textures/entity/maskman.png",
    "assets/hbm_m/textures/entity/iou.png",
    "assets/hbm_m/sounds/mob/mask_man_orb.ogg",
    "assets/hbm_m/sounds/mob/mask_man_rocket.ogg",
    *(f"assets/hbm_m/sounds/mob/mask_man_burst_{variant}.ogg" for variant in (1, 2, 3)),
    "data/hbm_m/recipes/armor/key.json",
    "data/hbm_m/recipes/armor/mech_key.json",
    "data/hbm_m/advancements/hbm_bosses/mask_man.json",
    "data/hbm_m/recipes/armor/dnt_chestplate.json",
    "com/hbm_m/powerarmor/DNTArmor.class",
    "com/hbm_m/powerarmor/DntRocketFlight.class",
    "com/hbm_m/network/DntRocketInputPacket.class",
    "assets/hbm_m/sounds/weapon/dnt_thrust.ogg",
    "data/hbm_m/recipes/armor/dnt_leggings.json",
    "data/hbm_m/recipes/ballsotron.json",
    "com/hbm_m/entity/mob/BallsOTronPrime.class",
    "com/hbm_m/entity/mob/BallsOTronPrime$Segment.class",
    "com/hbm_m/client/render/mob/BallsOTronRenderer.class",
    "com/hbm_m/item/industrial/WormSummonerItem.class",
    "com/hbm_m/block/generic/MechanistCircleBlock.class",
    "assets/hbm_m/models/mobs/bot_prime_head.obj",
    "assets/hbm_m/models/mobs/bot_prime_body.obj",
    "assets/hbm_m/textures/entity/mark_zero_head.png",
    "assets/hbm_m/textures/entity/mark_zero_body.png",
    "assets/hbm_m/sounds/mob/worm_laser.ogg",
    "com/hbm_m/block/machines/ParticleAcceleratorBlock.class",
    "com/hbm_m/blockentity/machines/ParticleAcceleratorBlockEntity.class",
    "com/hbm_m/inventory/menu/ParticleAcceleratorMenu.class",
    "com/hbm_m/inventory/gui/ParticleAcceleratorScreen.class",
    "com/hbm_m/recipe/ExposureChamberProcess.class",
    "com/hbm_m/block/machines/ExposureChamberBlock.class",
    "com/hbm_m/blockentity/machines/ExposureChamberBlockEntity.class",
    "com/hbm_m/inventory/menu/ExposureChamberMenu.class",
    "com/hbm_m/inventory/gui/ExposureChamberScreen.class",
    "com/hbm_m/compat/jei/ExposureChamberJeiCategory.class",
    "com/hbm_m/client/render/implementations/ExposureChamberRenderer.class",
    "assets/hbm_m/blockstates/exposure_chamber.json",
    "assets/hbm_m/textures/gui/processing/gui_exposure_chamber.png",
    "assets/hbm_m/models/block/machines/exposure_chamber.obj",
    "data/hbm_m/recipes/exposurechamber.json",
    "com/hbm_m/item/protection/EuphemiumArmorItem.class",
    "com/hbm_m/item/protection/FireProximityArmorItem.class",
    "com/hbm_m/item/protection/SchrabidiumArmorItem.class",
    "com/hbm_m/item/protection/MiningHelmetItem.class",
    "com/hbm_m/item/protection/MaskOfInfamyItem.class",
    "com/hbm_m/client/overlay/AshHazeOverlay.class",
    "assets/hbm_m/textures/misc/overlay_ash.png",
    "assets/hbm_m/textures/item/ashglasses.png",
    "data/hbm_m/recipes/silex/drx_undefined.json",
    "data/hbm_m/recipes/fel/crystal_drx.json",
    "data/hbm_m/recipes/smelting/glass_ash.json",
    "data/hbm_m/recipes/armor/ashglasses.json",
    "com/hbm_m/blockentity/machines/SpentFuelPoolBlockEntity.class",
    "com/hbm_m/inventory/menu/SpentFuelPoolMenu.class",
    "com/hbm_m/inventory/gui/GUISpentFuelPool.class",
    "assets/hbm_m/textures/gui/gui_waste_drum.png",
    "assets/hbm_m/blockstates/machine_waste_drum.json",
    "data/hbm_m/recipes/rbmk/spent_fuel_pool.json",
    "data/hbm_m/recipes/rbmk/reacher.json",
    "data/hbm_m/recipes/rbmk/rbmk_fuel_balefire.json",
    "data/hbm_m/recipes/rbmk/rbmk_fuel_drx.json",
    "data/hbm_m/recipes/rbmk/disassemble_rbmk_fuel_drx.json",
    "data/hbm_m/tags/items/drx_pellets.json",
    "com/hbm_m/inventory/menu/BoxcarsMenu.class",
    "com/hbm_m/inventory/gui/GUIBoxcars.class",
    "com/hbm_m/worldgen/MeteorVaultStructure.class",
    "assets/hbm_m/textures/gui/processing/gui_book.png",
    "assets/hbm_m/textures/item/page_of_.png",
    "assets/hbm_m/textures/item/stamp_book.png",
    "data/hbm_m/recipes/boxcars/electronium.json",
    "data/hbm_m/recipes/crafting/book_of_boxcars.json",
    "data/hbm_m/loot_tables/chests/meteor_vault.json",
    "data/hbm_m/worldgen/structure/meteor_vault.json",
    "data/hbm_m/worldgen/structure_set/meteor_vault.json",
    *(path for number in range(1, 9) for path in (
        f"assets/hbm_m/models/item/page_of_{number}.json",
        f"assets/hbm_m/models/item/stamp_book_{number}.json",
        f"data/hbm_m/recipes/press/boxcars_page_{number}.json",
    )),
    "com/hbm_m/handler/MiningHelmetLoot.class",
    "com/hbm_m/mixin/client/MiningLampLightMixin.class",
    "com/hbm_m/mixin/client/LightEngineChunkSourceAccessor.class",
    "assets/hbm_m/models/armor/no9.obj",
    "assets/hbm_m/models/item/no9_armor.json",
    "assets/hbm_m/textures/block/armor/no9_helmet.png",
    "assets/hbm_m/textures/block/armor/no9_insignia.png",
    "assets/hbm_m/textures/block/armor/no9_flame.png",
    "assets/hbm_m/textures/models/armor/mask_of_infamy.png",
    "data/hbm_m/recipes/armor/mask_of_infamy.json",
    *(f"assets/hbm_m/textures/models/armor/{tier}_layer_{layer}.png"
      for tier in ("cobalt", "starmetal", "schrabidium") for layer in (1, 2)),
    *(f"data/hbm_m/recipes/crafting/{tier}_{piece}.json"
      for tier in ("cobalt", "starmetal") for piece in ("helmet", "chestplate", "leggings", "boots")),
    *(f"data/hbm_m/recipes/armor/schrabidium_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    "data/hbm_m/recipes/firecloth.json",
    "assets/hbm_m/textures/models/armor/asbestos_layer_1.png",
    "assets/hbm_m/textures/models/armor/asbestos_layer_2.png",
    *(f"data/hbm_m/recipes/crafting/asbestos_{piece}.json" for piece in ("helmet", "chestplate", "leggings", "boots")),
    "assets/hbm_m/textures/models/armor/euphemium_layer_1.png",
    "assets/hbm_m/textures/models/armor/euphemium_layer_2.png",
    "data/hbm_m/recipes/armor/watch.json",
    "data/hbm_m/recipes/chemplant/chem_osmiridiumdeath.json",
    "data/hbm_m/recipes/silex/death.json",
    "data/hbm_m/recipes/smelting/osmiridium_crystal.json",
    "data/hbm_m/forge/biome_modifier/add_ore_basalt_gem.json",
    "data/hbm_m/forge/biome_modifier/add_ore_osmiridium_tektite.json",
    *(f"data/hbm_m/recipes/armor/euphemium_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(path for part in ("source", "beamline", "rfc", "quadrupole", "dipole", "detector") for path in (
        f"assets/hbm_m/blockstates/{part}.json",
        f"assets/hbm_m/models/item/{part}.json",
        f"assets/hbm_m/models/block/accelerator/{part}.json",
        f"assets/hbm_m/models/block/accelerator/{part}.obj",
        f"assets/hbm_m/models/block/accelerator/{part}.mtl",
        f"assets/hbm_m/textures/block/accelerator/{part}.png",
        f"data/hbm_m/recipes/{part}.json")),
    *(f"data/hbm_m/recipes/pa_coil_{coil}.json" for coil in ("gold", "niobium", "bscco", "chlorophyte")),
    "assets/hbm_m/models/item/plate_cast_lead.json",
    "assets/hbm_m/models/item/powder_power.json",
    *(f"data/hbm_m/recipes/accelerator/{name}.json" for name in (
        "energy_powder", "crystal_xen", "particle_empty", "particle_copper", "particle_lead",
        "fill_hydrogen_capsule", "fill_antimatter_capsule", "singularity", "singularity_counter_resonant",
        "singularity_super_heated", "black_hole", "singularity_spark", "singularity_spark_reversed")),
    *(path for item in ("singularity_counter_resonant", "singularity_super_heated", "singularity_spark") for path in (
        f"assets/hbm_m/models/item/{item}.json", f"assets/hbm_m/textures/item/{item}.png")),
    "com/hbm_m/compat/jei/HotIngotCoolingJeiCategory.class",
    "data/hbm_m/recipes/anvil/particle/craft_plate_armor_dnt.json",
    "data/hbm_m/recipes/chainsteel/dust_steel.json",
    *(f"data/hbm_m/recipes/chainsteel/reheat_dusted_{level}.json" for level in range(10)),
    *(f"data/hbm_m/recipes/anvil/oil/combine_chainsteel_fold_{level}.json" for level in range(1, 11)),
    *(f"assets/hbm_m/models/item/steel_dusted_{level}_hot_ingot.json" for level in range(10)),
    "com/hbm_m/powerarmor/LunarJetpackFlight.class",
    "com/hbm_m/mixin/ServerFlightCounterAccessor.class",
    "com/hbm_m/network/LunarJetpackInputPacket.class",
    "com/hbm_m/powerarmor/render/LunarArmorModels$Layer.class",
    "com/hbm_m/powerarmor/render/LunarArmorModels$WingedLayer.class",
    "assets/hbm_m/models/armor/bj.obj",
    "assets/hbm_m/models/armor/bj.mtl",
    "data/hbm_m/recipes/anvil/nuclear/craft_plate_armor_lunar.json",
    "data/hbm_m/damage_type/lunar.json",
    *(f"data/hbm_m/recipes/armor/bj_{piece}.json" for piece in ("helmet", "plate", "legs", "boots", "plate_jetpack")),
    *(f"assets/hbm_m/models/item/bj_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots", "plate_jetpack")),
    *(f"assets/hbm_m/textures/block/armor/bj_{piece}.png" for piece in ("helmet", "chest", "arm", "leg", "jetpack")),
    "assets/hbm_m/sounds/weapon/lunar_thrust.ogg",
    "assets/hbm_m/models/item/tank_xenon.json",
    "assets/hbm_m/textures/block/ore_nether_fire.png",
    "data/hbm_m/recipes/chemplant/fill_tank_xenon.json",
    "data/hbm_m/loot_tables/blocks/ore_nether_fire.json",
    "data/hbm_m/forge/biome_modifier/add_ore_nether_fire.json",
    "com/hbm_m/powerarmor/render/DieselSuitModels$Layer.class",
    "assets/hbm_m/models/armor/dieselsuit.obj",
    "assets/hbm_m/models/armor/dieselsuit.mtl",
    *(f"data/hbm_m/recipes/armor/dieselsuit_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/models/item/dieselsuit_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/dieselsuit_{piece}.png" for piece in ("helmet", "chest", "arm", "leg")),
    "com/hbm_m/powerarmor/render/SteamSuitModels$Layer.class",
    "assets/hbm_m/models/armor/steamsuit.obj",
    "assets/hbm_m/models/armor/steamsuit.mtl",
    *(f"data/hbm_m/recipes/armor/steamsuit_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/models/item/steamsuit_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/steamsuit_{piece}.png" for piece in ("helmet", "chest", "arm", "leg")),
    "com/hbm_m/powerarmor/FauArmor.class",
    "com/hbm_m/item/special/HotMeteoriteIngot.class",
    "com/hbm_m/blockentity/crates/TungstenCrateBlockEntity.class",
    "com/hbm_m/inventory/gui/GUITungstenCrate.class",
    "com/hbm_m/compat/jei/TungstenBeamJeiCategory.class",
    "com/hbm_m/block/generic/AncientScrapBlock.class",
    "com/hbm_m/block/gas/TombGasBlock.class",
    "com/hbm_m/worldgen/AncientTombStructure.class",
    "com/hbm_m/worldgen/AncientTombStructure$TombPiece.class",
    "data/hbm_m/worldgen/structure/ancient_tomb.json",
    "data/hbm_m/worldgen/structure_set/ancient_tomb.json",
    "data/hbm_m/tags/worldgen/biome/has_structure/ancient_tomb.json",
    "data/hbm_m/loot_tables/blocks/ancient_scrap.json",
    "com/hbm_m/item/special/SuspendedDemonCoreItem.class",
    "com/hbm_m/compat/jei/DemonCoreDropJeiCategory.class",
    "data/hbm_m/recipes/anvil/oil/craft_demon_core_open.json",
    *(f"assets/hbm_m/{kind}/item/demon_core_{state}.{ext}"
      for kind, ext in (("models", "json"), ("textures", "png")) for state in ("open", "closed")),
    "data/hbm_m/recipes/meteorite/blend.json",
    "data/hbm_m/recipes/meteorite/reheat_meteorite.json",
    "data/hbm_m/recipes/meteorite/reheat_meteorite_forged.json",
    "data/hbm_m/recipes/blast_furnace/meteorite.json",
    "data/hbm_m/recipes/blast_furnace/starmetal.json",
    "data/hbm_m/recipes/anvil/oil/combine_meteorite_forged.json",
    "com/hbm_m/powerarmor/render/FauArmorModels$Layer.class",
    "data/hbm_m/recipes/anvil/fusion/craft_plate_armor_fau.json",
    "assets/hbm_m/models/armor/fau.obj",
    "assets/hbm_m/models/armor/fau.mtl",
    *(f"data/hbm_m/recipes/armor/fau_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/models/item/fau_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/fau_{piece}.png" for piece in ("helmet", "chest", "arm", "leg", "cassette")),
    "com/hbm_m/client/overlay/RespiratorOverlay.class",
    "com/hbm_m/item/protection/LiquidatorArmorAttributes.class",
    "assets/hbm_m/sounds.json",
    "assets/hbm_m/sounds/tool/gasmask_screw.ogg",
    *(f"assets/hbm_m/textures/misc/overlay_{kind}_{stage}.png" for kind in ("gasmask", "goggles") for stage in range(6)),
    *(f"assets/hbm_m/textures/misc/overlay_{kind}.png" for kind in ("hazmat", "dark", "asbestos")),
    "com/hbm_m/item/protection/SuitBatteryItem.class",
    "com/hbm_m/block/generic/SuitBatteryBlock.class",
    "assets/hbm_m/models/block/hev_battery.json",
    "assets/hbm_m/models/block/hev_battery.obj",
    "assets/hbm_m/models/block/hev_battery.mtl",
    "assets/hbm_m/models/item/suit_battery.json",
    "assets/hbm_m/textures/item/suit_battery.png",
    "assets/hbm_m/sounds/tool/battery.ogg",
    *(f"data/hbm_m/recipes/armor/suit_battery{suffix}.json" for suffix in ("", "_reversed", "_to_block", "_from_block")),
    "com/hbm_m/powerarmor/HEVArmor.class",
    "com/hbm_m/powerarmor/render/HEVArmorModels.class",
    "com/hbm_m/powerarmor/overlay/OverlayHev.class",
    "data/hbm_m/recipes/anvil/nuclear/craft_plate_armor_hev.json",
    "assets/hbm_m/models/armor/hev.obj",
    "assets/hbm_m/models/armor/hev.mtl",
    *(f"data/hbm_m/recipes/armor/hev_{piece}.json" for piece in ("helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/models/item/hev_{piece}.json" for piece in ("armor", "helmet", "plate", "legs", "boots")),
    *(f"assets/hbm_m/textures/block/armor/hev_{piece}.png" for piece in ("helmet", "chest", "arm", "leg")),
    "com/hbm_m/item/protection/PaABattleHazmat.class",
    "com/hbm_m/item/protection/PaaMiningChestplateItem.class",
    "data/hbm_m/recipes/blast_furnace/plate_paa.json",
    *(
        f"data/hbm_m/recipes/armor/{piece}.json"
        for piece in ("paa_helmet", "paa_chestplate", "paa_leggings", "paa_boots",
                      "paa_mining_chestplate", "paa_mining_leggings", "paa_mining_boots")
    ),
    *(
        f"assets/hbm_m/textures/models/armor/{material}_layer_{layer}.png"
        for material in ("paa", "paa_mining") for layer in (1, 2)
    ),
    *(
        template.format(piece=piece)
        for template in ("data/hbm_m/advancements/recipes/combat/armor/paa_{piece}.json",
                         "assets/hbm_m/models/item/paa_{piece}.json",
                         "assets/hbm_m/textures/item/paa_{piece}.png")
        for piece in ("helmet", "chestplate", "leggings", "boots")
    ),
    "com/hbm_m/recipe/RBMKHeaterProcess.class",
    "com/hbm_m/blockentity/machines/rbmk/RBMKHeaterBlockEntity.class",
    "com/hbm_m/inventory/menu/RBMKHeaterMenu.class",
    "com/hbm_m/inventory/gui/GUIRBMKHeater.class",
    "com/hbm_m/blockentity/machines/MachineZirnoxBlockEntity.class",
    "com/hbm_m/blockentity/machines/pwr/PWRPartBlockEntity.class",
    "data/hbm_m/recipes/rbmk/rbmk_heater.json",
    "assets/hbm_m/textures/gui/reactors/gui_rbmk_heater.png",
    "com/hbm_m/api/fluids/FluidStorageIdentity.class",
    "com/hbm_m/blockentity/machines/rbmk/RBMKCoolerBlockEntity.class",
    "com/hbm_m/block/decorations/SteelGrateBlock.class",
    "com/hbm_m/inventory/menu/RBMKCoolerMenu.class",
    "com/hbm_m/inventory/gui/GUIRBMKCooler.class",
    "data/hbm_m/recipes/rbmk/rbmk_cooler.json",
    "data/hbm_m/recipes/rbmk/steel_beam.json",
    "data/hbm_m/recipes/rbmk/steel_grate.json",
    "assets/hbm_m/textures/block/grate_top.png",
    "assets/hbm_m/textures/block/grate_side.png",
    "com/hbm_m/block/machines/SolidFuelHeaterBlock.class",
    "com/hbm_m/block/machines/HeaterFireboxBlock.class",
    "com/hbm_m/blockentity/machines/SolidFuelHeaterBlockEntity.class",
    "com/hbm_m/blockentity/machines/HeaterFireboxBlockEntity.class",
    "com/hbm_m/recipe/SolidFuelHeaterFuel.class",
    "com/hbm_m/recipe/SolidFuelHeaterProfiles.class",
    "com/hbm_m/recipe/SolidFuelHeaterProcess.class",
    "com/hbm_m/recipe/SolidFuelHeaterAsh.class",
    "com/hbm_m/compat/jei/SolidFuelHeaterJeiCategory.class",
    "data/hbm_m/recipes/anvil/steel/craft_firebox.json",
    "data/hbm_m/recipes/anvil/steel/craft_heating_oven.json",
    "assets/hbm_m/models/block/machines/firebox.obj",
    "assets/hbm_m/textures/block/machine/firebox_novent.png",
    "assets/hbm_m/textures/gui/machine/gui_firebox.png",
    "assets/hbm_m/textures/gui/machine/gui_heating_oven.png",
    "assets/hbm_m/textures/item/powder_ash_coal.png",
    "assets/hbm_m/textures/item/powder_ash_misc.png",
    "com/hbm_m/block/machines/HeaterElectricBlock.class",
    "com/hbm_m/blockentity/machines/HeaterElectricBlockEntity.class",
    "com/hbm_m/client/render/implementations/HeaterElectricRenderer.class",
    "com/hbm_m/client/effect/HeaterElectricClientEffects.class",
    "com/hbm_m/client/overlay/HeaterElectricLookOverlay.class",
    "com/hbm_m/sound/HeaterElectricSoundInstance.class",
    "com/hbm_m/recipe/InventoryRequirementAllocator.class",
    "data/hbm_m/recipes/anvil/oil/electric_heater.json",
    "assets/hbm_m/models/block/machines/electric_heater.obj",
    "assets/hbm_m/textures/block/machine/electric_heater.png",
    "assets/hbm_m/sounds/block/electric_hum.ogg",
    "META-INF/mods.toml",
    "mixins.hbm_m.json",
    "assets/hbm_m/lang/en_us.json",
    "assets/hbm_m/lang/ru_ru.json",
    "assets/minecraft/atlases/blocks.json",
    "data/hbm_m/tags/items/projecte_no_emc.json",
    "icon.png",
    # These classes are late-bound by mixins/lifecycle callbacks, so a normal
    # startup alone will not prove that they were packaged.
    "com/hbm_m/api/fluids/FluidNetProvider.class",
    "com/hbm_m/api/fluids/FluidNet.class",
    "com/hbm_m/api/fluids/IFluidUserMK2.class",
    "com/hbm_m/blockentity/machines/icf/MachineIcfBlockEntity.class",
    "com/hbm_m/blockentity/machines/icf/MachineIcfControllerBlockEntity.class",
    "com/hbm_m/blockentity/machines/icf/IcfLaserPartBlockEntity.class",
    "com/hbm_m/blockentity/machines/icf/IcfComponentBlockEntity.class",
    "com/hbm_m/blockentity/machines/icf/IcfSimulationManager.class",
    "com/hbm_m/blockentity/machines/icf/IcfVesselAssembly.class",
    "com/hbm_m/blockentity/machines/icf/IcfThermalProcess.class",
    "com/hbm_m/blockentity/machines/MachineIcfPressBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachinePyroOvenBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineMixerBlockEntity.class",
    "com/hbm_m/inventory/menu/MixerLayout.class",
    "com/hbm_m/inventory/menu/MixerLayout$Rect.class",
    "com/hbm_m/item/industrial/IcfPelletItem.class",
    "com/hbm_m/item/tool/IcfComponentConversions.class",
    "com/hbm_m/recipe/IcfFuel.class",
    "com/hbm_m/recipe/IcfPressRecipes.class",
    "com/hbm_m/recipe/PyroOvenRecipes.class",
    "com/hbm_m/blockentity/machines/MachineChimneyIndustrialBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineAshpitBlockEntity.class",
    "com/hbm_m/recipe/AshCaptureMath.class",
    "com/hbm_m/recipe/CombinationSmokeProcess.class",
    "com/hbm_m/blockentity/machines/MachineSolidifierBlockEntity.class",
    "com/hbm_m/recipe/SolidificationRecipes.class",
    "com/hbm_m/recipe/SolidifierProcess.class",
    "com/hbm_m/inventory/menu/SolidifierMenu.class",
    "com/hbm_m/network/SolidifierRecoveryC2SPacket.class",
    "com/hbm_m/client/render/implementations/SolidifierRenderer.class",
    "com/hbm_m/compat/projecte/HbmSolidificationEMCMapper.class",
    "com/hbm_m/compat/projecte/HbmTarProcessingEMCMapper.class",
    "com/hbm_m/compat/projecte/HbmCrackingEMCMapper.class",
    "com/hbm_m/blockentity/machines/MachineCrackingTowerBlockEntity.class",
    "com/hbm_m/recipe/CrackingRecipes.class",
    "com/hbm_m/recipe/CrackingProcess.class",
    "com/hbm_m/network/CrackingTowerControlC2SPacket.class",
    "com/hbm_m/client/render/implementations/CrackingTowerRenderer.class",
    "com/hbm_m/compat/projecte/HbmReformingEMCMapper.class",
    "com/hbm_m/blockentity/machines/MachineCatalyticReformerBlockEntity.class",
    "com/hbm_m/recipe/ReformingRecipes.class",
    "com/hbm_m/recipe/ReformingProcess.class",
    "com/hbm_m/network/CatalyticReformerControlC2SPacket.class",
    "com/hbm_m/inventory/menu/MachineCatalyticReformerMenu.class",
    "com/hbm_m/inventory/gui/GUIMachineCatalyticReformer.class",
    "com/hbm_m/client/overlay/CatalyticReformerLookOverlay.class",
    "com/hbm_m/blockentity/machines/MachineCokerBlockEntity.class",
    "com/hbm_m/block/machines/MachineCokerBlock.class",
    "com/hbm_m/recipe/CokerRecipes.class",
    "com/hbm_m/recipe/CokerProcess.class",
    "com/hbm_m/inventory/menu/MachineCokerMenu.class",
    "com/hbm_m/inventory/gui/GUIMachineCoker.class",
    "com/hbm_m/network/CokerControlC2SPacket.class",
    "com/hbm_m/client/effect/CokerClientEffects.class",
    "com/hbm_m/compat/projecte/HbmCokingEMCMapper.class",
    "com/hbm_m/compat/projecte/HbmMixerFeedstockEMCMapper.class",
    "data/hbm_m/recipes/coker.json",
    "assets/hbm_m/models/item/coke_petroleum.json",
    "assets/hbm_m/textures/item/coke_petroleum.png",
    "com/hbm_m/item/industrial/CokeItem.class",
    "assets/hbm_m/models/item/coke_coal.json",
    "assets/hbm_m/models/item/coke_lignite.json",
    "assets/hbm_m/textures/item/coke_coal.png",
    "assets/hbm_m/textures/item/coke_lignite.png",
    "data/hbm_m/recipes/combination_oven/coal_coke.json",
    "data/hbm_m/recipes/combination_oven/coal_dust_coke.json",
    "data/hbm_m/recipes/combination_oven/lignite_coke.json",
    "data/hbm_m/recipes/combination_oven/lignite_dust_coke.json",
    "data/hbm_m/recipes/blast_furnace/steel_from_any_coke.json",
    "data/hbm_m/recipes/blast_furnace/steel_from_iron_gem_any_coke.json",
    "data/hbm_m/recipes/blast_furnace/steel_from_ore_any_coke.json",
    "data/hbm_m/recipes/graphite_from_coke.json",
    "com/hbm_m/gametest/CokeClientSmoke.class",
    "com/hbm_m/compat/jei/CokeFoundationJeiClientSmoke.class",
    "com/hbm_m/inventory/gui/RecipeSelectionIntent.class",
    "com/hbm_m/gametest/RecipeSelectorIntentClientSmoke.class",
    "com/hbm_m/gametest/CombinationFacilityClientSmoke.class",
    "com/hbm_m/compat/jei/CombinationFacilityJeiClientSmoke.class",
    "com/hbm_m/client/render/implementations/CombinationOvenRenderer.class",
    "com/hbm_m/client/effect/CombinationOvenClientEffects.class",
    "assets/hbm_m/sounds/block/combination_operate.ogg",
    "assets/hbm_m/models/item/briquette_coal.json",
    "assets/hbm_m/models/item/briquette_lignite.json",
    "assets/hbm_m/models/item/briquette_wood.json",
    "assets/hbm_m/textures/item/briquette_coal.png",
    "assets/hbm_m/textures/item/briquette_lignite.png",
    "assets/hbm_m/textures/item/briquette_wood.png",
    "data/hbm_m/recipes/combination_oven/sodium.json",
    "data/hbm_m/recipes/combination_oven/clay.json",
    "data/hbm_m/recipes/combination_oven/wood_briquette.json",
    "data/hbm_m/recipes/briquette/coal.json",
    "data/hbm_m/recipes/briquette/lignite.json",
    "data/hbm_m/recipes/briquette/wood.json",
    "data/hbm_m/recipes/shredder/log_sawdust.json",
    "data/hbm_m/recipes/shredder/plank_sawdust.json",
    "assets/hbm_m/models/block/machines/coker.obj",
    "assets/hbm_m/textures/block/machine/coker.png",
    "assets/hbm_m/textures/gui/processing/gui_coker.png",
    "com/hbm_m/block/machines/PressureOilFacilityBlock.class",
    "com/hbm_m/blockentity/machines/PressureOilFacilityBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineVacuumDistillBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineHydrotreaterBlockEntity.class",
    "com/hbm_m/recipe/VacuumDistillRecipes.class",
    "com/hbm_m/recipe/VacuumDistillProcess.class",
    "com/hbm_m/recipe/HydrotreatingRecipes.class",
    "com/hbm_m/recipe/HydrotreatingProcess.class",
    "com/hbm_m/inventory/menu/MachineVacuumDistillMenu.class",
    "com/hbm_m/inventory/menu/MachineHydrotreaterMenu.class",
    "com/hbm_m/inventory/gui/GUIMachineVacuumDistill.class",
    "com/hbm_m/inventory/gui/GUIMachineHydrotreater.class",
    "com/hbm_m/network/OilProcessingControlC2SPacket.class",
    "com/hbm_m/client/effect/VacuumDistillClientEffects.class",
    "com/hbm_m/sound/VacuumDistillSoundInstance.class",
    "com/hbm_m/client/render/implementations/VacuumDistillRenderer.class",
    "com/hbm_m/client/render/implementations/HydrotreaterRenderer.class",
    "com/hbm_m/compat/projecte/HbmOilUpgradeEMCMapper.class",
    "data/hbm_m/recipes/vacuum_distill.json",
    "data/hbm_m/recipes/hydrotreater.json",
    "assets/hbm_m/models/block/machines/vacuum_distill.obj",
    "assets/hbm_m/models/block/machines/hydrotreater.obj",
    "assets/hbm_m/textures/gui/processing/gui_vacuum_distill.png",
    "assets/hbm_m/textures/gui/processing/gui_hydrotreater.png",
    "assets/hbm_m/textures/block/machine/vacuum_distill.png",
    "assets/hbm_m/textures/block/machine/hydrotreater.png",
    "assets/hbm_m/sounds/block/boiler.ogg",
    "com/hbm_m/client/render/implementations/CatalyticReformerRenderer.class",
    "data/hbm_m/recipes/reformer.json",
    "data/hbm_m/recipes/crafting/catalytic_converter.json",
    "assets/hbm_m/models/block/machines/catalytic_reformer.obj",
    "assets/hbm_m/textures/block/machine/catalytic_reformer.png",
    "assets/hbm_m/textures/gui/processing/gui_catalytic_reformer.png",
    "data/hbm_m/recipes/combination_oven/log_pyrolysis.json",
    "data/hbm_m/recipes/combination_oven/sapling_pyrolysis.json",
    "data/hbm_m/recipes/chemplant/chem_balefire.json",
    "data/hbm_m/recipes/oil_acquisition/steel_scaffold.json",
    "com/hbm_m/recipe/SolidifierFuelMath.class",
    "com/hbm_m/item/industrial/SolidFuelItem.class",
    "com/hbm_m/block/generic/OilSandBlock.class",
    "assets/hbm_m/models/item/crude_tar.json",
    "assets/hbm_m/models/item/crack_tar.json",
    "assets/hbm_m/models/item/wood_tar.json",
    "assets/hbm_m/models/item/paraffin_tar.json",
    "assets/hbm_m/models/block/ore_oil_sand.json",
    "assets/hbm_m/models/item/ore_oil_sand.json",
    "data/hbm_m/loot_tables/blocks/ore_oil_sand.json",
    "data/forge/tags/items/tar.json",
    "data/hbm_m/recipes/chemplant/chem_tarsand.json",
    "data/hbm_m/recipes/solidifier/mercury_from_tiny.json",
    "data/hbm_m/recipes/solidifier/mercury_to_tiny.json",
    "assets/hbm_m/models/block/machines/solidifier.json",
    "assets/hbm_m/textures/gui/processing/gui_solidifier.png",
    "data/hbm_m/recipes/solidifier.json",
    "com/hbm_m/inventory/menu/AshpitMenu.class",
    "com/hbm_m/client/render/implementations/IndustrialChimneyRenderer.class",
    "com/hbm_m/client/render/implementations/AshpitRenderer.class",
    "assets/hbm_m/models/block/machines/ashpit.json",
    "assets/hbm_m/models/block/machines/chimney_industrial.json",
    "assets/hbm_m/textures/gui/machine/gui_ashpit.png",
    "assets/hbm_m/particles/industrial_vent.json",
    "data/hbm_m/recipes/icf_bootstrap/ashpit.json",
    "data/hbm_m/recipes/icf_bootstrap/industrial_chimney.json",
    "data/hbm_m/recipes/icf_bootstrap/piston_pneumatic.json",
    "data/hbm_m/recipes/icf_bootstrap/boltgun.json",
    "com/hbm_m/network/IcfRecoveryC2SPacket.class",
    "com/hbm_m/network/PyroOvenRecoveryC2SPacket.class",
    "com/hbm_m/network/MachineMixerRecoveryC2SPacket.class",
    "com/hbm_m/client/render/implementations/IcfRenderer.class",
    "com/hbm_m/client/render/implementations/IcfLaserRenderer.class",
    "com/hbm_m/client/render/implementations/PyroOvenRenderer.class",
    "data/hbm_m/recipes/icf/pyrooven.json",
    "data/hbm_m/recipes/icf/empty_pellet.json",
    "data/hbm_m/recipes/purex/icf.json",
    "assets/hbm_m/sounds/block/pyro_operate.ogg",
    "assets/hbm_m/models/item/wire_dense_neodymium.json",
    "assets/hbm_m/models/item/wire_dense_dineutronium.json",
    "assets/hbm_m/models/item/wire_dense_magnetized_tungsten.json",
    "com/hbm_m/handler/NuclearWinterSunlight.class",
    "com/hbm_m/mixin/MobSunBurnMixin.class",
    "com/hbm_m/blockentity/machines/MachineArcWelderBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineOreSlopperBlockEntity.class",
    "com/hbm_m/item/industrial/BedrockOreFragments.class",
    "com/hbm_m/worldgen/LegacyBedrockNoise.class",
    "com/hbm_m/worldgen/DepthDepositFeature.class",
    "com/hbm_m/network/SlopperRecoveryC2SPacket.class",
    "com/hbm_m/blockentity/machines/MachineCompressorBlockEntity.class",
    "com/hbm_m/recipe/CompressorRecipes.class",
    "com/hbm_m/network/CompressorControlC2SPacket.class",
    "com/hbm_m/compat/jei/PressureFluidJeiIngredient.class",
    "com/hbm_m/blockentity/machines/fusion/FusionNetworkCoordinator.class",
    "com/hbm_m/blockentity/machines/fusion/FusionTorusAssembly.class",
    "com/hbm_m/blockentity/machines/fusion/MachineFusionTorusBlockEntity.class",
    "com/hbm_m/blockentity/machines/fusion/MachineFusionKlystronBlockEntity.class",
    "com/hbm_m/blockentity/machines/fusion/MachineFusionBoilerBlockEntity.class",
    "com/hbm_m/blockentity/machines/fusion/MachineFusionCollectorBlockEntity.class",
    "com/hbm_m/blockentity/machines/fusion/MachineFusionCouplerBlockEntity.class",
    "com/hbm_m/recipe/FusionRecipes.class",
    "com/hbm_m/network/FusionControlC2SPacket.class",
    "com/hbm_m/item/tool/BlowtorchItem.class",
    "com/hbm_m/item/tool/FusionWelding.class",
    "com/hbm_m/sound/FusionTorusSoundInstance.class",
    "com/hbm_m/sound/FusionKlystronSoundInstance.class",
    "com/hbm_m/client/render/implementations/FusionTorusRenderer.class",
    "com/hbm_m/client/render/implementations/FusionKlystronRenderer.class",
    "com/hbm_m/compat/projecte/HbmMoltenAlloyEMCMapper.class",
    "data/hbm_m/recipes/combination_oven/limestone_pyrolysis.json",
    "data/hbm_m/recipes/combination_oven/chlorocalcite_pyrolysis.json",
    "data/hbm_m/worldgen/configured_feature/depth_borax.json",
    "data/hbm_m/worldgen/placed_feature/depth_borax_placed.json",
    "data/hbm_m/forge/biome_modifier/add_depth_borax.json",
    "com/hbm_m/item/ModItemAliases.class",
    "com/hbm_m/main/ForgeItemAliasHandler.class",
    "com/hbm_m/blockentity/machines/ResearchReactorBlockEntity.class",
    "com/hbm_m/item/industrial/ResearchFuelPlateItem.class",
    "com/hbm_m/client/render/implementations/ResearchReactorRenderer.class",
    "data/hbm_m/recipes/research/reactor.json",
    "data/hbm_m/recipes/research/fuel_ra226be.json",
    "data/hbm_m/recipes/research/breed_neptunium.json",
    "data/hbm_m/recipes/research/breed_pu238.json",
    "data/hbm_m/recipes/research/separate_thorium_fuel.json",
    "com/hbm_m/blockentity/machines/rbmk/RBMKControlAutoBlockEntity.class",
    "com/hbm_m/inventory/menu/ChemicalPlantLayout.class",
    "com/hbm_m/compat/projecte/HbmCyclotronEMCMapper.class",
    "com/hbm_m/blockentity/machines/MachineChemicalFactoryBlockEntity.class",
    "com/hbm_m/inventory/menu/MachineChemicalFactoryMenu.class",
    "com/hbm_m/inventory/gui/GUIMachineChemicalFactory.class",
    "com/hbm_m/client/render/implementations/MachineChemicalFactoryRenderer.class",
    "com/hbm_m/compat/projecte/HbmFoundryPipeEMCMapper.class",
    "com/hbm_m/compat/projecte/HbmArcWelderEMCMapper.class",
    "com/hbm_m/blockentity/machines/pwr/PWRControllerBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachinePurexBlockEntity.class",
    "com/hbm_m/recipe/PurexRecipe.class",
    "com/hbm_m/recipe/FractionRecipes.class",
    "com/hbm_m/recipe/SilexRecipe.class",
    "com/hbm_m/recipe/SilexWavelength.class",
    "com/hbm_m/recipe/RBMKFuelCycleRecipe.class",
    "com/hbm_m/item/industrial/TypedNuclearWaste.class",
    "com/hbm_m/item/rbmk/RBMKFuelCycle.class",
    "com/hbm_m/blockentity/machines/MachineFelBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineSilexBlockEntity.class",
    "com/hbm_m/network/LaserMachineControlPacket.class",
    "com/hbm_m/client/render/implementations/FelRenderer.class",
    "com/hbm_m/client/render/implementations/SilexRenderer.class",
    "com/hbm_m/sound/FelSoundInstance.class",
    "com/hbm_m/compat/jei/SilexJeiCategory.class",
    "com/hbm_m/compat/projecte/HbmLaserMachineEMCMapper.class",
    "com/hbm_m/item/industrial/FELCrystalItem.class",
    "data/hbm_m/recipes/silex/pellet_hep239_4.json",
    "data/hbm_m/recipes/silex/waste_short_pu239.json",
    "data/hbm_m/recipes/silex_progression/construction_fel.json",
    "data/hbm_m/recipes/silex_progression/construction_intake.json",
    "data/hbm_m/recipes/silex_progression/battery_lithium.json",
    "com/hbm_m/compat/jei/RBMKFuelCycleJeiCategory.class",
    "com/hbm_m/blockentity/machines/MachineIntakeBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineStorageDrumBlockEntity.class",
    "com/hbm_m/inventory/menu/MachineStorageDrumMenu.class",
    "com/hbm_m/inventory/gui/GUIStorageDrum.class",
    "com/hbm_m/client/render/implementations/StorageDrumRenderer.class",
    "com/hbm_m/compat/jei/StorageDrumDecayJeiCategory.class",
    "com/hbm_m/recipe/StorageDrumDecay.class",
    "com/hbm_m/recipe/SteamTurbineProcess.class",
    "com/hbm_m/blockentity/machines/MachinePoweredCondenserBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineIndustrialTurbineBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineChungusBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineLargeTurbineBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineSolarBoilerBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineSolarMirrorsBlockEntity.class",
    "com/hbm_m/item/tools/MirrorToolItem.class",
    "com/hbm_m/client/render/implementations/LargeTurbineRenderer.class",
    "com/hbm_m/client/render/implementations/SolarBoilerRenderer.class",
    "com/hbm_m/client/render/implementations/SolarMirrorRenderer.class",
    "com/hbm_m/client/loader/SolarFacilityModelLoader.class",
    "com/hbm_m/blockentity/machines/watz/WatzStackSimulation.class",
    "com/hbm_m/blockentity/machines/watz/WatzAssembly.class",
    "com/hbm_m/blockentity/machines/watz/WatzIncidentSavedData.class",
    "com/hbm_m/blockentity/machines/watz/WatzFailureService.class",
    "com/hbm_m/blockentity/machines/watz/WatzComponentBlockEntity.class",
    "com/hbm_m/blockentity/machines/watz/WatzPumpBlockEntity.class",
    "com/hbm_m/blockentity/machines/watz/WatzCoreBlockEntity.class",
    "com/hbm_m/blockentity/machines/MachineRotaryFurnaceBlockEntity.class",
    "com/hbm_m/recipe/RotaryFurnaceRecipes.class",
    "com/hbm_m/inventory/menu/MachineRotaryFurnaceMenu.class",
    "com/hbm_m/inventory/gui/GUIMachineRotaryFurnace.class",
    "com/hbm_m/client/render/implementations/RotaryFurnaceRenderer.class",
    "com/hbm_m/compat/jei/RotaryFurnaceJeiCategory.class",
    "com/hbm_m/compat/jei/MoltenMaterialJeiIngredient.class",
    "com/hbm_m/compat/projecte/HbmRotaryFurnaceEMCMapper.class",
    "com/hbm_m/gametest/RotaryRestartFixture.class",
    "com/hbm_m/gametest/WatzRestartFixture.class",
    "com/hbm_m/gametest/WatzIncidentRestartFixture.class",
    "com/hbm_m/item/industrial/WatzFuelDefinition.class",
    "com/hbm_m/item/industrial/WatzPelletItem.class",
    "com/hbm_m/inventory/fluid/WatzMudFluid$Source.class",
    "com/hbm_m/inventory/fluid/WatzMudFluid$Flowing.class",
    "com/hbm_m/block/generic/WatzMudBlock.class",
    "com/hbm_m/network/WatzLockC2SPacket.class",
    "com/hbm_m/compat/jei/WatzJeiCategory.class",
    "com/hbm_m/client/texture/WatzPelletSpriteLoader.class",
    "assets/hbm_m/textures/gui/reactors/gui_watz.png",
    "assets/hbm_m/textures/block/watz_mud_still.png",
    "assets/hbm_m/textures/block/watz_mud_flowing.png",
    "data/hbm_m/recipes/steam_facility/solar_boiler.json",
    "data/hbm_m/recipes/steam_facility/solar_mirrors.json",
    "data/hbm_m/recipes/steam_facility/mirror_tool.json",
    "data/hbm_m/recipes/steam_facility/large_turbine_upgrade.json",
    "com/hbm_m/client/render/implementations/PoweredCondenserRenderer.class",
    "com/hbm_m/client/overlay/SteamFacilityLookOverlay.class",
    "com/hbm_m/compat/jei/SteamFacilityJeiCategory.class",
    "com/hbm_m/item/industrial/UnlubricatedCondenserItem.class",
    "data/hbm_m/recipes/steam_facility/powered_condenser_assembly.json",
    "data/hbm_m/recipes/steam_facility/powered_condenser_lubrication.json",
    "data/hbm_m/recipes/machine_storage_drum.json",
    "data/hbm_m/recipes/silex/pellet_hep241_4.json",
    "com/hbm_m/client/render/implementations/IntakeRenderer.class",
    "com/hbm_m/sound/IntakeSoundInstance.class",
    "assets/hbm_m/sounds/block/fel.ogg",
    "com/hbm_m/compat/projecte/HbmOilProcessingEMCMapper.class",
    "com/hbm_m/client/render/implementations/FractionTowerRenderer.class",
    "com/hbm_m/network/FractionTowerControlPacket.class",
    "data/hbm_m/recipes/fraction/construction.json",
    "com/hbm_m/module/machine/MachineModulePurex.class",
    "com/hbm_m/item/industrial/ResearchSpentFuel.class",
    "com/hbm_m/sound/PurexSoundInstance.class",
    "com/hbm_m/inventory/menu/MachinePurexMenu.class",
    "com/hbm_m/inventory/gui/GUIMachinePurex.class",
    "com/hbm_m/network/SetPurexRecipeC2SPacket.class",
    "com/hbm_m/compat/jei/PurexJeiCategory.class",
    "assets/hbm_m/models/block/machines/purex.obj",
    "data/hbm_m/recipes/purex/construction.json",
    "com/hbm_m/blockentity/machines/pwr/PWRPartBlockEntity.class",
    "com/hbm_m/blockentity/machines/HeatExBlockEntity.class",
    "com/hbm_m/inventory/menu/PWRMenu.class",
    "com/hbm_m/inventory/menu/IndustrialBoilerMenu.class",
    "com/hbm_m/network/HeatExControlPacket.class",
    "com/hbm_m/item/industrial/PWRFuelDefinition.class",
    "com/hbm_m/item/industrial/PWRFuelItem.class",
    "com/hbm_m/blockentity/machines/pwr/PWRMeltdownSavedData.class",
    "com/hbm_m/compat/projecte/HbmGasCentrifugeEMCMapper.class",
    "data/hbm_m/recipes/chemplant/chem_yellowcake.json",
    "data/hbm_m/recipes/pwr/industrial_boiler.json",
    "com/hbm_m/sound/PWRLoopSoundInstance.class",
    "assets/hbm_m/sounds/block/reactor_loop.ogg",
    "data/hbm_m/recipes/pwr/component_controller.json",
    "data/hbm_m/recipes/pwr/fuel_heu235.json",
    "data/hbm_m/recipes/pwr/heat_exchanger.json",
    "data/hbm_m/recipes/factory/chemical_factory.json",
    "data/hbm_m/recipes/progression/first_assembler.json",
    "data/hbm_m/recipes/progression/mold_pipe.json",
    "data/hbm_m/recipes/progression/coal_liquefaction.json",
    "data/hbm_m/recipes/progression/niter_recovery.json",
    "data/hbm_m/recipes/rbmk/pack_waste.json",
    "data/hbm_m/recipes/rbmk/control_auto.json",
}
RESOURCE_PATH = re.compile(r"^[a-z0-9/._-]+$")
EXPECTED_FORGE_RANGE = "[47.4.20,)"


def fail(message: str) -> None:
    raise SystemExit(f"Release-JAR validation failed: {message}")


def select_jar(directory: Path) -> Path:
    candidates = [
        path for path in directory.glob("*.jar")
        if not any(marker in path.stem for marker in ("sources", "javadoc", "dev-shadow"))
    ]
    if len(candidates) != 1:
        fail(f"expected one distributable JAR in {directory}, found {[p.name for p in candidates]}")
    return candidates[0]


def class_references(class_bytes: bytes, entry_name: str) -> set[str]:
    """Return CONSTANT_Class names from a JVM classfile.

    This deliberately inspects the constant pool instead of importing the
    class. The release validator runs outside Forge, while the classes refer to
    Minecraft and optional-mod types that are only available in the game.
    """
    if len(class_bytes) < 10 or class_bytes[:4] != b"\xca\xfe\xba\xbe":
        fail(f"invalid JVM classfile entry: {entry_name}")

    constant_pool_count = struct.unpack_from(">H", class_bytes, 8)[0]
    offset = 10
    index = 1
    utf8_entries: dict[int, str] = {}
    class_name_indices: list[int] = []

    while index < constant_pool_count:
        if offset >= len(class_bytes):
            fail(f"truncated constant pool in {entry_name}")
        tag = class_bytes[offset]
        offset += 1

        if tag == 1:  # CONSTANT_Utf8
            if offset + 2 > len(class_bytes):
                fail(f"truncated UTF-8 constant in {entry_name}")
            length = struct.unpack_from(">H", class_bytes, offset)[0]
            offset += 2
            end = offset + length
            if end > len(class_bytes):
                fail(f"truncated UTF-8 payload in {entry_name}")
            utf8_entries[index] = class_bytes[offset:end].decode("utf-8", errors="replace")
            offset = end
        elif tag in (3, 4):  # Integer, Float
            offset += 4
        elif tag in (5, 6):  # Long, Double occupy two entries
            offset += 8
            index += 1
        elif tag == 7:  # CONSTANT_Class
            if offset + 2 > len(class_bytes):
                fail(f"truncated class constant in {entry_name}")
            class_name_indices.append(struct.unpack_from(">H", class_bytes, offset)[0])
            offset += 2
        elif tag in (8, 16, 19, 20):  # String, MethodType, Module, Package
            offset += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            offset += 4  # refs, NameAndType, Dynamic, InvokeDynamic
        elif tag == 15:  # MethodHandle
            offset += 3
        else:
            fail(f"unsupported constant-pool tag {tag} in {entry_name}")

        if offset > len(class_bytes):
            fail(f"truncated constant pool in {entry_name}")
        index += 1

    references: set[str] = set()
    for name_index in class_name_indices:
        name = utf8_entries.get(name_index)
        if name is None:
            fail(f"invalid class-name index {name_index} in {entry_name}")
        if name.startswith("["):
            references.update(re.findall(r"L([^;]+);", name))
        else:
            references.add(name)
    return references


def validate_internal_class_links(archive: ZipFile, names: set[str]) -> None:
    """Reject an HBM class that points at another absent HBM class.

    Forge indexes mod JAR contents when the process starts. Checking the whole
    internal reference closure prevents a partially assembled JAR from waiting
    until an uncommon entity tick or shutdown callback to fail.
    """
    hbm_classes = sorted(
        name for name in names
        if name.startswith("com/hbm_m/") and name.endswith(".class")
    )
    unresolved: dict[str, list[str]] = {}
    for owner in hbm_classes:
        missing = sorted(
            f"{reference}.class"
            for reference in class_references(archive.read(owner), owner)
            if reference.startswith("com/hbm_m/")
            and f"{reference}.class" not in names
        )
        if missing:
            unresolved[owner] = missing

    if unresolved:
        examples = [
            f"{owner} -> {target}"
            for owner, targets in unresolved.items()
            for target in targets
        ][:20]
        fail(f"unresolved internal HBM class references: {examples}")


def validate_generated_authority(archive: ZipFile, generated: Path) -> int:
    """The final archive must contain the winning generated pack, not raw stubs."""
    if not generated.is_dir():
        fail("generated resource authority is missing: " + str(generated))
    names = set(archive.namelist())
    checked = 0
    for source in generated.rglob("*.json"):
        entry = source.relative_to(generated).as_posix()
        if entry not in names or archive.read(entry) != source.read_bytes():
            fail("release resource differs from generated authority: " + entry)
        checked += 1
    return checked


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--directory", type=Path,
                        default=Path("versions/1.20.1-forge/build/libs"))
    args = parser.parse_args()
    jar = args.jar.resolve() if args.jar else select_jar(args.directory.resolve())
    if not jar.is_file():
        fail(f"JAR does not exist: {jar}")

    try:
        with ZipFile(jar) as archive:
            names = set(archive.namelist())
            missing = REQUIRED_FILES - names
            if missing:
                fail(f"missing required entries: {sorted(missing)}")

            project = Path(__file__).resolve().parents[1]
            for document in ("ATTRIBUTION.md", "LICENSE", "LICENSE.LESSER"):
                if archive.read(f"META-INF/{document}") != (project / document).read_bytes():
                    fail(f"packaged notice differs from the source: {document}")
            # Preserve the credited Extended Edition recordings byte for byte.
            for sound, expected in (
                ("siloopen", "0d9817955d7368368d708ba21043578a7f5907aae5dbe932c6b3e9edb98a279d"),
                ("siloclose", "d02570a86fbc6f10c48bd53be5df98eb637a1dd7edd13e2c40e26d4f1c228142"),
            ):
                entry = f"assets/hbm_m/sounds/block/door/{sound}.ogg"
                if entry not in names or hashlib.sha256(archive.read(entry)).hexdigest() != expected:
                    fail(f"credited Extended Edition recording differs: {entry}")

            validate_internal_class_links(archive, names)
            for suit in ("taurun", "trenchmaster", "rpa", "ncrpa"):
                for piece in ("armor", "helmet", "plate", "legs", "boots"):
                    model = json.loads(archive.read(f"assets/hbm_m/models/item/{suit}_{piece}.json"))
                    if model.get("loader") != f"hbm_m:{suit}_armor_parts" or model.get("model") != f"hbm_m:models/armor/{suit}.obj":
                        fail(f"The suit was packaged with a fallback model: {suit}_{piece}")
            for suit, attachments in (("rpa", {"plate": ("Fan", "Glow")}), ("ncrpa", {"helmet": ("Eyes",)})):
                geometry: dict[str, list[tuple[float, ...]]] = {}
                group = ""
                for line in archive.read(f"assets/hbm_m/models/armor/{suit}.obj").decode().splitlines():
                    if line.startswith("o "):
                        group = line.split()[1]
                    if line.startswith("v "):
                        geometry.setdefault(group, []).append(tuple(map(float, line.split()[1:4])))
                groups_by_slot = {"helmet": ("Helmet",), "plate": ("Chest", "LeftArm", "RightArm"),
                                  "legs": ("LeftLeg", "RightLeg"), "boots": ("LeftBoot", "RightBoot")}
                for item, groups in groups_by_slot.items():
                    vertices = [v for group in groups + attachments.get(item, ()) for v in geometry.get(group, [])]
                    model = json.loads(archive.read(f"assets/hbm_m/models/item/{suit}_{item}.json"))
                    slot = model["display"]["gui"]
                    if not vertices or slot["rotation"] != [0, 180, 180]:
                        fail(f"Cannot verify the inventory bounding box for {suit}_{item}")
                    x = [16 * slot["scale"][0] * v[0] + slot["translation"][0] for v in vertices]
                    y = [-16 * slot["scale"][1] * v[1] + slot["translation"][1] for v in vertices]
                    if any(abs(c) > 7.5 for c in x + y) or abs((min(y) + max(y)) / 2) > 0.2:
                        fail(f"The inventory model is off-center or extends outside its slot: {suit}_{item}")
            rare_items = json.loads(archive.read("data/hbm_m/loot_tables/chests/ncrpa_set.json"))["pools"]
            if len(rare_items) != 4 or {pool["entries"][0]["name"] for pool in rare_items} != {
                "hbm_m:ncrpa_helmet", "hbm_m:ncrpa_plate", "hbm_m:ncrpa_legs", "hbm_m:ncrpa_boots",
            }:
                fail("The rare NCR reward is missing a piece")
            room = json.loads(archive.read("data/hbm_m/loot_tables/chests/red_room.json"))
            if ({entry["name"]: entry["weight"] for entry in room["pools"][0]["entries"]}
                    != {"hbm_m:chests/ncrpa_set": 1, "hbm_m:chests/trenchmaster_set": 4, "hbm_m:chests/red_room_pedestal": 95}):
                fail("The two legacy Red Room suit odds were changed")
            if "data/hbm_m/recipes/armor/insert_doxium.json" in names:
                fail("The joke Doxium insert must not acquire a survival shortcut")
            for jacket, bottom in (("jackt", "LIL"), ("jackt2", "III")):
                recipe = json.loads(archive.read(f"data/hbm_m/recipes/armor/{jacket}.json"))
                if (recipe.get("result", {}).get("item") != f"hbm_m:{jacket}"
                        or recipe.get("pattern") != ["S S", "LIL", bottom]
                        or recipe.get("key") != {"S": {"tag": "forge:plates/steel"},
                                                "L": {"item": "minecraft:leather"}, "I": {"tag": "forge:ingots/rubber"}}):
                    fail(f"Incorrect original jacket recipe in release: {jacket}")
            pants = json.loads(archive.read("data/hbm_m/recipes/armor/zirconium_legs.json"))
            if (pants.get("result", {}).get("item") != "hbm_m:zirconium_legs"
                    or pants.get("pattern") != ["ZZZ", "Z Z", "Z Z"]
                    or pants.get("key") != {"Z": {"tag": "forge:ingots/zirconium"}}):
                fail("Zirconium Pants are missing their seven-ingot bill")
            if "data/hbm_m/recipes/bomb_ionized_particle.json" in names:
                fail("The obsolete assembler recipe bypasses the Sparkticle collision")
            if "data/hbm_m/recipes/armor/plate_armor_dnt.json" in names:
                fail("The obsolete crafting-table DNT plate bypasses its tier-seven recipe")
            dnt_chest = json.loads(archive.read("data/hbm_m/recipes/armor/dnt_chestplate.json"))
            if dnt_chest.get("pattern") != ["PCP", "PBP", "PSP"] or dnt_chest.get("key") != {
                "P": {"item": "hbm_m:plate_armor_dnt"}, "C": {"item": "hbm_m:singularity_spark"},
                "B": {"item": "hbm_m:bj_plate_jetpack"}, "S": {"tag": "forge:ingots/chainsteel"},
            }:
                fail("DNT chestplate does not contain the original winged Lunar and Singularity Spark bill")
            dnt_legs = json.loads(archive.read("data/hbm_m/recipes/armor/dnt_leggings.json"))
            if dnt_legs.get("pattern") != ["PCP", "PBP", "PSP"] or dnt_legs.get("key") != {
                "P": {"item": "hbm_m:plate_armor_dnt"}, "C": {"item": "hbm_m:coin_worm"},
                "B": {"item": "hbm_m:bj_legs"}, "S": {"tag": "forge:ingots/chainsteel"},
            }:
                fail("DNT leggings do not contain the original Lunar chassis and Worm Coin bill")

            # Minecraft overlays the selected language on English. A stale
            # placeholder can hide three pieces from an exact suit-name search.
            paa_pieces = tuple(f"paa_{piece}" for piece in ("helmet", "chestplate", "leggings", "boots"))
            for piece in paa_pieces:
                recipe_path = f"armor/{piece}"
                recipe = json.loads(archive.read(f"data/hbm_m/recipes/{recipe_path}.json"))
                unlock = json.loads(archive.read(f"data/hbm_m/advancements/recipes/combat/{recipe_path}.json"))
                if (recipe.get("result", {}).get("item") != f"hbm_m:{piece}"
                        or recipe.get("key", {}).get("P") != {"item": "hbm_m:plate_paa"}
                        or unlock.get("rewards", {}).get("recipes") != [f"hbm_m:{recipe_path}"]):
                    fail(f"Incomplete PaA Battle Hazmat piece in release: {piece}")
            paa_keys = tuple(f"item.hbm_m.{piece}" for piece in paa_pieces)
            paa_names = {
                "en_us": "PaA Battle Hazmat Suit",
                "ru_ru": "боевого защитного комплекта PaA",
                "fr_fr": "de combinaison NBC de combat PaA",
                "es_es": "de Hazmat de Batalla de PaA",
            }
            paa_locales = set()
            for name in names:
                if not name.startswith("assets/hbm_m/lang/") or not name.endswith(".json"):
                    continue
                locale = Path(name).stem
                language = json.loads(archive.read(name))
                if locale in ("en_us", "ru_ru") and not language.get("jei.hbm_m.paa_battle_guide"):
                    fail(f"missing {locale} PaA Battle Hazmat set guide")
                if locale in paa_names:
                    paa_locales.add(locale)
                    if not all(paa_names[locale] in language.get(key, "") for key in paa_keys):
                        fail(f"{locale} does not share a searchable name across all four PaA Battle Hazmat pieces")
                elif any(key in language for key in paa_keys):
                    fail(f"{locale} overrides the PaA Battle Hazmat fallback; validate its full set name")
            if paa_locales != paa_names.keys():
                fail(f"missing PaA Battle Hazmat languages: {sorted(paa_names.keys() - paa_locales)}")

            medical_items = {f"hbm_m:{item}" for item in ("bandaid", "serum", "quartz_plutonium", "morning_glory", "spider_milk")}
            room = json.loads(archive.read("data/hbm_m/loot_tables/chests/red_room_pedestal.json"))
            reward_entries = [entry for pool in room["pools"] for entry in pool["entries"]]
            if not (medical_items | {"hbm_m:ink"}).issubset({entry.get("name") for entry in reward_entries}):
                fail("Red Room reward pool is missing a medical armor upgrade")
            cards = [entry for entry in reward_entries if entry.get("name") == "hbm_m:card_qos"]
            if cards != [{"type": "minecraft:item", "name": "hbm_m:card_qos", "weight": 5}]:
                fail("Queen of Spades must be a single weight-five Red Room reward")
            defense_items = medical_items | {"hbm_m:ink", "hbm_m:bathwater", "hbm_m:bathwater_mk2"}
            for tag in ("slot_special", "requires_helmet", "requires_chestplate", "requires_leggings", "requires_boots"):
                values = json.loads(archive.read(f"data/hbm_m/tags/items/mods/{tag}.json"))["values"]
                if not defense_items.issubset(value for value in values if isinstance(value, str)):
                    fail(f"medical armor applicability missing from {tag}")

            # The complete source catalog includes absent coproducts. Missing
            # outputs must stay absent, not AIR placeholders or free reactions.
            sounds = json.loads(archive.read("assets/hbm_m/sounds.json"))
            filter_screw = sounds.get("item.gasmask_screw", {})
            if filter_screw.get("sounds") != ["hbm_m:tool/gasmask_screw"] or filter_screw.get("subtitle") != "subtitles.hbm_m.filter_screw":
                fail("Respirator cartridge sound or subtitle is not bound")
            if sounds.get("item.dnt_thrust") != {
                "sounds": ["hbm_m:weapon/dnt_thrust"], "subtitle": "subtitles.hbm_m.dnt_thrust",
            }:
                fail("DNT rocket boot audio is not bound")

            suit_pickup = json.loads(archive.read("assets/hbm_m/models/block/hev_battery.json"))
            if suit_pickup.get("model") != "hbm_m:models/block/hev_battery.obj":
                fail("Suit Battery pickup was replaced with a fallback block model")

            for suit in ("hev", "envsuit", "steamsuit", "fau"):
                for piece in ("armor", "helmet", "plate", "legs", "boots"):
                    model = json.loads(archive.read(f"assets/hbm_m/models/item/{suit}_{piece}.json"))
                    if model.get("loader") != f"hbm_m:{suit}_armor_parts" or model.get("model") != f"hbm_m:models/armor/{suit}.obj":
                        fail(f"{suit} {piece} lost its multipart model")

            for shortcut in ("meteorite_powder_smelting", "meteorite_powder_blasting"):
                if f"data/hbm_m/recipes/{shortcut}.json" in names:
                    fail("The packaged meteorite blend bypasses its paid cobalt alloying step")

            combination_rows = [json.loads(archive.read(name)) for name in names
                                if name.startswith("data/hbm_m/recipes/combination_oven/")
                                and name.endswith(".json")]
            shapes = {(True, True): 0, (True, False): 0, (False, True): 0}
            for row in combination_rows:
                shape = ("result" in row, "fluid_output" in row)
                if (shape not in shapes or row.get("type") != "hbm_m:combination_oven"
                        or row.get("mode", "thermal") != "thermal"
                        or row.get("heat") != 20_000 or row.get("count", 1) != 1
                        or "fluid" in row or "fluid_input" in row
                        or row.get("result", {}).get("item") == "minecraft:air"):
                    fail("Combination source catalog contains a malformed or unpaid reaction")
                shapes[shape] += 1
            if shapes != {(True, True): 47, (True, False): 5, (False, True): 1}:
                fail(f"Combination source catalog is incomplete: {shapes}")

            # Dynamic item sprites must join the atlas used by item models,
            # not merely a similarly named custom atlas. Fuel/state opt-outs
            # must include nonradioactive absorbers as well as hot fuels.
            # Reject an archive assembled from stale raw placeholders even if
            # its file counts and selected examples happen to look plausible.
            generated = Path(__file__).resolve().parents[1] / "src/generated/resources"
            validate_generated_authority(archive, generated)
            heater = json.loads(archive.read("data/hbm_m/recipes/anvil/oil/electric_heater.json"))
            heater_bill = {(next(iter(row["ingredient"])), next(iter(row["ingredient"].values()))): row["count"]
                           for row in heater.get("requirements", [])}
            if (heater.get("type") != "hbm_m:anvil" or heater.get("tier") != "oil"
                    or heater.get("overlay") != "construction"
                    or heater_bill != {("tag", "forge:ingots/plastic"): 4,
                                       ("tag", "forge:ingots/copper"): 8,
                                       ("tag", "forge:plates/steel"): 8,
                                       ("item", "hbm_m:coil_tungsten"): 8,
                                       ("item", "hbm_m:integrated_circuit"): 1}
                    or len(heater.get("requirements", [])) != 5
                    or heater.get("outputs") != [{"item": "hbm_m:electric_heater"}]):
                fail("Electric Heater lost its original tier3 counted-tag construction bill")
            for machine, component, count, plates in (("firebox", "minecraft:furnace", 1, 8),
                                                       ("heating_oven", "hbm_m:firebrick", 16, 4)):
                row = json.loads(archive.read(f"data/hbm_m/recipes/anvil/steel/craft_{machine}.json"))
                exact = [{"item": component, **({"count": count} if count != 1 else {})}]
                material_bill = {entry["ingredient"].get("tag"): entry["count"] for entry in row.get("requirements", [])}
                if (row.get("type") != "hbm_m:anvil" or row.get("tier") != "steel"
                        or row.get("overlay") != "construction" or row.get("required_items") != exact
                        or material_bill != {"forge:plates/steel": plates, "forge:ingots/copper": 8}
                        or len(row.get("requirements", [])) != 2
                        or row.get("outputs") != [{"item": "hbm_m:" + machine}]):
                    fail("Solid heater lost its original tier2 material bill: " + machine)
            atlas = json.loads(archive.read("assets/minecraft/atlases/blocks.json"))
            aliases = {source.get("sprite"): source.get("resource") for source in atlas.get("sources", [])
                       if source.get("type") in {"single", "minecraft:single"}}
            if aliases.get("hbm_m:item/bolt_dura") != "hbm_m:item/bolt_template":
                fail("DURA bolt palette alias missing from Minecraft item atlas")
            excluded = json.loads(archive.read("data/hbm_m/tags/items/projecte_no_emc.json")).get("values", [])
            protected = {"hbm_m:struct_watz_core", "hbm_m:watz_powerplant", "hbm_m:watz_mud_bucket",
                         "hbm_m:bedrock_ore_base", "hbm_m:ore_slopper", "hbm_m:compressor", "hbm_m:electric_heater",
                         "hbm_m:firebox", "hbm_m:heating_oven"}
            for kind in ("schrabidium", "hes", "mes", "les", "hen", "meu", "mep", "lead", "boron", "du", "nqd", "nqr"):
                for prefix in ("watz_pellet_", "watz_pellet_depleted_"):
                    item = "hbm_m:" + prefix + kind
                    if aliases.get("hbm_m:item/" + prefix + kind) != "hbm_m:item/watz_pellet":
                        fail("WATZ palette alias missing from Minecraft item atlas: " + item)
                    protected.add(item)
            if not protected.issubset(set(value for value in excluded if isinstance(value, str))):
                fail("WATZ fuel/state no-EMC exclusions are incomplete")

            illegal_paths = sorted(
                name for name in names
                if (name.startswith("assets/hbm_m/") or name.startswith("data/hbm_m/"))
                and not RESOURCE_PATH.fullmatch(name)
            )
            if illegal_paths:
                fail(f"illegal Minecraft resource paths: {illegal_paths[:20]}")

            counts = {
                prefix: sum(1 for name in names if name.startswith(prefix) and name.endswith(".json"))
                for prefix in MINIMUM_COUNTS
            }
            for prefix, minimum in MINIMUM_COUNTS.items():
                if counts[prefix] < minimum:
                    fail(f"{prefix} has {counts[prefix]} JSON files; expected at least {minimum}")

            hbm_json = sorted(name for name in names
                              if name.endswith(".json")
                              and (name.startswith("assets/hbm_m/") or name.startswith("data/hbm_m/")))
            for name in hbm_json:
                try:
                    json.loads(archive.read(name))
                except (UnicodeDecodeError, json.JSONDecodeError) as error:
                    fail(f"invalid JSON entry {name}: {error}")

            mods_toml = archive.read("META-INF/mods.toml").decode("utf-8")
            for required in ('modId="hbm_m"', 'modId="forge"', 'modId="projecte"', 'modId="mekanism"'):
                if required not in mods_toml:
                    fail(f"mods.toml is missing {required}")

            dependency_blocks = re.findall(
                r'\[\[dependencies\.hbm_m\]\](.*?)'
                r'(?=\[\[dependencies\.hbm_m\]\]|\Z)',
                mods_toml,
                re.DOTALL,
            )
            forge_blocks = [
                block for block in dependency_blocks
                if re.search(r'^\s*modId\s*=\s*"forge"', block, re.MULTILINE)
            ]
            if len(forge_blocks) != 1:
                fail("mods.toml has no readable Forge dependency range")
            forge_dependency = re.search(
                r'^\s*versionRange\s*=\s*"([^"]+)"',
                forge_blocks[0],
                re.MULTILINE,
            )
            if forge_dependency is None:
                fail("mods.toml has no readable Forge dependency range")
            forge_range = forge_dependency.group(1)
            if forge_range != EXPECTED_FORGE_RANGE:
                fail(
                    f"Forge dependency range is {forge_range!r}; "
                    f"expected {EXPECTED_FORGE_RANGE!r} so compatible newer builds are accepted"
                )

            nested_jars = [name for name in names if name.startswith("META-INF/jarjar/") and name.endswith(".jar")]
            if not nested_jars:
                fail("no bundled runtime dependencies were found under META-INF/jarjar")
    except BadZipFile as error:
        fail(f"not a valid ZIP/JAR: {error}")

    digest = hashlib.sha256(jar.read_bytes()).hexdigest()
    print(f"Validated {jar.name} ({jar.stat().st_size} bytes, sha256={digest})")
    print(f"Packaged resource counts: {counts}; HBM JSON total={len(hbm_json)}")


if __name__ == "__main__":
    main()
