package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import com.hbm_m.recipe.SilexWavelength;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class EuphemiumMetallurgyGameTests {
    private static final int Y = 155;

    @GameTest(template = "empty", batch = "euphemium_metallurgy")
    public static void actualBasaltDeltasAndOverworldFeaturesProvideTheCorrectMineableLoot(GameTestHelper h) {
        var level = h.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        var features = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var gemFeature = features.get(RefStrings.resourceLocation("ore_basalt_gem_placed"));
        var tektiteFeature = features.get(RefStrings.resourceLocation("ore_osmiridium_tektite_placed"));
        h.assertTrue(gemFeature != null && tektiteFeature != null
                        && biomes.getHolderOrThrow(Biomes.BASALT_DELTAS).value().getGenerationSettings().hasFeature(gemFeature)
                        && !biomes.getHolderOrThrow(Biomes.NETHER_WASTES).value().getGenerationSettings().hasFeature(gemFeature)
                        && biomes.getHolderOrThrow(Biomes.PLAINS).value().getGenerationSettings().hasFeature(tektiteFeature),
                "Geological features are not attached to their intended playable biomes");
        var root = h.absolutePos(new BlockPos(3, Y, 70));
        int gems = mine(h, root, Blocks.BASALT, ModBlocks.GEM_RICH_BASALT.get(), "ore_basalt_gem", ModItems.GEM_VOLCANIC.get());
        int tektites = mine(h, root.south(20), Blocks.DEEPSLATE, ModBlocks.OSMIRIDIUM_TEKTITE.get(), "ore_osmiridium_tektite", ModBlocks.OSMIRIDIUM_TEKTITE.get().asItem());
        h.assertTrue(gems > 0 && tektites > 0, "One placed geological deposit produced no ordinary pickaxe loot");
        MainRegistry.LOGGER.info("HBM_EUPHEMIUM_GEOLOGY_PASS basaltDeltas=true overworld=true minedGems={} minedTektite={}", gems, tektites);
        h.succeed();
    }

    private static int mine(GameTestHelper h, BlockPos center, Block host, Block deposit, String feature, net.minecraft.world.item.Item output) {
        var level = h.getLevel();
        for (var cell : BlockPos.betweenClosed(center.offset(-6, -4, -6), center.offset(10, 4, 10))) {
            level.getChunk(cell);
            level.setBlock(cell, host.defaultBlockState(), 2);
        }
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(RefStrings.resourceLocation(feature));
        h.assertTrue(configured != null, "Missing configured feature " + feature);
        int count = 0;
        for (int seed = 1; seed <= 8 && count == 0; seed++) {
            configured.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), center);
            for (var cell : BlockPos.betweenClosed(center.offset(-6, -4, -6), center.offset(10, 4, 10))) {
                var state = level.getBlockState(cell);
                if (!state.is(deposit)) continue;
                var pick = new ItemStack(Items.IRON_PICKAXE);
                h.assertTrue(pick.isCorrectToolForDrops(state), "Valid iron pick did not classify the mined block");
                for (var drop : Block.getDrops(state, level, cell, null, null, pick)) if (drop.is(output)) count += drop.getCount();
            }
        }
        return count;
    }

    @GameTest(template = "fusion_facility", batch = "euphemium_processing", timeoutTicks = 680)
    public static void nativePressurizedChemistryAndPaidSilexFeedTheOriginalEuphemiumPlateBill(GameTestHelper h) {
        var level = h.getLevel();
        var shred = place(h, new BlockPos(5, 1, 36), ModBlocks.SHREDDER.get(), MachineShredderBlockEntity.class);
        shred.getInventory().setStackInSlot(0, new ItemStack(ModBlocks.OSMIRIDIUM_TEKTITE.get(), 9));
        for (int slot : new int[]{27, 28}) shred.getInventory().setStackInSlot(slot, new ItemStack(ModItems.BLADE_STEEL.get()));
        int shredWork = 9 * MachineShredderBlockEntity.PROCESSING_SPEED;
        pay(h, shred, shredWork * 5);
        for (int t = 0; t < shredWork; t++) MachineShredderBlockEntity.tick(level, shred.getBlockPos(), shred.getBlockState(), shred);
        var tektite = shred.getInventory().extractItem(9, 64, false);
        h.assertTrue(tektite.is(ModItems.POWDER_TEKTITE.get()) && tektite.getCount() == 9 && shred.getEnergyStored() == 0,
                "Paid shredding lost the nine-block Tektite bill");

        var centrifuge = place(h, new BlockPos(15, 1, 36), ModBlocks.CENTRIFUGE.get(), MachineCentrifugeBlockEntity.class);
        centrifuge.getInventory().setStackInSlot(1, tektite);
        int duration = centrifuge.getContainerData().get(1);
        for (int t = 0; t < 9 * duration; t++) {
            pay(h, centrifuge, 25);
            MachineCentrifugeBlockEntity.tick(level, centrifuge.getBlockPos(), centrifuge.getBlockState(), centrifuge);
        }
        var tiny = centrifuge.getInventory().extractItem(3, 64, false);
        h.assertTrue(tiny.is(ModItems.PALEOGENITE_POWDER_TINY.get()) && tiny.getCount() == 9
                        && centrifuge.getInventory().getStackInSlot(5).getCount() == 54 && centrifuge.getEnergyStored() == 0,
                "Actual centrifuge did not produce the original trace Paleogenite and coproducts");
        var paleogenite = WatzProgressionGameTests.craft(h, "crafting/paleogenite_pack", java.util.Collections.nCopies(9, tiny));

        var plant = place(h, new BlockPos(25, 1, 36), ModBlocks.CHEMICAL_PLANT.get(), MachineChemicalPlantBlockEntity.class);
        var recipeId = RefStrings.resourceLocation("chemplant/chem_osmiridiumdeath");
        var recipe = (ChemicalPlantRecipe) level.getRecipeManager().byKey(recipeId).orElseThrow();
        var p = recipe.getFluidInputs().get(0);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            ChemicalPlantRecipe.Serializer.INSTANCE.toNetwork(buf, recipe);
            h.assertTrue(ChemicalPlantRecipe.Serializer.INSTANCE.fromNetwork(recipeId, buf).getFluidInputs().equals(List.of(p)),
                    "Chemical Plant recipe synchronization discarded the authored pressure");
        } finally { buf.release(); }
        var peroxide = ModFluids.PEROXIDE.getSource();
        plant.getInputTanks()[0].conform(peroxide);
        plant.getInputTanks()[0].fillMb(peroxide, 500);
        h.assertTrue(!plant.trySetSelectedRecipe(recipeId) && plant.getInputTanks()[0].getFill() == 500,
                "Selecting a pressure recipe pressurized or discarded retained P0 peroxide");
        plant.getInputTanks()[0].drainMb(500);
        h.assertTrue(plant.trySetSelectedRecipe(recipeId) && p.pressure() == 5 && plant.getInputTanks()[0].getPressure() == 5,
                "Chemical Plant did not configure the original P5 input");
        var io = plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(io.fill(new FluidStack(peroxide, 1_000), FluidAction.EXECUTE) == 0
                        && plant.getDemand(peroxide, 0) == 0 && plant.getDemand(peroxide, 5) >= 1000
                        && plant.transferFluid(peroxide, 5, 1_000) == 0,
                "Direct Forge P0 bypassed compression, or the native pressure inlet rejected it");
        plant.getInventory().setStackInSlot(4, paleogenite);
        plant.getInventory().setStackInSlot(5, new ItemStack(ModItems.FLUORITE.get(), 8));
        plant.getInventory().setStackInSlot(6, new ItemStack(ModItems.NUGGET_BISMUTH.get(), 4));
        for (int t = 0; t < 240; t++) {
            pay(h, plant, 1_000);
            MachineChemicalPlantBlockEntity.tick(level, plant.getBlockPos(), plant.getBlockState(), plant);
        }
        var death = io.drain(new FluidStack(ModFluids.DEATH.getSource(), 1_000), FluidAction.EXECUTE);
        h.assertTrue(death.getAmount() == 1_000 && plant.getInputTanks()[0].getFill() == 0 && plant.getEnergyStored() == 0,
                "Actual chemical run failed its paid 1000 mB in-game Death fluid batch");

        var felPos = new BlockPos(6, 1, 6);
        h.setBlock(felPos, ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING, Direction.EAST));
        h.setBlock(felPos.east(8), ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING, Direction.EAST));
        var fel = (MachineFelBlockEntity) h.getBlockEntity(felPos);
        var silex = (MachineSilexBlockEntity) h.getBlockEntity(felPos.east(8));
        h.assertTrue(silex.setInputFluid(ModFluids.DEATH.getSource()), "Real SILEX did not recognize the liquid");
        h.assertTrue(silex.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(death, FluidAction.EXECUTE) == 1_000, "SILEX rejected the produced liquid");
        for (int t = 0; t < 20; t++) MachineSilexBlockEntity.tick(level, silex.getBlockPos(), silex.getBlockState(), silex);
        fel.getInventory().setStackInSlot(1, new ItemStack(ModItems.LASER_CRYSTAL_DNT.get()));
        fel.setOn(true);
        for (int t = 0; t < 100; t++) {
            pay(h, fel, (int) SilexWavelength.GAMMA.energyPerTick());
            MachineFelBlockEntity.tick(level, fel.getBlockPos(), fel.getBlockState(), fel);
            MachineSilexBlockEntity.tick(level, silex.getBlockPos(), silex.getBlockState(), silex);
            h.assertTrue(silex.hasLaser(), "SILEX missed paid Gamma pulse " + t + " (beam reach " + fel.getDistance() + ")");
        }
        // Slot four is internal staging; automation sees the committed drawer.
        var powder = silex.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(1, 1, false);
        h.assertTrue(powder.is(ModItems.POWDER_IMPURE_OSMIRIDIUM.get()) && silex.getCurrentFill() == 0 && fel.getEnergyStored() == 0,
                "Gamma separation yielded " + powder + " with " + silex.getCurrentFill() + " mB and " + fel.getEnergyStored() + " FE left");

        var acidizer = place(h, new BlockPos(22, 1, 12), ModBlocks.CRYSTALLIZER.get(), MachineCrystallizerBlockEntity.class);
        acidizer.getInventory().setStackInSlot(0, powder);
        acidizer.getTank().setFluid(ModFluids.SCHRABIDIC.getSource(), 1_000);
        for (int t = 0; t < 600; t++) {
            pay(h, acidizer, acidizer.getPowerRequired());
            MachineCrystallizerBlockEntity.tick(level, acidizer.getBlockPos(), acidizer.getBlockState(), acidizer);
        }
        var crystal = acidizer.getInventory().extractItem(2, 1, false);
        h.assertTrue(crystal.is(ModItems.CRYSTAL_OSMIRIDIUM.get()) && acidizer.getTank().isEmpty() && acidizer.getEnergyStored() == 0,
                "Acidizer did not consume the impure output and paid solvent");
        var furnace = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(crystal), level).orElseThrow();
        var ingot = furnace.assemble(new SimpleContainer(crystal), level.registryAccess());
        h.assertTrue(ingot.is(ModItems.getIngot(ModIngots.OSMIRIDIUM).get()), "Osmiridium crystal did not smelt into the original ingot");

        var forge = PlasmaForgeGameTests.build(h, new BlockPos(42, 1, 38), Direction.NORTH);
        var forgeRecipe = PlasmaForgeRecipes.get(PlasmaForgeGameTests.recipe("plateeuphemium"));
        h.assertTrue(forgeRecipe != null && forge.setSelectedRecipeId(forgeRecipe.getId()), "Real Plasma Forge could not select the original plate bill");
        var bill = List.of(new ItemStack(ModItems.getIngot(ModIngots.EUPHEMIUM).get(), 4),
                new ItemStack(ModItems.getPowder(ModIngots.ASTATINE).get(), 3), new ItemStack(ModItems.getPowder(ModIngots.BISMUTH).get()),
                new ItemStack(ModItems.GEM_VOLCANIC.get()), ingot);
        for (int slot = 0; slot < bill.size(); slot++) {
            h.assertTrue(forgeRecipe.getItemInputs().get(slot).matches(bill.get(slot)), "Original plating bill mismatch");
            forge.getInventory().setStackInSlot(3 + slot, bill.get(slot));
        }
        long[] epoch = {Long.MIN_VALUE}; int[] ticks = {0};
        h.onEachTick(() -> {
            if (epoch[0] == level.getGameTime() || ticks[0] >= 600) return;
            epoch[0] = level.getGameTime();
            h.assertTrue(forge.isFacilityReady(), "Forge fixture not available for paid tick " + ticks[0]);
            pay(h, forge, 10_000_000);
            PlasmaForgeGameTests.pulse(forge, 1_000_000);
            h.assertTrue(forge.didProcess() && forge.getEnergyStored() == 0,
                    "Forge did not accept the paid plasma epoch at tick " + ticks[0] + " (work=" + forge.getWorkUnits() + ")");
            if (++ticks[0] == 600) {
                var plates = forge.getInventory().extractItem(15, 64, false);
                h.assertTrue(plates.is(ModItems.PLATE_EUPHEMIUM.get()) && plates.getCount() == 4 && forge.getEnergyStored() == 0,
                        "Original 600-tick unboosted Plasma Forge cycle did not make four plates");
                for (int i = 0; i < bill.size(); i++) h.assertTrue(forge.getInventory().getStackInSlot(3 + i).isEmpty(), "Plating duplicated an input");
                MainRegistry.LOGGER.info("HBM_EUPHEMIUM_METALLURGY_PASS tektites=9 pressure=5 gamma=true osmiridium=true forgeFE=6000000000 plates=4");
                h.succeed();
            }
        });
    }

    private static <T extends com.hbm_m.blockentity.BaseMachineBlockEntity> T place(GameTestHelper h, BlockPos pos, Block block, Class<T> type) {
        h.setBlock(pos, block);
        return type.cast(h.getBlockEntity(pos));
    }

    private static void pay(GameTestHelper h, com.hbm_m.blockentity.BaseMachineBlockEntity machine, int energy) {
        var port = machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        int remaining = energy;
        while (remaining > 0) {
            int got = port.receiveEnergy(remaining, false);
            h.assertTrue(got > 0, "Finite payment would not enter " + machine.getBlockPos() + ": remaining="
                    + remaining + ", stored=" + port.getEnergyStored() + ", capacity=" + port.getMaxEnergyStored());
            remaining -= got;
        }
    }
}
