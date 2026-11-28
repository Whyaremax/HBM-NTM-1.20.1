package com.hbm_m.gametest;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CrystallizerRecipes;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.CyclotronRecipes;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.MoltenAlloyRecipes;
import com.hbm_m.recipe.PseudoFluidType;
import com.hbm_m.util.TemplateCraftingCosts;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Opt-in development export. Reads loaded registries; never modifies gameplay/world state. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RecipeAuditExportGameTests {
    @GameTest(templateNamespace = "hbm_m_audit", template = "empty", batch = "recipe_audit_export", timeoutTicks = 100)
    public static void exportLoadedRecipeAudit(GameTestHelper helper) throws Exception {
        String destination = System.getProperty("hbm_m.recipeAuditOutput");
        if (destination == null) { helper.succeed(); return; }
        JsonObject root = new JsonObject();
        root.addProperty("schema_version", 1);
        root.addProperty("generated_at", Instant.now().toString());
        JsonArray mods = new JsonArray();
        ModList.get().getMods().forEach(mod -> mods.add(mod.getModId()));
        root.add("mods", mods);
        JsonObject items = new JsonObject();
        BuiltInRegistries.ITEM.forEach(item -> items.addProperty(BuiltInRegistries.ITEM.getKey(item).toString(), item.getMaxStackSize()));
        root.add("items", items);
        JsonObject itemAliases = new JsonObject();
        com.hbm_m.item.ModItemAliases.entries().forEach((oldId, target) -> itemAliases.addProperty(oldId.toString(), target.getId().toString()));
        root.add("item_aliases", itemAliases);
        JsonArray fluids = new JsonArray();
        BuiltInRegistries.FLUID.keySet().stream().sorted().forEach(id -> fluids.add(id.toString()));
        root.add("fluids", fluids);
        JsonObject worldgenSettings = new JsonObject();
        worldgenSettings.addProperty("enable_depth_deposits", com.hbm_m.config.ModClothConfig.get().enableDepthDeposits);
        root.add("worldgen_settings", worldgenSettings);
        var weaponsmith = helper.getLevel().getServer().getLootData()
                .getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.VILLAGE_WEAPONSMITH);
        worldgenSettings.addProperty("weaponsmith_armor_polish",
                weaponsmith.getPool(com.hbm_m.handler.ArmorPolishLoot.POOL) != null);
        var mineshaft = helper.getLevel().getServer().getLootData()
                .getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.ABANDONED_MINESHAFT);
        worldgenSettings.addProperty("mineshaft_armor_serum", mineshaft.getPool(com.hbm_m.handler.MedicalArmorLoot.SERUM_POOL) != null);
        worldgenSettings.addProperty("soapy_water_loot",
                mineshaft.getPool(com.hbm_m.handler.MedicalArmorLoot.SOAPY_WATER_POOL) != null
                || weaponsmith.getPool(com.hbm_m.handler.MedicalArmorLoot.SOAPY_WATER_POOL) != null);
        var iron = net.minecraft.world.item.Items.IRON_INGOT;
        var rawIron = net.minecraft.world.item.Items.RAW_IRON;
        worldgenSettings.addProperty("furnace_lodestone_find",
                ModItems.LODESTONE.get() instanceof com.hbm_m.armormod.item.ArmorMagnetItem
                && helper.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                        new net.minecraft.world.SimpleContainer(new ItemStack(rawIron)), helper.getLevel())
                        .map(recipe -> recipe.getResultItem(helper.getLevel().registryAccess()).is(iron)).orElse(false));
        worldgenSettings.addProperty("medical_armor_mob_loot",
                helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT));
        var lootData = helper.getLevel().getServer().getLootData();
        worldgenSettings.addProperty("scrumpy_chest_loot", java.util.stream.Stream.of(
                net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON,
                net.minecraft.world.level.storage.loot.BuiltInLootTables.DESERT_PYRAMID).anyMatch(table ->
                        lootData.getLootTable(table).getPool(com.hbm_m.handler.MedicalArmorLoot.SCRUMPY_POOL) != null));
        worldgenSettings.addProperty("heart_piece_chest_loot", java.util.stream.Stream.of(
                net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON,
                net.minecraft.world.level.storage.loot.BuiltInLootTables.DESERT_PYRAMID,
                net.minecraft.world.level.storage.loot.BuiltInLootTables.JUNGLE_TEMPLE).anyMatch(table ->
                        lootData.getLootTable(table).getPool(com.hbm_m.handler.MedicalArmorLoot.HEART_PIECE_POOL) != null));
        boolean hostiles = helper.getLevel().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                && helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT);
        worldgenSettings.addProperty("heart_piece_hostile_loot", hostiles);
        var emitter = com.hbm_m.block.ModBlocks.POLONIUM210_BLOCK.get();
        worldgenSettings.addProperty("nuclear_creeper_coin", hostiles && com.hbm_m.config.ModClothConfig.get().enableRadiation
                && com.hbm_m.entity.ModEntities.ENTITY_MOB_NUCLEAR_CREEPER.isPresent()
                && emitter instanceof com.hbm_m.block.generic.BlockHazard
                && com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(new ItemStack(emitter), com.hbm_m.hazard.HazardRegistry.RADIATION) > 0);
        worldgenSettings.addProperty("rbmk_fuel_salvage",
                !com.hbm_m.handler.rbmk.RBMKDials.getMeltdownsDisabled(helper.getLevel())
                && helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)
                && com.hbm_m.block.ModBlocks.RBMK_ROD.get() instanceof com.hbm_m.block.machines.rbmk.RBMKRodBlock
                && com.hbm_m.item.ModItems.RBMK_FUEL_LEU235.get() instanceof com.hbm_m.item.rbmk.RBMKRodItem);
        var tombKey = com.hbm_m.worldgen.AncientTombStructure.KEY;
        var registries = helper.getLevel().registryAccess();
        var tomb = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(tombKey);
        var tombSet = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(tombKey.location());
        var desert = registries.registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolder(net.minecraft.world.level.biome.Biomes.DESERT);
        var ancientScrap = com.hbm_m.block.ModBlocks.ANCIENT_SCRAP.get();
        boolean tombAvailable = com.hbm_m.config.ModClothConfig.get().enableAncientTombs
                && tomb instanceof com.hbm_m.worldgen.AncientTombStructure && desert.filter(tomb.biomes()::contains).isPresent()
                && tombSet != null && tombSet.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
                && tombSet.structures().stream().anyMatch(row -> row.weight() > 0 && row.structure().is(tombKey))
                && new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE).isCorrectToolForDrops(ancientScrap.defaultBlockState());
        worldgenSettings.addProperty("ancient_tomb_harvest", tombAvailable);
        var vaultKey = com.hbm_m.worldgen.MeteorVaultStructure.KEY;
        var vault = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(vaultKey);
        var vaultSet = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(vaultKey.location());
        var surfaceBiome = registries.registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolder(net.minecraft.world.level.biome.Biomes.PLAINS);
        var vaultLoot = new JsonArray();
        boolean vaultAvailable = com.hbm_m.config.ModClothConfig.get().enableMeteorVaults
                && vault instanceof com.hbm_m.worldgen.MeteorVaultStructure && surfaceBiome.filter(vault.biomes()::contains).isPresent()
                && vaultSet != null && vaultSet.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
                && vaultSet.structures().stream().anyMatch(row -> row.weight() > 0 && row.structure().is(vaultKey));
        if (vaultAvailable) {
            BoxcarsGameTests.reachableLoot(helper.getLevel(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO)).stream()
                    .map(BuiltInRegistries.ITEM::getKey).sorted().forEach(id -> vaultLoot.add(id.toString()));
        }
        worldgenSettings.add("meteor_vault_loot", vaultLoot);
        // The vault's floors, roof and walls are built from this block. It is a
        // harvestable structure material, not an item from the chest loot pool.
        var polishedMeteor = com.hbm_m.block.ModBlocks.METEOR_POLISHED.get();
        var ironPick = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        worldgenSettings.addProperty("meteor_vault_polished_meteor", vaultAvailable
                && helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)
                && ironPick.isCorrectToolForDrops(polishedMeteor.defaultBlockState())
                && net.minecraft.world.level.block.Block.getDrops(polishedMeteor.defaultBlockState(), helper.getLevel(),
                     helper.absolutePos(net.minecraft.core.BlockPos.ZERO), null, null, ironPick).stream()
                        .anyMatch(drop -> drop.is(polishedMeteor.asItem())));
        var meteor = com.hbm_m.block.ModBlocks.METEOR.get();
        worldgenSettings.addProperty("meteor_vault_marker_meteor", vaultAvailable
                && helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS)
                && ironPick.isCorrectToolForDrops(meteor.defaultBlockState())
                && net.minecraft.world.level.block.Block.getDrops(meteor.defaultBlockState(), helper.getLevel(),
                     helper.absolutePos(net.minecraft.core.BlockPos.ZERO), null, null, ironPick).stream()
                        .anyMatch(drop -> drop.is(meteor.asItem())));
        worldgenSettings.addProperty("meteor_vault_cyber_crab_drop", vaultAvailable
                && helper.getLevel().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                && helper.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)
                && com.hbm_m.block.ModBlocks.METEOR_SPAWNER.get() instanceof com.hbm_m.block.generic.CyberCrabAssemblerBlock
                && com.hbm_m.entity.ModEntities.CYBER_CRAB.isPresent()
                && ModItems.WD40.get() instanceof com.hbm_m.armormod.item.ArmorLubricantItem);
        var roomRewards = new JsonArray();
        if (com.hbm_m.config.ModClothConfig.get().enableExpeditionSites
                && java.util.stream.Stream.of("expedition_gear_cache", "red_room").allMatch(path -> {
                    var id = ResourceLocation.fromNamespaceAndPath("hbm_m", path);
                    var site = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(id);
                    var placement = registries.registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(id);
                    return site instanceof com.hbm_m.worldgen.ExpeditionSiteStructure
                            && surfaceBiome.filter(site.biomes()::contains).isPresent()
                            && placement != null && placement.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement
                            && placement.structures().stream().anyMatch(entry -> entry.weight() > 0 && entry.structure().is(
                                    net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, id)));
                })) {
            var loot = helper.getLevel().getServer().getLootData();
            var context = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                            net.minecraft.world.phys.Vec3.atCenterOf(helper.absolutePos(net.minecraft.core.BlockPos.ZERO)))
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            var cache = loot.getLootTable(com.hbm_m.worldgen.ExpeditionSiteStructure.GEAR_LOOT);
            var key = com.hbm_m.item.ModItems.KEY_RED_CRACKED.get();
            if (java.util.stream.IntStream.rangeClosed(1, 16).anyMatch(seed ->
                    cache.getRandomItems(context, seed).stream().anyMatch(stack -> stack.is(key)))) {
                worldgenSettings.addProperty("expedition_cracked_key", true);
                var room = loot.getLootTable(com.hbm_m.block.generic.RedRoomLockBlock.LOOT);
                var candidates = new java.util.HashSet<>(ReactiveArmorGameTests.items());
                candidates.add(ModItems.SCRUMPY.get());
                candidates.add(ModItems.WILD_P.get());
                candidates.add(ModItems.CARD_QOS.get());
                candidates.add(com.hbm_m.block.ModBlocks.BROADCASTER_PC.get().asItem());
                java.util.stream.IntStream.rangeClosed(1, 192).boxed()
                        .flatMap(seed -> room.getRandomItems(context, seed).stream())
                        .map(ItemStack::getItem).filter(candidates::contains)
                        .distinct().map(BuiltInRegistries.ITEM::getKey).sorted().forEach(id -> roomRewards.add(id.toString()));
            }
        }
        worldgenSettings.add("red_room_armor_rewards", roomRewards);
        JsonArray featureTypes = new JsonArray();
        BuiltInRegistries.FEATURE.keySet().stream().sorted().forEach(id -> featureTypes.add(id.toString()));
        root.add("feature_types", featureTypes);
        JsonArray overworldFeatures = new JsonArray();
        var plains = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .get(net.minecraft.world.level.biome.Biomes.PLAINS);
        if (plains != null) plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .flatMap(holder -> holder.unwrapKey().stream()).map(key -> key.location().toString()).distinct().sorted().forEach(overworldFeatures::add);
        root.add("default_overworld_placed_features", overworldFeatures);
        JsonObject tags = new JsonObject();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> {
            JsonArray members = new JsonArray();
            pair.getSecond().stream().map(holder -> BuiltInRegistries.ITEM.getKey(holder.value()).toString())
                    .sorted().forEach(members::add);
            tags.add(pair.getFirst().location().toString(), members);
        });
        root.add("tags", tags);
        JsonArray loaded = new JsonArray();
        helper.getLevel().getRecipeManager().getRecipes().stream().map(recipe -> recipe.getId().toString())
                .sorted().forEach(loaded::add);
        root.add("loaded_recipe_ids", loaded);

        // The active catalog, not an item-name guess, identifies working fuel
        // families. Advanced rods that remain ordinary Items must not acquire
        // a fabricated reactor/recovery path in the offline audit.
        JsonObject fuelCycles = new JsonObject();
        for (var kind : com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.values()) {
            JsonObject cycle = new JsonObject();
            cycle.addProperty("rod", "hbm_m:" + kind.rod);
            cycle.addProperty("billet", kind.upgradesFromRod() ? "hbm_m:rbmk_fuel_balefire" : "hbm_m:" + kind.billet);
            cycle.addProperty("legacy_pellet", "hbm_m:" + kind.legacyPellet);
            cycle.addProperty("supports_legacy_assembly", kind.supportsLegacyAssembly());
            cycle.addProperty("supports_xenon", kind.supportsXenon());
            fuelCycles.add(kind.id(), cycle);
        }
        root.add("rbmk_fuel_cycles", fuelCycles);

        JsonArray recipes = new JsonArray();
        // Stateful ore is not a free generic-item root. This conservative
        // sequential tier-one witness uses the actual factory/scanner, paid
        // drilling and fractional carry. Tanks must be refilled/drained between
        // cycles; this is NOT one impossible 22,000mB operation or an EMC bill.
        var reading = com.hbm_m.item.tool.ItemOreDensityScanner.readAt(-1000, 2000);
        var sample = com.hbm_m.item.industrial.ItemBedrockOreBase.create(-1000, 2000, 1D);
        var decoded = com.hbm_m.item.industrial.ItemBedrockOreBase.decode(sample);
        if (reading.tier() == 1 && reading.fluidAmount() == 0 && decoded.isPresent()) {
            String sampleState = "hbm_m:bedrock_sample/tier1_minus1000_2000";
            var drilling = recipe(recipes, "bedrock_drilling", "Actual tier-one natural deposit and steel-bit sample factory; finite FE, loaded bore and output space required");
            input(drilling, "state", java.util.List.of("hbm_m:natural_bedrock_mineral"), 1);
            input(drilling, "facility", java.util.List.of(ModItems.DRILLBIT_STEEL.getId().toString()), 1);
            output(drilling, "state", sampleState, 1);
            drilling.addProperty("power", 200);
            var values = decoded.get();
            int cycles = 1;
            for (double value : values) cycles = Math.max(cycles, (int)Math.ceil(1D / value));
            if (cycles > 0 && cycles <= 64) {
                var slopping = recipe(recipes, "ore_slopping_sequential", "Actual strict tier-one NBT sample; sequential600tick cycles with same-element saved fractional credits and refilled water/drained SLOP, not fixed one-cycle loot or an EMC conversion");
                input(slopping, "state", java.util.List.of(sampleState), cycles);
                input(slopping, net.minecraft.world.level.material.Fluids.WATER, 1000L * cycles);
                for (var type : com.hbm_m.worldgen.BedrockOreDensity.Type.values()) {
                    int count = (int)Math.floor(values[type.ordinal()] * cycles);
                    output(slopping, new ItemStack(com.hbm_m.item.industrial.ItemBedrockOreBase.outputItem(type), count));
                }
                output(slopping, ModFluids.SLOP.getSource(), 1000L * cycles);
                slopping.addProperty("power", 200);
                slopping.addProperty("sequential_cycles", cycles);
                slopping.addProperty("duration_ticks", 600L * cycles);
            }
        }
        var intake = recipe(recipes, "air_intake", "MachineIntakeBlockEntity finite 100HE atmosphere intake; requires machine, power and empty output tank");
        output(intake, ModFluids.AIR.getSource(), 1000);
        intake.addProperty("power", 100);
        for (String turbine : java.util.List.of("steam_turbine_process", "regular_turbine_process", "industrial_turbine_process", "chungus_turbine_process", "large_turbine_process")) {
            double efficiency = switch (turbine) {
                case "regular_turbine_process" -> com.hbm_m.blockentity.machines.MachineTurbineBlockEntity.REGULAR_EFFICIENCY;
                case "industrial_turbine_process" -> com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity.INDUSTRIAL_EFFICIENCY;
                case "chungus_turbine_process" -> com.hbm_m.blockentity.machines.MachineChungusBlockEntity.EFFICIENCY;
                case "large_turbine_process" -> com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity.LARGE_EFFICIENCY;
                default -> com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity.SMALL_EFFICIENCY;
            };
            for (var stage : com.hbm_m.recipe.SteamTurbineProcess.all()) {
                var definition = com.hbm_m.recipe.SteamTurbineProcess.resolve(stage.input(), efficiency);
                var conversion = recipe(recipes, turbine, "SteamTurbineProcess actual whole-operation fluid stages; FE/output room and operating facility required");
                input(conversion, definition.input(), definition.inputAmount()); output(conversion, definition.output(), definition.outputAmount());
                conversion.addProperty("energy_generated", definition.energyForOperations(1));
            }
        }
        var solar = recipe(recipes, "solar_boiling", "MachineSolarBoilerBlockEntity actual whole-water operation; reusable boiler, aimed reflectors and tool, upward100-block cone and enough daytime heat required, not a free fluid source");
        input(solar, net.minecraft.world.level.material.Fluids.WATER, 1);
        input(solar, Ingredient.of(ModItems.SOLAR_MIRRORS.get()), (com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity.HEAT_PER_WATER + com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity.MAX_HEAT - 1) / com.hbm_m.blockentity.machines.MachineSolarMirrorsBlockEntity.MAX_HEAT);
        input(solar, Ingredient.of(ModItems.MIRROR_TOOL.get()), 1);
        output(solar, ModFluids.STEAM.getSource(), com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity.STEAM_PER_WATER);
        solar.addProperty("heat_required", com.hbm_m.blockentity.machines.MachineSolarBoilerBlockEntity.HEAT_PER_WATER);
        for (boolean powered : new boolean[]{false, true}) {
            var condensation = recipe(recipes, powered ? "powered_condensation" : "steam_condensation", "MachineSteamCondenserBlockEntity actual spent-steam transaction; output space and exact powered bill required");
            input(condensation, ModFluids.SPENTSTEAM.getSource(), 1); output(condensation, net.minecraft.world.level.material.Fluids.WATER, 1);
            condensation.addProperty("power", powered ? com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity.POWER_PER_MB : 0);
        }
        for (var fluid : BuiltInRegistries.FLUID) {
            if (!fluid.defaultFluidState().isSource()) continue;
            var heating = com.hbm_m.inventory.fluid.FluidType.getTrait(fluid, com.hbm_m.inventory.fluid.trait.FT_Heatable.class);
            if (heating == null || heating.getEfficiency(com.hbm_m.inventory.fluid.trait.FT_Heatable.HeatingType.BOILER) <= 0) continue;
            var step = heating.getFirstStep();
            if (step == null || step.amountReq <= 0 || step.amountProduced <= 0 || step.heatReq <= 0) continue;
            var boiling = recipe(recipes, "steam_boiling", "MachineIndustrialBoilerBlockEntity actual configured first heating step; external heat or conservatively priced FE required");
            input(boiling, fluid, step.amountReq); output(boiling, step.typeProduced, step.amountProduced);
            boiling.addProperty("heat_required", Math.ceil(step.heatReq / heating.getEfficiency(com.hbm_m.inventory.fluid.trait.FT_Heatable.HeatingType.BOILER)));
            boiling.addProperty("electrical_heat_cost_per_tu", com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU());
        }
        for (var entry : com.hbm_m.recipe.StorageDrumDecay.all()) {
            var aging = recipe(recipes, "storage_drum_decay", "StorageDrumDecay actual typed source and exact coproducts; loaded aging time and output space required");
            input(aging, Ingredient.of(entry.input()), 1);
            output(aging, entry.output());
            if (entry.liquid() > 0) output(aging, ModFluids.WASTEFLUID.getSource(), entry.liquid());
            if (entry.gas() > 0) output(aging, ModFluids.WASTEGAS.getSource(), entry.gas());
            aging.addProperty("duration_ticks", entry.durationTicks());
        }
        // These state nodes distinguish original-composition rods from the
        // old mixed recipes sharing their published item IDs. Time, geometry,
        // control/cooling operation and NBT remain explicit runtime caveats.
        if (com.hbm_m.config.ModClothConfig.get().rbmkFuelDepletion)
            for (var kind : com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.values())
                for (int stage = 0; stage < 5; stage++) for (boolean xenon : new boolean[]{false, true}) {
                    if (xenon && !kind.supportsXenon()) continue;
                    var state = "hbm_m:rbmk_proven_spent_" + kind.id() + "_" + stage + (xenon ? "_xenon" : "");
                    var burn = recipe(recipes, "rbmk_depletion", "RBMK known-provenance fuel burnup/Xe state; physical facility and cooling required, time not modeled");
                    input(burn, "state", java.util.List.of("hbm_m:rbmk_proven_fresh_" + kind.id()), 1);
                    for (var component : java.util.List.of(com.hbm_m.block.ModBlocks.RBMK_ROD,
                            com.hbm_m.block.ModBlocks.RBMK_CONTROL, com.hbm_m.block.ModBlocks.RBMK_MODERATOR, com.hbm_m.block.ModBlocks.RBMK_BOILER))
                        input(burn, Ingredient.of(component.get()), 1);
                    if (kind == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.DRX
                            || kind == com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.BALEFIRE)
                        input(burn, "facility", java.util.List.of("hbm_m:machine_waste_drum"), 1);
                    input(burn, net.minecraft.world.level.material.Fluids.WATER, 1);
                    output(burn, "state", state, 1);
                    var rod = com.hbm_m.item.rbmk.RBMKFuelCycle.fresh(kind);
                    double enrichment = stage == 0 ? .98 : stage == 4 ? 0 : .9 - .2 * stage;
                    com.hbm_m.item.rbmk.RBMKRodItem.setYield(rod, ((com.hbm_m.item.rbmk.RBMKRodItem) rod.getItem()).yield * enrichment);
                    com.hbm_m.item.rbmk.RBMKRodItem.setPoison(rod, xenon ? 50 : 0);
                    var pellets = com.hbm_m.item.rbmk.RBMKFuelCycle.disassemble(rod, kind);
                    if (pellets.isEmpty() || !(pellets.getItem() instanceof com.hbm_m.item.rbmk.RBMKFuelCycle.SpentPellet pellet)
                            || pellet.stage != stage || pellet.xenon != xenon) throw new AssertionError("Runtime audit inferred an impossible RBMK recovery state");
                    var recovery = recipe(recipes, "rbmk_cycle_recovery", "RBMKFuelCycle.disassemble actual cold known-provenance rod; exact burnup/Xe variant plus returned casing");
                    input(recovery, "state", java.util.List.of(state), 1);
                    output(recovery, pellets); output(recovery, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
                }
        for (var entry : com.hbm_m.recipe.FractionRecipes.all()) {
            var fraction = recipe(recipes, "fractionation", "FractionRecipes actual passive 100mB two-output transaction");
            input(fraction, entry.input(), com.hbm_m.recipe.FractionRecipes.INPUT_AMOUNT);
            output(fraction, entry.left(), entry.leftAmount()); output(fraction, entry.right(), entry.rightAmount());
        }
        int refineryCycles = com.hbm_m.blockentity.machines.MachineRefineryBlockEntity.getSulfurCycle();
        for (var fluid : BuiltInRegistries.FLUID) {
            if (!fluid.defaultFluidState().isSource()) continue;
            var entry = com.hbm_m.blockentity.machines.MachineRefineryBlockEntity.resolveRefineryRecipe(fluid);
            if (entry == null) continue;
            var refinery = recipe(recipes, "refinery", "MachineRefineryBlockEntity actual integral byproduct-cycle transaction");
            input(refinery, fluid, com.hbm_m.blockentity.machines.MachineRefineryBlockEntity.getInputConsumptionMb() * refineryCycles);
            for (int i = 0; i < entry.outputFluids().length; i++) output(refinery, entry.outputFluids()[i], entry.outputAmounts()[i] * refineryCycles);
            if (!entry.solidByproduct().isEmpty()) output(refinery, entry.solidByproduct());
        }
        for (var definition : com.hbm_m.item.industrial.PWRFuelDefinition.values()) {
            var depletion = recipe(recipes, "pwr_depletion", "PWRControllerBlockEntity actual aggregate fuel burnup; facility parts are reusable world prerequisites");
            input(depletion, Ingredient.of(com.hbm_m.item.industrial.PWRFuels.stack(definition, com.hbm_m.item.industrial.PWRFuelItem.State.FRESH, 1)), 1);
            for (var component : java.util.List.of(com.hbm_m.block.ModBlocks.PWR_FUEL, com.hbm_m.block.ModBlocks.PWR_NEUTRON_SOURCE,
                    com.hbm_m.block.ModBlocks.PWR_CASING, com.hbm_m.block.ModBlocks.PWR_CHANNEL, com.hbm_m.block.ModBlocks.PWR_CONTROL,
                    com.hbm_m.block.ModBlocks.PWR_HEATEX, com.hbm_m.block.ModBlocks.PWR_PORT)) input(depletion, Ingredient.of(component.get()), 1);
            input(depletion, com.hbm_m.inventory.fluid.ModFluids.COOLANT.getSource(), 1);
            output(depletion, com.hbm_m.item.industrial.PWRFuels.stack(definition, com.hbm_m.item.industrial.PWRFuelItem.State.HOT, 1));
        }
        for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof com.hbm_m.item.industrial.ResearchFuelPlateItem plate)) continue;
            var depletion = recipe(recipes, "research_depletion", "ResearchReactorBlockEntity + ResearchFuelPlateItem (pool-cooled fuel burnup)");
            input(depletion, Ingredient.of(item), 1);
            if (!plate.isSource()) input(depletion, Ingredient.of(ModItems.PLATE_FUEL_RA226BE.get()), 1); // reusable neutron source
            output(depletion, plate.depleted());
        }
        for (var item : TemplateCraftingCosts.stampOutputs()) {
            var stamp = new ItemStack(item);
            var cost = TemplateCraftingCosts.getCostForStamp(stamp);
            var recipe = recipe(recipes, "template_folder", "TemplateCraftingCosts + GiveTemplateC2SPacket");
            input(recipe, Ingredient.of(ModItems.TEMPLATE_FOLDER.get()), 1); // reusable UI tool
            for (var ingredient : cost) input(recipe, ingredient, 1);
            output(recipe, stamp);
        }
        for (var entry : CentrifugeRecipes.getAllRecipes().entrySet()) {
            var recipe = recipe(recipes, "centrifuge", "CentrifugeRecipes");
            var candidates = entry.getKey().getDisplayStacks();
            var effective = candidates.stream().filter(stack -> sameOutputs(entry.getValue(),
                    CentrifugeRecipes.getOutput(helper.getLevel(), stack))).toList();
            if (!candidates.isEmpty() && effective.isEmpty()) {
                recipe.addProperty("enabled", false);
                recipe.addProperty("disabled_reason", "shadowed by higher-priority runtime recipe");
            }
            // Keep empty tags: their absence is exactly what this audit needs to find.
            input(recipe, "item", effective.stream()
                    .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList(), 1);
            for (var output : entry.getValue()) output(recipe, output);
        }
        for (var entry : CrystallizerRecipes.getAll()) {
            var recipe = recipe(recipes, "crystallizer", "CrystallizerRecipes");
            input(recipe, entry.getInput(), entry.getInputCount());
            if (entry.getAcid() != null && !entry.getAcid().isEmpty())
                input(recipe, entry.getAcid().getFluid(), entry.getAcid().getAmount());
            output(recipe, entry.getOutput());
        }
        for (var entry : CyclotronRecipes.getJeiRecipes()) {
            var recipe = recipe(recipes, "cyclotron", "CyclotronRecipes");
            input(recipe, entry.target(), 1);
            input(recipe, entry.input(), 1);
            output(recipe, entry.output());
            if (entry.amatProduced() > 0)
                output(recipe, "fluid", BuiltInRegistries.FLUID.getKey(ModFluids.AMAT.getSource()).toString(), entry.amatProduced());
        }
        // These are internal cascade stages, not fluids players can pipe freely.
        for (var conversion : PseudoFluidType.FLUID_CONVERSIONS.entrySet()) {
            var recipe = recipe(recipes, "gas_centrifuge", "PseudoFluidType:conversion");
            input(recipe, conversion.getKey(), 1);
            output(recipe, "process", "hbm_m:gas_" + conversion.getValue().getId(), 1);
        }
        for (var stage : java.util.List.of(PseudoFluidType.NUF6, PseudoFluidType.LEUF6,
                PseudoFluidType.MEUF6, PseudoFluidType.HEUF6, PseudoFluidType.PF6,
                PseudoFluidType.MUD, PseudoFluidType.MUD_HEAVY)) {
            var recipe = recipe(recipes, "gas_centrifuge", "PseudoFluidType:" + stage.getId());
            input(recipe, "process", java.util.List.of("hbm_m:gas_" + stage.getId()), stage.getFluidConsumed());
            if (stage.isHighSpeed()) input(recipe, Ingredient.of(ModItems.UPGRADE_SPEED_1.get(),
                    ModItems.UPGRADE_SPEED_2.get(), ModItems.UPGRADE_SPEED_3.get()), 1);
            for (var result : stage.getOutput()) output(recipe, result);
            if (stage.getFluidProduced() > 0 && stage.getOutputType() != PseudoFluidType.NONE)
                output(recipe, "process", "hbm_m:gas_" + stage.getOutputType().getId(), stage.getFluidProduced());
        }
        // MachineGasCentrifugeBlockEntity.convertFinalUraniumOutput, no downstream cascade.
        var fuel = recipe(recipes, "gas_centrifuge", "MachineGasCentrifugeBlockEntity:convertFinalUraniumOutput");
        input(fuel, "process", java.util.List.of("hbm_m:gas_" + com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity.getUncascadedOutputStage().getId()),
                com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity.getUncascadedInputAmount());
        for (var output : com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity.getUncascadedOutputs()) output(fuel, output);
        for (var entry : MixerRecipes.getAll()) {
            var recipe = recipe(recipes, "mixer", "MixerRecipes actual counted-solid/source fluid bill; unused tanks are not fictional NONE ingredients");
            if(entry.amountA()>0)input(recipe, entry.inputA(), entry.amountA());
            if(entry.amountB()>0)input(recipe, entry.inputB(), entry.amountB());
            if(entry.solidInput()!=null)input(recipe,entry.solidInput(),entry.solidCount());
            output(recipe, "fluid", BuiltInRegistries.FLUID.getKey(entry.output()).toString(), entry.outputAmount());
            recipe.addProperty("power", entry.energyPerTick());
            recipe.addProperty("duration_ticks",entry.duration());
        }
        for(var entry:com.hbm_m.recipe.PyroOvenRecipes.all()){
            var pyro=recipe(recipes,"pyrooven",entry.id()+": actual105-cell electric source oven; all declared gas coproducts retained atomically");
            if(entry.input()!=null)input(pyro,entry.input(),entry.inputCount());
            if(entry.fluidInput()!=null)input(pyro,entry.fluidInput().fluid(),entry.fluidInput().amount());
            output(pyro,entry.output());for(var gas:entry.fluidOutputs())output(pyro,gas.fluid(),gas.amount());
            pyro.addProperty("duration_ticks",entry.duration());
            pyro.addProperty("power",com.hbm_m.recipe.PyroOvenRecipes.BASE_POWER);
            if(entry.sourceEnergyPerBucket()>0)pyro.addProperty("source_heat_tu_per_bucket",entry.sourceEnergyPerBucket());
        }
        for(var entry:com.hbm_m.recipe.SolidificationRecipes.all()){
            var freezing=recipe(recipes,"solidification",entry.id()+": actual36-cell source Solidifier, baseline100paid ticks, finite source fluid and atomic plain output; not a chemical shortcut or guessed waste isotope");
            input(freezing,entry.input(),entry.inputAmount());output(freezing,entry.output());
            freezing.addProperty("power",com.hbm_m.recipe.SolidificationRecipes.BASE_POWER);
            freezing.addProperty("duration_ticks",com.hbm_m.recipe.SolidificationRecipes.BASE_DURATION);
            if(entry.dynamic())freezing.addProperty("source_heat_tu_per_bucket",entry.sourceEnergyPerBucket());
        }
        for(var entry:com.hbm_m.recipe.CrackingRecipes.all()){
            var cracking=recipe(recipes,"cracking",entry.id()+": source368-cell passive catalytic cracker; two atomic transactions per distinct5-world-tick epoch, no FE");
            input(cracking,entry.input(),com.hbm_m.recipe.CrackingRecipes.INPUT_AMOUNT);
            input(cracking,com.hbm_m.inventory.fluid.ModFluids.STEAM.getSource(),com.hbm_m.recipe.CrackingRecipes.STEAM_AMOUNT);
            output(cracking,entry.left(),entry.leftAmount());
            if(entry.rightAmount()>0)output(cracking,entry.right(),entry.rightAmount());
            output(cracking,com.hbm_m.inventory.fluid.ModFluids.SPENTSTEAM.getSource(),com.hbm_m.recipe.CrackingRecipes.SPENT_AMOUNT);
            cracking.addProperty("duration_ticks",com.hbm_m.recipe.CrackingRecipes.DURATION);
            cracking.addProperty("max_batches_per_epoch",com.hbm_m.recipe.CrackingRecipes.MAX_BATCHES);
            cracking.addProperty("power",0);
        }
        for(var entry:com.hbm_m.recipe.ReformingRecipes.all()){
            var reforming=recipe(recipes,"reforming",entry.id()+": source85-cell Catalytic Reformer; installed reusable converter, one atomic three-output transaction per distinct world epoch");
            input(reforming,entry.input(),com.hbm_m.recipe.ReformingRecipes.INPUT_AMOUNT);
            output(reforming,entry.first(),entry.firstAmount());output(reforming,entry.second(),entry.secondAmount());output(reforming,entry.third(),entry.thirdAmount());
            reforming.addProperty("duration_ticks",com.hbm_m.recipe.ReformingRecipes.DURATION);
            reforming.addProperty("power",com.hbm_m.recipe.ReformingRecipes.POWER_PER_BATCH);
        }
        for(var entry:com.hbm_m.recipe.CokerRecipes.all()){
            var coking=recipe(recipes,"coking",entry.id()+": source307-cell thermal Coker; exact fluid, solid and byproduct bill; four physical inventory/fluid proxies expose eight outward faces, no FE");
            input(coking,entry.input(),entry.inputAmount());output(coking,entry.output());
            if(entry.byproduct()!=null)output(coking,entry.byproduct(),entry.byproductAmount());
            coking.addProperty("power",0);
            coking.addProperty("thermal_work",com.hbm_m.recipe.CokerProcess.PROCESS_TIME);
            coking.addProperty("source_flammable_tu_per_bucket",entry.sourceFlammable());
            coking.addProperty("source_combustible_tu_per_bucket",entry.sourceCombustible());
        }
        for(var entry:com.hbm_m.recipe.VacuumDistillRecipes.all()){
            var vacuum=recipe(recipes,"vacuum_distillation",entry.id()+": original81-cell vacuum facility; actual pressure-two feed and four simultaneous products, one paid reaction per distinct world tick");
            input(vacuum,entry.input(),com.hbm_m.recipe.VacuumDistillRecipes.INPUT_AMOUNT);
            vacuum.getAsJsonArray("inputs").get(0).getAsJsonObject().addProperty("pressure",entry.inputPressure());
            for(var product:entry.outputs())output(vacuum,product.fluid(),product.amount());
            vacuum.addProperty("duration_ticks",com.hbm_m.recipe.VacuumDistillRecipes.DURATION);
            vacuum.addProperty("power",com.hbm_m.recipe.VacuumDistillRecipes.POWER_PER_BATCH);
        }
        for(var entry:com.hbm_m.recipe.HydrotreatingRecipes.all()){
            var hydro=recipe(recipes,"hydrotreating",entry.id()+": original63-cell hydrotreater; real P1 hydrogen and retained converter, atomic products, one reaction every two distinct world ticks");
            input(hydro,entry.input(),com.hbm_m.recipe.HydrotreatingRecipes.INPUT_AMOUNT);
            input(hydro,com.hbm_m.inventory.fluid.ModFluids.HYDROGEN.getSource(),entry.hydrogenAmount());
            hydro.getAsJsonArray("inputs").get(1).getAsJsonObject().addProperty("pressure",entry.hydrogenPressure());
            output(hydro,entry.first(),entry.firstAmount());output(hydro,entry.second(),entry.secondAmount());
            hydro.addProperty("duration_ticks",com.hbm_m.recipe.HydrotreatingRecipes.DURATION);
            hydro.addProperty("power",com.hbm_m.recipe.HydrotreatingRecipes.POWER_PER_BATCH/com.hbm_m.recipe.HydrotreatingRecipes.DURATION);
            hydro.addProperty("energy_per_batch",com.hbm_m.recipe.HydrotreatingRecipes.POWER_PER_BATCH);
        }
        for(var reason:com.hbm_m.recipe.CokerRecipes.unsupportedSourceRows()){
            var disabled=recipe(recipes,"coking","Original Coker row unavailable: "+reason);
            disabled.addProperty("enabled",false);disabled.addProperty("disabled_reason",reason);
        }
        for(var reason:com.hbm_m.recipe.SolidificationRecipes.unsupportedSourceRows()){
            var unsupported=recipe(recipes,"solidification","Original unbound/dynamic source Solidifier row: "+reason);
            unsupported.addProperty("enabled",false);unsupported.addProperty("disabled_reason",reason);
        }
        exportDntSingularitySources(recipes);
        exportEyeOfHarmony(helper, recipes);
        exportAlbionRingSources(recipes);
        exportDrxAshSource(recipes);
        exportExposureChamber(recipes);
        exportIcfSources(recipes);
        exportIcfWorldConversions(recipes);
        exportSmokeCapture(helper,recipes);
        SolidFuelHeaterAuditExportGameTests.append(recipes);
        for (var entry : ArcWelderRecipes.recipes) {
            var recipe = recipe(recipes, "arc_welder", "ArcWelderRecipes");
            for (var required : entry.ingredients) input(recipe, required.ingredient(), required.count());
            if (entry.fluid != null) input(recipe, entry.fluid.type().getFluid(), entry.fluid.amount());
            output(recipe, entry.output);
            recipe.addProperty("power", entry.consumption);
        }
        for (var entry : SolderingRecipes.recipes) {
            var recipe = recipe(recipes, "soldering", "SolderingRecipes");
            for (var group : java.util.List.of(entry.toppings, entry.pcb, entry.solder))
                for (var required : group) input(recipe, required.ingredient(), required.count());
            if (entry.fluid != null) input(recipe, entry.fluid.type().getFluid(), entry.fluid.amount());
            output(recipe, entry.output);
            recipe.addProperty("power", entry.consumption);
            recipe.addProperty("duration_ticks", entry.duration);
            recipe.addProperty("energy_capacity_required", Math.max(com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity.MAX_ENERGY, entry.consumption * 20));
        }
        for (var entry : CrucibleSmeltingRecipes.getRecipes()) {
            var recipe = recipe(recipes, "crucible_smelting", "CrucibleSmeltingRecipes");
            input(recipe, entry.input(), entry.exactInputCount());
            output(recipe, "material", "hbm_m:" + entry.output().name, entry.exactOutputMb());
        }
        for (var fluid : BuiltInRegistries.FLUID) {
            for (int pressure = 0; pressure <= 4; pressure++) {
                var entry = com.hbm_m.recipe.CompressorRecipes.resolve(fluid, pressure);
                if (entry == null) continue;
                var compression = recipe(recipes, "compressor", "CompressorRecipes:" + entry.id() + "; real native pressure channels, no Forge pressure laundering");
                input(compression, entry.input(), entry.inputAmount());
                compression.getAsJsonArray("inputs").get(0).getAsJsonObject().addProperty("pressure", entry.inputPressure());
                output(compression, entry.output(), entry.outputAmount());
                compression.getAsJsonArray("outputs").get(0).getAsJsonObject().addProperty("pressure", entry.outputPressure());
                compression.addProperty("power", com.hbm_m.recipe.CompressorRecipes.POWER_PER_TICK);
                compression.addProperty("duration_ticks", entry.duration());
            }
        }
        for (var entry : com.hbm_m.recipe.RotaryFurnaceRecipes.all()) {
            if (!entry.isAvailable()) continue; // Optional source tags, never empty-tag barriers.
            var recipe = recipe(recipes, "rotary_furnace", "RotaryFurnaceRecipes:" + entry.id());
            for (var required : entry.ingredients()) input(recipe, required.ingredient(), required.count());
            if (entry.fluid() != null) input(recipe, entry.fluid(), entry.fluidAmount());
            // Reusable construction, actual solid fuel and per-tick low-pressure
            // steam are required; no fake electrical or finished-ingot bridge.
            input(recipe, Ingredient.of(net.minecraft.world.item.Items.COAL), 1);
            input(recipe, ModFluids.STEAM.getSource(), (long) entry.steamPerTick() * entry.duration());
            output(recipe, "material", "hbm_m:" + entry.output().name, entry.amountMb());
        }
        for (var kind : com.hbm_m.item.industrial.WatzFuelDefinition.values()) {
            var recipe = recipe(recipes, "watz_depletion", "WatzStackSimulation actual fuel-yield exhaustion; full physical reactor, pump, coolant and waste recovery required");
            input(recipe, Ingredient.of(com.hbm_m.item.industrial.WatzPellets.stack(kind,
                    com.hbm_m.item.industrial.WatzPelletItem.State.FRESH, 1)), 1);
            if (kind.passive() == 0 && kind != com.hbm_m.item.industrial.WatzFuelDefinition.DU) {
                var sources = java.util.Arrays.stream(com.hbm_m.item.industrial.WatzFuelDefinition.values())
                        .filter(source -> source.passive() > 0)
                        .map(source -> com.hbm_m.item.industrial.WatzPellets.stack(source,
                                com.hbm_m.item.industrial.WatzPelletItem.State.FRESH, 1)).toArray(ItemStack[]::new);
                input(recipe, Ingredient.of(sources), 1); // No invented neutron source for a lone absorber.
            }
            output(recipe, com.hbm_m.item.industrial.WatzPellets.stack(kind,
                    com.hbm_m.item.industrial.WatzPelletItem.State.DEPLETED, 1));
        }
        // Physical source fusion paths, not free plasma fluid/FE aliases.
        // Quantities describe a full-speed100-tick cycle; geometry, cryogenic
        // startup and simultaneous supply still require runtime verification.
        var fusionPhases=com.hbm_m.recipe.FusionRecipes.all();
        var ignitionThresholds=fusionPhases.stream().map(com.hbm_m.recipe.FusionRecipes.Entry::ignitionEnergy).distinct().sorted().toList();
        for(long ignition:ignitionThresholds)if(ignition<=1_000_000){
            var pulse=recipe(recipes,"fusion_ignition","Actual powered Klystron + AIR; ignition is transient, adjacent and100ticks simultaneous, never bankable");
            input(pulse,ModFluids.AIR.getSource(),(long)com.hbm_m.blockentity.machines.fusion.MachineFusionKlystronBlockEntity.AIR_CONSUMPTION*100);
            output(pulse,"state","hbm_m:fusion_ignition_"+ignition,1);pulse.addProperty("power",ignition);pulse.addProperty("duration_ticks",100);
        }
        for(var phase:fusionPhases){
            var fusion=recipe(recipes,"fusion","Actual925-cell cryogenic torus; full-speed per-tick fuels+solenoids,100tick coproduct, defaultnoCollectorbonus");
            for(var fuelInput:phase.inputs())input(fusion,fuelInput.fluid(),(long)fuelInput.amount()*phase.duration());
            input(fusion,ModFluids.PERFLUOROMETHYL_COLD.getSource(),5L*phase.duration());
            input(fusion,"state",java.util.List.of("hbm_m:fusion_ignition_"+phase.ignitionEnergy()),1);
            for(var product:phase.itemOutputs())output(fusion,product);
            for(var product:phase.fluidOutputs())output(fusion,product.getFluid(),product.getAmount());
            output(fusion,ModFluids.PERFLUOROMETHYL.getSource(),5L*phase.duration());
            output(fusion,"state","hbm_m:fusion_plasma_"+phase.thermalOutput(),1);
            if(phase.neutronFlux()>0)output(fusion,"state","hbm_m:fusion_neutrons_"+Double.toString(phase.neutronFlux()),1);
            fusion.addProperty("power",phase.magnetPower());fusion.addProperty("duration_ticks",phase.duration());
            fusion.addProperty("ignition_per_tick",phase.ignitionEnergy());fusion.addProperty("thermal_per_tick",phase.thermalOutput());
            for(long ignition:ignitionThresholds)if(ignition<=phase.thermalOutput()){
                var coupling=recipe(recipes,"fusion_coupling","Physical coupler forwards actual plasma into NEXTtick ignition; not persisted usableenergy or a fluidsource");
                input(coupling,"state",java.util.List.of("hbm_m:fusion_plasma_"+phase.thermalOutput()),1);
                output(coupling,"state","hbm_m:fusion_ignition_"+ignition,1);
            }
            var boiler=recipe(recipes,"fusion_boiling","Actual32k water/superhotsteam sourceboiler receivingadjacentplasma; unusedpulseislost");
            input(boiler,"state",java.util.List.of("hbm_m:fusion_plasma_"+phase.thermalOutput()),1);
            input(boiler,net.minecraft.world.level.material.Fluids.WATER,1);output(boiler,ModFluids.SUPERHOTSTEAM.getSource(),1);
            boiler.addProperty("heat_required",com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity.HEAT_PER_MB);
            var mhdt=recipe(recipes,"fusion_mhdt","Actual275-cell MHDT; one accepted adjacent plasma epoch,50mB cold PFC, persistent bounded HE output/backpressure");
            input(mhdt,"state",java.util.List.of("hbm_m:fusion_plasma_"+phase.thermalOutput()),1);
            input(mhdt,ModFluids.PERFLUOROMETHYL_COLD.getSource(),50);
            output(mhdt,ModFluids.PERFLUOROMETHYL.getSource(),50);
            output(mhdt,"state","hbm_m:fusion_mhdt_generation",1);
            mhdt.addProperty("generated_he",com.hbm_m.blockentity.machines.fusion.FusionMhdtPower.energyForPulse(phase.thermalOutput(),com.hbm_m.config.ModClothConfig.get().fusionMhdtMinimumPlasma));
            mhdt.addProperty("plasma_per_epoch",phase.thermalOutput());
        }
        // Recipes need a genuinely obtainable operating fusion phase. Plasma
        // is not a fluid/FE alias, nor a seeded bypass for CFT/stellar fuel.
        // The dependency graph does not simulate simultaneous per-tick supply;
        // every row retains its actual duration, ignition and positional bill.
        for(var entry:com.hbm_m.recipe.PlasmaForgeRecipes.all()){
            var forging=recipe(recipes,"plasma_forge",entry.getId()+": actual333-cell forge,12 positional inputs; unboosted baseline; continuous adjacent plasma and separately paid HE required");
            forging.addProperty("id",entry.getId().toString());
            int slot=3;
            for(var required:entry.getItemInputs()){
                var choices=com.hbm_m.recipe.PlasmaForgeRecipes.boundInputs(required.ingredient()).stream()
                        .map(stack->BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList();
                input(forging,"item",choices,required.count());
                var requirement=forging.getAsJsonArray("inputs").get(forging.getAsJsonArray("inputs").size()-1).getAsJsonObject();
                requirement.addProperty("slot",slot++);requirement.addProperty("label",required.ingredient().toJson().toString());
            }
            var fluid=entry.getFluidInput();
            if(fluid!=null){
                input(forging,fluid.fluid(),fluid.amount());
                forging.getAsJsonArray("inputs").get(forging.getAsJsonArray("inputs").size()-1).getAsJsonObject().addProperty("pressure",fluid.pressure());
            }
            var compatiblePlasma=fusionPhases.stream().filter(phase->phase.thermalOutput()>=entry.getIgnitionPlasma())
                    .map(phase->"hbm_m:fusion_plasma_"+phase.thermalOutput()).distinct().sorted().toList();
            input(forging,"state",compatiblePlasma,1);
            forging.getAsJsonArray("inputs").get(forging.getAsJsonArray("inputs").size()-1).getAsJsonObject()
                    .addProperty("label","continuous compatible fusion plasma, not stored TU or electrical energy");
            if(entry.getBlueprintPool()!=null){
                var pool=entry.getBlueprintPool();
                forging.addProperty("blueprint_pool",pool.toString());
                input(forging,"facility",java.util.List.of(ModItems.BLUEPRINT_FOLDER.getId().toString()),1);
                // A craftable blank folder is not a discovery. The original
                // Gerald unlock has no ported survival producer; do not seed it.
                String discovery=pool.getNamespace()+":blueprint_pool/"+pool.getPath();
                input(forging,"state",java.util.List.of(discovery),1);
                forging.getAsJsonArray("inputs").get(forging.getAsJsonArray("inputs").size()-1).getAsJsonObject()
                        .addProperty("label","earned discovery pool "+pool+"; acquisition unported, admin-only until implemented");
            }
            output(forging,entry.getOutput());
            forging.addProperty("power",entry.getPowerConsumption());forging.addProperty("duration_ticks",entry.getDuration());
            forging.addProperty("ignition_per_tick",entry.getIgnitionPlasma());
            forging.addProperty("energy_capacity_required",Math.max(100000L,entry.getPowerConsumption()*100));
            forging.addProperty("input_tank_capacity_required",Math.max(16000,fluid==null?0:fluid.amount()*2));
            forging.addProperty("optional_isotope_speed_multiplier",4);
            forging.addProperty("booster_charges_per_processing_epoch",1);
        }
        // The adapter understands disabled rows. Preserve every unported
        // original row and its reason without inventing inert output edges.
        for(var entry:com.hbm_m.recipe.PlasmaForgeRecipes.unsupportedSourceRows()){
            var unsupported=recipe(recipes,"plasma_forge","Original unported PlasmaForge row: "+entry.id());
            unsupported.addProperty("id",entry.id().toString());unsupported.addProperty("enabled",false);
            unsupported.addProperty("disabled_reason",entry.reason());
        }
        var neutronStates=fusionPhases.stream().filter(p->p.neutronFlux()>0).map(p->"hbm_m:fusion_neutrons_"+Double.toString(p.neutronFlux())).distinct().toList();
        for(var row:com.hbm_m.recipe.FusionBreederRecipes.solids()){
            var breeding=recipe(recipes,"fusion_breeding",row.id()+": strict>10000 neutron work; solid priority; one operation per received epoch");
            input(breeding,row.input(),1);input(breeding,"state",neutronStates,1);
            if(!row.itemOutput().isEmpty())output(breeding,row.itemOutput());
            if(row.fluidAmount()>0)output(breeding,row.fluidOutput(),row.fluidAmount());
            breeding.addProperty("neutron_work_threshold",10000);breeding.addProperty("strict_threshold",true);
        }
        for(var row:com.hbm_m.recipe.FusionBreederRecipes.liquids()){
            var breeding=recipe(recipes,"fusion_breeding",row.id()+": strict>10000 neutron work; solid priority; one operation per received epoch");
            input(breeding,row.input(),row.inputAmount());input(breeding,"state",neutronStates,1);
            output(breeding,row.output(),row.outputAmount());
            breeding.addProperty("neutron_work_threshold",10000);breeding.addProperty("strict_threshold",true);
        }
        for(boolean acetylene:new boolean[]{false,true}){
            var welding=recipe(recipes,"fusion_welding","Two actual world coil welds: first3modern2-ingot castplates, secondpaid3-ingotcredit; toolfuelpaideach, serverplacementpermissionrequired");
            input(welding,Ingredient.of(com.hbm_m.block.ModBlocks.FUSION_COMPONENT.get()),2);
            input(welding,Ingredient.of(ModItems.PLATE_CAST_STEEL.get()),3);
            input(welding,"facility",java.util.List.of((acetylene?ModItems.ACETYLENE_TORCH:ModItems.BLOWTORCH).getId().toString()),1);
            if(acetylene){input(welding,ModFluids.UNSATURATEDS.getSource(),40);input(welding,ModFluids.OXYGEN.getSource(),20);}
            else input(welding,ModFluids.GAS.getSource(),500);
            output(welding,new ItemStack(com.hbm_m.block.ModBlocks.FUSION_COMPONENT_BSCCO_WELDED.get(),2));
        }
        for (var entry : MoltenAlloyRecipes.getRecipes()) {
            var recipe = recipe(recipes, "crucible_alloying", "MoltenAlloyRecipes:" + entry.name);
            for (var required : entry.displayInputs()) input(recipe, "material", java.util.List.of("hbm_m:" + required.type.name), required.amount);
            for (var result : entry.displayOutputs()) output(recipe, "material", "hbm_m:" + result.type.name, result.amount);
            recipe.addProperty("exact_reactions_in_display_batch",entry.displayBatch());
        }
        for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof ItemCastMold mold)) continue;
            for (var material : MaterialType.values()) {
                int cost = MoldCastingRecipes.getCost(mold.getMoldType());
                var result = MoldCastingRecipes.getOutput(mold.getMoldType(), material);
                if (cost <= 0 || result.isEmpty()) continue;
                var recipe = recipe(recipes, "mold_casting", "MoldCastingRecipes");
                input(recipe, Ingredient.of(item), 1); // reusable, but must first exist
                input(recipe, "material", java.util.List.of("hbm_m:" + material.name), cost);
                output(recipe, result);
            }
        }
        for (var item : BuiltInRegistries.ITEM) {
            if (!(item instanceof com.hbm_m.item.special.HotForgingIngot hot)) continue;
            var cooling = recipe(recipes, "inventory_cooling", "HotForgingIngot: carried ingot cools without changing fold grade");
            input(cooling, Ingredient.of(hot), 1);
            output(cooling, new ItemStack(hot.getCooledItem()));
        }
        var yharonite = recipe(recipes, "tungsten_beam_transmutation",
                "TungstenCrateBlockEntity: paid, aligned gamma FEL; one exact billet per output");
        input(yharonite, "facility", java.util.List.of(ModItems.CRATE_TUNGSTEN.getId().toString()), 1);
        input(yharonite, "facility", java.util.List.of(com.hbm_m.block.ModBlocks.FEL.getId().toString()), 1);
        input(yharonite, "facility", java.util.List.of(ModItems.LASER_CRYSTAL_DNT.getId().toString()), 1);
        input(yharonite, Ingredient.of(ModItems.BILLET_POLONIUM.get()), 1);
        output(yharonite, new ItemStack(ModItems.BILLET_YHARONITE.get()));
        yharonite.addProperty("min_paid_aligned_energy", com.hbm_m.blockentity.crates.TungstenCrateBlockEntity.YHARONITE_EXPOSURE);
        if (ModItems.DEMON_CORE_OPEN.get() instanceof com.hbm_m.item.special.SuspendedDemonCoreItem) {
            var settling = recipe(recipes, "demon_core_landing", "Loaded dropped item must land; recovery is not a crafting or EMC recipe");
            input(settling, Ingredient.of(ModItems.DEMON_CORE_OPEN.get()), 1);
            output(settling, new ItemStack(ModItems.DEMON_CORE_CLOSED.get()));
            output(settling, new ItemStack(ModItems.SCREWDRIVER.get()));
        }
        if (tombAvailable) {
            var harvest = recipe(recipes, "ancient_tomb_harvest", "Diamond-tier survival mining of the buried Ancient Tomb vault; not a crafting or EMC recipe");
            input(harvest, "state", java.util.List.of("hbm_m:natural_ancient_tomb"), 1);
            input(harvest, "facility", java.util.List.of("minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe"), 1);
            output(harvest, new ItemStack(ancientScrap));
        }
        var settings = com.hbm_m.config.ModClothConfig.get();
        if (settings.enableMaskManEncounters && settings.enableRadiation) {
            var encounter = recipe(recipes, "mask_man_defeat",
                    "Overworld survival above Peaceful: craft/place the Ore Acidizer, meet the dose/timer and configured underground gate, then defeat the actual boss; not a crafting or EMC recipe");
            facility(encounter, ModItems.CRYSTALLIZER.get(), 1);
            encounter.addProperty("minimum_dose", settings.maskManMinimumDose);
            encounter.addProperty("exposure_seconds", settings.maskManDelaySeconds);
            output(encounter, new ItemStack(ModItems.COIN_MASKMAN.get()));
        }
        var worm = recipe(recipes, "balls_o_tron_defeat",
                "Spend the paid summon item outside Peaceful, then defeat the multipart boss; not a crafting or EMC recipe");
        input(worm, Ingredient.of(ModItems.SPAWN_WORM.get()), 1);
        output(worm, new ItemStack(ModItems.COIN_WORM.get()));
        root.add("recipes", recipes);
        root.addProperty("limitations", "Non-recipe world mechanics, NBT variants, machine construction, fuel/power supply and runtime operation need independent verification.");
        Path output = Path.of(destination);
        Files.createDirectories(output.getParent());
        Files.writeString(output, new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n");
        MainRegistry.LOGGER.info("HBM_RECIPE_AUDIT_EXPORT path={} javaRecipes={} loadedRecipes={}", output, recipes.size(), loaded.size());
        helper.succeed();
    }

    private static JsonObject recipe(JsonArray recipes, String type, String source) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("id", "hbm_m:runtime/" + type + "/" + recipes.size());
        recipe.addProperty("type", "hbm_m:" + type);
        recipe.addProperty("source", source);
        recipe.add("inputs", new JsonArray());
        recipe.add("outputs", new JsonArray());
        recipes.add(recipe);
        return recipe;
    }

    private static void exportDntSingularitySources(JsonArray recipes) {
        // Only the physically tested 400-momentum line. A generic catalog
        // list would wrongly prove unrelated high-speed routes are achievable.
        var collision = recipe(recipes, "particle_accelerator", "Actual gold-coil 400-momentum Albion straight line");
        facility(collision, com.hbm_m.block.ModBlocks.SOURCE.get().asItem(), 1);
        facility(collision, com.hbm_m.block.ModBlocks.BEAMLINE.get().asItem(), 1);
        facility(collision, com.hbm_m.block.ModBlocks.RFC.get().asItem(), 4);
        facility(collision, com.hbm_m.block.ModBlocks.QUADRUPOLE.get().asItem(), 4);
        facility(collision, com.hbm_m.block.ModBlocks.DETECTOR.get().asItem(), 1);
        facility(collision, ModItems.PA_COIL_GOLD.get(), 4);
        input(collision, com.hbm_m.inventory.fluid.ModFluids.PERFLUOROMETHYL_COLD.getSource(), 10L * 4000);
        input(collision, Ingredient.of(ModItems.PARTICLE_AMAT.get()), 2);
        input(collision, Ingredient.of(ModItems.PARTICLE_EMPTY.get()), 1);
        output(collision, new ItemStack(ModItems.PARTICLE_ASCHRAB.get()));
        output(collision, new ItemStack(ModItems.PARTICLE_EMPTY.get(), 2));
        collision.addProperty("energy_per_batch", 1_600_000);

        var transfer = recipe(recipes, "fluid_container_transfer", "Actual pressure-zero HBM Fluid Tank: 1,000 mB from capsule to steel cell");
        facility(transfer, ModItems.FLUID_TANK.get(), 1);
        facility(transfer, ModItems.FLUID_IDENTIFIER.get(), 1);
        input(transfer, Ingredient.of(ModItems.PARTICLE_ASCHRAB.get()), 1);
        input(transfer, Ingredient.of(ModItems.CELL_EMPTY.get()), 1);
        output(transfer, new ItemStack(ModItems.CELL_ANTI_SCHRABIDIUM.get()));
        output(transfer, new ItemStack(ModItems.PARTICLE_EMPTY.get()));
    }

    private static void exportEyeOfHarmony(GameTestHelper helper, JsonArray recipes) {
        var level = helper.getLevel();
        var id = ResourceLocation.fromNamespaceAndPath("hbm_m", "dfc/ams_core_eyeofharmony");
        if (!(level.getRecipeManager().byKey(id).orElse(null) instanceof net.minecraft.world.item.crafting.CraftingRecipe eye)) return;
        var result = eye.getResultItem(level.registryAccess());
        if (!result.is(ModItems.AMS_CORE_EYEOFHARMONY.get())) return;
        var ingredients = eye.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
        var filledBarrels = ingredients.stream().filter(ingredient -> {
            var options = ingredient.getItems();
            if (options.length != 1 || !options[0].is(ModItems.FLUID_BARREL.get())) return false;
            var fluid = com.hbm_m.item.liquids.FluidBarrelItem.getFluid(options[0]);
            return fluid.getFluid() == net.minecraft.world.level.material.Fluids.LAVA
                    && fluid.getAmount() == com.hbm_m.item.liquids.FluidBarrelItem.CAPACITY;
        }).toList();
        if (filledBarrels.size() != 4) return;
        var row = recipe(recipes, "crafting_fluid_barrels", "Loaded Eye of Harmony accepts four filled lava barrels and returns the containers");
        for (var ingredient : ingredients) {
            if (!filledBarrels.contains(ingredient)) input(row, ingredient, 1);
        }
        input(row, Ingredient.of(ModItems.FLUID_BARREL.get()), 4);
        input(row, net.minecraft.world.level.material.Fluids.LAVA,
                4L * com.hbm_m.item.liquids.FluidBarrelItem.CAPACITY);
        output(row, result);
        output(row, new ItemStack(ModItems.FLUID_BARREL.get(), 4));
    }

    private static void facility(JsonObject record, net.minecraft.world.item.Item item, int count) {
        input(record, "facility", java.util.List.of(BuiltInRegistries.ITEM.getKey(item).toString()), count);
    }

    private static void exportAlbionRingSources(JsonArray recipes) {
        // Only export products actually collected on the tested powered ring.
        for (var collision : com.hbm_m.recipe.ParticleAcceleratorProcess.collisions()) {
            var id = collision.id().getPath();
            if (!java.util.Set.of("antimatter", "muon", "dark_matter", "strange", "sparkticle", "higgs", "tachyon", "digamma").contains(id)) continue;
            boolean digamma = id.equals("digamma");
            var row = recipe(recipes, "albion_ring_collision", collision.id() + (digamma
                    ? ": tested 63-block-per-side Chlorophyte loop with selective extraction"
                    : ": tested 39-block-per-side BSCCO loop with selective extraction"));
            facility(row, com.hbm_m.block.ModBlocks.SOURCE.get().asItem(), 1);
            facility(row, com.hbm_m.block.ModBlocks.DETECTOR.get().asItem(), 1);
            facility(row, com.hbm_m.block.ModBlocks.RFC.get().asItem(), digamma ? 20 : 12);
            facility(row, com.hbm_m.block.ModBlocks.QUADRUPOLE.get().asItem(), digamma ? 20 : 12);
            facility(row, com.hbm_m.block.ModBlocks.DIPOLE.get().asItem(), 4);
            facility(row, digamma ? ModItems.PA_COIL_CHLOROPHYTE.get() : ModItems.PA_COIL_BSCCO.get(), digamma ? 24 : 16);
            input(row, ModFluids.PERFLUOROMETHYL_COLD.getSource(), digamma ? 184_000 : 120_000);
            int momentumPerLap = digamma ? 2000 : 1200;
            int laps = (collision.requiredMomentum() + momentumPerLap - 1) / momentumPerLap;
            row.addProperty("observed_momentum", laps * momentumPerLap);
            if (digamma) row.addProperty("observed_fe", 414_100_000);
            for (var key : java.util.List.of(collision.first(), collision.second())) {
                var charged = new ItemStack(BuiltInRegistries.ITEM.get(key));
                input(row, Ingredient.of(charged), 1);
                var empty = charged.getCraftingRemainingItem();
                if (!empty.isEmpty()) output(row, empty);
            }
            for (var product : collision.result().orElseThrow()) {
                var shell = product.getCraftingRemainingItem();
                if (!shell.isEmpty()) input(row, Ingredient.of(shell), shell.getCount());
                output(row, product);
            }
        }
    }

    private static void exportDrxAshSource(JsonArray recipes) {
        // A conservative bill for the two actual blocks used in the paid test.
        var row = recipe(recipes, "fel_floor_scorch", "DRX impact at 20 paid laser ticks; Hot Hazards enabled");
        var blocks = com.hbm_m.block.ModBlocks.FEL.get();
        facility(row, blocks.asItem(), 1);
        facility(row, ModItems.LASER_CRYSTAL_DIGAMMA.get(), 1);
        input(row, Ingredient.of(net.minecraft.world.level.block.Blocks.STONE), 1);
        input(row, Ingredient.of(net.minecraft.world.level.block.Blocks.SANDSTONE), 1);
        output(row, new ItemStack(com.hbm_m.block.ModBlocks.ASH_DIGAMMA.get()));
        row.addProperty("observed_fe", 6_075_000);
    }

    private static void exportExposureChamber(JsonArray recipes) {
        int doses = com.hbm_m.recipe.ExposureChamberProcess.DOSES;
        for (var reaction : com.hbm_m.recipe.ExposureChamberProcess.REACTIONS) {
            var row = recipe(recipes, "exposure_chamber", reaction.id() + ": one capsule, eight individually paid exposure cycles");
            facility(row, com.hbm_m.block.ModBlocks.EXPOSURE_CHAMBER.get().asItem(), 1);
            var capsule = reaction.particle().capsule();
            input(row, Ingredient.of(capsule), 1);
            input(row, Ingredient.of(reaction.feedstock()), doses);
            output(row, reaction.output().copyWithCount(doses));
            output(row, capsule.getCraftingRemainingItem());
            row.addProperty("sequential_cycles", doses);
            row.addProperty("energy_per_cycle", 2_000_000);
        }
    }

    /** Explicit composition state prevents an opaque/plain creative pellet from becoming a free isotope source. */
    private static void exportIcfSources(JsonArray recipes){
        for(var entry:com.hbm_m.recipe.IcfPressRecipes.all()){
            int crafts=entry.muon()?com.hbm_m.recipe.IcfPressRecipes.MUON_CREDIT:1;
            String state="hbm_m:icf_fresh/"+entry.primary().id()+"_"+entry.secondary().id()+(entry.muon()?"_muon":"");
            var pressing=recipe(recipes,"icf_press",entry.id()+": actual distinct source fuels; catalyst row normalized over16 sequential one-pellet operations, never a fake free NBT item");
            input(pressing,Ingredient.of(ModItems.ICF_PELLET_EMPTY.get()),crafts);
            for(var fuel:java.util.List.of(entry.primary(),entry.secondary())){
                var fluid=com.hbm_m.recipe.IcfPressRecipes.fluidForFuel(fuel);
                if(fluid!=null)input(pressing,fluid,(long)crafts*com.hbm_m.recipe.IcfPressRecipes.FLUID_PER_COMPONENT);
                else input(pressing,"item",Arrays.stream(com.hbm_m.recipe.IcfPressRecipes.solidInputs(fuel).getItems())
                    .filter(stack->com.hbm_m.recipe.IcfPressRecipes.fuelForSolid(stack)==fuel)
                    .map(stack->BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList(),crafts);
            }
            if(entry.muon()){input(pressing,Ingredient.of(ModItems.PARTICLE_MUON.get()),1);output(pressing,new ItemStack(ModItems.PARTICLE_EMPTY.get()));}
            output(pressing,"state",state,crafts);pressing.addProperty("sequential_cycles",crafts);
        }
        // Two actual tested capacitor-only banks ignite H1/D without needing
        // a DNT turbocharger whose source may itself require advanced ICF.
        // This remains a concrete physical witness, not a free capacity item.
        int banks=2;
        var laserLayout=IcfLaserFixtures.simpleLayout(net.minecraft.core.BlockPos.ZERO,net.minecraft.core.Direction.NORTH,false);
        long capPower=Math.max(1,Math.min(1_000_000_000L,com.hbm_m.config.ModClothConfig.get().icfCapacitorPower));
        long turboPower=Math.max(1,Math.min(1_000_000_000L,com.hbm_m.config.ModClothConfig.get().icfTurboPower));
        long paid=Math.multiplyExact(banks,com.hbm_m.recipe.IcfLaserCapacity.calculate(4,0,capPower,turboPower));
        java.util.Map<String,Integer> facility=new java.util.TreeMap<>();
        facility.merge(BuiltInRegistries.ITEM.getKey(com.hbm_m.block.ModBlocks.ICF_CONTROLLER.get().asItem()).toString(),banks,Integer::sum);
        for(var kind:laserLayout.values())facility.merge(BuiltInRegistries.ITEM.getKey(com.hbm_m.block.machines.icf.IcfLaserComponentBlock.block(kind).asItem()).toString(),banks,Integer::sum);
        // The manifest owns the exact408-cell vessel bill (core+50scaffold+
        //117welded vessel+240bolted structure); do not charge those twice here.
        for(var entry:com.hbm_m.recipe.IcfPressRecipes.all()){
            var fuel=com.hbm_m.item.industrial.IcfPelletItem.read(entry.output()).orElseThrow();
            if(paid<com.hbm_m.item.industrial.IcfPelletItem.ignitionEnergy(fuel))continue;
            String state="hbm_m:icf_fresh/"+entry.primary().id()+"_"+entry.secondary().id()+(entry.muon()?"_muon":"");
            var reacting=recipe(recipes,"icf_reaction","Two actual tested no-turbo banks each1cell/1emitter/4capacitors plus408-cell vessel: first cold paid H1/D reaction witnesses stellar flux; full finite paid lifetime witnesses earned spent output. Not an EMC conversion or simultaneous full-lifetime stellar yield");
            input(reacting,"state",java.util.List.of(state),1);
            facility.forEach((item,count)->input(reacting,"facility",java.util.List.of(item),count));
            long maximum=com.hbm_m.item.industrial.IcfPelletItem.maxDepletion(fuel);
            long firstPaid=Math.min(paid,maximum);
            int stellar=com.hbm_m.blockentity.machines.icf.IcfThermalProcess.stellarForHeat((long)(firstPaid*com.hbm_m.item.industrial.IcfPelletItem.reactivity(fuel)));
            output(reacting,ModFluids.STELLAR_FLUX.getSource(),stellar);
            output(reacting,new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
            reacting.addProperty("power",paid);reacting.addProperty("duration_ticks",(maximum+paid-1)/paid);
            reacting.addProperty("ignition_per_tick",com.hbm_m.item.industrial.IcfPelletItem.ignitionEnergy(fuel));
            reacting.addProperty("paid_depletion_lifetime",maximum);
            reacting.addProperty("stellar_count_is_first_epoch_witness",true);
        }
    }

    /** Two world operations normalize the real three-ingot credit without creating a craftable NBT coupon. */
    static void exportIcfWorldConversions(JsonArray recipes){
        for(boolean acetylene:new boolean[]{false,true}){
            var welding=recipe(recipes,"icf_welding","Two actual server-authorized ICF vessel welds:6ingots paid as3modern bismoid-bronze casts, typed3ingot credit consumed by the second weld; fuel paid EACH time");
            input(welding,Ingredient.of(com.hbm_m.block.ModBlocks.ICF_COMPONENT_VESSEL.get()),2);
            input(welding,Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get()),3);
            input(welding,"facility",java.util.List.of((acetylene?ModItems.ACETYLENE_TORCH:ModItems.BLOWTORCH).getId().toString()),1);
            if(acetylene){input(welding,ModFluids.UNSATURATEDS.getSource(),40);input(welding,ModFluids.OXYGEN.getSource(),20);}
            else input(welding,ModFluids.GAS.getSource(),500);
            output(welding,new ItemStack(com.hbm_m.block.ModBlocks.ICF_COMPONENT_VESSEL_WELDED.get(),2));
            welding.addProperty("world_operations",2);welding.addProperty("credit_remaining_milli_ingots",0);
        }
        var bolting=recipe(recipes,"icf_bolting","Two actual server-authorized ICF structure conversions:6steel ingots paid as3modern castplates,4Durasteel bolts EACH time; no fuel or free material-credit item");
        input(bolting,Ingredient.of(com.hbm_m.block.ModBlocks.ICF_COMPONENT_STRUCTURE.get()),2);
        input(bolting,Ingredient.of(ModItems.PLATE_CAST_STEEL.get()),3);
        input(bolting,Ingredient.of(ModItems.BOLT_DURA.get()),8);
        input(bolting,"facility",java.util.List.of(ModItems.BOLTGUN.getId().toString()),1);
        output(bolting,new ItemStack(com.hbm_m.block.ModBlocks.ICF_COMPONENT_STRUCTURE_BOLTED.get(),2));
        bolting.addProperty("world_operations",2);bolting.addProperty("credit_remaining_milli_ingots",0);
    }

    /** Finite paid pyrolysis, then physical smoke capture; neither smoke nor active-machine state is a free seed. */
    private static void exportSmokeCapture(GameTestHelper helper,JsonArray recipes){
        for(var entry:helper.getLevel().getRecipeManager().getAllRecipesFor(com.hbm_m.recipe.CombinationOvenRecipe.Type.INSTANCE)){
            if(!entry.isPyrolysis())continue;
            int maximumWork=Math.max(1,com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity.MAX_HEAT/100);
            int minimumPaidEpochs=(entry.getHeatRequired()+maximumWork-1)/maximumWork;
            int guaranteedSmoke=minimumPaidEpochs/com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity.SMOKE_WORK_INTERVAL
                    *com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity.SMOKE_PER_INTERVAL;
            if(guaranteedSmoke<1)continue;
            var pyro=recipe(recipes,"combination_smoke",entry.getId()+": real paid heat-work completion plus conservative smoke witness from at least20distinct paid active world epochs; no idle/compatibility smoke and no global pollution");
            input(pyro,entry.getInput(),entry.getInputCount());if(entry.hasItemOutput())output(pyro,entry.getOutput());
            if(entry.hasFluidOutput())output(pyro,entry.getFluidOutput(),entry.getFluidOutputAmount());output(pyro,ModFluids.SMOKE.getSource(),guaranteedSmoke);
            input(pyro,"facility",java.util.List.of(com.hbm_m.block.ModBlocks.HEATEX.getId().toString(),com.hbm_m.block.ModBlocks.ELECTRIC_HEATER.getId().toString(),
                    com.hbm_m.block.ModBlocks.FIREBOX.getId().toString(),com.hbm_m.block.ModBlocks.HEATING_OVEN.getId().toString()),1);
            pyro.addProperty("heat_required",entry.getHeatRequired());pyro.addProperty("minimum_paid_world_epochs",minimumPaidEpochs);
            pyro.addProperty("smoke_count_is_conservative_minimum",true);
        }
        int flyThreshold=com.hbm_m.blockentity.machines.MachineAshpitBlockEntity.FLY_THRESHOLD;
        int sootThreshold=com.hbm_m.blockentity.machines.MachineAshpitBlockEntity.SOOT_THRESHOLD;
        int gcd=flyThreshold,other=sootThreshold;while(other!=0){int next=gcd%other;gcd=other;other=next;}
        int batch=Math.multiplyExact(flyThreshold/gcd,sootThreshold);
        var capture=recipe(recipes,"smoke_capture","Original industrial chimney over actual ashpit: accepted P0 smoke conserves actual independent fly/soot counters; exact joint batch retains BOTH coproducts");
        input(capture,"fluid",java.util.List.of(BuiltInRegistries.FLUID.getKey(ModFluids.SMOKE.getSource()).toString(),
                BuiltInRegistries.FLUID.getKey(ModFluids.SMOKE_LEADED.getSource()).toString(),BuiltInRegistries.FLUID.getKey(ModFluids.SMOKE_POISON.getSource()).toString()),batch);
        input(capture,"facility",java.util.List.of(com.hbm_m.block.ModBlocks.CHIMNEY_INDUSTRIAL.getId().toString()),1);
        input(capture,"facility",java.util.List.of(com.hbm_m.block.ModBlocks.ASHPIT.getId().toString()),1);
        output(capture,new ItemStack(ModItems.FLY_ASH_POWDER.get(),batch/flyThreshold));output(capture,new ItemStack(ModItems.SOOT_POWDER.get(),batch/sootThreshold));
        capture.addProperty("pressure",0);capture.addProperty("sequential_native_transfers",true);
    }

    private static boolean sameOutputs(ItemStack[] expected, ItemStack[] actual) {
        if (actual == null || expected.length != actual.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if (!ItemStack.matches(expected[i], actual[i])) return false;
        }
        return true;
    }

    private static void input(JsonObject recipe, Ingredient ingredient, int count) {
        input(recipe, "item", Arrays.stream(ingredient.getItems()).map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).toList(), count);
        var latest = recipe.getAsJsonArray("inputs").get(recipe.getAsJsonArray("inputs").size() - 1).getAsJsonObject();
        latest.addProperty("label", ingredient.toJson().toString());
    }

    private static void input(JsonObject recipe, Fluid fluid, long count) {
        input(recipe, "fluid", java.util.List.of(BuiltInRegistries.FLUID.getKey(fluid).toString()), count);
    }

    private static void input(JsonObject recipe, String kind, java.util.List<String> alternatives, long count) {
        JsonObject required = new JsonObject();
        required.addProperty("kind", kind);
        required.addProperty("count", count);
        JsonArray values = new JsonArray();
        alternatives.stream().sorted().distinct().forEach(values::add);
        required.add("alternatives", values);
        recipe.getAsJsonArray("inputs").add(required);
    }

    private static void output(JsonObject recipe, ItemStack stack) {
        if (!stack.isEmpty()) output(recipe, "item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
    }

    private static void output(JsonObject recipe, String kind, String id, long count) {
        JsonObject result = new JsonObject();
        result.addProperty("kind", kind);
        result.addProperty("id", id);
        result.addProperty("count", count);
        recipe.getAsJsonArray("outputs").add(result);
    }

    private static void output(JsonObject recipe, Fluid fluid, long count) {
        if (count > 0) output(recipe, "fluid", BuiltInRegistries.FLUID.getKey(fluid).toString(), count);
    }
}
