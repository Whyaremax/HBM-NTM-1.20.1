package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.mixin.ServerFlightCounterAccessor;
import com.hbm_m.powerarmor.LunarArmor;
import com.hbm_m.powerarmor.LunarJetpackFlight;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class LunarJetpackGameTests {
    private LunarJetpackGameTests() {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "lunar_winged_recipe")
    public static void wingedPlatingFromPaidXenonAndPhosphorus(GameTestHelper h) {
        var level = h.getLevel();
        var pos = new BlockPos(1, 1, 1);
        var absolute = h.absolutePos(pos);
        var placedFeature = RefStrings.resourceLocation("ore_nether_fire_placed");
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var netherOres = biomes.getHolderOrThrow(Biomes.NETHER_WASTES).value().getGenerationSettings().features();
        h.assertTrue(netherOres.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
                        .anyMatch(feature -> feature.is(placedFeature))
                        && biomes.getHolderOrThrow(Biomes.PLAINS).value().getGenerationSettings().features().stream()
                                .flatMap(set -> set.stream()).noneMatch(feature -> feature.is(placedFeature)),
                "Phosphorus ore must be registered for Nether world generation only");

        h.setBlock(pos, ModBlocks.ORE_NETHER_FIRE.get());
        var ore = level.getBlockState(absolute);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(Enchantments.SILK_TOUCH, 1);
        var drops = Block.getDrops(ore, level, absolute, null, null, pick);
        h.assertTrue(ore.is(BlockTags.MINEABLE_WITH_PICKAXE) && drops.size() == 1
                        && drops.get(0).is(ModBlocks.ORE_NETHER_FIRE.get().asItem()),
                "Silk Touch did not produce an acidizer-compatible ore block");
        h.setBlock(pos, Blocks.AIR);
        h.setBlock(pos, ModBlocks.CRYSTALLIZER.get());
        var acidizer = (MachineCrystallizerBlockEntity) h.getBlockEntity(pos);
        acidizer.getInventory().setStackInSlot(0, drops.get(0));
        acidizer.getTank().setFluid(ModFluids.PEROXIDE.getSource(), 500);
        var acidizerPower = acidizer.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for (int tick = 0; tick < 600; tick++) {
            int cost = acidizer.getPowerRequired();
            h.assertTrue(acidizerPower.receiveEnergy(cost, false) == cost, "Ore Acidizer refused paid FE");
            MachineCrystallizerBlockEntity.tick(level, absolute, acidizer.getBlockState(), acidizer);
        }
        var crystal = acidizer.getInventory().getStackInSlot(2).copy();
        h.assertTrue(crystal.is(ModItems.CRYSTAL_PHOSPHORUS.get()) && acidizer.getTank().getFill() == 0
                        && acidizer.getInventory().getStackInSlot(0).isEmpty() && acidizer.getEnergyStored() == 0,
                "Ore Acidizer failed to make Phosphorus Crystal using real ore, peroxide and FE");

        h.setBlock(pos, Blocks.AIR);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var fill = (ChemicalPlantRecipe) level.getRecipeManager()
                .byKey(RefStrings.resourceLocation("chemplant/fill_tank_xenon")).orElseThrow();
        plant.setSelectedRecipe(fill.getId());
        plant.getInventory().setStackInSlot(4, new ItemStack(ModItems.TANK_STEEL.get(), 2));
        var tank = plant.getInputTanks()[0];
        var plantPower = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(tank.fillMb(ModFluids.XENON.getSource(), 999) == 999, "Xenon did not enter the real tank");
        MachineChemicalPlantBlockEntity.tick(level, absolute, plant.getBlockState(), plant);
        h.assertTrue(plant.getInventory().getStackInSlot(7).isEmpty() && tank.getFill() == 999, "Short fill consumed xenon");
        h.assertTrue(tank.fillMb(ModFluids.XENON.getSource(), 1001) == 1001, "Full charge did not enter the real tank");
        for (int tick = 0; tick < 2 * fill.getDuration(); tick++) {
            int cost = fill.getPowerConsumption();
            h.assertTrue(plantPower.receiveEnergy(cost, false) == cost, "Chemical Plant refused paid FE");
            MachineChemicalPlantBlockEntity.tick(level, absolute, plant.getBlockState(), plant);
        }
        var produced = plant.getInventory().getStackInSlot(7).copy();
        h.assertTrue(produced.is(ModItems.TANK_XENON.get()) && produced.getCount() == 2
                        && plant.getInventory().getStackInSlot(4).isEmpty() && tank.getFill() == 0 && plant.getEnergyStored() == 0,
                "Filling both tanks did not spend two empty tanks, 2 buckets of gas and the charged work");

        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        var plate = new ItemStack(ModItems.PLATE_ARMOR_LUNAR.get());
        var impeller = new ItemStack(ModItems.MISSILE_PART_ITEMS.get("mp_thruster_10_xenon").get());
        var inputs = new ItemStack[] {plate, new ItemStack(ModItems.FINS_QUAD_TITANIUM.get()), plate.copy(),
                produced.copyWithCount(1), new ItemStack(ModItems.BJ_PLATE.get()), produced.copyWithCount(1),
                impeller, crystal, impeller.copy()};
        for (int i = 0; i < inputs.length; i++) grid.setItem(i, inputs[i]);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        var result = recipe.assemble(grid, level.registryAccess());
        var remains = recipe.getRemainingItems(grid);
        h.assertTrue(recipe.getId().equals(RefStrings.resourceLocation("armor/bj_plate_jetpack"))
                        && result.is(ModItems.BJ_PLATE_JETPACK.get())
                        && ((LunarArmor) result.getItem()).isWinged() && ((LunarArmor) result.getItem()).getCharge(result) == 0,
                "Original shaped bill did not produce wearable, uncharged winged Lunar armor");
        h.assertTrue(remains.get(3).is(ModItems.TANK_STEEL.get()) && remains.get(5).is(ModItems.TANK_STEEL.get())
                        && remains.stream().filter(stack -> !stack.isEmpty()).count() == 2,
                "Recipe failed to return exactly two empty steel tanks");
        MainRegistry.LOGGER.info("HBM_LUNAR_WINGED_RECIPE_PASS netherOre=true acidizer=true exactXenon=true twoReturns=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "lunar_winged_flight")
    public static void flightRequiresLivePoweredSetAndCurrentInput(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        LunarArmorGameTests.equip(player, 100_000);
        player.setDeltaMovement(Vec3.ZERO);
        LunarJetpackFlight.acceptInput(player, true);
        h.assertTrue(!LunarJetpackFlight.tick(player), "Plain Lunar armor accepted a jetpack packet");
        var chest = new ItemStack(ModItems.BJ_PLATE_JETPACK.get());
        var armor = (LunarArmor) chest.getItem();
        armor.setCharge(chest, 100_000);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        h.assertTrue(LunarArmor.hasPoweredWingedSet(player) && Math.abs(HazmatRegistry.getResistance(player) - 1.2F) < .001,
                "Winged chest did not keep the same set bonuses and shielding");
        player.fallDistance = 12;
        ((ServerFlightCounterAccessor) player.connection).hbm_m$setAboveGroundTickCount(85);
        LunarJetpackFlight.acceptInput(player, true);
        h.assertTrue(LunarJetpackFlight.tick(player) && player.getDeltaMovement().y > .09 && player.fallDistance == 0,
                "Valid flight input did not add thrust or clear fall distance");
        LunarJetpackFlight.acceptInput(player, false);
        player.setDeltaMovement(new Vec3(0, -.3, 0));
        h.assertTrue(!LunarJetpackFlight.tick(player), "Released thrust continued");
        player.setOnGround(false);
        player.setShiftKeyDown(true);
        player.setYRot(0);
        player.setXRot(0);
        h.assertTrue(LunarJetpackFlight.tick(player) && player.getDeltaMovement().y > -.3 && player.getDeltaMovement().z > .1,
                "Crouching while falling did not trade descent for forward glide");
        player.setShiftKeyDown(false);
        h.runAtTickTime(2, () -> LunarJetpackFlight.acceptInput(player, true));
        h.runAtTickTime(3, () -> {
            player.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(LunarJetpackFlight.tick(player), "A current intent expired prematurely");
        });
        h.runAtTickTime(3 + LunarJetpackFlight.INTENT_TICKS, () -> {
            try {
                h.assertTrue(!LunarJetpackFlight.tick(player), "Lost release packet allowed indefinite flight");
                LunarJetpackFlight.acceptInput(player, true);
                armor.onArmorTick(chest, h.getLevel(), player);
                h.assertTrue(armor.getCharge(chest) == 99_900, "Jetpack changed the original regular suit drain");
                armor.setCharge(chest, 0);
                h.assertTrue(!LunarJetpackFlight.tick(player), "An empty cell kept the old thrust intent");
                armor.setCharge(chest, 100_000);
                h.assertTrue(!LunarJetpackFlight.tick(player), "Recharging resumed stale input without an authenticated packet");
                LunarJetpackFlight.acceptInput(player, true);
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                h.assertTrue(!LunarJetpackFlight.tick(player), "Wrong boots kept the jetpack running");
                MainRegistry.LOGGER.info("HBM_LUNAR_WINGED_FLIGHT_PASS release=true expiry=true glide=true powerGate=true fullSet=true");
                h.succeed();
            } finally {
                player.discard();
            }
        });
    }
}
