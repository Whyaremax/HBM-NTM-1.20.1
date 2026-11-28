package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.FauArmor;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.util.ArmorUtil;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class FauGameTests {
    private FauGameTests() {}

    static List<Item> pieces() {
        return List.of(ModItems.FAU_HELMET.get(), ModItems.FAU_PLATE.get(), ModItems.FAU_LEGS.get(), ModItems.FAU_BOOTS.get());
    }

    static void equip(Player wearer, long charge) {
        var pieces = pieces();
        for (int i = 0; i < pieces.size(); i++) {
            var item = (FauArmor) pieces.get(i);
            var stack = new ItemStack(item);
            item.setCharge(stack, charge);
            wearer.setItemSlot(EnvironmentSuitGameTests.SLOTS[i], stack);
        }
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "fau_recipes")
    public static void fauUsesCountedTierSixPlatesAndFourOriginalLayouts(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var pos = new BlockPos(3, 1, 3);
        var invoice = player.getInventory();
        var plate = ModItems.PLATE_ARMOR_FAU.get();
        try {
            // Fixture seeds the exact named inputs, not a claim that their
            // legacy acquisition systems are already in the port.
            invoice.setItem(0, new ItemStack(ModItems.getIngot(ModIngots.METEORITE_FORGED).get(), 64));
            invoice.setItem(1, new ItemStack(ModItems.getIngot(ModIngots.DESH).get(), 16));
            invoice.setItem(2, new ItemStack(ModItems.BILLET_YHARONITE.get(), 16));
            var recipe = ResourceLocation.fromNamespaceAndPath("hbm_m", "anvil/fusion/craft_plate_armor_fau");
            h.setBlock(pos, ModBlocks.ANVIL_SATURNITE.get());
            var low = (AnvilBlockEntity) h.getBlockEntity(pos);
            low.setSelectedRecipeId(recipe);
            var original = invoice.save(new ListTag());
            h.assertTrue(!low.craft(player, true) && original.equals(invoice.save(new ListTag())),
                    "Tier-five anvil charged FAU inputs or crafted the tier-six plate");
            h.setBlock(pos, Blocks.AIR);
            h.setBlock(pos, ModBlocks.ANVIL_SCHRABIDATE.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(pos);
            anvil.setSelectedRecipeId(recipe);
            h.assertTrue(anvil.craft(player, true)
                            && invoice.items.stream().filter(s -> s.is(plate)).mapToInt(ItemStack::getCount).sum() == 16
                            && invoice.items.stream().allMatch(s -> s.isEmpty() || s.is(plate)),
                    "Tier-six anvil must consume four forged ingots, one Desh, and one billet per plate");
            ItemStack p = new ItemStack(plate), e = ItemStack.EMPTY, m = new ItemStack(ModItems.MOTOR_DESH.get()),
                    f = new ItemStack(ModItems.GAS_MASK_FILTER.get()), d = new ItemStack(ModItems.BILLET_POLONIUM.get());
            var patterns = List.of(
                    List.of(p, new ItemStack(Items.RED_WOOL), p, p, new ItemStack(ModItems.STARMETAL_HELMET.get()), p,
                            f, new ItemStack(ModItems.PIPE_STEEL.get()), f),
                    List.of(m, new ItemStack(ModItems.DEMON_CORE_CLOSED.get()), m, p, new ItemStack(ModItems.STARMETAL_CHESTPLATE.get()), p,
                            p, new ItemStack(ModBlocks.ANCIENT_SCRAP.get()), p),
                    List.of(m, p, m, p, new ItemStack(ModItems.STARMETAL_LEGGINGS.get()), p, p, d, p),
                    List.of(p, d, p, p, new ItemStack(ModItems.STARMETAL_BOOTS.get()), p, e, e, e));
            var aliases = List.of("helmet", "plate", "legs", "boots");
            for (int i = 0; i < aliases.size(); i++) {
                var stack = WatzProgressionGameTests.craft(h, "armor/fau_" + aliases.get(i), patterns.get(i));
                h.assertTrue(stack.is(pieces().get(i)) && stack.getItem() instanceof FauArmor item
                                && item.getEquipmentSlot() == EnvironmentSuitGameTests.SLOTS[i],
                        "Invalid FAU output or armor slot: " + aliases.get(i));
                var armor = (FauArmor) stack.getItem();
                var energy = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                h.assertTrue(armor.getMaxCharge(stack) == 10_000_000 && armor.getCharge(stack) == 0
                                && energy.receiveEnergy(50_000, true) == 10_000 && armor.getCharge(stack) == 0
                                && energy.receiveEnergy(50_000, false) == 10_000 && !energy.canExtract()
                                && armor.getCharge(ItemStack.of(stack.save(new CompoundTag()))) == 10_000,
                        "FAU does not have the stated FE limits and independent persistent cells");
            }
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_FAU_RECIPES_PASS injectedInputs=true countedTierSix=true originalFourCrafts=true savedFE=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "fau_exposure")
    public static void fauPassiveDigammaShieldAndPoweredSealAreIndependent(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 2, 2)));
        player.setGameMode(GameType.SURVIVAL);
        player.tickCount = 240; // Exercise the exposure path outside the spawn grace interval.
        try {
            equip(player, 60_000);
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            var armor = (FauArmor) chest.getItem();
            armor.onArmorTick(chest, h.getLevel(), player);
            var jump = player.getEffect(MobEffects.JUMP);
            h.assertTrue(ModArmorFSB.hasFSBArmor(player) && jump != null && jump.getAmplifier() == 1
                            && armor.getSpecs().hasThermal && armor.getSpecs().hasGeigerSound
                            && ArmorUtil.checkForHazmat(player) && ArmorUtil.checkForHaz2(player)
                            && RespiratorItem.blockExposure(player, Protection.LUNG_GAS)
                            && RespiratorItem.blockGlare(player) && HazmatRegistry.getResistance(player) == 4D,
                    "Powered suit missing original Jump II, optics, high hazard seal or shielding");
            var event = new net.minecraftforge.event.entity.living.LivingFallEvent(player, 15, 1);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
            h.assertTrue(event.isCanceled() && armor.getCharge(chest) < 60_000,
                    "FAU fall protection did not consume power");

            equip(player, 0);
            ContaminationUtil.applyDigammaData(player, .25F);
            h.assertTrue(FauArmor.wearsFullSuit(player) && !ModArmorFSB.hasFSBArmor(player)
                            && !ArmorUtil.checkForHazmat(player) && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS)
                            && HazmatRegistry.getResistance(player) == 4D && HbmLivingProps.getDigamma(player) == 0,
                    "Power loss confused passive radiation/digamma shielding with the powered seal");

            var type = ContaminationUtil.HazardType.DIGAMMA;
            h.assertFalse(ContaminationUtil.contaminate(player, type, ContaminationUtil.ContaminationType.DIGAMMA, 0.25F),
                    "An ordinary digamma source penetrated all four pieces");
            h.assertTrue(ContaminationUtil.contaminate(player, type, ContaminationUtil.ContaminationType.DIGAMMA2, 0.25F),
                    "A stronger source incorrectly used ordinary digamma shielding");
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.HEV_BOOTS.get()));
            ContaminationUtil.applyDigammaData(player, .25F);
            h.assertTrue(!ArmorUtil.checkForDigamma(player) && HbmLivingProps.getDigamma(player) == .5F,
                    "A mixed suit still suppressed ordinary digamma");
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_FAU_EXPOSURE_PASS passiveDigamma=true strongerSourceBypasses=true poweredGlareAndSeal=true jumpII=true fallShield=true");
        h.succeed();
    }
}
