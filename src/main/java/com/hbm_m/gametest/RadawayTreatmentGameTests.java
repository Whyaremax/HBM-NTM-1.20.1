package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.PlayerHandler;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe_transplant")
@PrefixGameTestTemplate(false)
public final class RadawayTreatmentGameTests {
    @GameTest(template = "empty", batch = "radaway_treatment")
    public static void paidPlantAndCraftingProduceAllThreeTreatments(GameTestHelper helper) {
        var rubber = new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get());
        var plate = new ItemStack(ModItems.PLATE_IRON.get());
        var empty = WatzProgressionGameTests.craft(helper, "armor/iv_empty", LegacyMetalPpeGameTests.grid(
                new String[]{"R  ", "I  ", "R  "}, Map.of('R', rubber, 'I', plate)));
        helper.assertTrue(empty.is(ModItems.IV_EMPTY.get()) && empty.getCount() == 4, "Original IV bag crafting changed");

        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) helper.getBlockEntity(pos);
        var blood = ModFluids.BLOOD.getSource();
        var energy = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var extraction = select(helper, plant, "radaway_blood");
        plant.getInventory().setStackInSlot(4, new ItemStack(Items.BEEF));
        run(helper, pos, plant, extraction, energy);
        helper.assertTrue(plant.getInventory().getStackInSlot(4).isEmpty()
                        && plant.getOutputTanks()[0].getStoredFluid() == blood
                        && plant.getOutputTanks()[0].drainMb(100) == 100
                        && plant.getOutputTanks()[0].getFill() == 0,
                "Raw-meat cycle did not pay for exactly one bag's volume of HBM Blood");

        var fill = select(helper, plant, "radaway_fill_iv_bag");
        plant.getInventory().setStackInSlot(4, empty.copyWithCount(1));
        helper.assertTrue(plant.getInputTanks()[0].fillMb(blood, 100) == 100, "Plant input rejected HBM Blood");
        run(helper, pos, plant, fill, energy);
        var filled = plant.getInventory().getStackInSlot(7).copy();
        helper.assertTrue(filled.is(ModItems.IV_BLOOD.get()) && filled.getCount() == 1
                        && plant.getInputTanks()[0].getFill() == 0
                        && plant.getInventory().getStackInSlot(4).isEmpty(),
                "The empty bag and exact fluid volume were not used to produce the filled IV");

        var coal = new ItemStack(ModItems.getPowders(ModPowders.COAL).get());
        var standard = WatzProgressionGameTests.craft(helper, "armor/radaway", List.of(filled, coal, new ItemStack(Items.PUMPKIN_SEEDS)));
        var mush = WatzProgressionGameTests.craft(helper, "armor/mush",
                List.of(new ItemStack(Items.BROWN_MUSHROOM), new ItemStack(ModItems.FALLOUT.get())));
        var strong = WatzProgressionGameTests.craft(helper, "armor/radaway_strong", List.of(standard, mush));
        var flush = WatzProgressionGameTests.craft(helper, "armor/radaway_flush",
                List.of(strong, new ItemStack(ModItems.getPowder(ModIngots.IODINE).get())));
        helper.assertTrue(standard.is(ModItems.RADAWAY.get()) && mush.is(ModBlocks.MUSH.get().asItem())
                        && strong.is(ModItems.RADAWAY_STRONG.get()) && flush.is(ModItems.RADAWAY_FLUSH.get())
                        && flush.getCount() == 1, "A recipe upgrade lost its source item or result identity");
        MainRegistry.LOGGER.info("HBM_RADAWAY_CHAIN_PASS paidChemicalPlant=true filledBlood=100 renewableStandard=true exactUpgrades=2");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "radaway_treatment")
    public static void allThreeTreatmentsSpendOneReturnBagAndRecoverOnlyDose(GameTestHelper helper) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        var effect = ModEffects.RADAWAY.get();
        try {
            var treatments = List.of(ModItems.RADAWAY.get(), ModItems.RADAWAY_STRONG.get(), ModItems.RADAWAY_FLUSH.get());
            int[] ticks = {120, 350, 500};
            float[] dose = {856F, 580F, 400F}; // Existing modern rate rounds each settled tick to 0.1.
            for (int i = 0; i < treatments.size(); i++) {
                player.removeEffect(effect);
                PlayerHandler.setPlayerRads(player, 1_000F);
                player.addEffect(new MobEffectInstance(MobEffects.POISON, 1_000));
                var treatment = new ItemStack(treatments.get(i));
                player.setItemInHand(InteractionHand.MAIN_HAND, treatment);
                float health = player.getHealth();
                var result = treatment.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
                var recovery = player.getEffect(effect);
                helper.assertTrue(result.getResult().consumesAction() && treatment.isEmpty()
                                && result.getObject().is(ModItems.IV_EMPTY.get()) && recovery != null
                                && recovery.getDuration() == ticks[i],
                        "RadAway did not spend one pouch, return its bag or start the grade's timed effect");
                for (int t = 0; t < ticks[i]; t++) effect.applyEffectTick(player, recovery.getAmplifier());
                helper.assertTrue(Math.abs(PlayerHandler.getPlayerRads(player) - dose[i]) < .11F
                                && player.getHealth() == health && player.hasEffect(MobEffects.POISON),
                        "RadAway did not deliver its bounded recovery, or affected health/status outside radiation");
            }
            PlayerHandler.setPlayerRads(player, .4F);
            effect.applyEffectTick(player, 0);
            helper.assertTrue(PlayerHandler.getPlayerRads(player) == 0F, "Recovery must never make dose negative");
        } finally {
            PlayerHandler.setPlayerRads(player, 0F);
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_RADAWAY_TREATMENT_PASS durations=120/350/500 bounded=true bags=true radiationOnly=true");
        helper.succeed();
    }

    private static ChemicalPlantRecipe select(GameTestHelper helper, MachineChemicalPlantBlockEntity plant, String path) {
        var recipe = (ChemicalPlantRecipe) helper.getLevel().getRecipeManager()
                .byKey(RefStrings.resourceLocation("chemplant/" + path)).orElseThrow();
        plant.setSelectedRecipe(recipe.getId());
        return recipe;
    }

    private static void run(GameTestHelper helper, BlockPos pos, MachineChemicalPlantBlockEntity plant,
                            ChemicalPlantRecipe recipe, net.minecraftforge.energy.IEnergyStorage energy) {
        for (int tick = 0; tick < recipe.getDuration(); tick++) {
            helper.assertTrue(energy.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(),
                    "Chemical Plant rejected the paid recipe's tick cost");
            MachineChemicalPlantBlockEntity.tick(helper.getLevel(), helper.absolutePos(pos), plant.getBlockState(), plant);
        }
    }
}
