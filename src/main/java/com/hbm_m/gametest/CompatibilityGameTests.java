//? if forge {
package com.hbm_m.gametest;

import com.mojang.authlib.GameProfile;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.bomb.NukeN2Block;
import com.hbm_m.block.machines.SirenBlock;
import com.hbm_m.block.generic.BlockAbsorber;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.blockentity.bomb.NukeFatManBlockEntity;
import com.hbm_m.blockentity.bomb.NukePrototypeBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MissileAssemblyBlockEntity;
import com.hbm_m.blockentity.machines.MachineSatLinkerBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.blockentity.machines.SatDockBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzCapsuleBlockEntity;
import com.hbm_m.bomb.BombDefinition;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.effect.EntityCloudFleija;
import com.hbm_m.entity.missile.CustomMissileEntity;
import com.hbm_m.entity.missile.MissileABMEntity;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.entity.missile.MissileStealthEntity;
import com.hbm_m.entity.missile.MissileTier1;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.entity.missile.SoyuzCapsuleEntity;
import com.hbm_m.entity.projectile.TomEntity;
import com.hbm_m.explosion.service.ExplosionJob;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.missile.MissileItem;
import com.hbm_m.item.missile.MissilePartItem;
import com.hbm_m.item.special.BombKitItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModTags;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.particle.helper.NukeTorexCreator;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.CreativeModeTabEventHandler;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.BlastFurnaceRecipe;
import com.hbm_m.recipe.CentrifugeRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CyclotronRecipes;
import com.hbm_m.recipe.PressRecipe;
import com.hbm_m.recipe.ShredderRecipe;
import com.hbm_m.recipe.index.RecipeFingerprint;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartDefinitionManager;
import com.hbm_m.missile.part.MissilePartIds;
import com.hbm_m.missile.part.MissilePartRenderCatalog;
import com.hbm_m.radiation.ChunkRadiationManager;
import com.hbm_m.radiation.PlayerHandler;
import com.hbm_m.handler.NuclearWinterSunlight;
import com.hbm_m.explosion.ExplosionNukeGeneric;
import com.hbm_m.server.missile.MissileFlightSavedData;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;
import com.hbm_m.sound.ModSounds;
import com.hbm_m.satellite.OrbitalStrikeService;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.satellite.SatelliteMiner;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.lang.reflect.Method;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.fml.ModList;

/** In-process Forge checks which require real registries, capabilities and a server level. */
@GameTestHolder(RefStrings.MODID)
@PrefixGameTestTemplate(false)
public final class CompatibilityGameTests {
    private CompatibilityGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void forgeEnergyCapabilityTransfersNormallyOnEveryFace(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.MACHINE_BATTERY.get());
        MachineBatteryBlockEntity battery = (MachineBatteryBlockEntity) helper.getBlockEntity(position);
        battery.setEnergyStored(1_000L);

        for (Direction direction : Direction.values()) {
            IEnergyStorage storage = battery.getCapability(ForgeCapabilities.ENERGY, direction)
                    .orElseThrow(() -> new AssertionError("Missing FE capability on " + direction));
            helper.assertTrue(storage.getEnergyStored() == 1_000,
                    "FE storage differs on " + direction);
            helper.assertTrue(storage.canExtract(), "FE output missing on " + direction);
            helper.assertTrue(storage.canReceive(), "FE input missing on " + direction);
        }

        IEnergyStorage north = battery.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH)
                .orElseThrow(AssertionError::new);
        helper.assertTrue(north.extractEnergy(400, false) == 400, "FE extraction amount was wrong");
        helper.assertTrue(battery.getEnergyStored() == 600L, "FE extraction did not update HBM storage");
        helper.assertTrue(north.receiveEnergy(250, false) == 250, "FE insertion amount was wrong");
        helper.assertTrue(battery.getEnergyStored() == 850L, "FE insertion did not update HBM storage");

        battery.modeOnNoSignal = 3;
        helper.assertFalse(north.canExtract(), "Disabled battery still exported FE");
        helper.assertFalse(north.canReceive(), "Disabled battery still accepted FE");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void recipeFingerprintRejectsMachineDefinitionChanges(GameTestHelper helper) {
        AssemblerRecipe baseline = assemblerRecipe(2, Items.IRON_BLOCK, 80, 250);
        AssemblerRecipe equivalent = assemblerRecipe(2, Items.IRON_BLOCK, 80, 250);
        AssemblerRecipe changedInput = assemblerRecipe(3, Items.IRON_BLOCK, 80, 250);
        AssemblerRecipe changedOutput = assemblerRecipe(2, Items.GOLD_BLOCK, 80, 250);
        AssemblerRecipe changedDuration = assemblerRecipe(2, Items.IRON_BLOCK, 81, 250);
        AssemblerRecipe changedPower = assemblerRecipe(2, Items.IRON_BLOCK, 80, 251);

        String fingerprint = RecipeFingerprint.of(baseline);
        helper.assertTrue(fingerprint.equals(RecipeFingerprint.of(equivalent)),
                "Equivalent recipe did not retain its fingerprint");
        helper.assertFalse(fingerprint.equals(RecipeFingerprint.of(changedInput)),
                "Input count change was not detected");
        helper.assertFalse(fingerprint.equals(RecipeFingerprint.of(changedOutput)),
                "Output change was not detected");
        helper.assertFalse(fingerprint.equals(RecipeFingerprint.of(changedDuration)),
                "Duration change was not detected");
        helper.assertFalse(fingerprint.equals(RecipeFingerprint.of(changedPower)),
                "Power change was not detected");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void generatedRecipeCorpusLoadsOnDedicatedServer(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();

        assertRecipeCount(helper, recipes, AssemblerRecipe.Type.INSTANCE, 180, "assembler");
        assertRecipeCount(helper, recipes, ChemicalPlantRecipe.Type.INSTANCE, 50, "chemical plant");
        assertRecipeCount(helper, recipes, ShredderRecipe.Type.INSTANCE, 100, "shredder");
        assertRecipeCount(helper, recipes, PressRecipe.Type.INSTANCE, 20, "press");
        assertRecipeCount(helper, recipes, AnvilRecipe.Type.INSTANCE, 25, "anvil");
        assertRecipeCount(helper, recipes, CentrifugeRecipe.Type.INSTANCE, 15, "centrifuge");
        assertRecipeCount(helper, recipes, BlastFurnaceRecipe.Type.INSTANCE, 5, "blast furnace");

        long crafting = recipes.getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(CompatibilityGameTests::isHbmRecipe)
                .count();
        long smelting = recipes.getAllRecipesFor(RecipeType.SMELTING).stream()
                .filter(CompatibilityGameTests::isHbmRecipe)
                .count();
        long blasting = recipes.getAllRecipesFor(RecipeType.BLASTING).stream()
                .filter(CompatibilityGameTests::isHbmRecipe)
                .count();
        helper.assertTrue(crafting >= 390, "Only " + crafting + " HBM crafting recipes loaded");
        helper.assertTrue(smelting >= 70, "Only " + smelting + " HBM smelting recipes loaded");
        helper.assertTrue(blasting >= 70, "Only " + blasting + " HBM blasting recipes loaded");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 360)
    public static void chemicalPlantAutoFractionsCrudeOilWithContinuousPower(GameTestHelper helper) {
        BlockPos position = new BlockPos(2, 1, 2);
        helper.setBlock(position, ModBlocks.CHEMICAL_PLANT.get());
        MachineChemicalPlantBlockEntity plant =
                (MachineChemicalPlantBlockEntity) helper.getBlockEntity(position);

        // Deliberately leave the recipe unselected: a plain, non-blueprint
        // recipe must be discoverable from fluids already in the machine.
        plant.getInputTanks()[0].fillMb(ModFluids.CRUDE_OIL.getSource(), 1_000);
        plant.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));

        helper.succeedWhen(() -> {
            FluidTank lightOil = plant.getOutputTanks()[0];
            FluidTank petroleum = plant.getOutputTanks()[1];
            helper.assertTrue(lightOil.getStoredFluid() == ModFluids.LIGHTOIL.getSource()
                            && lightOil.getFluidAmountMb() == 150,
                    "Chemical plant did not produce 150 mB of light oil from crude oil");
            helper.assertTrue(petroleum.getStoredFluid() == ModFluids.PETROLEUM.getSource()
                            && petroleum.getFluidAmountMb() == 100,
                    "Chemical plant did not produce 100 mB of petroleum from crude oil");
            helper.assertTrue(plant.getInputTanks()[0].getFluidAmountMb() == 0,
                    "Chemical plant produced the fractions without consuming its crude oil");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void nuclearFlashAppliesExactlyFiveSecondsOfRangeBoundBlindness(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(2, 2, 2));
        ServerPlayer player = makeHeadlessPlayer(helper, center.offset(1, 0, 0));

        NukeTorexCreator.applyFlashBlindness(
                helper.getLevel(), center.getX(), center.getY(), center.getZ(), 8.0D);
        var blindness = player.getEffect(MobEffects.BLINDNESS);
        helper.assertTrue(blindness != null
                        && blindness.getDuration() == NukeTorexCreator.NUCLEAR_FLASH_BLINDNESS_TICKS,
                "Nuclear flash did not apply exactly five seconds of blindness");

        player.removeEffect(MobEffects.BLINDNESS);
        player.setPos(center.getX() + 9.0D, center.getY(), center.getZ());
        NukeTorexCreator.applyFlashBlindness(
                helper.getLevel(), center.getX(), center.getY(), center.getZ(), 8.0D);
        helper.assertFalse(player.hasEffect(MobEffects.BLINDNESS),
                "Nuclear flash blinded a player outside its packet/exposure range");

        helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void n2ChargeAndForgeWireRecipesLoadAsInterchangeableContracts(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(id("crafting/ducttape")).isPresent(),
                "The N2 progression chain has no duct-tape recipe");
        helper.assertTrue(recipes.byKey(id("crafting/det_cord")).isPresent(),
                "The N2 progression chain has no detonating-cord recipe");
        helper.assertTrue(recipes.byKey(id("crafting/det_charge")).isPresent(),
                "The N2 progression chain has no explosive-charge recipe");
        Recipe<?> n2Charge = recipes.byKey(id("crafting/n2_charge")).orElse(null);
        helper.assertTrue(n2Charge != null, "The survival N2 charge recipe did not load");
        helper.assertTrue(n2Charge.getResultItem(helper.getLevel().registryAccess()).is(ModItems.N2_CHARGE.get()),
                "The N2 charge recipe produced the wrong assembly item");

        TagKey<Item> plasticExplosive = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", "ingots/plastic_explosive"));
        helper.assertTrue(new ItemStack(ModItems.getIngot(ModIngots.C4).get()).is(plasticExplosive)
                        && new ItemStack(ModItems.getIngot(ModIngots.SEMTEX).get()).is(plasticExplosive),
                "The explosive-charge recipe no longer accepts both C-4 and Semtex material tags");

        TagKey<Item> copperWire = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", "wires/copper"));
        TagKey<Item> aluminumWire = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", "wires/aluminum"));
        helper.assertTrue(new ItemStack(ModItems.WIRE_COPPER.get()).is(copperWire),
                "HBM copper wire is missing from forge:wires/copper");
        helper.assertTrue(new ItemStack(ModItems.WIRE_ALUMINIUM.get()).is(aluminumWire),
                "HBM aluminium wire is missing from forge:wires/aluminum");

        Recipe<?> microchip = recipes.byKey(id("crafting/microchip")).orElse(null);
        helper.assertTrue(microchip != null && microchip.getIngredients().stream()
                        .anyMatch(ingredient -> ingredient.test(new ItemStack(ModItems.WIRE_COPPER.get()))
                                && ingredient.test(new ItemStack(ModItems.WIRE_GOLD.get()))),
                "The ordinary-wire crafting contract no longer accepts Forge wire alternatives");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void everyPlaceableBombHasResolvableSurvivalRecipes(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        Map<String, Item> bombShells = Map.ofEntries(
                Map.entry("nuke_gadget", ModBlocks.NUKE_GADGET.get().asItem()),
                Map.entry("nuke_boy", ModBlocks.NUKE_BOY.get().asItem()),
                Map.entry("nuke_fat_man", ModItems.NUKE_FAT_MAN.get()),
                Map.entry("nuke_mike", ModBlocks.NUKE_MIKE.get().asItem()),
                Map.entry("nuke_tsar", ModBlocks.NUKE_TSAR.get().asItem()),
                Map.entry("nuke_prototype", ModItems.NUKE_PROTOTYPE.get()),
                Map.entry("nuke_fleija", ModBlocks.NUKE_FLEIJA.get().asItem()),
                Map.entry("nuke_solinium", ModBlocks.NUKE_SOLINIUM.get().asItem()),
                Map.entry("nuke_n2", ModBlocks.NUKE_N2.get().asItem()),
                Map.entry("nuke_fstbmb", ModBlocks.NUKE_FSTBMB.get().asItem()),
                Map.entry("nuke_custom", ModBlocks.NUKE_CUSTOM.get().asItem()));

        bombShells.forEach((path, expectedOutput) -> {
            Recipe<?> raw = recipes.byKey(id(path)).orElse(null);
            helper.assertTrue(raw instanceof AssemblerRecipe,
                    "Placeable bomb shell lost assembler recipe hbm_m:" + path);
            if (raw instanceof AssemblerRecipe recipe) {
                helper.assertTrue(recipe.getResultItem(helper.getLevel().registryAccess()).is(expectedOutput),
                        "Bomb-shell recipe output mismatch hbm_m:" + path);
                helper.assertTrue(recipe.getInputDisplaySlots().stream()
                                .allMatch(slot -> slot.count() > 0 && slot.ingredient().getItems().length > 0),
                        "Bomb-shell recipe has an unresolved Forge material tag hbm_m:" + path);
            }
        });

        List<String> assemblerComponents = List.of(
                "wiring", "core1", "explosivelenses1",
                "boyshield", "boytarget", "boybullet", "boypropellant", "boyigniter",
                "explosivelenses2", "fat_man_igniter", "man_core", "mancore",
                "mikecore", "mikedeut", "mikecooler", "tsarcore",
                "prototype_rod_quad_uranium", "prototype_rod_quad_lead", "prototype_rod_quad_np237",
                "fleijaigniter", "fleijacore", "fleijacharge",
                "soliniumigniter", "soliniumcore", "soliniumcharge");
        for (String path : assemblerComponents) {
            Recipe<?> raw = recipes.byKey(id(path)).orElse(null);
            helper.assertTrue(raw instanceof AssemblerRecipe,
                    "Bomb component lost assembler recipe hbm_m:" + path);
            if (raw instanceof AssemblerRecipe recipe) {
                helper.assertTrue(recipe.getInputDisplaySlots().stream()
                                .allMatch(slot -> slot.count() > 0 && slot.ingredient().getItems().length > 0),
                        "Bomb component has an unresolved Forge material tag hbm_m:" + path);
            }
        }

        List<String> craftingComponents = List.of(
                "crafting/fins_flat", "crafting/fins_small_steel", "crafting/fins_big_steel",
                "crafting/fins_tri_steel", "crafting/fins_quad_titanium", "crafting/sphere_steel",
                "crafting/pedestal_steel", "crafting/shell_steel", "crafting/shell_aluminum",
                "crafting/shell_titanium", "crafting/cordite", "crafting/neutron_reflector",
                "crafting/flux_powder_from_coal",
                "crafting/biomass_compressed", "crafting/magic_powder", "crafting/spark_mix_powder",
                "crafting/balefire_powder", "crafting/egg_balefire_shard", "crafting/egg_balefire",
                "crafting/battery_spark", "crafting/n2_charge", "crafting/custom_tnt",
                "crafting/custom_nuke", "crafting/custom_hydro", "crafting/custom_amat",
                "crafting/custom_dirty", "crafting/custom_schrab", "crafting/custom_fall");
        for (String path : craftingComponents) {
            Recipe<?> recipe = recipes.byKey(id(path)).orElse(null);
            helper.assertTrue(recipe != null, "Bomb progression lost recipe hbm_m:" + path);
            if (recipe != null) {
                helper.assertTrue(recipe.getIngredients().stream()
                                .allMatch(ingredient -> ingredient.isEmpty()
                                        || ingredient.getItems().length > 0),
                        "Bomb progression has an unresolved Forge material tag hbm_m:" + path);
            }
        }

        for (String path : List.of("chemplant/bomb_cell_deuterium", "chemplant/bomb_cell_tritium",
                "chemplant/bomb_cell_sas3", "chemplant/bomb_cell_antimatter",
                "chemplant/extract_zirnox_tritium", "chemplant/bomb_heavy_water_extraction",
                "chemplant/bomb_dura_steel_alloy", "chemplant/bomb_gunsteel_alloy",
                "chemplant/bomb_crude_oil_fractionation", "chemplant/bomb_mercury_extraction",
                "chemplant/bomb_light_oil_reforming", "chemplant/bomb_petroleum_reforming",
                "chemplant/bomb_sourgas_synthesis", "chemplant/chem_tatb", "chemplant/chem_desh",
                "chemplant/bomb_lithium_extraction", "chemplant/bomb_euphemium_synthesis",
                "chemplant/bomb_dineutronium_synthesis", "chemplant/bomb_reprocess_zirnox_uranium")) {
            helper.assertTrue(recipes.byKey(id(path)).orElse(null) instanceof ChemicalPlantRecipe,
                    "Bomb fluid chain lost chemical-plant recipe hbm_m:" + path);
        }

        for (String path : List.of("centrifuge/bomb_uranium_isotopes",
                "centrifuge/bomb_plutonium_isotopes", "centrifuge/bomb_schrabidium_solinium")) {
            helper.assertTrue(recipes.byKey(id(path)).orElse(null) instanceof CentrifugeRecipe,
                    "Bomb isotope chain lost centrifuge recipe hbm_m:" + path);
        }

        Recipe<?> rareground = recipes.byKey(id("centrifuge/rareground_ore")).orElse(null);
        helper.assertTrue(rareground instanceof CentrifugeRecipe,
                "Rareground ore lost the centrifuge path into the Balefire Desh chain");
        if (rareground instanceof CentrifugeRecipe centrifuge) {
            ItemStack[] outputs = centrifuge.getOutputs();
            helper.assertTrue(outputs.length >= 3
                            && outputs[0].is(ModItems.POWDER_DESH_MIX.get())
                            && outputs[1].is(ModItems.NUGGET_ZIRCONIUM.get())
                            && outputs[2].is(ModItems.NUGGET_ZIRCONIUM.get()),
                    "Rareground centrifuging regressed to a recursive ore-chunk output");
        }

        Recipe<?> magnetizedTungsten = recipes.byKey(id("blast_furnace/magnetized_tungsten")).orElse(null);
        helper.assertTrue(magnetizedTungsten instanceof BlastFurnaceRecipe,
                "Magnetized tungsten has no real blast-furnace production recipe");
        if (magnetizedTungsten instanceof BlastFurnaceRecipe blast) {
            helper.assertTrue(blast.getResultItem(helper.getLevel().registryAccess())
                            .is(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get()),
                    "Magnetized tungsten production returns the wrong material");
            helper.assertTrue(blast.getIngredients().stream()
                            .allMatch(ingredient -> ingredient.getItems().length > 0),
                    "Magnetized tungsten production has an unresolved material tag");
        }

        for (String path : List.of("machine_assembler", "cyclotron",
                "controller_advanced",
                "bomb_zirnox_rod_empty", "bomb_zirnox_rod_lithium",
                "bomb_zirnox_rod_natural_uranium", "partlith", "partplut", "partcopper",
                "chemical_plant", "centrifuge", "derrick", "zirnox")) {
            helper.assertTrue(recipes.byKey(id(path)).orElse(null) instanceof AssemblerRecipe,
                    "Bomb-support facility or feedstock lost assembler recipe hbm_m:" + path);
        }
        helper.assertTrue(recipes.byKey(id("bomb_ionized_particle")).isEmpty(),
                "The obsolete Sparkticle assembler shortcut still bypasses the paid Albion collision");

        for (String material : List.of("beryllium", "plutonium", "neptunium", "schrabidium",
                "euphemium", "dineutronium")) {
            helper.assertTrue(recipes.byKey(id("crafting/ingot_" + material + "_from_nuggets")).isPresent(),
                    "Bomb material cannot be compressed from nuggets: " + material);
            helper.assertTrue(recipes.byKey(id("crafting/nugget_" + material + "_from_ingot")).isPresent(),
                    "Bomb material cannot be decompressed from ingots: " + material);
        }

        helper.assertTrue(recipes.byKey(id("crafting/bomb_igniter")).isPresent(),
                "The manual bomb igniter has no survival recipe");
        helper.assertTrue(recipes.byKey(id("crafting/billet_plutonium_stub")).isEmpty()
                        && recipes.byKey(id("crafting/fat_man_core_stub")).isEmpty(),
                "A misleading uranium-to-plutonium or cheap Fat Man stub recipe is still active");

        CyclotronRecipes.registerRecipes();
        CyclotronRecipes.Output schrabidium = CyclotronRecipes.getOutput(
                new ItemStack(ModItems.PART_PLUTONIUM.get()),
                new ItemStack(ModItems.PARTICLE_SPARKTICLE.get()));
        helper.assertTrue(schrabidium != null
                        && schrabidium.output().is(ModItems.NUGGET_SCHRABIDIUM.get())
                        && schrabidium.amatProduced() == 1_000,
                "The cyclotron's obtainable ionized-particle route does not produce schrabidium");

        TagKey<Item> permissiveEmc = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_permissive_emc"));
        TagKey<Item> noEmc = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "projecte_no_emc"));
        bombShells.values().forEach(item -> helper.assertTrue(new ItemStack(item).is(permissiveEmc),
                "Bomb shell is missing from ProjectE's permissive EMC map: "
                        + BuiltInRegistries.ITEM.getKey(item)));
        for (Item item : List.of(
                ModItems.GADGET_WIREING.get(), ModItems.GADGET_EXPLOSIVE.get(), ModItems.GADGET_CORE.get(),
                ModItems.BOY_SHIELDING.get(), ModItems.BOY_TARGET.get(), ModItems.BOY_BULLET.get(),
                ModItems.BOY_PROPELLANT.get(), ModItems.BOY_IGNITER.get(),
                ModItems.FAT_MAN_EXPLOSIVE.get(), ModItems.FAT_MAN_IGNITER.get(),
                ModItems.FAT_MAN_CORE.get(), ModItems.MAN_CORE.get(),
                ModItems.MIKE_CORE.get(), ModItems.MIKE_DEUT.get(), ModItems.MIKE_COOLING_UNIT.get(),
                ModItems.TSAR_CORE.get(), ModItems.FLEIJA_IGNITER.get(), ModItems.FLEIJA_PROPELLANT.get(),
                ModItems.FLEIJA_CORE.get(), ModItems.SOLINIUM_IGNITER.get(),
                ModItems.SOLINIUM_PROPELLANT.get(), ModItems.SOLINIUM_CORE.get(), ModItems.N2_CHARGE.get(),
                ModItems.CELL_DEUTERIUM.get(), ModItems.CELL_TRITIUM.get(), ModItems.CELL_SAS3.get(),
                ModItems.CELL_ANTIMATTER.get(), ModItems.ROD_QUAD_URANIUM.get(),
                ModItems.ROD_QUAD_LEAD.get(), ModItems.ROD_QUAD_NP237.get(),
                ModItems.CUSTOM_TNT.get(), ModItems.CUSTOM_NUKE.get(), ModItems.CUSTOM_HYDRO.get(),
                ModItems.CUSTOM_AMAT.get(), ModItems.CUSTOM_DIRTY.get(), ModItems.CUSTOM_SCHRAB.get(),
                ModItems.CUSTOM_FALL.get(), ModItems.EGG_BALEFIRE.get(), ModItems.EGG_BALEFIRE_SHARD.get(),
                ModItems.BATTERY_SPARK.get())) {
            helper.assertTrue(new ItemStack(item).is(permissiveEmc),
                    "Deterministic bomb component is missing from ProjectE's permissive EMC map: "
                            + BuiltInRegistries.ITEM.getKey(item));
        }
        for (Item item : List.of(ModItems.GADGET_KIT.get(), ModItems.BOY_KIT.get(), ModItems.MAN_KIT.get(),
                ModItems.MIKE_KIT.get(), ModItems.TSAR_KIT.get(), ModItems.PROTOTYPE_KIT.get(),
                ModItems.CUSTOM_KIT.get(), ModItems.FLEIJA_KIT.get(), ModItems.SOLINIUM_KIT.get(),
                ModItems.N2_KIT.get(), ModItems.BALEFIRE_KIT.get())) {
            helper.assertTrue(new ItemStack(item).is(noEmc) && !new ItemStack(item).is(permissiveEmc),
                    "Preloaded bomb kit became an EMC shortcut: " + BuiltInRegistries.ITEM.getKey(item));
        }

        assertItemInForgeTag(helper, ModItems.PLATE_GOLD.get(), "plates/gold");
        assertItemInForgeTag(helper, ModItems.PLATE_LEAD.get(), "plates/lead");
        assertItemInForgeTag(helper, ModItems.PLATE_ADVANCED_ALLOY.get(), "plates/advanced_alloy");
        assertItemInForgeTag(helper, ModItems.NUGGET_U235.get(), "nuggets/u235");
        assertItemInForgeTag(helper, ModItems.getPowder(ModIngots.LEAD).get(), "dusts/lead");
        assertItemInForgeTag(helper, ModItems.ADVANCED_CIRCUIT.get(), "circuits/advanced");
        assertItemInForgeTag(helper, ModItems.WIRE_MAGNETIZED_TUNGSTEN.get(), "wires/magnetized_tungsten");
        assertItemInForgeTag(helper, ModBlocks.getIngotBlock(ModIngots.STEEL).get().asItem(),
                "storage_blocks/steel");

        if (Boolean.getBoolean("hbm_m.expectMekanism")) {
            Item mekanismLead = BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("mekanism", "ingot_lead"));
            helper.assertFalse(mekanismLead == Items.AIR, "Mekanism lead ingot was not registered");
            Recipe<?> leadPlate = recipes.byKey(id("plate_lead_from_ingots")).orElse(null);
            helper.assertTrue(leadPlate != null && leadPlate.getIngredients().stream()
                            .anyMatch(ingredient -> ingredient.test(new ItemStack(mekanismLead))),
                    "The bomb material chain did not accept Mekanism's Forge-tagged lead ingot");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void vanillaWaterIsCanonicalWhileLegacyHbmWaterRemainsAccepted(GameTestHelper helper) {
        FluidTank tank = new FluidTank(Fluids.WATER, 2_000);
        tank.setFluid(ModFluids.WATER.getSource(), 500);
        helper.assertTrue(tank.getStoredFluid() == Fluids.WATER,
                "Legacy HBM water was not normalized to minecraft:water");
        IFluidHandler handler = tank.getCapability().orElseThrow(AssertionError::new);
        helper.assertTrue(handler.fill(new FluidStack(Fluids.WATER, 500),
                        IFluidHandler.FluidAction.EXECUTE) == 500,
                "A water tank rejected ordinary minecraft:water");
        helper.assertTrue(tank.getStoredFluid() == Fluids.WATER && tank.getFluidAmountMb() == 1_000,
                "Canonical water storage changed after accepting vanilla water");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void poweredSirenSynchronizesItsLoopingState(GameTestHelper helper) {
        BlockPos siren = new BlockPos(0, 1, 0);
        BlockPos power = siren.east();
        helper.setBlock(siren, ModBlocks.MACHINE_SIREN.get());
        helper.assertFalse(helper.getBlockState(siren).getValue(SirenBlock.POWERED),
                "An unpowered siren started active");
        helper.setBlock(power, Blocks.REDSTONE_BLOCK);
        helper.assertTrue(helper.getBlockState(siren).getValue(SirenBlock.POWERED),
                "A powered siren did not synchronize its looping sound state");
        helper.setBlock(power, Blocks.AIR);
        helper.assertFalse(helper.getBlockState(siren).getValue(SirenBlock.POWERED),
                "A siren stayed active after redstone power was removed");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void projectERecipeMapperIsDiscoveredWhenCompatibilityRunRequestsIt(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) {
            helper.succeed();
            return;
        }

        helper.assertTrue(ModList.get().isLoaded("projecte"), "ProjectE compatibility runtime was not loaded");
        try {
            Class<?> annotationHelper = Class.forName("moze_intel.projecte.utils.AnnotationHelper");
            Object result = annotationHelper.getMethod("getRecipeTypeMappers").invoke(null);
            helper.assertTrue(result instanceof List<?>, "ProjectE mapper discovery returned an unexpected value");
            boolean discovered = ((List<?>) result).stream()
                    .anyMatch(mapper -> mapper.getClass().getName()
                            .equals("com.hbm_m.compat.projecte.HbmMachineRecipeMapper"));
            helper.assertTrue(discovered, "ProjectE did not discover HBM's machine recipe mapper");

            if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE) {
                Map<String, ItemStack> expectedValues = Map.ofEntries(
                        Map.entry("magnetized tungsten",
                                new ItemStack(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get())),
                        Map.entry("N2 explosive charge", new ItemStack(ModItems.N2_CHARGE.get())),
                        Map.entry("Fat Man core", new ItemStack(ModItems.FAT_MAN_CORE.get())),
                        Map.entry("N2 mine", new ItemStack(ModBlocks.NUKE_N2.get())),
                        Map.entry("Fat Man", new ItemStack(ModItems.NUKE_FAT_MAN.get())),
                        Map.entry("Gadget shell", new ItemStack(ModBlocks.NUKE_GADGET.get())),
                        Map.entry("Little Boy shell", new ItemStack(ModBlocks.NUKE_BOY.get())),
                        Map.entry("Ivy Mike shell", new ItemStack(ModBlocks.NUKE_MIKE.get())),
                        Map.entry("Tsar Bomba shell", new ItemStack(ModBlocks.NUKE_TSAR.get())),
                        Map.entry("Prototype shell", new ItemStack(ModItems.NUKE_PROTOTYPE.get())),
                        Map.entry("FLEIJA shell", new ItemStack(ModBlocks.NUKE_FLEIJA.get())),
                        Map.entry("Solinium shell", new ItemStack(ModBlocks.NUKE_SOLINIUM.get())),
                        Map.entry("Balefire shell", new ItemStack(ModBlocks.NUKE_FSTBMB.get())),
                        Map.entry("Custom Nuke shell", new ItemStack(ModBlocks.NUKE_CUSTOM.get())),
                        Map.entry("Gadget core", new ItemStack(ModItems.GADGET_CORE.get())),
                        Map.entry("Little Boy target", new ItemStack(ModItems.BOY_TARGET.get())),
                        Map.entry("Ivy Mike deuterium assembly", new ItemStack(ModItems.MIKE_DEUT.get())),
                        Map.entry("Tsar core", new ItemStack(ModItems.TSAR_CORE.get())),
                        Map.entry("Prototype neptunium rod", new ItemStack(ModItems.ROD_QUAD_NP237.get())),
                        Map.entry("FLEIJA core", new ItemStack(ModItems.FLEIJA_CORE.get())),
                        Map.entry("Solinium core", new ItemStack(ModItems.SOLINIUM_CORE.get())),
                        Map.entry("deuterium cell", new ItemStack(ModItems.CELL_DEUTERIUM.get())),
                        Map.entry("tritium cell", new ItemStack(ModItems.CELL_TRITIUM.get())),
                        Map.entry("antimatter cell", new ItemStack(ModItems.CELL_ANTIMATTER.get())),
                        Map.entry("SAS3 cell", new ItemStack(ModItems.CELL_SAS3.get())),
                        Map.entry("Balefire egg", new ItemStack(ModItems.EGG_BALEFIRE.get())),
                        Map.entry("spark battery", new ItemStack(ModItems.BATTERY_SPARK.get())),
                        Map.entry("C4 material", new ItemStack(ModItems.getIngot(ModIngots.C4).get())),
                        Map.entry("detonating cord", new ItemStack(ModBlocks.DET_CORD.get())),
                        Map.entry("demolition charge", new ItemStack(ModBlocks.DET_CHARGE.get())),
                        Map.entry("duct tape", new ItemStack(ModItems.DUCTTAPE.get())),
                        Map.entry("bomb controller", new ItemStack(ModItems.CONTROLLER.get())),
                        Map.entry("steel bomb sphere", new ItemStack(ModItems.SPHERE_STEEL.get())),
                        Map.entry("steel bomb shell", new ItemStack(ModItems.SHELL_STEEL.get())),
                        Map.entry("Fat Man fins", new ItemStack(ModItems.FINS_BIG_STEEL.get())),
                        Map.entry("Fat Man explosive lens", new ItemStack(ModItems.FAT_MAN_EXPLOSIVE.get())),
                        Map.entry("Fat Man firing unit", new ItemStack(ModItems.FAT_MAN_IGNITER.get())),
                        Map.entry("TATB", new ItemStack(ModItems.BALL_TATB.get())),
                        Map.entry("rubber", new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get())),
                        Map.entry("neutron reflector", new ItemStack(ModItems.NEUTRON_REFLECTOR.get())),
                        Map.entry("magnetized tungsten wire",
                                new ItemStack(ModItems.WIRE_MAGNETIZED_TUNGSTEN.get())));
                Map<String, Long> observedValues = new java.util.TreeMap<>();
                expectedValues.forEach((name, stack) -> {
                    try {
                        observedValues.put(name, projectEValue(stack));
                    } catch (ReflectiveOperationException error) {
                        throw new RuntimeException(error);
                    }
                });
                helper.assertTrue(observedValues.values().stream().allMatch(value -> value > 0L),
                        "ProjectE permissive mode left bomb progression at zero EMC: " + observedValues);

                // The Cyclotron makes an item and antimatter simultaneously.
                // The nuclear source mapper subtracts the known antimatter
                // coproduct before deriving owned Np/Pu output values. Check
                // the entire actual table, including unmapped legacy routes,
                // against the resulting permissive EMC values.
                CyclotronRecipes.registerRecipes();
                for (CyclotronRecipes.JeiRecipe recipe : CyclotronRecipes.getJeiRecipes()) {
                    long outputValue = projectEValue(recipe.output()) * recipe.output().getCount()
                            + recipe.amatProduced(); // permissive AMAT anchor is 1 EMC/mB
                    if (outputValue <= 0L) continue;
                    for (ItemStack target : recipe.target().getItems()) {
                        for (ItemStack input : recipe.input().getItems()) {
                            long targetValue = projectEValue(target);
                            long inputValue = projectEValue(input);
                            if (targetValue <= 0L || inputValue <= 0L) continue;
                            helper.assertTrue(targetValue + inputValue >= outputValue,
                                    "Cyclotron EMC-positive conversion: "
                                            + BuiltInRegistries.ITEM.getKey(target.getItem()) + " + "
                                            + BuiltInRegistries.ITEM.getKey(input.getItem()) + " -> "
                                            + BuiltInRegistries.ITEM.getKey(recipe.output().getItem())
                                            + " plus " + recipe.amatProduced() + " mB antimatter (inputs="
                                            + (targetValue + inputValue) + ", outputs=" + outputValue + ")");
                        }
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            throw new AssertionError("Unable to verify ProjectE recipe mapper discovery", error);
        }
        helper.succeed();
    }

    private static long projectEValue(ItemStack stack) throws ReflectiveOperationException {
        Class<?> api = Class.forName("moze_intel.projecte.api.ProjectEAPI");
        Object proxy = api.getMethod("getEMCProxy").invoke(null);
        Class<?> proxyType = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy");
        return ((Number) proxyType.getMethod("getValue", ItemStack.class)
                .invoke(proxy, stack)).longValue();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mekanismUniversalCableTransfersEnergyBetweenHbmMachines(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectMekanism")) {
            helper.succeed();
            return;
        }

        helper.assertTrue(ModList.get().isLoaded("mekanism"),
                "Mekanism compatibility runtime was not loaded");
        ResourceLocation cableId = ResourceLocation.fromNamespaceAndPath("mekanism", "basic_universal_cable");
        Block cable = BuiltInRegistries.BLOCK.get(cableId);
        helper.assertFalse(cable == Blocks.AIR, "Mekanism basic universal cable is not registered");

        BlockPos sourcePosition = new BlockPos(0, 1, 0);
        BlockPos cablePosition = new BlockPos(1, 1, 0);
        BlockPos targetPosition = new BlockPos(2, 1, 0);
        helper.setBlock(sourcePosition, ModBlocks.MACHINE_BATTERY.get());
        helper.setBlock(targetPosition, ModBlocks.MACHINE_BATTERY.get());

        MachineBatteryBlockEntity source = (MachineBatteryBlockEntity) helper.getBlockEntity(sourcePosition);
        MachineBatteryBlockEntity target = (MachineBatteryBlockEntity) helper.getBlockEntity(targetPosition);
        source.modeOnNoSignal = 2; // OUTPUT
        target.modeOnNoSignal = 1; // INPUT
        source.setEnergyStored(100_000L);
        target.setEnergyStored(0L);

        helper.assertTrue(source.getCapability(ForgeCapabilities.ENERGY, Direction.EAST).isPresent(),
                "HBM source did not expose FE toward the Mekanism cable");
        helper.assertTrue(target.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).isPresent(),
                "HBM target did not expose FE toward the Mekanism cable");

        // Place the cable last so Mekanism observes both neighboring FE
        // capabilities while constructing its transmitter network. Universal
        // cables require their source face to be configured to PULL, exactly as
        // a player would do with Mekanism's Configurator.
        helper.setBlock(cablePosition, cable.defaultBlockState());
        configureMekanismCableToPull(helper, cablePosition, Direction.WEST);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(sourcePosition)) == source
                            && helper.getLevel().getBlockEntity(helper.absolutePos(targetPosition)) == target
                            && helper.getLevel().getBlockState(helper.absolutePos(cablePosition)).is(cable),
                    "Another test destroyed or replaced the Mekanism cable transfer fixture");
            helper.assertTrue(source.getEnergyStored() < 100_000L,
                    "Mekanism cable did not extract Forge Energy from the HBM source");
            helper.assertTrue(target.getEnergyStored() > 0L,
                    "Mekanism cable did not insert converted Joules into the HBM target");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mekanismUniversalCablePowersSoyuzLauncher(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectMekanism")) {
            helper.succeed();
            return;
        }

        ResourceLocation cableId = ResourceLocation.fromNamespaceAndPath(
                "mekanism", "basic_universal_cable");
        Block cable = BuiltInRegistries.BLOCK.get(cableId);
        helper.assertFalse(cable == Blocks.AIR, "Mekanism basic universal cable is not registered");

        BlockPos sourcePosition = new BlockPos(0, 1, 0);
        BlockPos cablePosition = new BlockPos(1, 1, 0);
        BlockPos launcherPosition = new BlockPos(2, 1, 0);
        helper.setBlock(sourcePosition, ModBlocks.MACHINE_BATTERY.get());
        helper.setBlock(launcherPosition, ModBlocks.SOYUZ_LAUNCHER.get());

        MachineBatteryBlockEntity source =
                (MachineBatteryBlockEntity) helper.getBlockEntity(sourcePosition);
        SoyuzLauncherBlockEntity launcher =
                (SoyuzLauncherBlockEntity) helper.getBlockEntity(launcherPosition);
        source.modeOnNoSignal = 2; // OUTPUT
        source.setEnergyStored(100_000L);
        launcher.setEnergyStored(0L);

        helper.assertTrue(launcher.getCapability(ForgeCapabilities.ENERGY, Direction.WEST).isPresent(),
                "Soyuz launcher did not expose its Forge Energy/Joule input to Mekanism");
        helper.setBlock(cablePosition, cable.defaultBlockState());
        configureMekanismCableToPull(helper, cablePosition, Direction.WEST);

        helper.succeedWhen(() -> {
            helper.assertTrue(source.getEnergyStored() < 100_000L,
                    "Mekanism cable did not extract energy for the Soyuz launcher");
            helper.assertTrue(launcher.getEnergyStored() > 0L,
                    "Mekanism cable did not deliver converted Joules to the Soyuz launcher");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void hazardsNeverCrossTheHbmRegistryNamespace(GameTestHelper helper) {
        for (var item : BuiltInRegistries.ITEM) {
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            if (!RefStrings.MODID.equals(itemId.getNamespace())) {
                helper.assertTrue(HazardSystem.getHazardsFromStack(new ItemStack(item)).isEmpty(),
                        "Non-HBM item inherited HBM hazards: " + itemId);
            }
        }

        helper.assertTrue(HazardSystem.getHazardsFromStack(new ItemStack(Items.GUNPOWDER)).isEmpty(),
                "Vanilla gunpowder received an HBM explosive hazard");
        helper.assertTrue(HazardSystem.getHazardsFromStack(new ItemStack(Items.TNT)).isEmpty(),
                "Vanilla TNT received an HBM explosive hazard");

        if (Boolean.getBoolean("hbm_m.expectMekanism")) {
            assertRegisteredItemHasNoHbmHazards(helper, "mekanism:ingot_uranium");
            assertRegisteredItemHasNoHbmHazards(helper, "mekanism:dust_uranium");
            assertRegisteredItemHasNoHbmHazards(helper, "mekanism:ingot_lead");
            assertRegisteredItemHasNoHbmHazards(helper, "mekanism:dust_lead");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void sourceTierRadiationAndExplicitAlkaliHazardsAreEnforced(GameTestHelper helper) {
        assertNoHazards(helper, new ItemStack(ModBlocks.URANIUM_ORE.get()), "raw uranium ore");
        assertNoHazards(helper, new ItemStack(ModBlocks.URANIUM_ORE_DEEPSLATE.get()), "raw deepslate uranium ore");
        assertNoHazards(helper, new ItemStack(ModBlocks.THORIUM_ORE.get()), "raw thorium ore");
        assertNoHazards(helper, new ItemStack(ModItems.getIngot(ModIngots.URANIUM).get()), "natural uranium ingot");
        assertNoHazards(helper, new ItemStack(ModItems.getIngot(ModIngots.THORIUM).get()), "natural thorium ingot");
        assertNoHazards(helper, new ItemStack(ModItems.getIngot(ModIngots.LEAD).get()), "HBM lead ingot");
        assertNoHazards(helper, new ItemStack(ModItems.getIngot(ModIngots.ASBESTOS).get()), "carried asbestos ingot");
        assertNoHazards(helper, new ItemStack(ModItems.getPowder(ModIngots.ASBESTOS).get()), "carried asbestos powder");

        helper.assertTrue(HazardSystem.getHazardLevelFromStack(
                        new ItemStack(ModItems.getIngot(ModIngots.URANIUM235).get()), HazardRegistry.RADIATION) > 0.0F,
                "Concentrated uranium-235 stopped emitting radiation");
        helper.assertTrue(HazardSystem.getHazardLevelFromStack(
                        new ItemStack(ModItems.getIngot(ModIngots.DIGAMMA).get()), HazardRegistry.DIGAMMA) > 0.0F,
                "Digamma material stopped emitting digamma radiation");
        helper.assertTrue(HazardSystem.getHazardLevelFromStack(
                        new ItemStack(ModItems.POWDER_SODIUM.get()), HazardRegistry.HYDROACTIVE) > 0.0F,
                "HBM sodium powder stopped reacting with water");
        helper.assertTrue(HazardSystem.getHazardLevelFromStack(
                        new ItemStack(ModItems.getIngot(ModIngots.LITHIUM_INGOT).get()), HazardRegistry.HYDROACTIVE) > 0.0F,
                "HBM lithium stopped reacting with water");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void asbestosExposureRequiresVisibleAirborneParticles(GameTestHelper helper) {
        // Keep this tick-based gas test vertically isolated from destructive
        // GameTests sharing the same batch/world.
        BlockPos exposedPosition = new BlockPos(0, 220, 0);
        BlockPos protectedPosition = new BlockPos(2, 220, 0);
        helper.setBlock(new BlockPos(0, 219, 0), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 219, 0), Blocks.STONE);
        helper.setBlock(exposedPosition, ModBlocks.GAS_ASBESTOS.get());
        helper.setBlock(protectedPosition, ModBlocks.GAS_ASBESTOS.get());

        Zombie exposed = spawnStationaryZombie(helper, exposedPosition);
        Zombie protectedZombie = spawnStationaryZombie(helper, protectedPosition);
        protectedZombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ASBESTOS_HELMET.get()));
        protectedZombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.ASBESTOS_CHESTPLATE.get()));
        protectedZombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.ASBESTOS_LEGGINGS.get()));
        protectedZombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.ASBESTOS_BOOTS.get()));

        // Carrying or processing ordinary asbestos is inert even for an unprotected entity.
        HazardSystem.applyHazards(new ItemStack(ModItems.getPowder(ModIngots.ASBESTOS).get(), 64), exposed);
        helper.assertTrue(HbmLivingProps.getAsbestos(exposed) == 0,
                "Carried asbestos applied exposure before the entity entered an airborne area");

        helper.succeedWhen(() -> {
            helper.assertTrue(HbmLivingProps.getAsbestos(exposed) > 0,
                    "Visible airborne asbestos did not apply exposure");
            helper.assertTrue(HbmLivingProps.getAsbestos(protectedZombie) == 0,
                    "A complete asbestos suit did not protect against airborne particles");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void allCanonicalBombDefinitionsLoadAndValidateComponents(GameTestHelper helper) {
        Set<ResourceLocation> expected = Set.of(
                id("gadget"), id("little_boy"), id("fat_man"), id("ivy_mike"), id("tsar_bomba"),
                id("prototype"), id("custom_nuke"), id("fleija"), id("solinium"), id("n2_mine"),
                id("balefire_bomb"));
        helper.assertTrue(BombDefinitionManager.all().keySet().containsAll(expected),
                "Not all eleven canonical bomb definitions loaded: " + BombDefinitionManager.all().keySet());

        BombDefinition gadget = BombDefinitionManager.require(id("gadget"));
        SimpleContainer components = new SimpleContainer(gadget.slotCount());
        for (int slot = 0; slot < gadget.slotCount(); slot++) {
            components.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(gadget.fixedComponents().get(slot).get(0))));
        }
        helper.assertTrue(gadget.evaluate(components).ready(), "Exact Gadget component layout was rejected");
        components.setItem(1, new ItemStack(Items.DIRT));
        helper.assertFalse(gadget.evaluate(components).ready(), "Gadget accepted an invalid component slot");

        BombDefinition custom = BombDefinitionManager.require(id("custom_nuke"));
        SimpleContainer customComponents = new SimpleContainer(custom.slotCount());
        customComponents.setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(id("custom_nuke")), 4));
        helper.assertFalse(custom.evaluate(customComponents).ready(),
                "Custom Nuke bypassed the configured explosive gate");
        customComponents.setItem(1, new ItemStack(BuiltInRegistries.ITEM.get(id("custom_tnt")), 2));
        helper.assertTrue(custom.evaluate(customComponents).ready(),
                "Data-driven Custom Nuke scoring rejected a valid fissile/explosive load");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void everyCanonicalBombKitUnpacksAReadyDataDefinedLoadout(GameTestHelper helper) {
        ServerPlayer player = makeHeadlessPlayer(helper, helper.absolutePos(new BlockPos(0, 2, 0)));
        List<BombKitCase> kits = List.of(
                new BombKitCase(ModItems.GADGET_KIT.get(), "gadget"),
                new BombKitCase(ModItems.BOY_KIT.get(), "little_boy"),
                new BombKitCase(ModItems.MAN_KIT.get(), "fat_man"),
                new BombKitCase(ModItems.MIKE_KIT.get(), "ivy_mike"),
                new BombKitCase(ModItems.TSAR_KIT.get(), "tsar_bomba"),
                new BombKitCase(ModItems.PROTOTYPE_KIT.get(), "prototype"),
                new BombKitCase(ModItems.CUSTOM_KIT.get(), "custom_nuke"),
                new BombKitCase(ModItems.FLEIJA_KIT.get(), "fleija"),
                new BombKitCase(ModItems.SOLINIUM_KIT.get(), "solinium"),
                new BombKitCase(ModItems.N2_KIT.get(), "n2_mine"),
                new BombKitCase(ModItems.BALEFIRE_KIT.get(), "balefire_bomb"));

        for (BombKitCase kitCase : kits) {
            helper.assertTrue(kitCase.item() instanceof BombKitItem,
                    kitCase.definition() + " kit is still an inert registry item");
            BombKitItem kit = (BombKitItem) kitCase.item();
            BombDefinition definition = BombDefinitionManager.require(id(kitCase.definition()));
            helper.assertTrue(kit.definitionId().equals(definition.id()),
                    kitCase.definition() + " kit points at the wrong definition");
            helper.assertFalse(kit.createShellStack().isEmpty(),
                    kitCase.definition() + " kit has no placeable shell");

            SimpleContainer unpacked = new SimpleContainer(definition.slotCount());
            if (!definition.fixedComponents().isEmpty()) {
                Map<ResourceLocation, Integer> kitCounts = new java.util.HashMap<>();
                for (BombDefinition.KitComponent component : definition.kitComponents()) {
                    kitCounts.merge(component.itemId(), component.count(), Integer::sum);
                }
                for (int slot = 0; slot < definition.slotCount(); slot++) {
                    ResourceLocation component = definition.fixedComponents().get(slot).get(0);
                    helper.assertTrue(kitCounts.getOrDefault(component, 0) > 0,
                            kitCase.definition() + " kit omitted fixed component " + component);
                    kitCounts.computeIfPresent(component, (ignored, count) -> count - 1);
                    unpacked.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(component)));
                }
            } else {
                int slot = 0;
                for (BombDefinition.KitComponent component : definition.kitComponents()) {
                    unpacked.setItem(slot++, new ItemStack(
                            BuiltInRegistries.ITEM.get(component.itemId()), component.count()));
                }
            }
            helper.assertTrue(definition.evaluate(unpacked).ready(),
                    kitCase.definition() + " kit data does not assemble into a ready bomb");

            player.getInventory().clearContent();
            ItemStack kitStack = new ItemStack(kit);
            player.setItemInHand(InteractionHand.MAIN_HAND, kitStack);
            kit.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(kitStack.isEmpty(), kitCase.definition() + " kit was not consumed when opened");
            Item shellItem = kit.createShellStack().getItem();
            helper.assertTrue(player.getInventory().countItem(shellItem) >= 1,
                    kitCase.definition() + " kit did not give its placeable shell");
            for (BombDefinition.KitComponent component : definition.kitComponents()) {
                Item componentItem = BuiltInRegistries.ITEM.get(component.itemId());
                helper.assertTrue(player.getInventory().countItem(componentItem) >= component.count(),
                        kitCase.definition() + " kit did not give " + component.count() + "x "
                                + component.itemId());
            }
            helper.assertTrue(player.getInventory().countItem(ModItems.IGNITER.get()) >= 1
                            && player.getInventory().countItem(ModItems.DEFUSER.get()) >= 1
                            && player.getInventory().countItem(ModItems.GEIGER_COUNTER.get()) >= 1
                            && player.getInventory().countItem(ModItems.RADAWAY.get()) >= 4,
                    kitCase.definition() + " kit omitted its essential detonation/recovery tools");
        }
        helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void priorityTestContentIsDiscoverableInCreativeTabs(GameTestHelper helper) {
        Set<Item> bombTab = new HashSet<>();
        CreativeModeTabEventHandler.populateNukeTab((stack, visibility) -> bombTab.add(stack.getItem()));
        List<Item> expectedKits = List.of(
                ModItems.GADGET_KIT.get(), ModItems.BOY_KIT.get(), ModItems.MAN_KIT.get(),
                ModItems.MIKE_KIT.get(), ModItems.TSAR_KIT.get(), ModItems.PROTOTYPE_KIT.get(),
                ModItems.CUSTOM_KIT.get(), ModItems.FLEIJA_KIT.get(), ModItems.SOLINIUM_KIT.get(),
                ModItems.N2_KIT.get(), ModItems.BALEFIRE_KIT.get());
        for (Item kit : expectedKits) {
            helper.assertTrue(bombTab.contains(kit), "Bomb test kit is missing from the Bombs tab: "
                    + BuiltInRegistries.ITEM.getKey(kit));
        }
        helper.assertTrue(bombTab.contains(ModItems.N2_CHARGE.get()),
                "The N2 Large Explosive Charge is missing from the Bombs tab");

        Set<Item> missileTab = new HashSet<>();
        CreativeModeTabEventHandler.populateMissilesTab((stack, visibility) -> missileTab.add(stack.getItem()));
        List<Item> infrastructure = List.of(
                ModBlocks.SOYUZ_LAUNCHER.get().asItem(), SoyuzLauncherBlockEntity.rocketItem(),
                ModItems.MISSILE_SOYUZ_LANDER.get(), ModBlocks.SOYUZ_CAPSULE.get().asItem(),
                ModBlocks.SAT_DOCK.get().asItem(), ModItems.ROCKET_FUEL.get(),
                ModItems.SOLID_FUEL.get(), ModItems.SOLID_FUEL_BF.get());
        for (Item item : infrastructure) {
            helper.assertTrue(missileTab.contains(item), "Soyuz/missile test content is missing from the Missiles tab: "
                    + BuiltInRegistries.ITEM.getKey(item));
        }
        for (Satellite.Type type : Satellite.types()) {
            helper.assertTrue(missileTab.contains(type.payloadItem()),
                    "Satellite payload is missing from the Missiles tab: " + type.id());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void n2PhysicalEnvelopeMatchesItsTwoByTwoBySevenModel(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, 1, 2);
        helper.setBlock(controller, ModBlocks.NUKE_N2.get());
        BlockState state = helper.getBlockState(controller);
        NukeN2Block block = (NukeN2Block) state.getBlock();
        Direction facing = state.getValue(NukeN2Block.FACING);
        BlockPos absoluteController = helper.absolutePos(controller);

        List<BlockPos> parts = block.getStructureHelper()
                .getAllPartPositions(absoluteController, facing);
        helper.assertTrue(parts.size() == 28,
                "N2 envelope must contain its complete 2x2x7 proxy body");
        for (BlockPos part : parts) {
            helper.assertTrue(helper.getLevel().getBlockState(part).is(ModBlocks.UNIVERSAL_MACHINE_PART.get()),
                    "N2 proxy block is missing at " + part.subtract(absoluteController));
        }
        helper.assertTrue(facing == Direction.NORTH,
                "The N2 footprint regression fixture must use its north-facing default state");
        helper.assertTrue(parts.contains(absoluteController.offset(0, 0, 1))
                        && parts.contains(absoluteController.offset(-1, 0, 1))
                        && parts.contains(absoluteController.offset(0, 0, 2))
                        && parts.contains(absoluteController.offset(-1, 0, 2))
                        && !parts.contains(absoluteController.offset(-1, 0, 0))
                        && !parts.contains(absoluteController.offset(0, 0, -1)),
                "North-facing N2 body is not offset completely onto +Z");

        AABB outline = state.getShape(helper.getLevel(), absoluteController).bounds();
        helper.assertTrue(Math.abs(outline.minX + 1D) < 0.0001D
                        && Math.abs(outline.maxX - 1D) < 0.0001D
                        && Math.abs(outline.minY) < 0.0001D
                        && Math.abs(outline.maxY - 7D) < 0.0001D
                        && Math.abs(outline.minZ - 1D) < 0.0001D
                        && Math.abs(outline.maxZ - 3D) < 0.0001D,
                "North-facing N2 selection envelope is not fully shifted onto +Z: " + outline);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void canonicalAndCustomBombProfilesRemainDistinctAndDataDriven(GameTestHelper helper) {
        BombDefinition.Evaluation prototype = evaluateFixed("prototype");
        BombDefinition.Evaluation fleija = evaluateFixed("fleija");
        BombDefinition.Evaluation solinium = evaluateFixed("solinium");
        BombDefinition.Evaluation n2 = evaluateFixed("n2_mine");
        BombDefinition.Evaluation balefire = evaluateFixed("balefire_bomb");

        helper.assertTrue(prototype.profile() == BombEffectProfile.FLEIJA,
                "Prototype lost its legacy Fleija erasure profile");
        helper.assertTrue(fleija.profile() == BombEffectProfile.FLEIJA && fleija.mushroomType() == 2,
                "F.L.E.I.J.A. no longer selects its cyan cloud without a generic mushroom");
        helper.assertTrue(solinium.profile() == BombEffectProfile.SOLINIUM
                        && solinium.radiation() && !solinium.entityDamage(),
                "Solinium lost its vegetation/radiation blue-rinse profile");
        helper.assertTrue(!n2.fallout() && !n2.radiation() && n2.emp(),
                "N2 must remain a clean blast with an explicit EMP pulse");
        helper.assertTrue(balefire.profile() == BombEffectProfile.BALEFIRE
                        && balefire.mushroomType() == 1,
                "Balefire lost its shallow slaked crater and Bale cloud profile");

        BombDefinition custom = BombDefinitionManager.require(id("custom_nuke"));
        BombDefinition.Evaluation conventional = evaluateCustom(custom,
                new ItemStack(ModItems.CUSTOM_TNT.get(), 1));
        BombDefinition.Evaluation highExplosive = evaluateCustom(custom,
                new ItemStack(ModItems.CUSTOM_TNT.get(), 8));
        BombDefinition.Evaluation fissile = evaluateCustom(custom,
                new ItemStack(ModItems.CUSTOM_TNT.get(), 2),
                new ItemStack(ModItems.CUSTOM_NUKE.get(), 4));
        BombDefinition.Evaluation antimatter = evaluateCustom(custom,
                new ItemStack(ModItems.CUSTOM_TNT.get(), 2),
                new ItemStack(ModItems.CUSTOM_NUKE.get(), 2),
                new ItemStack(ModItems.CUSTOM_AMAT.get(), 1));
        BombDefinition.Evaluation schrabidium = evaluateCustom(custom,
                new ItemStack(ModItems.CUSTOM_TNT.get(), 2),
                new ItemStack(ModItems.CUSTOM_NUKE.get(), 2),
                new ItemStack(ModItems.CUSTOM_SCHRAB.get(), 1));

        helper.assertTrue(conventional.ready() && conventional.profile() == BombEffectProfile.CONVENTIONAL,
                "A TNT-only Custom Nuke was not accepted as a conventional configured bomb");
        helper.assertTrue(highExplosive.profile() == BombEffectProfile.STANDARD
                        && !highExplosive.radiation(),
                "High explosive Custom Nuke did not select a clean large-blast profile");
        helper.assertTrue(fissile.profile() == BombEffectProfile.STANDARD
                        && fissile.radiation() && fissile.fallout(),
                "Fissile Custom Nuke did not select a radioactive nuclear profile");
        helper.assertTrue(antimatter.profile() == BombEffectProfile.BALEFIRE,
                "Antimatter Custom Nuke did not select the Balefire profile");
        helper.assertTrue(schrabidium.profile() == BombEffectProfile.FLEIJA,
                "Schrabidium Custom Nuke did not select the Fleija profile");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void armedBombStateSurvivesNbtRoundTripAndCanBeDefused(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.NUKE_GADGET.get());
        DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(position);
        BombDefinition definition = BombDefinitionManager.require(id("gadget"));
        for (int slot = 0; slot < definition.slotCount(); slot++) {
            bomb.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(definition.fixedComponents().get(slot).get(0))));
        }
        helper.assertTrue(bomb.isReady(), "Filled Gadget did not become ready");
        helper.assertTrue(bomb.arm(), "Ready Gadget did not arm");

        CompoundTag saved = bomb.saveWithoutMetadata();
        DataDrivenBombBlockEntity restored = new DataDrivenBombBlockEntity(helper.absolutePos(position), bomb.getBlockState());
        restored.load(saved);
        helper.assertTrue(restored.isArmed(), "Armed flag was lost during save/reload");
        helper.assertTrue(restored.fuseRemaining() == bomb.fuseRemaining(), "Fuse cursor was lost during save/reload");
        helper.assertTrue(restored.disarm(), "Defuser could not safely disarm the restored bomb");
        helper.assertFalse(restored.isArmed(), "Bomb remained armed after defusing");
        helper.assertTrue(bomb.disarm(), "World bomb could not release its test chunk ticket");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void armedBombOwnsAndReleasesItsPersistentTickingChunk(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.NUKE_GADGET.get());
        DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(position);
        fillFixedComponents(bomb, BombDefinitionManager.require(id("gadget")));
        helper.assertFalse(bomb.isChunkTicketHeld(), "Inert bomb shell forced its chunk");
        helper.assertTrue(bomb.arm(), "Ready bomb could not arm for chunk-ticket test");
        helper.assertTrue(bomb.isChunkTicketHeld(), "Armed bomb did not retain a ticking chunk ticket");
        helper.assertTrue(ForgeChunkManager.hasForcedChunks(helper.getLevel()),
                "Forge did not persist the armed bomb's chunk ticket");
        helper.assertTrue(bomb.disarm(), "Armed bomb could not be defused");
        helper.assertFalse(bomb.isChunkTicketHeld(), "Defused bomb retained its chunk ticket");

        helper.assertTrue(bomb.arm(), "Bomb could not re-arm before replacement test");
        helper.setBlock(position, Blocks.AIR);
        helper.assertFalse(bomb.isChunkTicketHeld(), "Removed bomb leaked its chunk ticket");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void risingRedstoneEdgeArmsOnlyAReadyBomb(GameTestHelper helper) {
        BlockPos bombPosition = new BlockPos(0, 1, 0);
        BlockPos powerPosition = new BlockPos(1, 1, 0);
        helper.setBlock(bombPosition, ModBlocks.NUKE_GADGET.get());
        DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(bombPosition);

        helper.setBlock(powerPosition, Blocks.REDSTONE_BLOCK);
        helper.assertFalse(bomb.isArmed(), "An incomplete Gadget armed from redstone");
        helper.setBlock(powerPosition, Blocks.AIR);

        fillFixedComponents(bomb, BombDefinitionManager.require(id("gadget")));
        helper.setBlock(powerPosition, Blocks.REDSTONE_BLOCK);
        helper.assertTrue(bomb.isArmed(), "A ready Gadget did not arm on a rising redstone edge");
        helper.assertTrue(bomb.fuseRemaining() > 0, "Redstone arming did not start the configured fuse");
        helper.assertTrue(bomb.disarm(), "Redstone test bomb could not release its chunk ticket");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void publishedFatManAndPrototypeSavesUseSharedValidatedState(GameTestHelper helper) {
        BlockState fatManState = ModBlocks.NUKE_FAT_MAN.get().defaultBlockState();
        NukeFatManBlockEntity fatMan = new NukeFatManBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)), fatManState);
        BombDefinition fatManDefinition = BombDefinitionManager.require(id("fat_man"));

        for (int slot = 0; slot < fatManDefinition.slotCount(); slot++) {
            fatMan.slots.set(slot, new ItemStack(Items.TNT));
        }
        helper.assertFalse(fatMan.isReady(), "Fat Man accepted an arbitrary filled inventory");
        fillFixedComponents(fatMan, fatManDefinition);
        helper.assertTrue(fatMan.isReady(), "Fat Man rejected its exact data-defined component layout");

        CompoundTag oldFatManInventory = fatMan.saveWithoutMetadata();
        oldFatManInventory.remove("BombDefinition");
        NukeFatManBlockEntity migratedFatMan = new NukeFatManBlockEntity(
                helper.absolutePos(new BlockPos(0, 1, 0)), fatManState);
        migratedFatMan.load(oldFatManInventory);
        helper.assertTrue(migratedFatMan.isReady(),
                "Fat Man inventory from the published block-entity ID did not migrate");

        BlockState prototypeState = ModBlocks.NUKE_PROTOTYPE.get().defaultBlockState();
        NukePrototypeBlockEntity prototype = new NukePrototypeBlockEntity(
                helper.absolutePos(new BlockPos(1, 1, 0)), prototypeState);
        BombDefinition prototypeDefinition = BombDefinitionManager.require(id("prototype"));
        fillFixedComponents(prototype, prototypeDefinition);
        CompoundTag oldPrototypeInventory = prototype.saveWithoutMetadata();
        oldPrototypeInventory.remove("BombDefinition");
        NukePrototypeBlockEntity migratedPrototype = new NukePrototypeBlockEntity(
                helper.absolutePos(new BlockPos(1, 1, 0)), prototypeState);
        migratedPrototype.load(oldPrototypeInventory);
        helper.assertTrue(migratedPrototype.isReady(),
                "Prototype inventory from the published block-entity ID did not migrate");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void everyCanonicalBombBlockUsesTheValidatedArmingStateMachine(GameTestHelper helper) {
        List<BombCase> bombs = List.of(
                new BombCase("gadget", ModBlocks.NUKE_GADGET.get()),
                new BombCase("little_boy", ModBlocks.NUKE_BOY.get()),
                new BombCase("fat_man", ModBlocks.NUKE_FAT_MAN.get()),
                new BombCase("ivy_mike", ModBlocks.NUKE_MIKE.get()),
                new BombCase("tsar_bomba", ModBlocks.NUKE_TSAR.get()),
                new BombCase("prototype", ModBlocks.NUKE_PROTOTYPE.get()),
                new BombCase("custom_nuke", ModBlocks.NUKE_CUSTOM.get()),
                new BombCase("fleija", ModBlocks.NUKE_FLEIJA.get()),
                new BombCase("solinium", ModBlocks.NUKE_SOLINIUM.get()),
                new BombCase("n2_mine", ModBlocks.NUKE_N2.get()),
                new BombCase("balefire_bomb", ModBlocks.NUKE_FSTBMB.get()));
        BlockPos position = new BlockPos(0, 1, 0);

        for (BombCase bombCase : bombs) {
            helper.setBlock(position, Blocks.AIR);
            helper.setBlock(position, bombCase.block());
            helper.assertTrue(helper.getBlockEntity(position) instanceof DataDrivenBombBlockEntity,
                    bombCase.definition() + " did not create the shared bomb block entity");
            DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(position);
            BombDefinition definition = BombDefinitionManager.require(id(bombCase.definition()));
            helper.assertTrue(definition.id().equals(bomb.definitionId()),
                    bombCase.definition() + " created the wrong bomb definition");
            fillValidComponents(bomb, definition);
            helper.assertTrue(bomb.isReady(), bombCase.definition() + " rejected its valid component load");
            helper.assertTrue(bomb.arm(), bombCase.definition() + " did not arm");
            helper.assertTrue(bomb.fuseRemaining() == definition.fuseTicks(),
                    bombCase.definition() + " did not use its data-defined fuse");
            helper.assertTrue(bomb.disarm(), bombCase.definition() + " did not defuse safely");
            bomb.clearContent();
        }
        helper.setBlock(position, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyCanonicalBombReachesItsRealServerDetonationPath(GameTestHelper helper) {
        List<BombCase> bombs = canonicalBombs();
        ServerLevel level = helper.getLevel();
        ExplosionService service = ExplosionService.get(level.getServer());
        Set<UUID> knownJobs = new HashSet<>();
        for (ExplosionJob job : service.jobs()) knownJobs.add(job.id());
        List<UUID> detonations = new ArrayList<>();
        BlockPos relativePosition = new BlockPos(0, 1, 0);
        BlockPos absolutePosition = helper.absolutePos(relativePosition);
        ModClothConfig config = ModClothConfig.get();
        int configuredMaximum = config.maxWeaponRadius;

        try {
            // The real definition/effect remains selected; only the global
            // safety clamp is narrowed while each job is synchronously queued.
            config.maxWeaponRadius = 2;
            for (BombCase bombCase : bombs) {
                helper.setBlock(relativePosition, Blocks.AIR);
                helper.setBlock(relativePosition, bombCase.block());
                DataDrivenBombBlockEntity bomb = (DataDrivenBombBlockEntity) helper.getBlockEntity(relativePosition);
                BombDefinition definition = BombDefinitionManager.require(id(bombCase.definition()));
                fillValidComponents(bomb, definition);
                BombDefinition.Evaluation expected = definition.evaluate(bomb);
                helper.assertTrue(expected.ready() && bomb.arm(),
                        bombCase.definition() + " could not enter its armed state before detonation");

                // Exercise the normal fuse-expiry branch without waiting up to
                // fifteen minutes for Balefire's intentionally long warning fuse.
                CompoundTag expiring = bomb.saveWithoutMetadata();
                expiring.putInt("FuseRemaining", 0);
                bomb.load(expiring);
                DataDrivenBombBlockEntity.serverTick(level, absolutePosition,
                        level.getBlockState(absolutePosition), bomb);

                ExplosionJob queued = service.jobs().stream()
                        .filter(job -> !knownJobs.contains(job.id()))
                        .filter(job -> job.payloadId().equals(definition.id()))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError(
                                bombCase.definition() + " did not enqueue a resumable explosion job"));
                knownJobs.add(queued.id());
                detonations.add(queued.id());
                helper.assertTrue(queued.radius() == 2,
                        bombCase.definition() + " bypassed the server radius safety clamp");
                helper.assertTrue(queued.effectProfile() == expected.profile(),
                        bombCase.definition() + " queued the wrong effect profile");
                helper.assertTrue(level.getBlockState(absolutePosition).isAir(),
                        bombCase.definition() + " shell remained after detonation");
                for (int slot = 0; slot < definition.slotCount(); slot++) {
                    helper.assertTrue(bomb.getItem(slot).isEmpty(),
                            bombCase.definition() + " duplicated component slot " + slot);
                }
            }
        } finally {
            config.maxWeaponRadius = configuredMaximum;
        }

        helper.succeedWhen(() -> {
            for (UUID id : detonations) {
                helper.assertTrue(service.find(id).isEmpty(),
                        "Canonical bomb explosion job did not finish under the global work budget: " + id);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void specialBombProfilesMutateTerrainAndVisualStateDifferently(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ExplosionService service = ExplosionService.get(level.getServer());
        BlockPos solinium = helper.absolutePos(new BlockPos(0, 5, 0));
        BlockPos fleija = helper.absolutePos(new BlockPos(40, 5, 0));
        BlockPos balefire = helper.absolutePos(new BlockPos(80, 30, 0));

        level.setBlock(solinium, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(solinium.east(), Blocks.OAK_LOG.defaultBlockState(), 3);
        level.setBlock(solinium.west(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(fleija, Blocks.STONE.defaultBlockState(), 3);
        for (int depth = 0; depth <= 12; depth++) {
            level.setBlock(balefire.below(depth), Blocks.STONE.defaultBlockState(), 3);
        }

        UUID soliniumJob = service.enqueueScenario(level, id("solinium_profile_gametest"), solinium, 2,
                true, false, false, false, 2, false, true, false, BombEffectProfile.SOLINIUM);
        UUID fleijaJob = service.enqueueScenario(level, id("fleija_profile_gametest"), fleija, 2,
                true, false, false, false, 2, false, true, false, BombEffectProfile.FLEIJA);
        UUID balefireJob = service.enqueueScenario(level, id("balefire_profile_gametest"), balefire, 12,
                true, false, false, false, 1, false, false, false, BombEffectProfile.BALEFIRE);

        helper.assertTrue(service.find(soliniumJob).orElseThrow().effectProfile() == BombEffectProfile.SOLINIUM,
                "Solinium scenario lost its persisted profile");
        helper.assertTrue(service.find(fleijaJob).orElseThrow().effectProfile() == BombEffectProfile.FLEIJA,
                "Fleija scenario lost its persisted profile");
        helper.assertTrue(service.find(balefireJob).orElseThrow().effectProfile() == BombEffectProfile.BALEFIRE,
                "Balefire scenario lost its persisted profile");

        List<EntityCloudFleija> soliniumClouds = level.getEntitiesOfClass(
                EntityCloudFleija.class, new AABB(solinium).inflate(2D));
        List<EntityCloudFleija> fleijaClouds = level.getEntitiesOfClass(
                EntityCloudFleija.class, new AABB(fleija).inflate(2D));
        helper.assertTrue(soliniumClouds.stream().anyMatch(cloud -> cloud.getStyle() == 1),
                "Solinium did not spawn its blue-rinse cloud style");
        helper.assertTrue(fleijaClouds.stream().anyMatch(cloud -> cloud.getStyle() == 0),
                "F.L.E.I.J.A. did not spawn its cyan erasure cloud style");

        helper.succeedWhen(() -> {
            helper.assertTrue(service.find(soliniumJob).isEmpty()
                            && service.find(fleijaJob).isEmpty()
                            && service.find(balefireJob).isEmpty(),
                    "A special-profile explosion did not finish under the shared work budget");
            helper.assertTrue(level.getBlockState(solinium).is(Blocks.DIRT),
                    "Solinium did not rinse grass into dirt");
            helper.assertTrue(level.getBlockState(solinium.east()).isAir(),
                    "Solinium did not burn away exposed wood");
            helper.assertTrue(level.getBlockState(solinium.west()).is(Blocks.STONE),
                    "Solinium incorrectly erased inert stone");
            helper.assertTrue(level.getBlockState(fleija).isAir(),
                    "F.L.E.I.J.A. did not erase stone inside its radius");
            helper.assertTrue(level.getBlockState(balefire).isAir(),
                    "Balefire did not form its shallow crater bowl");
            boolean foundSlakedLayer = false;
            for (int depth = 1; depth <= 12; depth++) {
                if (level.getBlockState(balefire.below(depth)).is(ModBlocks.SELLAFIELD_SLAKED.get())) {
                    foundSlakedLayer = true;
                    break;
                }
            }
            helper.assertTrue(foundSlakedLayer,
                    "Balefire did not leave a slaked Sellafield crater layer");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void n2MissileBreaksOnlyVanillaBedrockInsideItsInnerRadius(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ExplosionService service = ExplosionService.get(level.getServer());
        // Its real radius-10 crater/EMP is larger than the tiny marker
        // template. The old near-ground center also erased the neighboring
        // real-Mekanism cable test before it could observe a transfer.
        BlockPos marker = helper.absolutePos(new BlockPos(2, 4, 2));
        BlockPos center = new BlockPos(marker.getX(), 160, marker.getZ());
        BlockPos outerBedrock = center.offset(2, 0, 0);
        BlockPos otherUnbreakable = center.offset(0, 0, 1);
        level.setBlock(center, Blocks.BEDROCK.defaultBlockState(), 3);
        level.setBlock(outerBedrock, Blocks.BEDROCK.defaultBlockState(), 3);
        level.setBlock(otherUnbreakable, Blocks.BARRIER.defaultBlockState(), 3);

        ModClothConfig config = ModClothConfig.get();
        boolean oldBreakBedrock = config.nuclearWeaponsBreakBedrock;
        int oldBedrockMaximum = config.maxNuclearBedrockRadius;
        UUID jobId;
        try {
            config.nuclearWeaponsBreakBedrock = true;
            config.maxNuclearBedrockRadius = 32;
            jobId = service.enqueueScenario(level, id("custom_missile/n2"), center, 10,
                    true, false, false, true, 0,
                    false, false, false, BombEffectProfile.STANDARD);
        } finally {
            config.nuclearWeaponsBreakBedrock = oldBreakBedrock;
            config.maxNuclearBedrockRadius = oldBedrockMaximum;
        }
        ExplosionJob job = service.find(jobId).orElseThrow(AssertionError::new);
        helper.assertTrue(job.bedrockRadius() == 1,
                "N2 bedrock radius must be 10% of its blast radius");
        helper.assertTrue(!job.fallout() && !job.radiation() && job.emp(),
                "N2 missile lost its clean thermonuclear blast and EMP profile");

        helper.succeedWhen(() -> {
            helper.assertTrue(service.find(jobId).isEmpty(), "N2 bedrock test job did not finish");
            helper.assertTrue(level.getBlockState(center).isAir(),
                    "N2 did not remove vanilla bedrock at ground zero");
            helper.assertTrue(level.getBlockState(outerBedrock).is(Blocks.BEDROCK),
                    "N2 removed bedrock outside its smaller inner radius");
            helper.assertTrue(level.getBlockState(otherUnbreakable).is(Blocks.BARRIER),
                    "N2 removed a non-bedrock unbreakable block");
            level.removeBlock(outerBedrock, false);
            level.removeBlock(otherUnbreakable, false);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void recoveryCommandTreeRegistersAndExecutesOnDedicatedServer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommandSourceStack source = level.getServer().createCommandSourceStack()
                .withLevel(level)
                .withPosition(Vec3.atCenterOf(helper.absolutePos(BlockPos.ZERO)))
                .withPermission(4);
        var dispatcher = level.getServer().getCommands().getDispatcher();
        var hbm = dispatcher.getRoot().getChild("hbm");
        helper.assertTrue(hbm != null, "The /hbm command root was not registered");
        var radiation = hbm == null ? null : hbm.getChild("radiation");
        helper.assertTrue(radiation != null, "The /hbm radiation branch was not registered");
        helper.assertTrue(radiation != null && radiation.getChild("player") != null,
                "Player radiation recovery commands are missing");
        helper.assertTrue(radiation != null && radiation.getChild("area") != null,
                "Area radiation recovery commands are missing");
        helper.assertTrue(radiation != null && radiation.getChild("chunk") != null,
                "Chunk radiation recovery commands are missing");
        helper.assertTrue(radiation != null && radiation.getChild("jobs") != null,
                "Persistent explosion job commands are missing");

        ParseResults<CommandSourceStack> parsed = dispatcher.parse("hbm radiation area get 0", source);
        helper.assertTrue(parsed.getReader().getRemaining().isEmpty() && parsed.getExceptions().isEmpty(),
                "A documented recovery command did not parse");
        try {
            dispatcher.execute(parsed);
        } catch (CommandSyntaxException error) {
            throw new AssertionError("A documented recovery command failed on the dedicated server", error);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void radawayAndDecontaminatorActuallyRemoveAccumulatedDose(GameTestHelper helper) {
        BlockPos deconPosition = new BlockPos(1, 1, 1);
        BlockPos absoluteDecon = helper.absolutePos(deconPosition);
        ServerPlayer player = makeHeadlessPlayer(helper, absoluteDecon.above());

        PlayerHandler.setPlayerRads(player, 200F);
        ItemStack radaway = new ItemStack(ModItems.RADAWAY.get());
        helper.assertTrue(!radaway.isEmpty(), "RadAway is not registered as an obtainable treatment item");
        float beforeTreatmentTick = PlayerHandler.getPlayerRads(player);
        ModEffects.RADAWAY.get().applyEffectTick(player, 0);
        helper.assertTrue(PlayerHandler.getPlayerRads(player) < beforeTreatmentTick,
                "RadAway treatment did not remove accumulated player dose");

        PlayerHandler.setPlayerRads(player, 200F);
        helper.setBlock(deconPosition, ModBlocks.DECON.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(PlayerHandler.getPlayerRads(player) < 200F,
                    "Decontaminator did not remove accumulated player dose");
            PlayerHandler.setPlayerRads(player, 0F);
            helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void lethalRadiationConsumesTotemAndLeavesPlayerAliveAtOneHealth(GameTestHelper helper) {
        ServerPlayer player = makeHeadlessPlayer(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        clearHeadlessPlayerSpawnProtection(player);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        PlayerHandler.setPlayerRads(player, ModClothConfig.get().maxPlayerRad + 100F);

        boolean damaged = PlayerHandler.inflictLethalRadiation(player);
        helper.assertTrue(damaged, "The server rejected lethal HBM radiation damage");
        helper.assertTrue(player.getOffhandItem().isEmpty(),
                "Lethal radiation did not consume the Totem of Undying");
        helper.assertTrue(!player.isDeadOrDying() && player.isAlive(),
                "Totem resurrection left the player in a dead/alive state");
        if (ModList.get().isLoaded("firstaid")) {
            // First Aid restores vital limbs and derives aggregate health; it
            // deliberately does not promise vanilla's exact one-heart value.
            ArmorGameTests.assertFirstAidVitalPartsAlive(helper, player);
        } else {
            helper.assertTrue(Math.abs(player.getHealth() - 1F) < 0.001F,
                    "Totem resurrection did not restore the player to exactly one health");
        }
        helper.assertTrue(PlayerHandler.getPlayerRads(player) == 0F,
                "The lethal dose remained after the totem resurrection");

        helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void absorbersAndEveryRecoveryCommandMutateServerState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absorberPosition = new BlockPos(1, 1, 1);
        BlockPos absoluteAbsorber = helper.absolutePos(absorberPosition);
        ChunkRadiationManager.setRadiation(level,
                absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ(), 100F);
        BlockState absorberState = ModBlocks.RAD_ABSORBER.get().defaultBlockState()
                .setValue(BlockAbsorber.TIER, BlockAbsorber.EnumAbsorberTier.PINK);
        helper.setBlock(absorberPosition, absorberState);
        // Exercise the scheduled-tick body directly so neighboring parallel
        // GameTests cannot diffuse fresh fallout into this chunk between the
        // absorber tick and the assertion.
        ModBlocks.RAD_ABSORBER.get().tick(absorberState, level, absoluteAbsorber, level.random);
            helper.assertTrue(ChunkRadiationManager.getRadiation(level,
                            absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ()) == 0F,
                    "Pink absorber did not clean ambient chunk radiation");

            ServerPlayer player = makeHeadlessPlayer(helper, absoluteAbsorber.above());
            // GameTest's mock ServerPlayer has no Netty channel. Suppressing
            // command feedback exercises the real dispatcher and command
            // mutations without asking vanilla to emit chat packets to that
            // deliberately headless test player.
            CommandSourceStack source = player.createCommandSourceStack()
                    .withPermission(4)
                    .withSuppressedOutput();
            executeCommand(source, "hbm radiation player @s set 42");
            helper.assertTrue(PlayerHandler.getPlayerRads(player) == 42F,
                    "Player radiation set command did not mutate dose");
            executeCommand(source, "hbm radiation player @s get");
            executeCommand(source, "hbm radiation player @s clear");
            helper.assertTrue(PlayerHandler.getPlayerRads(player) == 0F,
                    "Player radiation clear command did not mutate dose");

            ChunkRadiationManager.setRadiation(level,
                    absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ(), 80F);
            executeCommand(source, "hbm radiation area clear 0");
            helper.assertTrue(ChunkRadiationManager.getRadiation(level,
                            absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ()) == 0F,
                    "Area radiation clear command did not clean the source chunk");

            ChunkRadiationManager.setRadiation(level,
                    absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ(), 80F);
            executeCommand(source, "hbm radiation chunk clear 0");
            helper.assertTrue(ChunkRadiationManager.getRadiation(level,
                            absoluteAbsorber.getX(), absoluteAbsorber.getY(), absoluteAbsorber.getZ()) == 0F,
                    "Chunk radiation clear command did not clean the source chunk");

            ExplosionService service = ExplosionService.get(level.getServer());
            UUID job = service.enqueue(level, id("cancel_gametest"), absoluteAbsorber, 20,
                    false, false, false, 2, false);
            executeCommand(source, "hbm radiation jobs list");
            executeCommand(source, "hbm radiation jobs cancel " + job);
            helper.assertTrue(service.find(job).isEmpty(), "Explosion job cancel command did not remove the job");
            PlayerHandler.setPlayerRads(player, 0F);
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void explosionJobsSerializeResumeAndCompleteInWorld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relativeCenter = new BlockPos(2, 3, 2);
        BlockPos center = helper.absolutePos(relativeCenter);
        helper.setBlock(relativeCenter.south(), Blocks.STONE);

        ExplosionService live = ExplosionService.get(level.getServer());
        UUID jobId = live.enqueue(level, id("gametest_payload"), center, 2,
                false, false, false, 0, false);
        ExplosionJob job = live.find(jobId).orElseThrow(AssertionError::new);
        job.nextOffset();
        job.nextOffset();
        CompoundTag serialized = new CompoundTag();
        live.save(serialized);
        ExplosionService restored = ExplosionService.load(serialized);
        ExplosionJob restoredJob = restored.find(jobId).orElseThrow(AssertionError::new);
        helper.assertTrue(restoredJob.cursor() == job.cursor(), "Explosion cursor was not serialized");
        helper.assertTrue(restoredJob.radius() == 2, "Explosion radius was not serialized");

        helper.succeedWhen(() -> {
            helper.assertTrue(live.find(jobId).isEmpty(), "Budgeted explosion job did not finish");
            helper.assertTrue(level.getBlockState(center.south()).isAir(), "Explosion job did not alter the world");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void empPulseIsBudgetedPersistentAndConfinedToHbmEnergyDevices(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos batteryPosition = new BlockPos(1, 1, 1);
        helper.setBlock(batteryPosition, ModBlocks.MACHINE_BATTERY.get());
        MachineBatteryBlockEntity battery = (MachineBatteryBlockEntity) helper.getBlockEntity(batteryPosition);
        battery.setEnergyStored(50_000L);

        ExplosionService service = ExplosionService.get(level.getServer());
        UUID jobId = service.enqueueScenario(
                level,
                id("emp_gametest"),
                helper.absolutePos(batteryPosition),
                2,
                false,
                false,
                false,
                true,
                2,
                false,
                false,
                false);
        ExplosionJob queued = service.find(jobId).orElseThrow(AssertionError::new);
        CompoundTag serialized = queued.save();
        ExplosionJob restored = ExplosionJob.load(serialized);
        helper.assertTrue(restored.emp() && restored.effectProfile() == BombEffectProfile.STANDARD,
                "EMP job flags/profile did not survive serialization");

        helper.succeedWhen(() -> {
            helper.assertTrue(service.find(jobId).isEmpty(), "Budgeted EMP job did not finish");
            helper.assertTrue(battery.getEnergyStored() == 0L,
                    "EMP did not drain the explicit HBM energy receiver");
            helper.assertTrue(level.getBlockState(helper.absolutePos(batteryPosition)).is(ModBlocks.MACHINE_BATTERY.get()),
                    "EMP-only pulse destroyed terrain");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void everyLegacyMissilePartAndAssemblerRecipeLoads(GameTestHelper helper) {
        helper.assertTrue(MissilePartIds.ALL.size() == 122,
                "Generated legacy missile-part catalog no longer contains exactly 122 IDs");
        helper.assertTrue(ModItems.MISSILE_PART_ITEMS.size() == 122,
                "Not all 122 missile-part items are registered");
        helper.assertTrue(MissilePartDefinitionManager.all().size() >= 122,
                "Server datapack reload did not load all built-in missile-part definitions");
        helper.assertTrue(MissilePartRenderCatalog.all().size() == 117,
                "Physical missile-part render catalog must contain 117 parts plus five flat chips");

        RecipeManager recipes = helper.getLevel().getRecipeManager();
        for (String path : MissilePartIds.ALL) {
            ResourceLocation partId = id(path);
            Item item = BuiltInRegistries.ITEM.get(partId);
            helper.assertTrue(item instanceof MissilePartItem part && part.definitionId().equals(partId),
                    "Missile part item/definition ID mismatch for " + partId);
            helper.assertTrue(MissilePartDefinitionManager.find(partId).isPresent(),
                    "Missing server definition for " + partId);

            ResourceLocation recipeId = id("missile_parts/" + path);
            Recipe<?> raw = recipes.byKey(recipeId).orElse(null);
            helper.assertTrue(raw instanceof AssemblerRecipe,
                    "Missing assembler recipe " + recipeId);
            AssemblerRecipe recipe = (AssemblerRecipe) raw;
            helper.assertTrue(recipe.getResultItem(helper.getLevel().registryAccess()).is(item),
                    "Assembler recipe output mismatch for " + partId);
            helper.assertTrue("missile_parts".equals(recipe.getBlueprintPool()),
                    "Missile part recipe escaped the missile_parts blueprint pool: " + recipeId);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void customMissileAssemblyPersistsAndConsumesAtomically(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.MACHINE_MISSILE_ASSEMBLY.get());
        MissileAssemblyBlockEntity assembly =
                (MissileAssemblyBlockEntity) helper.getBlockEntity(position);
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_CHIP, partStack("mp_c_1"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_WARHEAD,
                partStack("mp_warhead_10_he"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_FUSELAGE,
                partStack("mp_fuselage_10_solid"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_FINS,
                partStack("mp_stability_10_flat"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_THRUSTER,
                partStack("mp_thruster_10_solid"));
        assembly.setEnergyStored(MissileAssemblyBlockEntity.BUILD_TICKS
                * MissileAssemblyBlockEntity.ENERGY_PER_TICK);

        helper.assertTrue(assembly.validateInputs().valid(), "Known-compatible custom parts were rejected");
        helper.assertTrue(assembly.startBuild(), "Valid custom missile build did not start");
        for (int tick = 0; tick < 50; tick++) {
            MissileAssemblyBlockEntity.serverTick(helper.getLevel(), assembly.getBlockPos(),
                    assembly.getBlockState(), assembly);
        }
        helper.assertTrue(assembly.getProgress() == 50, "Assembly did not consume exactly one work unit per tick");
        helper.assertTrue(assembly.getInventory().getStackInSlot(MissileAssemblyBlockEntity.SLOT_OUTPUT).isEmpty(),
                "Assembly produced an output before completing");
        for (int slot = MissileAssemblyBlockEntity.SLOT_CHIP;
             slot <= MissileAssemblyBlockEntity.SLOT_THRUSTER; slot++) {
            helper.assertFalse(assembly.getInventory().getStackInSlot(slot).isEmpty(),
                    "Assembly consumed an input before atomic completion (slot " + slot + ")");
        }

        CompoundTag saved = assembly.saveWithoutMetadata();
        MissileAssemblyBlockEntity resumed = new MissileAssemblyBlockEntity(
                assembly.getBlockPos(), assembly.getBlockState());
        resumed.setLevel(helper.getLevel());
        resumed.load(saved);
        helper.assertTrue(resumed.isBuilding() && resumed.getProgress() == 50,
                "Interrupted assembly job did not survive its NBT round trip");
        for (int tick = 50; tick < MissileAssemblyBlockEntity.BUILD_TICKS; tick++) {
            MissileAssemblyBlockEntity.serverTick(helper.getLevel(), resumed.getBlockPos(),
                    resumed.getBlockState(), resumed);
        }

        ItemStack output = resumed.getInventory().getStackInSlot(MissileAssemblyBlockEntity.SLOT_OUTPUT);
        helper.assertTrue(output.is(ModItems.MISSILE_CUSTOM.get()), "Assembly did not emit a custom missile");
        CustomMissileData assembled = CustomMissileData.fromStack(output).orElse(null);
        helper.assertTrue(assembled != null && assembled.resolve().valid(),
                "Assembly output lost its validated, versioned component data");
        helper.assertTrue(resumed.getEnergyStored() == 0L,
                "Assembly did not consume the configured 5,000 FE/HE build cost");
        for (int slot = MissileAssemblyBlockEntity.SLOT_CHIP;
             slot <= MissileAssemblyBlockEntity.SLOT_THRUSTER; slot++) {
            helper.assertTrue(resumed.getInventory().getStackInSlot(slot).isEmpty(),
                    "Assembly left a consumed component in slot " + slot);
        }
        helper.succeed();
    }

    /** Exact regression for the player-reported size-15 N2/solid configuration. */
    @GameTest(template = "empty", timeoutTicks = 80)
    public static void size15N2MissileAssemblesWithoutOptionalFins(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.MACHINE_MISSILE_ASSEMBLY.get());
        MissileAssemblyBlockEntity assembly =
                (MissileAssemblyBlockEntity) helper.getBlockEntity(position);
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_CHIP,
                partStack("mp_c_5"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_WARHEAD,
                partStack("mp_warhead_15_n2"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_FUSELAGE,
                partStack("mp_fuselage_15_solid"));
        assembly.getInventory().setStackInSlot(MissileAssemblyBlockEntity.SLOT_THRUSTER,
                partStack("mp_thruster_15_solid"));
        assembly.setEnergyStored(MissileAssemblyBlockEntity.BUILD_TICKS
                * MissileAssemblyBlockEntity.ENERGY_PER_TICK);

        CustomMissileData expected = new CustomMissileData(
                id("mp_c_5"),
                id("mp_warhead_15_n2"),
                id("mp_fuselage_15_solid"),
                null,
                id("mp_thruster_15_solid"));
        CustomMissileData.ValidationResult validation = assembly.validateInputs();
        helper.assertTrue(validation.valid(),
                "L5 + size-15 N2 + size-15 solid fuselage/thruster was rejected: "
                        + validation.status());
        helper.assertTrue(validation.data().equals(expected),
                "Assembler did not preserve the exact four selected component IDs");
        helper.assertTrue(validation.resolved().payload()
                        == MissilePartDefinition.PayloadType.N2,
                "Size-15 N2 warhead resolved to the wrong payload");
        helper.assertTrue(validation.resolved().fuel()
                        == MissilePartDefinition.FuelType.SOLID,
                "Size-15 solid airframe resolved to the wrong fuel");
        helper.assertTrue(assembly.stabilityState() == -1,
                "The optional fins slot was treated as required");
        helper.assertTrue(assembly.canBuild(),
                "Authoritative assembly state hid the build action for a valid stack");
        helper.assertTrue(assembly.startBuild(),
                "Valid size-15 N2 missile build did not start");

        for (int tick = 0; tick < MissileAssemblyBlockEntity.BUILD_TICKS; tick++) {
            MissileAssemblyBlockEntity.serverTick(helper.getLevel(), assembly.getBlockPos(),
                    assembly.getBlockState(), assembly);
        }

        ItemStack output = assembly.getInventory()
                .getStackInSlot(MissileAssemblyBlockEntity.SLOT_OUTPUT);
        helper.assertTrue(output.is(ModItems.MISSILE_CUSTOM.get()),
                "Size-15 N2 build did not produce a custom missile");
        helper.assertTrue(CustomMissileData.fromStack(output).filter(expected::equals).isPresent(),
                "Size-15 N2 output lost or changed its component data");
        helper.assertTrue(assembly.getInventory()
                        .getStackInSlot(MissileAssemblyBlockEntity.SLOT_FINS).isEmpty(),
                "Assembler materialized an item in the optional fins slot");
        for (int slot : new int[] {
                MissileAssemblyBlockEntity.SLOT_CHIP,
                MissileAssemblyBlockEntity.SLOT_WARHEAD,
                MissileAssemblyBlockEntity.SLOT_FUSELAGE,
                MissileAssemblyBlockEntity.SLOT_THRUSTER}) {
            helper.assertTrue(assembly.getInventory().getStackInSlot(slot).isEmpty(),
                    "Size-15 N2 assembly left a consumed component in slot " + slot);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void everyFixedLaunchableHasAnEntityAndStableMachineRecipe(GameTestHelper helper) {
        Map<Item, EntityType<? extends MissileBaseEntity>> launchables =
                LaunchPadBaseBlockEntity.registeredLaunchables();
        helper.assertTrue(launchables.size() == 30,
                "Expected 30 registered launch items including compatibility aliases and custom missile, got "
                        + launchables.size());
        helper.assertTrue(launchables.get(ModItems.MISSILE_ABM.get())
                        == launchables.get(ModItems.MISSILE_ANTI_BALLISTIC.get()),
                "Canonical anti-ballistic ID and published compatibility ID do not share one entity type");

        RecipeManager recipes = helper.getLevel().getRecipeManager();
        for (Map.Entry<Item, EntityType<? extends MissileBaseEntity>> entry : launchables.entrySet()) {
            Item item = entry.getKey();
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            helper.assertTrue(item instanceof MissileItem, "Non-missile item is registered on launch pads: " + itemId);
            helper.assertTrue(entry.getValue().create(helper.getLevel()) != null,
                    "Launch mapping cannot instantiate its entity: " + itemId);

            if (item == ModItems.MISSILE_CUSTOM.get()) {
                helper.assertTrue(ModBlocks.MACHINE_MISSILE_ASSEMBLY.isPresent(),
                        "Custom missile has no assembly-machine production path");
                continue;
            }
            if (item == ModItems.MISSILE_STRONG.get()) {
                boolean arcRecipe = ArcWelderRecipes.recipes.stream()
                        .anyMatch(recipe -> recipe.output.is(item));
                helper.assertTrue(arcRecipe, "Strong missile lost its arc-welder production recipe");
                continue;
            }

            Recipe<?> raw = recipes.byKey(itemId).orElse(null);
            helper.assertTrue(raw instanceof AssemblerRecipe,
                    "Fixed missile lost its assembler recipe: " + itemId);
            helper.assertTrue(raw.getResultItem(helper.getLevel().registryAccess()).is(item),
                    "Fixed missile recipe output mismatch: " + itemId);
        }
        helper.assertFalse(((MissileItem) ModItems.MISSILE_DOOMSDAY_RUSTED.get()).launchable,
                "Rusted doomsday display item became launchable");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void projectePermissivePolicyOptsInOnlyDeterministicFixedMissiles(GameTestHelper helper) {
        TagKey<Item> permissive = TagKey.create(Registries.ITEM, id("projecte_permissive_emc"));
        Map<Item, EntityType<? extends MissileBaseEntity>> launchables =
                LaunchPadBaseBlockEntity.registeredLaunchables();
        int fixedMissiles = 0;
        for (Item item : launchables.keySet()) {
            if (item == ModItems.MISSILE_CUSTOM.get()) continue;
            ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
            helper.assertTrue(new ItemStack(item).is(permissive),
                    "Deterministic fixed missile is missing from ProjectE permissive policy: " + itemId);
            fixedMissiles++;
        }
        helper.assertTrue(fixedMissiles == 29,
                "ProjectE permissive coverage expected 29 fixed missile IDs, got " + fixedMissiles);
        for (Map.Entry<String, ? extends dev.architectury.registry.registries.RegistrySupplier<Item>> entry
                : ModItems.MISSILE_PART_ITEMS.entrySet()) {
            helper.assertTrue(new ItemStack(entry.getValue().get()).is(permissive),
                    "Deterministic missile part is missing from ProjectE permissive policy: "
                            + entry.getKey());
        }
        helper.assertFalse(new ItemStack(ModItems.MISSILE_CUSTOM.get()).is(permissive),
                "NBT-bearing custom missile must never receive a generic EMC conversion");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void launchPadUsesServerPersistedDesignatorCoordinates(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.LAUNCH_PAD.get());
        LaunchPadBlockEntity pad = (LaunchPadBlockEntity) helper.getBlockEntity(position);
        ItemStack designator = new ItemStack(ModItems.DESIGNATOR.get());
        int targetX = pad.getBlockPos().getX() + 240;
        int targetZ = pad.getBlockPos().getZ() - 160;
        designator.getOrCreateTag().putInt("xCoord", targetX);
        designator.getOrCreateTag().putInt("zCoord", targetZ);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE,
                new ItemStack(ModItems.MISSILE_TEST.get()));
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_DESIGNATOR, designator);
        pad.setEnergyStored(75_000L);

        helper.assertTrue(pad.launchFromDesignator(),
                "Powered solid-fuel launch pad rejected a ready server-side designator");
        List<MissileBaseEntity> spawned = helper.getLevel().getEntitiesOfClass(
                MissileBaseEntity.class, new AABB(pad.getBlockPos()).inflate(8));
        helper.assertTrue(spawned.size() == 1, "Designator launch did not create exactly one missile");
        MissileBaseEntity missile = spawned.get(0);
        helper.assertTrue(missile.getTargetX() == targetX && missile.getTargetZ() == targetZ,
                "Missile target did not match persisted designator X/Z");
        helper.assertTrue(pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_DESIGNATOR)
                        .getTag().getInt("xCoord") == targetX,
                "Launch mutated or consumed the reusable designator");
        MissileFlightSavedData.get(helper.getLevel().getServer()).abort(helper.getLevel(), missile.getUUID());
        missile.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void launchPadConsumesRealFeFuelAndOxidizer(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.LAUNCH_PAD.get());
        LaunchPadBlockEntity pad = (LaunchPadBlockEntity) helper.getBlockEntity(position);
        CustomMissileData data = validKeroseneCustomMissile();
        helper.assertTrue(data.resolve().valid(), "Known kerosene custom missile data did not resolve");
        ItemStack missileStack = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        data.writeToStack(missileStack);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, missileStack);
        pad.setEnergyStored(100_000L);
        pad.getTanks()[0].setTankType(ModFluids.KEROSENE.getSource());
        pad.getTanks()[1].setTankType(ModFluids.PEROXIDE.getSource());

        IFluidHandler fluids = pad.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                .orElseThrow(() -> new AssertionError("Launch pad did not expose its Forge fluid capability"));
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 10_000),
                        IFluidHandler.FluidAction.EXECUTE) == 2_500,
                "Launch pad did not stop kerosene transfer at the custom missile's demand");
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 10_000),
                        IFluidHandler.FluidAction.EXECUTE) == 0,
                "Launch pad accepted excess kerosene after the custom missile was full");
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.PEROXIDE.getSource(), 10_000),
                        IFluidHandler.FluidAction.EXECUTE) == 2_500,
                "Launch pad did not stop peroxide transfer at the custom missile's demand");
        helper.assertTrue(pad.canLaunch(), "Fully powered and fueled launch pad was not ready");

        helper.assertTrue(pad.launchToCoordinate(pad.getBlockPos().getX() + 80, pad.getBlockPos().getZ()),
                "Launch pad refused a valid server-authoritative coordinate launch");
        helper.assertTrue(pad.getEnergyStored() == 25_000L, "Launch did not consume exactly 75,000 FE/HE");
        helper.assertTrue(pad.getTanks()[0].getFluidAmountMb() == 0
                        && pad.getTanks()[1].getFluidAmountMb() == 0,
                "Launch did not consume the required fuel and oxidizer");
        helper.assertTrue(pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE).isEmpty(),
                "Launch did not consume exactly one missile item");

        List<MissileBaseEntity> spawned = helper.getLevel().getEntitiesOfClass(
                MissileBaseEntity.class, new AABB(pad.getBlockPos()).inflate(8));
        helper.assertTrue(spawned.size() == 1 && spawned.get(0) instanceof CustomMissileEntity,
                "Launch did not spawn exactly one configured custom missile entity");
        MissileBaseEntity missile = spawned.get(0);
        MissileFlightSavedData flights = MissileFlightSavedData.get(helper.getLevel().getServer());
        helper.assertTrue(flights.find(missile.getUUID())
                        .map(record -> record.phase() == MissileFlightSavedData.Phase.ACTIVE).orElse(false),
                "Launch was not recorded as an active persistent flight");
        flights.abort(helper.getLevel(), missile.getUUID());
        missile.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void launchPadPartiallyDrainsHbmBarrelsToCustomMissileDemand(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.LAUNCH_PAD.get());
        LaunchPadBlockEntity pad = (LaunchPadBlockEntity) helper.getBlockEntity(position);
        ItemStack missile = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        validKeroseneCustomMissile().writeToStack(missile);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, missile);

        ItemStack keroseneBarrel = new ItemStack(ModItems.FLUID_BARREL.get());
        FluidBarrelItem.setFluid(keroseneBarrel,
                dev.architectury.fluid.FluidStack.create(ModFluids.KEROSENE.getSource(), 16_000));
        helper.assertTrue(pad.canPlaceItem(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, keroseneBarrel),
                "Launch pad rejected an HBM barrel containing custom-missile kerosene");
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, keroseneBarrel);
        LaunchPadBlockEntity.tick(helper.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);

        helper.assertTrue(pad.getTanks()[0].getFluidAmountMb() == 2_500,
                "HBM barrel overfilled or underfilled the custom missile kerosene demand");
        ItemStack keroseneRemainder = pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN);
        helper.assertTrue(FluidBarrelItem.getFluid(keroseneRemainder).getAmount() == 13_500,
                "Partial HBM barrel transfer lost or duplicated kerosene");

        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, ItemStack.EMPTY);
        ItemStack peroxideBarrel = new ItemStack(ModItems.FLUID_BARREL.get());
        FluidBarrelItem.setFluid(peroxideBarrel,
                dev.architectury.fluid.FluidStack.create(ModFluids.PEROXIDE.getSource(), 16_000));
        helper.assertTrue(pad.canPlaceItem(LaunchPadBaseBlockEntity.SLOT_OXIDIZER_IN, peroxideBarrel),
                "Launch pad rejected an HBM barrel containing the required peroxide oxidizer");
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_OXIDIZER_IN, peroxideBarrel);
        LaunchPadBlockEntity.tick(helper.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);

        helper.assertTrue(pad.getTanks()[1].getFluidAmountMb() == 2_500,
                "HBM barrel overfilled or underfilled the custom missile oxidizer demand");
        ItemStack peroxideRemainder = pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_OXIDIZER_IN);
        helper.assertTrue(FluidBarrelItem.getFluid(peroxideRemainder).getAmount() == 13_500,
                "Partial HBM barrel transfer lost or duplicated peroxide");
        pad.setEnergyStored(100_000L);
        helper.assertTrue(pad.hasFuel(), "Demand-filled kerosene custom missile did not become launchable");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void launchPadLoadsTaggedSolidPropellantForCustomMissiles(GameTestHelper helper) {
        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.LAUNCH_PAD.get());
        LaunchPadBlockEntity pad = (LaunchPadBlockEntity) helper.getBlockEntity(position);
        CustomMissileData data = validSolidCustomMissile();
        helper.assertTrue(data.resolve().valid(), "Known solid custom missile data did not resolve");
        ItemStack missile = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        data.writeToStack(missile);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, missile);
        pad.setEnergyStored(100_000L);

        ItemStack propellant = new ItemStack(ModItems.ROCKET_FUEL.get(), 10);
        helper.assertTrue(propellant.is(ModTags.Items.MISSILE_SOLID_FUELS),
                "Missile Solid Propellant is absent from the launch-pad input contract");
        helper.assertFalse(new ItemStack(ModItems.SOLID_FUEL.get()).is(ModTags.Items.MISSILE_SOLID_FUELS),
                "Industrial solid-fuel precursor was mislabeled as finished missile propellant");
        helper.assertTrue(pad.canPlaceItem(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, propellant),
                "Launch-pad menu/automation rejected valid solid propellant");
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, propellant);
        for (int tick = 0; tick < 10; tick++) {
            LaunchPadBlockEntity.tick(helper.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);
        }
        helper.assertTrue(pad.getSolidFuel() == 2_500,
                "Launch pad did not load 250 units from each propellant item");
        helper.assertTrue(pad.hasFuel(), "Solid custom missile remained unfueled after loading its full capacity");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mekanismPortableTankPartiallyFuelsCustomMissilePad(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectMekanism")) {
            helper.succeed();
            return;
        }
        helper.assertTrue(ModList.get().isLoaded("mekanism"), "Mekanism compatibility runtime was not loaded");
        Item tankItem = BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("mekanism", "ultimate_fluid_tank"));
        helper.assertFalse(tankItem == Items.AIR, "Mekanism Ultimate Fluid Tank item is not registered");
        ItemStack portableTank = new ItemStack(tankItem);
        IFluidHandlerItem portableHandler = portableTank.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                .orElseThrow(() -> new AssertionError("Mekanism tank exposed no Forge fluid-item capability"));
        int portableCapacity = portableHandler.getTankCapacity(0);
        helper.assertTrue(portableCapacity > LaunchPadBaseBlockEntity.TANK_CAPACITY_MB,
                "Mekanism test tank is not larger than the launch pad");
        int filled = portableHandler.fill(new FluidStack(ModFluids.KEROSENE.getSource(), portableCapacity),
                IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled > LaunchPadBaseBlockEntity.TANK_CAPACITY_MB,
                "Mekanism tank could not hold an oversized kerosene load");
        portableTank = portableHandler.getContainer();

        BlockPos position = new BlockPos(0, 1, 0);
        helper.setBlock(position, ModBlocks.LAUNCH_PAD.get());
        LaunchPadBlockEntity pad = (LaunchPadBlockEntity) helper.getBlockEntity(position);
        ItemStack missile = new ItemStack(ModItems.MISSILE_CUSTOM.get());
        validKeroseneCustomMissile().writeToStack(missile);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, missile);
        helper.assertTrue(pad.canLoadFluidContainer(portableTank, 0),
                "Launch pad rejected a Mekanism tank containing the correct custom-missile fuel");
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN, portableTank);
        LaunchPadBlockEntity.tick(helper.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);

        int missileDemand = (int) Math.ceil(validKeroseneCustomMissile().resolve().resolved().fuelCapacity());
        helper.assertTrue(pad.getTanks()[0].getFluidAmountMb() == missileDemand,
                "Oversized Mekanism tank did not stop at the custom missile's kerosene demand");
        ItemStack remainder = pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_IN);
        IFluidHandlerItem remainderHandler = remainder.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                .orElseThrow(() -> new AssertionError("Partially drained Mekanism tank lost its capability"));
        FluidStack remaining = remainderHandler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        helper.assertTrue(remaining.getAmount() == filled - missileDemand,
                "Launch pad lost or duplicated fluid during partial Mekanism transfer");
        helper.assertTrue(pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_FUEL_OUT).isEmpty(),
                "Partially filled Mekanism tank was incorrectly moved to the empty-container slot");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void nuclearEntityBlastRespectsHardenedCoverButNotAnOrdinaryHouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        BlockPos exposedOrigin = helper.absolutePos(new BlockPos(0, 100, 0));
        Zombie exposed = spawnStationaryZombie(helper, new BlockPos(2, 100, 0));
        ExplosionNukeGeneric.dealDamage(level,
                exposedOrigin.getX() + 0.5D, exposedOrigin.getY() + 0.5D,
                exposedOrigin.getZ() + 0.5D, 6D, 250F);
        helper.assertFalse(exposed.isAlive(),
                "An unshielded mob survived the near-field nuclear pressure wave");

        BlockPos houseCenter = new BlockPos(2, 100, 8);
        for (int x = houseCenter.getX() - 1; x <= houseCenter.getX() + 1; x++) {
            for (int y = houseCenter.getY() - 1; y <= houseCenter.getY() + 2; y++) {
                for (int z = houseCenter.getZ() - 1; z <= houseCenter.getZ() + 1; z++) {
                    boolean shell = x == houseCenter.getX() - 1 || x == houseCenter.getX() + 1
                            || y == houseCenter.getY() - 1 || y == houseCenter.getY() + 2
                            || z == houseCenter.getZ() - 1 || z == houseCenter.getZ() + 1;
                    if (shell) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS);
                }
            }
        }
        Zombie houseVictim = spawnStationaryZombie(helper, houseCenter);
        BlockPos houseOrigin = helper.absolutePos(new BlockPos(0, 100, 8));
        ExplosionNukeGeneric.dealDamage(level,
                houseOrigin.getX() + 0.5D, houseOrigin.getY() + 0.5D,
                houseOrigin.getZ() + 0.5D, 6D, 250F);
        helper.assertFalse(houseVictim.isAlive(),
                "One ordinary stone-brick house completely cancelled a near-field nuclear blast");

        BlockPos openOrigin = helper.absolutePos(new BlockPos(0, 120, 0));
        Zombie open = spawnStationaryZombie(helper, new BlockPos(4, 120, 0));
        float openInitialHealth = open.getHealth();
        ExplosionNukeGeneric.dealDamage(level,
                openOrigin.getX() + 0.5D, openOrigin.getY() + 0.5D,
                openOrigin.getZ() + 0.5D, 8D, 10F);
        float openDamage = openInitialHealth - open.getHealth();
        helper.assertTrue(open.isAlive() && openDamage > 0F,
                "Open spherical-damage fixture did not receive a survivable blast dose");

        BlockPos shieldedPosition = new BlockPos(4, 120, 16);
        for (int x = 1; x <= 3; x++) {
            for (int y = 119; y <= 122; y++) {
                for (int z = 15; z <= 17; z++) {
                    helper.setBlock(new BlockPos(x, y, z), ModBlocks.CONCRETE_SUPER.get());
                }
            }
        }
        Zombie shielded = spawnStationaryZombie(helper, shieldedPosition);
        float shieldedInitialHealth = shielded.getHealth();
        BlockPos shieldedOrigin = helper.absolutePos(new BlockPos(0, 120, 16));
        ExplosionNukeGeneric.dealDamage(level,
                shieldedOrigin.getX() + 0.5D, shieldedOrigin.getY() + 0.5D,
                shieldedOrigin.getZ() + 0.5D, 8D, 10F);
        float shieldedDamage = shieldedInitialHealth - shielded.getHealth();
        helper.assertTrue(shielded.isAlive(),
                "Spherical-damage comparison fixture received an unexpectedly lethal dose");
        helper.assertTrue(shieldedDamage == 0F,
                "An intact Super Concrete barrier leaked damage to a covered mob");
        helper.assertFalse(shielded.isOnFire(),
                "Low-dose spherical blast unexpectedly ignited the comparison mob");
        open.discard();
        shielded.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void nuclearThermalPulseIgnitesSurvivorsAndVaporizesNearFieldMobs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        BlockPos ignitionOrigin = helper.absolutePos(new BlockPos(0, 180, 0));
        Zombie survivor = spawnStationaryZombie(helper, new BlockPos(2, 180, 0));
        ExplosionNukeGeneric.dealDamage(level,
                ignitionOrigin.getX() + 0.5D, ignitionOrigin.getY() + 0.5D,
                ignitionOrigin.getZ() + 0.5D, 6D, 12F);
        helper.assertTrue(survivor.isAlive(),
                "Thermal ignition fixture killed the mob before fire could be observed");
        helper.assertTrue(survivor.isOnFire(),
                "A directly exposed nuclear-blast survivor was not ignited");
        survivor.discard();

        BlockPos vaporizationOrigin = helper.absolutePos(new BlockPos(16, 180, 0));
        Zombie vaporized = spawnStationaryZombie(helper, new BlockPos(18, 180, 0));
        ExplosionNukeGeneric.dealDamage(level,
                vaporizationOrigin.getX() + 0.5D, vaporizationOrigin.getY() + 0.5D,
                vaporizationOrigin.getZ() + 0.5D, 6D, 250F);
        helper.assertTrue(vaporized.isRemoved(),
                "An extreme near-field nuclear thermal pulse did not vaporize the mob");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void sphereBlastKillsImmediatelyAndFinalSweepCatchesLateMobs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ExplosionService service = ExplosionService.get(level.getServer());
        BlockPos center = helper.absolutePos(new BlockPos(0, 100, 0));

        for (int x = 1; x <= 2; x++) {
            for (int y = 99; y <= 102; y++) {
                for (int z = -1; z <= 1; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS);
                }
            }
        }
        Zombie initialVictim = spawnStationaryZombie(helper, new BlockPos(4, 100, 0));
        initialVictim.setNoGravity(true);
        UUID jobId = service.enqueueScenario(level, id("fat_man_reveal_gametest"), center, 6,
                true, false, false, false, -1,
                false, false, true, BombEffectProfile.STANDARD);
        ExplosionJob liveJob = service.find(jobId).orElseThrow(AssertionError::new);

        helper.assertFalse(initialVictim.isAlive(),
                "An ordinary wall cancelled the initial blast snapshot");
        ExplosionJob restored = ExplosionJob.load(liveJob.save());
        helper.assertTrue(restored.entityDamage(),
                "Active crater job lost its final entity-damage contract during serialization");
        helper.assertTrue(restored.deliveredEntityDamage(initialVictim.getUUID()) > 0F,
                "Active crater job did not persist its per-entity blast ledger");

        Zombie lateArrival = spawnStationaryZombie(helper, new BlockPos(4, 100, 0));
        lateArrival.setNoGravity(true);
        helper.assertTrue(lateArrival.isAlive(),
                "Late-arrival fixture was damaged before the final catch-up sweep");

        helper.succeedWhen(() -> {
            helper.assertTrue(service.find(jobId).isEmpty(),
                    "Crater-removal job did not complete under the shared budget");
            helper.assertFalse(lateArrival.isAlive(),
                    "Final spherical catch-up sweep missed a mob loaded during crater removal");
            helper.assertTrue(level.getBlockState(center.offset(1, 0, 0)).isAir(),
                    "Crater did not remove the temporary shielding wall");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void distantSimultaneousBombsDamageAndAdvanceIndependently(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ExplosionService service = ExplosionService.get(level.getServer());
        BlockPos firstCenter = helper.absolutePos(new BlockPos(0, 140, 0));
        BlockPos secondCenter = helper.absolutePos(new BlockPos(48, 140, 0));
        level.setBlock(firstCenter, Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(secondCenter, Blocks.STONE.defaultBlockState(), 3);
        Zombie firstVictim = spawnStationaryZombie(helper, new BlockPos(3, 140, 0));
        Zombie secondVictim = spawnStationaryZombie(helper, new BlockPos(51, 140, 0));

        UUID firstId = service.enqueueScenario(level, id("first_distant_bomb_gametest"), firstCenter, 10,
                true, false, false, false, -1,
                false, false, true, BombEffectProfile.STANDARD);
        UUID secondId = service.enqueueScenario(level, id("second_distant_bomb_gametest"), secondCenter, 10,
                true, false, false, false, -1,
                false, false, true, BombEffectProfile.STANDARD);
        ExplosionJob firstJob = service.find(firstId).orElseThrow(AssertionError::new);
        ExplosionJob secondJob = service.find(secondId).orElseThrow(AssertionError::new);
        helper.assertFalse(firstVictim.isAlive(),
                "First distant bomb did not apply its own immediate blast");
        helper.assertFalse(secondVictim.isAlive(),
                "Second distant bomb was suppressed by the already-active first crater");

        // Two manual scheduler passes exercise the rotating start index even
        // on a slow/JIT-cold tick where the wall-clock cap admits only one job.
        service.tick(level.getServer());
        service.tick(level.getServer());
        helper.assertTrue(firstJob.cursor() > 0L && secondJob.cursor() > 0L,
                "One distant explosion job starved the other under the shared time budget");

        helper.succeedWhen(() -> {
            helper.assertTrue(service.find(firstId).isEmpty() && service.find(secondId).isEmpty(),
                    "Distant simultaneous crater jobs did not both complete");
            helper.assertTrue(level.getBlockState(firstCenter).isAir()
                            && level.getBlockState(secondCenter).isAir(),
                    "Only one of the distant bomb centers was removed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void nuclearBlastAndNuclearAtmosphereDoNotCreateSunFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(0, 2, 0));
        Zombie zombie = spawnStationaryZombie(helper, new BlockPos(2, 2, 0));
        float health = zombie.getHealth();
        ExplosionNukeGeneric.dealDamage(level,
                center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D, 8D, 1F);
        helper.assertTrue(zombie.getHealth() < health, "Nuclear shockwave test did not reach the mob");
        helper.assertFalse(zombie.isOnFire(), "Nuclear shockwave directly ignited the surviving mob");

        ExplosionService service = ExplosionService.get(level.getServer());
        BombDefinition customDefinition = BombDefinitionManager.require(id("custom_nuke"));
        SimpleContainer conventionalParts = new SimpleContainer(customDefinition.slotCount());
        conventionalParts.setItem(0, new ItemStack(Items.GUNPOWDER));
        BombDefinition.Evaluation conventionalEvaluation = customDefinition.evaluate(conventionalParts);
        UUID conventionalCustom = service.enqueue(level, customDefinition, center.offset(32, 0, 0),
                conventionalEvaluation);
        ExplosionJob conventionalJob = service.find(conventionalCustom).orElseThrow(AssertionError::new);
        helper.assertFalse(conventionalJob.nuclearAtmosphere(),
                "TNT-only Custom Nuke was mislabeled as a nuclear-winter source");
        helper.assertFalse(ExplosionJob.load(conventionalJob.save()).nuclearAtmosphere(),
                "Non-nuclear Custom Nuke identity changed during job serialization");
        service.cancel(conventionalCustom);

        SimpleContainer nuclearParts = new SimpleContainer(customDefinition.slotCount());
        nuclearParts.setItem(0, new ItemStack(ModItems.CUSTOM_TNT.get(), 2));
        nuclearParts.setItem(1, new ItemStack(ModItems.CUSTOM_NUKE.get(), 4));
        BombDefinition.Evaluation nuclearEvaluation = customDefinition.evaluate(nuclearParts);
        UUID nuclearCustom = service.enqueue(level, customDefinition, center.offset(40, 0, 0),
                nuclearEvaluation);
        ExplosionJob nuclearJob = service.find(nuclearCustom).orElseThrow(AssertionError::new);
        helper.assertTrue(nuclearJob.nuclearAtmosphere(),
                "Nuclear-loaded Custom Nuke did not create nuclear-winter identity");
        helper.assertTrue(ExplosionJob.load(nuclearJob.save()).nuclearAtmosphere(),
                "Nuclear Custom Nuke identity was lost during job serialization");
        service.cancel(nuclearCustom);

        UUID active = service.enqueue(level, id("gadget"), center, 8,
                false, false, false, 2, false);
        helper.assertTrue(NuclearWinterSunlight.suppressesSunBurn(zombie),
                "Active nuclear blast zone did not suppress vanilla sunlight ignition");
        service.cancel(active);

        UUID completed = service.enqueue(level, id("n2_mine"), center, 3,
                false, false, true, -1, false);
        for (int attempt = 0; attempt < 16 && service.find(completed).isPresent(); attempt++) {
            service.tick(level.getServer());
        }
        helper.assertTrue(service.find(completed).isEmpty(),
                "Clean nuclear blast did not finish inside the test work budget");
        helper.assertTrue(NuclearWinterSunlight.suppressesSunBurn(zombie),
                "Completed clean nuclear blast zone forgot its nuclear-winter sunlight rule");
        ExplosionService reloadedService = ExplosionService.load(service.save(new CompoundTag()));
        helper.assertTrue(reloadedService.hasActiveNuclearAtmosphere(level, zombie.blockPosition()),
                "Completed nuclear-winter zone did not survive saved-data serialization");

        ChunkRadiationManager.setRadiation(level,
                zombie.getBlockX(), zombie.getBlockY(), zombie.getBlockZ(), 5F);
        helper.assertTrue(NuclearWinterSunlight.suppressesSunBurn(zombie),
                "Contaminated post-blast chunk did not suppress vanilla sunlight ignition");
        zombie.setSecondsOnFire(5);
        helper.assertTrue(zombie.isOnFire(),
                "Nuclear-winter rule incorrectly disabled real fire/lava/weapon ignition");
        zombie.clearFire();
        ChunkRadiationManager.setRadiation(level,
                zombie.getBlockX(), zombie.getBlockY(), zombie.getBlockZ(), 0F);
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void missileImpactIsClaimedExactlyOnceAndUsesExplosionService(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MissileTier1.MissileGeneric missile = new MissileTier1.MissileGeneric(
                ModEntities.MISSILE_GENERIC.get(), level);
        BlockPos start = helper.absolutePos(new BlockPos(0, 4, 0));
        missile.initLaunch(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D,
                start.getX() + 50, start.getZ());
        MissileFlightSavedData flights = MissileFlightSavedData.get(level.getServer());
        helper.assertTrue(flights.beginLaunch(level, missile, new ItemStack(ModItems.MISSILE_GENERIC.get())),
                "Could not create a persistent flight identity for impact test");
        helper.assertTrue(level.addFreshEntity(missile), "Could not add impact-test missile to server level");

        ExplosionService service = ExplosionService.get(level.getServer());
        Set<UUID> before = service.jobs().stream().map(ExplosionJob::id)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        int previousMaximum = ModClothConfig.get().maxWeaponRadius;
        try {
            ModClothConfig.get().maxWeaponRadius = 2;
            helper.assertTrue(invokeMissileDelivery(missile, start), "First missile impact claim was rejected");
            Set<UUID> afterFirst = service.jobs().stream().map(ExplosionJob::id)
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
            afterFirst.removeAll(before);
            helper.assertTrue(afterFirst.size() == 1,
                    "Fixed conventional impact did not enqueue exactly one persistent explosion job");
            helper.assertFalse(invokeMissileDelivery(missile, start),
                    "Duplicate missile entity delivered its payload a second time");
            Set<UUID> afterSecond = service.jobs().stream().map(ExplosionJob::id)
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
            afterSecond.removeAll(before);
            helper.assertTrue(afterSecond.equals(afterFirst),
                    "Duplicate impact created additional explosion jobs");
            helper.assertTrue(flights.find(missile.getUUID())
                            .map(record -> record.phase() == MissileFlightSavedData.Phase.COMPLETE).orElse(false),
                    "Completed impact was not made terminal in the persistent flight ledger");
            afterFirst.forEach(service::cancel);
        } finally {
            ModClothConfig.get().maxWeaponRadius = previousMaximum;
            missile.discard();
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_abm", template = "empty", timeoutTicks = 80)
    public static void antiBallisticMissileIgnoresStealthAndOtherAbms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(0, 20, 0));
        MissileFlightSavedData flights = MissileFlightSavedData.get(level.getServer());

        MissileStealthEntity stealth = new MissileStealthEntity(ModEntities.MISSILE_STEALTH.get(), level);
        stealth.initLaunch(origin.getX() + 4.5D, origin.getY(), origin.getZ() + 0.5D,
                origin.getX() + 100, origin.getZ());
        beginMissile(level, stealth, ModItems.MISSILE_STEALTH.get());

        MissileTier1.MissileGeneric visible = new MissileTier1.MissileGeneric(
                ModEntities.MISSILE_GENERIC.get(), level);
        visible.initLaunch(origin.getX() + 20.5D, origin.getY(), origin.getZ() + 0.5D,
                origin.getX() + 100, origin.getZ());
        beginMissile(level, visible, ModItems.MISSILE_GENERIC.get());

        MissileABMEntity otherAbm = new MissileABMEntity(ModEntities.MISSILE_ABM.get(), level);
        otherAbm.initLaunch(origin.getX() + 6.5D, origin.getY(), origin.getZ() + 0.5D,
                origin.getX(), origin.getZ());
        beginMissile(level, otherAbm, ModItems.MISSILE_ANTI_BALLISTIC.get());

        MissileABMEntity interceptor = new MissileABMEntity(ModEntities.MISSILE_ABM.get(), level);
        interceptor.initLaunch(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D,
                origin.getX(), origin.getZ());
        CompoundTag activated = new CompoundTag();
        interceptor.addAdditionalSaveData(activated);
        activated.putInt("ABMActivation", 40);
        interceptor.readAdditionalSaveData(activated);
        beginMissile(level, interceptor, ModItems.MISSILE_ANTI_BALLISTIC.get());

        interceptor.tick();
        helper.assertTrue(interceptor.tracking == visible,
                "ABM selected a closer stealth missile or another ABM instead of a radar-visible ballistic target");

        for (MissileBaseEntity missile : List.of(stealth, visible, otherAbm, interceptor)) {
            flights.abort(level, missile.getUUID());
            missile.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void satelliteCatalogUsesStableIdsAndMigratesPublishedGeraldSave(GameTestHelper helper) {
        Satellite.register();
        helper.assertTrue(Satellite.types().size() == 13,
                "Expected all thirteen legacy Soyuz satellite roles");

        SatelliteManager isolated = new SatelliteManager();
        UUID deployment = UUID.randomUUID();
        SatelliteManager.OrbitResult result = isolated.orbit(helper.getLevel(), 42,
                ModItems.SAT_LASER.get(), deployment, 0.5D, 600D, 0.5D);
        helper.assertTrue(result == SatelliteManager.OrbitResult.SUCCESS,
                "Death Ray payload could not enter isolated orbit");
        CompoundTag serialized = isolated.save(new CompoundTag());
        helper.assertTrue(serialized.getInt("dataVersion") == SatelliteManager.DATA_VERSION,
                "Orbital save omitted its data version");
        helper.assertTrue(serialized.toString().contains(Satellite.DEATH_RAY.toString()),
                "Orbital save used a class index instead of the stable Death Ray ID");
        SatelliteManager restored = SatelliteManager.load(serialized);
        helper.assertTrue(restored.getSatFromFreq(42) != null
                        && restored.getSatFromFreq(42).getRegistryId().equals(Satellite.DEATH_RAY),
                "Stable Death Ray type did not survive orbital serialization");

        CompoundTag old = new CompoundTag();
        old.putInt("satCount", 1);
        old.putInt("sat_id_0", 0);
        old.putInt("sat_freq_0", 77);
        CompoundTag gerald = new CompoundTag();
        gerald.putBoolean("used", true);
        old.put("sat_data_0", gerald);
        Satellite migrated = SatelliteManager.load(old).getSatFromFreq(77);
        helper.assertTrue(migrated != null && migrated.getRegistryId().equals(Satellite.HORIZONS),
                "Pre-versioned modern ID 0 was reinterpreted instead of migrating as Gerald");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void satelliteAdminCommandsListAndRemoveStableOrbitState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatelliteManager manager = SatelliteManager.get(level);
        int frequency = freeSatelliteFrequency(manager, 93_000);
        helper.assertTrue(manager.orbit(level, frequency, ModItems.SAT_RELAY.get(), UUID.randomUUID(),
                        0.5D, 600D, 0.5D) == SatelliteManager.OrbitResult.SUCCESS,
                "Satellite command fixture could not enter orbit");
        CommandSourceStack source = level.getServer().createCommandSourceStack()
                .withPermission(4).withSuppressedOutput();
        helper.assertTrue(executeCommand(source, "hbm satellite list") >= 1,
                "/hbm satellite list did not inspect persistent orbit state");
        helper.assertTrue(executeCommand(source, "hbm satellite remove " + frequency) == 1
                        && manager.getSatFromFreq(frequency) == null,
                "/hbm satellite remove did not mutate persistent orbit state");

        int legacyFrequency = freeSatelliteFrequency(manager, frequency);
        helper.assertTrue(manager.orbit(level, legacyFrequency, ModItems.SAT_RELAY.get(), UUID.randomUUID(),
                        0.5D, 600D, 0.5D) == SatelliteManager.OrbitResult.SUCCESS,
                "Legacy satellite command fixture could not enter orbit");
        helper.assertTrue(executeCommand(source,
                        "ntmsatellites descend " + legacyFrequency) == 1
                        && manager.getSatFromFreq(legacyFrequency) == null,
                "Legacy /ntmsatellites descend alias did not remove orbit state");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void everySoyuzPayloadAndControlHasAResolvedMachineRecipe(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        Map<Item, String> assembledPayloads = Map.ofEntries(
                Map.entry(ModItems.SAT_RELAY.get(), "satellite_relay"),
                Map.entry(ModItems.SAT_MINER.get(), "satellite_asteroid_miner"),
                Map.entry(ModItems.SAT_LUNAR_MINER.get(), "satellite_lunar_miner"),
                Map.entry(ModItems.SAT_PRECISION_LASER.get(), "satellite_precision_laser"),
                Map.entry(ModItems.SAT_DETECTOR.get(), "satellite_detector"),
                Map.entry(ModItems.SAT_RAY_SCAN.get(), "satellite_ray_scan"),
                Map.entry(ModItems.SAT_SCIENCE.get(), "satellite_science"),
                Map.entry(ModItems.SAT_GERALD.get(), "satellite_horizons_fallback"));

        for (Satellite.Type type : Satellite.types()) {
            String assemblerPath = assembledPayloads.get(type.payloadItem());
            if (assemblerPath != null) {
                Recipe<?> raw = recipes.byKey(id(assemblerPath)).orElse(null);
                helper.assertTrue(raw instanceof AssemblerRecipe,
                        "Satellite payload lost assembler recipe: " + type.id());
                helper.assertTrue(raw != null
                                && raw.getResultItem(helper.getLevel().registryAccess()).is(type.payloadItem()),
                        "Satellite assembler output mismatch: " + type.id());
            } else {
                ArcWelderRecipes.ArcWelderRecipe arc = ArcWelderRecipes.recipes.stream()
                        .filter(recipe -> recipe.output.is(type.payloadItem())).findFirst().orElse(null);
                helper.assertTrue(arc != null, "Satellite payload lost arc-welder recipe: " + type.id());
                helper.assertTrue(arc != null && java.util.Arrays.stream(arc.ingredients)
                                .allMatch(ingredient -> ingredient.ingredient().getItems().length > 0),
                        "Satellite arc-welder recipe has an unresolved material tag: " + type.id());
            }
        }

        Map<Item, String> infrastructure = Map.ofEntries(
                Map.entry(ModBlocks.STRUCT_SOYUZ_CORE.get().asItem(), "soyuzcore"),
                Map.entry(ModBlocks.SOYUZ_LAUNCHER.get().asItem(), "soyuz_launcher"),
                Map.entry(ModBlocks.DECO_SOYUZ_ROCKET.get().asItem(), "soyuz_rocket"),
                Map.entry(ModItems.MISSILE_SOYUZ_LANDER.get(), "soyuz_lander"),
                Map.entry(ModItems.SAT_BASE.get(), "satellite_base"),
                Map.entry(ModItems.SAT_CHIP.get(), "satellite_frequency_chip"),
                Map.entry(ModItems.SAT_DESIGNATOR.get(), "satellite_designator"),
                Map.entry(ModItems.SAT_COORD.get(), "satellite_coordinate_terminal"),
                Map.entry(ModItems.SAT_INTERFACE.get(), "satellite_status_interface"),
                Map.entry(ModBlocks.MACHINE_SATLINKER.get().asItem(), "satellite_linker"),
                Map.entry(ModBlocks.SAT_DOCK.get().asItem(), "satellite_cargo_dock"));
        infrastructure.forEach((output, path) -> {
            Recipe<?> raw = recipes.byKey(id(path)).orElse(null);
            helper.assertTrue(raw instanceof AssemblerRecipe,
                    "Soyuz infrastructure lost assembler recipe hbm_m:" + path);
            if (raw instanceof AssemblerRecipe recipe) {
                helper.assertTrue(recipe.getResultItem(helper.getLevel().registryAccess()).is(output),
                        "Soyuz infrastructure recipe output mismatch hbm_m:" + path);
                helper.assertTrue(recipe.getIngredients().stream()
                                .allMatch(ingredient -> ingredient.getItems().length > 0),
                        "Soyuz infrastructure recipe has an unresolved material tag hbm_m:" + path);
            }
        });
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void satelliteIdManagerCopiesAndRandomizesFrequencyOnce(GameTestHelper helper) {
        BlockPos relative = new BlockPos(0, 1, 0);
        helper.setBlock(relative, ModBlocks.MACHINE_SATLINKER.get());
        MachineSatLinkerBlockEntity linker =
                (MachineSatLinkerBlockEntity) helper.getBlockEntity(relative);
        ItemStack source = new ItemStack(ModItems.SAT_LASER.get());
        com.hbm_m.item.ISatChip.setFreqS(source, 12_345);
        ItemStack target = new ItemStack(ModItems.SAT_DESIGNATOR.get());
        ItemStack randomized = new ItemStack(ModItems.SAT_CHIP.get());
        linker.getInventory().setStackInSlot(MachineSatLinkerBlockEntity.SLOT_COPY_SOURCE, source);
        linker.getInventory().setStackInSlot(MachineSatLinkerBlockEntity.SLOT_COPY_TARGET, target);
        linker.getInventory().setStackInSlot(MachineSatLinkerBlockEntity.SLOT_RANDOMIZE, randomized);

        MachineSatLinkerBlockEntity.serverTick(helper.getLevel(), linker.getBlockPos(),
                linker.getBlockState(), linker);
        helper.assertTrue(com.hbm_m.item.ISatChip.getFreqS(target) == 12_345,
                "Satellite ID Manager did not copy payload frequency to its control");
        int assigned = com.hbm_m.item.ISatChip.getFreqS(randomized);
        helper.assertTrue(assigned >= SatelliteManager.MIN_FREQUENCY
                        && assigned <= SatelliteManager.MAX_FREQUENCY,
                "Satellite ID Manager assigned an out-of-range frequency");
        MachineSatLinkerBlockEntity.serverTick(helper.getLevel(), linker.getBlockPos(),
                linker.getBlockState(), linker);
        helper.assertTrue(com.hbm_m.item.ISatChip.getFreqS(randomized) == assigned,
                "Satellite ID Manager rerolled an item continuously instead of once");

        IItemHandler automation = linker.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH)
                .orElseThrow(() -> new AssertionError(
                        "Satellite ID Manager exposed no item automation capability"));
        helper.assertTrue(automation.getSlots() == MachineSatLinkerBlockEntity.SLOT_COUNT,
                "Satellite ID Manager automation exposed the wrong slot contract");
        helper.setBlock(relative, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void orbitalDeathRayWarnsThenSubmitsOneBoundedNoRadiationJob(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ModClothConfig config = ModClothConfig.get();
        boolean oldEnabled = config.enableOrbitalWeapons;
        int oldCharge = config.orbitalStrikeChargeTicks;
        int oldRadius = config.orbitalDeathRayRadius;
        int oldMaximum = config.maxWeaponRadius;
        OrbitalStrikeService strikes = OrbitalStrikeService.get(level.getServer());
        ExplosionService explosions = ExplosionService.get(level.getServer());
        UUID strikeId = null;
        try {
            config.enableOrbitalWeapons = true;
            config.orbitalStrikeChargeTicks = 2;
            config.orbitalDeathRayRadius = 40;
            config.maxWeaponRadius = 3;
            BlockPos target = helper.absolutePos(new BlockPos(0, 4, 0));
            level.setBlock(target, Blocks.STONE.defaultBlockState(), 3);
            strikeId = strikes.queue(level, OrbitalStrikeService.Kind.DEATH_RAY, target);
            helper.assertTrue(strikeId != null, "Death Ray warning phase was not queued");

            OrbitalStrikeService restored = OrbitalStrikeService.load(strikes.save(new CompoundTag()));
            UUID finalStrikeId = strikeId;
            helper.assertTrue(restored.strikes().stream().anyMatch(strike -> strike.id().equals(finalStrikeId)
                            && strike.remainingTicks() == 2),
                    "Death Ray warning phase did not survive serialization");

            strikes.tick(level.getServer());
            helper.assertTrue(explosions.find(strikeId).isEmpty(),
                    "Death Ray detonated before its warning beam completed");
            strikes.tick(level.getServer());
            ExplosionJob job = explosions.find(strikeId).orElseThrow(() ->
                    new AssertionError("Death Ray did not submit to the shared explosion service"));
            helper.assertTrue(job.radius() == 3, "Death Ray bypassed maxWeaponRadius");
            helper.assertFalse(job.fallout() || job.radiation() || job.emp(),
                    "Legacy no-radiation Death Ray gained nuclear secondary hazards");
            helper.assertTrue(job.payloadId().equals(id("orbital_death_ray")),
                    "Death Ray submitted the wrong payload identity");
        } finally {
            if (strikeId != null) {
                strikes.cancel(level.getServer(), strikeId);
                explosions.cancel(strikeId);
            }
            config.enableOrbitalWeapons = oldEnabled;
            config.orbitalStrikeChargeTicks = oldCharge;
            config.orbitalDeathRayRadius = oldRadius;
            config.maxWeaponRadius = oldMaximum;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void horizonsMeteorUsesClampedPersistentSurfaceJob(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ModClothConfig config = ModClothConfig.get();
        int oldMaximum = config.maxWeaponRadius;
        ExplosionService explosions = ExplosionService.get(level.getServer());
        TomEntity meteor = null;
        try {
            config.maxWeaponRadius = 3;
            BlockPos floorRelative = new BlockPos(1, 0, 0);
            BlockPos floor = helper.absolutePos(floorRelative);
            helper.setBlock(floorRelative, Blocks.STONE);
            meteor = ModEntities.TOM_METEOR.get().create(level);
            helper.assertTrue(meteor != null, "Horizons meteor entity could not be created");
            meteor.setPos(floor.getX() + 0.5D, floor.getY() + 1.1D, floor.getZ() + 0.5D);
            helper.assertTrue(level.addFreshEntity(meteor), "Horizons meteor could not enter the world");
            meteor.tick();

            ExplosionJob job = explosions.find(meteor.getUUID()).orElseThrow(() ->
                    new AssertionError("Horizons impact bypassed the shared explosion service"));
            helper.assertTrue(job.radius() == 3, "Horizons impact bypassed maxWeaponRadius");
            helper.assertTrue(job.effectProfile() == BombEffectProfile.HORIZONS,
                    "Horizons impact lost its tektite/lava crater profile");
            helper.assertTrue(job.totalCandidates() == 49L,
                    "Horizons impact regressed to an impractical cubic crater cursor");
            helper.assertFalse(job.fallout() || job.radiation() || job.emp(),
                    "Legacy Horizons meteor gained nuclear secondary hazards");
        } finally {
            if (meteor != null) {
                explosions.cancel(meteor.getUUID());
                meteor.discard();
            }
            config.maxWeaponRadius = oldMaximum;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void soyuzLauncherRequiresAndConsumesFeKeroseneAndOxygenAtomically(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos relative = new BlockPos(0, 1, 0);
        helper.setBlock(relative, ModBlocks.SOYUZ_LAUNCHER.get());
        SoyuzLauncherBlockEntity launcher = (SoyuzLauncherBlockEntity) helper.getBlockEntity(relative);
        SatelliteManager manager = SatelliteManager.get(level);
        int frequency = freeSatelliteFrequency(manager, 91_000);

        ItemStack payload = new ItemStack(ModItems.SAT_LASER.get());
        com.hbm_m.item.ISatChip.setFreqS(payload, frequency);
        launcher.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_ROCKET,
                new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
        launcher.getInventory().setStackInSlot(SoyuzLauncherBlockEntity.SLOT_SATELLITE, payload);

        IEnergyStorage externalEnergy = launcher.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH)
                .orElseThrow(() -> new AssertionError("Soyuz launcher exposed no Forge Energy capability"));
        while (launcher.getEnergyStored() < launcher.getPowerRequired()) {
            int accepted = externalEnergy.receiveEnergy(10_000, false);
            helper.assertTrue(accepted > 0, "Soyuz launcher stopped accepting FE before launch power");
        }
        IFluidHandler fluids = launcher.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH)
                .orElseThrow(() -> new AssertionError("Soyuz launcher exposed no Forge fluid capability"));
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(), 128_000),
                        IFluidHandler.FluidAction.EXECUTE) == 128_000,
                "Soyuz launcher rejected kerosene automation");
        helper.assertFalse(launcher.canLaunch(), "Soyuz launched without oxygen");
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.OXYGEN.getSource(), 128_000),
                        IFluidHandler.FluidAction.EXECUTE) == 128_000,
                "Soyuz launcher rejected oxygen automation");
        helper.assertTrue(launcher.canLaunch(), "Fully fueled satellite Soyuz was not launch-ready");

        launcher.startCountdown();
        CompoundTag ready = launcher.saveWithoutMetadata();
        ready.putBoolean("soyuz_starting", true);
        ready.putInt("soyuz_countdown", 0);
        launcher.load(ready);
        SoyuzLauncherBlockEntity.serverTick(level, launcher.getBlockPos(), launcher.getBlockState(), launcher);

        List<SoyuzEntity> rockets = level.getEntitiesOfClass(SoyuzEntity.class,
                new AABB(launcher.getBlockPos()).inflate(8));
        helper.assertTrue(rockets.size() == 1, "Soyuz lift-off did not spawn exactly one rocket");
        SoyuzEntity rocket = rockets.get(0);
        helper.assertTrue(launcher.getEnergyStored() == 0L,
                "Soyuz did not consume exactly its 750,000 FE/HE requirement");
        helper.assertTrue(launcher.getTanks()[0].getFluidAmountMb() == 0
                        && launcher.getTanks()[1].getFluidAmountMb() == 0,
                "Soyuz did not atomically consume kerosene and oxygen");
        helper.assertTrue(launcher.getInventory().getStackInSlot(
                        SoyuzLauncherBlockEntity.SLOT_ROCKET).isEmpty()
                        && launcher.getInventory().getStackInSlot(
                                SoyuzLauncherBlockEntity.SLOT_SATELLITE).isEmpty(),
                "Soyuz left consumed launch items behind");
        helper.assertTrue(SoyuzFlightSavedData.get(level.getServer()).find(rocket.getUUID())
                        .map(record -> record.phase() == SoyuzFlightSavedData.Phase.ASCENT).orElse(false),
                "Soyuz lift-off was not persisted as an active ascent");

        SoyuzFlightSavedData.get(level.getServer()).abort(level, rocket.getUUID());
        rocket.discard();
        manager.remove(frequency);
        helper.setBlock(relative, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void soyuzAnthemIsAOncePerFlightPlayerKillGag(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertFalse(ModSounds.SOYUZ_ALARM.get() == ModSounds.SOYUZ_COUNTDOWN.get(),
                "Soyuz player-kill anthem was wired back into the countdown alarm");
        helper.assertFalse(ModSounds.SOYUZ_ALARM.get() == ModSounds.SOYUZ_READY.get(),
                "Soyuz player-kill anthem was wired into the ready loop");
        helper.assertFalse(ModSounds.SOYUZ_ALARM.get() == ModSounds.SOYUZ_TAKEOFF.get(),
                "Soyuz player-kill anthem was wired into the takeoff event");

        BlockPos launch = helper.absolutePos(new BlockPos(0, 16, 0));
        SoyuzEntity rocket = ModEntities.SOYUZ.get().create(level);
        helper.assertTrue(rocket != null, "Soyuz sound regression test could not create a rocket");
        rocket.initLaunch(launch.getX() + 0.5D, launch.getY(), launch.getZ() + 0.5D, 0);
        helper.assertTrue(level.addFreshEntity(rocket), "Soyuz sound regression rocket could not enter the world");

        Zombie nonPlayer = EntityType.ZOMBIE.create(level);
        helper.assertTrue(nonPlayer != null, "Soyuz sound regression test could not create a non-player victim");
        nonPlayer.setPos(rocket.getX(), rocket.getY() - 1.0D, rocket.getZ());
        helper.assertTrue(level.addFreshEntity(nonPlayer), "Soyuz non-player victim could not enter the world");
        rocket.tick();
        helper.assertFalse(rocket.hasPlayedKillAnthem(),
                "Soyuz played its Soviet-anthem gag for a non-player exhaust kill");

        ServerPlayer player = makeHeadlessPlayer(helper, launch);
        clearHeadlessPlayerSpawnProtection(player);
        // First Aid translates setHealth into limb damage; setting 1 can already
        // kill a vital part before the rocket hits. Exhaust kills a healthy player.
        helper.assertTrue(player.isAlive(), "Soyuz victim must be alive before exhaust");
        player.setPos(rocket.getX(), rocket.getY() - 1.0D, rocket.getZ());
        helper.assertTrue(level.getEntity(player.getId()) == player, "Soyuz player victim could not enter the world");
        AABB playerExhaustZone = new AABB(
                rocket.getX() - 5, rocket.getY() - 15, rocket.getZ() - 5,
                rocket.getX() + 5, rocket.getY(), rocket.getZ() + 5);
        helper.assertTrue(playerExhaustZone.intersects(player.getBoundingBox()),
                "Soyuz player victim was outside the exhaust zone test fixture");
        helper.assertTrue(level.getEntities(rocket, playerExhaustZone).contains(player),
                "Soyuz player victim was not tracked by the server entity query");
        rocket.tick();
        helper.assertFalse(player.isAlive(), "Soyuz exhaust did not kill its player victim (health="
                + player.getHealth() + ")");
        helper.assertTrue(rocket.hasPlayedKillAnthem(),
                "Soyuz did not arm its distorted-anthem gag after killing a player");

        CompoundTag saved = new CompoundTag();
        rocket.saveWithoutId(saved);
        SoyuzEntity restored = ModEntities.SOYUZ.get().create(level);
        helper.assertTrue(restored != null, "Soyuz sound regression test could not restore a rocket");
        restored.load(saved);
        helper.assertTrue(restored.hasPlayedKillAnthem(),
                "Soyuz forgot across save/reload that its once-per-flight anthem already played");

        player.discard();
        SoyuzFlightSavedData.get(level.getServer()).abort(level, rocket.getUUID());
        rocket.discard();
        nonPlayer.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void miningSatelliteDockProducesCooldownBoundAutomatableCargo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatelliteManager manager = SatelliteManager.get(level);
        int frequency = freeSatelliteFrequency(manager, 92_000);
        helper.assertTrue(manager.orbit(level, frequency, ModItems.SAT_MINER.get(), UUID.randomUUID(),
                        0.5D, 600D, 0.5D) == SatelliteManager.OrbitResult.SUCCESS,
                "Asteroid miner could not enter orbit");
        helper.assertTrue(manager.getSatFromFreq(frequency) instanceof SatelliteMiner,
                "Asteroid payload created the wrong satellite type");

        BlockPos relative = new BlockPos(0, 1, 0);
        helper.setBlock(relative, ModBlocks.SAT_DOCK.get());
        SatDockBlockEntity dock = (SatDockBlockEntity) helper.getBlockEntity(relative);
        ItemStack chip = new ItemStack(ModItems.SAT_CHIP.get());
        com.hbm_m.item.ISatChip.setFreqS(chip, frequency);
        dock.getInventory().setStackInSlot(SatDockBlockEntity.SLOT_CHIP, chip);
        helper.assertTrue(SatDockBlockEntity.tryDelivery(level, dock),
                "Ready asteroid miner did not deliver cargo");
        int outputCount = 0;
        for (int slot = SatDockBlockEntity.OUTPUT_START; slot <= SatDockBlockEntity.OUTPUT_END; slot++) {
            outputCount += dock.getInventory().getStackInSlot(slot).getCount();
        }
        helper.assertTrue(outputCount >= 10, "Mining satellite delivered too little or no cargo");
        helper.assertFalse(SatDockBlockEntity.tryDelivery(level, dock),
                "Mining satellite bypassed its ten-minute cooldown");

        IItemHandler automation = dock.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH)
                .orElseThrow(() -> new AssertionError("Satellite dock exposed no item capability"));
        helper.assertFalse(automation.extractItem(0, 1, false).isEmpty(),
                "External item automation could not extract mining cargo");
        helper.assertFalse(automation.insertItem(0, new ItemStack(Items.DIRT), false).isEmpty(),
                "External automation inserted arbitrary items into output-only slots");

        manager.remove(frequency);
        helper.setBlock(relative, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void soyuzCargoReturnLandsAsPersistentAutomatableCapsule(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos floorRelative = new BlockPos(1, 0, 0);
        BlockPos landingRelative = floorRelative.above();
        BlockPos landingAbsolute = helper.absolutePos(landingRelative);
        helper.setBlock(floorRelative, Blocks.STONE);

        SoyuzCapsuleEntity capsule = ModEntities.SOYUZ_CAPSULE.get().create(level);
        helper.assertTrue(capsule != null, "Soyuz cargo capsule entity could not be created");
        UUID flightId = UUID.randomUUID();
        capsule.setFlightId(flightId);
        List<ItemStack> cargo = new ArrayList<>();
        for (int slot = 0; slot <= SoyuzCapsuleBlockEntity.CARGO_END; slot++) {
            cargo.add(ItemStack.EMPTY);
        }
        cargo.set(5, new ItemStack(Items.DIAMOND, 7));
        capsule.setPayload(cargo);
        capsule.setPos(landingAbsolute.getX() + 0.5D,
                landingAbsolute.getY() + 3.0D, landingAbsolute.getZ() + 0.5D);
        SoyuzFlightSavedData flights = SoyuzFlightSavedData.get(level.getServer());
        flights.ensureCapsule(level, flightId, capsule);
        helper.assertTrue(level.addFreshEntity(capsule), "Soyuz cargo capsule did not enter descent");

        helper.succeedWhen(() -> {
            helper.assertTrue(level.getBlockState(landingAbsolute).is(ModBlocks.SOYUZ_CAPSULE.get()),
                    "Soyuz cargo return did not place its landing capsule");
            helper.assertTrue(level.getBlockEntity(landingAbsolute)
                            instanceof SoyuzCapsuleBlockEntity,
                    "Landed Soyuz capsule has no persistent inventory");
            SoyuzCapsuleBlockEntity landed =
                    (SoyuzCapsuleBlockEntity) level.getBlockEntity(landingAbsolute);
            helper.assertTrue(landed.getInventory().getStackInSlot(5).is(Items.DIAMOND)
                            && landed.getInventory().getStackInSlot(5).getCount() == 7,
                    "Soyuz capsule reordered or lost its return cargo");
            helper.assertTrue(landed.getInventory().getStackInSlot(
                            SoyuzCapsuleBlockEntity.SLOT_ROCKET)
                            .is(SoyuzLauncherBlockEntity.rocketItem()),
                    "Soyuz capsule did not return the launch vehicle");
            helper.assertTrue(flights.find(flightId)
                            .map(record -> record.phase() == SoyuzFlightSavedData.Phase.COMPLETE)
                            .orElse(false),
                    "Soyuz cargo flight did not reach its durable COMPLETE state");

            IItemHandler automation = landed.getCapability(
                            ForgeCapabilities.ITEM_HANDLER, Direction.NORTH)
                    .orElseThrow(() -> new AssertionError(
                            "Landed Soyuz capsule exposed no item automation capability"));
            helper.assertTrue(automation.extractItem(5, 2, false).getCount() == 2,
                    "External item automation could not retrieve landed Soyuz cargo");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void projecteNeverCollapsesFrequencyBearingSatelliteItems(GameTestHelper helper) {
        TagKey<Item> noEmc = TagKey.create(Registries.ITEM, id("projecte_no_emc"));
        for (Satellite.Type type : Satellite.types()) {
            helper.assertTrue(new ItemStack(type.payloadItem()).is(noEmc),
                    "Frequency-bearing payload is missing ProjectE no-EMC protection: " + type.id());
        }
        for (Item control : List.of(ModItems.SAT_CHIP.get(), ModItems.SAT_COORD.get(),
                ModItems.SAT_DESIGNATOR.get(), ModItems.SAT_INTERFACE.get())) {
            helper.assertTrue(new ItemStack(control).is(noEmc),
                    "Frequency-bearing satellite control is missing ProjectE no-EMC protection");
        }
        helper.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void configureMekanismCableToPull(GameTestHelper helper, BlockPos position,
                                                      Direction sourceSide) {
        configureMekanismTransmitterToPull(helper.getBlockEntity(position), sourceSide);
    }

    static void configureMekanismTransmitterToPull(net.minecraft.world.level.block.entity.BlockEntity tile,
                                                    Direction sourceSide) {
        try {
            if (tile == null) throw new AssertionError("Mekanism did not create a transmitter block entity");
            Method getTransmitter = tile.getClass().getMethod("getTransmitter");
            Object transmitter = getTransmitter.invoke(tile);
            Class<? extends Enum> connectionType =
                    (Class<? extends Enum>) Class.forName("mekanism.common.lib.transmitter.ConnectionType");
            Object pull = Enum.valueOf(connectionType, "PULL");
            transmitter.getClass()
                    .getMethod("setConnectionTypeRaw", Direction.class, connectionType)
                    .invoke(transmitter, sourceSide, pull);
            transmitter.getClass().getMethod("onModeChange", Direction.class)
                    .invoke(transmitter, sourceSide);
            transmitter.getClass().getMethod("refreshConnections").invoke(transmitter);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Unable to configure Mekanism transmitter pull mode", error);
        }
    }

    private static ItemStack partStack(String path) {
        var supplier = ModItems.MISSILE_PART_ITEMS.get(path);
        if (supplier == null) throw new AssertionError("Unknown built-in missile part " + path);
        return new ItemStack(supplier.get());
    }

    private static CustomMissileData validKeroseneCustomMissile() {
        return new CustomMissileData(
                id("mp_c_1"),
                id("mp_warhead_10_he"),
                id("mp_fuselage_10_kerosene"),
                id("mp_stability_10_flat"),
                id("mp_thruster_10_kerosene"));
    }

    private static CustomMissileData validSolidCustomMissile() {
        return new CustomMissileData(
                id("mp_c_1"),
                id("mp_warhead_10_he"),
                id("mp_fuselage_10_solid"),
                id("mp_stability_10_flat"),
                id("mp_thruster_10_solid"));
    }

    private static boolean invokeMissileDelivery(MissileBaseEntity missile, BlockPos position) {
        try {
            Method method = MissileBaseEntity.class.getDeclaredMethod("deliverImpactOnce", BlockPos.class);
            method.setAccessible(true);
            return (boolean) method.invoke(missile, position);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Unable to invoke the missile impact state machine", error);
        }
    }

    private static void beginMissile(ServerLevel level, MissileBaseEntity missile, Item launchItem) {
        MissileFlightSavedData flights = MissileFlightSavedData.get(level.getServer());
        if (!flights.beginLaunch(level, missile, new ItemStack(launchItem))) {
            throw new AssertionError("Unable to reserve flight UUID " + missile.getUUID());
        }
        if (!level.addFreshEntity(missile)) {
            flights.abort(level, missile.getUUID());
            throw new AssertionError("Unable to add missile entity " + missile.getUUID());
        }
    }

    private static int freeSatelliteFrequency(SatelliteManager manager, int start) {
        for (int frequency = start; frequency <= SatelliteManager.MAX_FREQUENCY; frequency++) {
            if (!manager.isFreqTaken(frequency)) return frequency;
        }
        throw new AssertionError("No free GameTest satellite frequency");
    }

    private static int executeCommand(CommandSourceStack source, String command) {
        try {
            return source.getServer().getCommands().getDispatcher().execute(command, source);
        } catch (CommandSyntaxException error) {
            throw new AssertionError("Recovery command failed: /" + command, error);
        }
    }

    /**
     * A real server-side Player entity without a synthetic login connection.
     * Forge's stock GameTest mock runs the complete login event while its
     * Connection has no Netty channel, which is useful for login-path tests but
     * not for multi-tick world interaction. Keeping tick methods inert also
     * prevents vanilla from trying to synchronize this deliberately headless
     * entity while decontamination machinery operates on it.
     */
    static ServerPlayer makeHeadlessPlayer(GameTestHelper helper, BlockPos position) {
        return makeHeadlessPlayer(helper, position, false);
    }

    /** Player fixture for life support and other vanilla physics that require a player entity tick. */
    static ServerPlayer makeTickedHeadlessPlayer(GameTestHelper helper, BlockPos position) {
        return makeHeadlessPlayer(helper, position, true);
    }

    private static ServerPlayer makeHeadlessPlayer(GameTestHelper helper, BlockPos position, boolean tickPhysics) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new HeadlessGameTestPlayer(level, tickPhysics);
        player.setPos(position.getX() + 0.5D, position.getY(), position.getZ() + 0.5D);
        level.addNewPlayer(player);
        return player;
    }

    static void clearHeadlessPlayerSpawnProtection(ServerPlayer player) {
        try {
            var field = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            field.setAccessible(true);
            field.setInt(player, 0);
            player.invulnerableTime = 0;
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Could not clear the headless GameTest player's spawn protection", error);
        }
    }

    private static final class HeadlessGameTestPlayer extends ServerPlayer {
        private final boolean tickPhysics;

        private HeadlessGameTestPlayer(ServerLevel level, boolean tickPhysics) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "hbm-gametest"));
            this.connection = new HeadlessPacketListener(level.getServer(), this);
            this.tickPhysics = tickPhysics;
        }

        @Override
        public void tick() {
            if (tickPhysics) {
                super.tick();
                // The real packet listener would drive this once per tick.
                super.doTick();
            }
        }

        @Override
        public void doTick() {
            // No client connection exists to synchronize.
        }
    }

    private static final class HeadlessPacketListener extends ServerGamePacketListenerImpl {
        private HeadlessPacketListener(MinecraftServer server, ServerPlayer player) {
            super(server, new Connection(PacketFlow.SERVERBOUND), player);
        }

        @Override
        public void send(Packet<?> packet) {
            // Chunk/entity synchronization has no client destination in GameTest.
        }

        @Override
        public void send(Packet<?> packet, PacketSendListener listener) {
            // Chunk/entity synchronization has no client destination in GameTest.
        }
    }

    private static AssemblerRecipe assemblerRecipe(int count, net.minecraft.world.item.Item output,
                                                    int duration, int power) {
        NonNullList<Ingredient> expanded = NonNullList.create();
        for (int i = 0; i < count; i++) expanded.add(Ingredient.of(Items.IRON_INGOT));
        AssemblerRecipe.AssemblerInputSlot display =
                new AssemblerRecipe.AssemblerInputSlot(Ingredient.of(Items.IRON_INGOT), count);
        return new AssemblerRecipe(
                ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "fingerprint_gametest"),
                new ItemStack(output),
                expanded,
                List.of(display),
                duration,
                power,
                "gametest"
        );
    }

    private static void assertItemInForgeTag(GameTestHelper helper, Item item, String path) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", path));
        helper.assertTrue(new ItemStack(item).is(tag),
                BuiltInRegistries.ITEM.getKey(item) + " is missing from forge:" + path);
    }

    private static void assertRegisteredItemHasNoHbmHazards(GameTestHelper helper, String rawId) {
        ResourceLocation itemId = ResourceLocation.parse(rawId);
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(itemId),
                "Compatibility test item is not registered: " + itemId);
        assertNoHazards(helper, new ItemStack(BuiltInRegistries.ITEM.get(itemId)), itemId.toString());
    }

    private static void assertNoHazards(GameTestHelper helper, ItemStack stack, String label) {
        helper.assertTrue(HazardSystem.getHazardsFromStack(stack).isEmpty(),
                label + " unexpectedly has HBM hazards: " + HazardSystem.getHazardsFromStack(stack));
    }

    private static Zombie spawnStationaryZombie(GameTestHelper helper, BlockPos relativePosition) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        if (zombie == null) {
            throw new AssertionError("Unable to create GameTest zombie");
        }
        BlockPos absolutePosition = helper.absolutePos(relativePosition);
        zombie.setNoAi(true);
        zombie.moveTo(absolutePosition.getX() + 0.5D, absolutePosition.getY(),
                absolutePosition.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static void fillFixedComponents(DataDrivenBombBlockEntity bomb, BombDefinition definition) {
        for (int slot = 0; slot < definition.slotCount(); slot++) {
            bomb.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(
                    definition.fixedComponents().get(slot).get(0))));
        }
    }

    static void fillValidComponents(DataDrivenBombBlockEntity bomb, BombDefinition definition) {
        if (!definition.fixedComponents().isEmpty()) {
            fillFixedComponents(bomb, definition);
            return;
        }
        bomb.setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(id("custom_nuke")), 4));
        bomb.setItem(1, new ItemStack(BuiltInRegistries.ITEM.get(id("custom_tnt")), 2));
    }

    private static BombDefinition.Evaluation evaluateFixed(String definitionId) {
        BombDefinition definition = BombDefinitionManager.require(id(definitionId));
        SimpleContainer components = new SimpleContainer(definition.slotCount());
        for (int slot = 0; slot < definition.slotCount(); slot++) {
            components.setItem(slot, new ItemStack(BuiltInRegistries.ITEM.get(
                    definition.fixedComponents().get(slot).get(0))));
        }
        return definition.evaluate(components);
    }

    private static BombDefinition.Evaluation evaluateCustom(BombDefinition definition, ItemStack... stacks) {
        SimpleContainer components = new SimpleContainer(definition.slotCount());
        for (int slot = 0; slot < stacks.length; slot++) components.setItem(slot, stacks[slot]);
        return definition.evaluate(components);
    }

    private static List<BombCase> canonicalBombs() {
        return List.of(
                new BombCase("gadget", ModBlocks.NUKE_GADGET.get()),
                new BombCase("little_boy", ModBlocks.NUKE_BOY.get()),
                new BombCase("fat_man", ModBlocks.NUKE_FAT_MAN.get()),
                new BombCase("ivy_mike", ModBlocks.NUKE_MIKE.get()),
                new BombCase("tsar_bomba", ModBlocks.NUKE_TSAR.get()),
                new BombCase("prototype", ModBlocks.NUKE_PROTOTYPE.get()),
                new BombCase("custom_nuke", ModBlocks.NUKE_CUSTOM.get()),
                new BombCase("fleija", ModBlocks.NUKE_FLEIJA.get()),
                new BombCase("solinium", ModBlocks.NUKE_SOLINIUM.get()),
                new BombCase("n2_mine", ModBlocks.NUKE_N2.get()),
                new BombCase("balefire_bomb", ModBlocks.NUKE_FSTBMB.get()));
    }

    private record BombCase(String definition, Block block) {}
    private record BombKitCase(Item item, String definition) {}

    private static <C extends Container, T extends Recipe<C>> void assertRecipeCount(
            GameTestHelper helper, RecipeManager recipes, RecipeType<T> type, int minimum, String name) {
        int count = recipes.getAllRecipesFor(type).size();
        helper.assertTrue(count >= minimum,
                "Only " + count + " HBM " + name + " recipes loaded; expected at least " + minimum);
    }

    private static boolean isHbmRecipe(Recipe<?> recipe) {
        return RefStrings.MODID.equals(recipe.getId().getNamespace());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, path);
    }
}
//?}
