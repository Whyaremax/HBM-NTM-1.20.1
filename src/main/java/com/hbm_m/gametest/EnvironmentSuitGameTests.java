package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.EnvironmentSuitArmor;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class EnvironmentSuitGameTests {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static List<Item> pieces() {
        return List.of(ModItems.ENVSUIT_HELMET.get(), ModItems.ENVSUIT_PLATE.get(),
                ModItems.ENVSUIT_LEGS.get(), ModItems.ENVSUIT_BOOTS.get());
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "armor_progression")
    public static void m1ttyCraftsEveryPieceAndSavesItsCell(GameTestHelper h) {
        var titanium = new ItemStack(ModItems.PLATE_TITANIUM.get());
        var cast = new ItemStack(ModItems.PLATE_CAST_TITANIUM.get());
        var rubber = new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get());
        var empty = ItemStack.EMPTY;
        var patterns = List.of(
                List.of(titanium, new ItemStack(ModItems.MICROCHIP.get()), titanium, titanium,
                        new ItemStack(Items.GLASS_PANE), titanium, rubber, rubber, rubber),
                List.of(titanium, empty, titanium, titanium, cast, titanium, rubber, rubber, rubber),
                List.of(titanium, cast, titanium, rubber, empty, rubber, titanium, empty, titanium),
                List.of(rubber, empty, rubber, titanium, empty, titanium, empty, empty, empty));
        String[] IDs = {"helmet", "plate", "legs", "boots"};
        var items = pieces();
        var wearer = wearer(h, new BlockPos(1, 2, 1));
        try {
            for (int i = 0; i < items.size(); i++) {
                var stack = WatzProgressionGameTests.craft(h, "armor/envsuit_" + IDs[i], patterns.get(i));
                h.assertTrue(stack.is(items.get(i)) && stack.getItem() instanceof EnvironmentSuitArmor && stack.getCount() == 1,
                        "Environment Suit recipe did not produce the matching armor");
                var piece = (EnvironmentSuitArmor) stack.getItem();
                var fe = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                h.assertTrue(piece.getEquipmentSlot() == SLOTS[i] && piece.getCharge(stack) == 0
                                && piece.getMaxCharge(stack) == 100_000 && fe.receiveEnergy(50_000, true) == 1000
                                && piece.getCharge(stack) == 0 && fe.receiveEnergy(50_000, false) == 1000 && !fe.canExtract(),
                        "M1TTY cell or slot does not match the intended contract");
                var reloaded = ItemStack.of(stack.save(new CompoundTag()));
                h.assertTrue(piece.getCharge(reloaded) == 1_000, "M1TTY lost its saved charge");
                wearer.setItemSlot(SLOTS[i], reloaded);
            }
            h.assertTrue(EnvironmentSuitArmor.isEnabled(wearer) && ArmorUtil.checkForHazmat(wearer)
                            && ArmorUtil.checkAsbestosChestProtection(wearer) && RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS)
                            && Math.abs(HazmatRegistry.getResistance(wearer) - 1D) < 0.001,
                    "Complete charged suit did not seal or grant the passive radiation coefficient");
            var helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
            wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.HEV_HELMET.get()));
            h.assertFalse(EnvironmentSuitArmor.isEnabled(wearer) || RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS),
                    "A mixed electric set activated the seal");
            wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_ENVIRONMENT_RECIPES_PASS allSlotsCrafted=true boundedFE=true savedCharge=true seal=true mixedRejected=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "environment_life_support", timeoutTicks = 100)
    public static void m1ttySuppliesAirAndClearsSwimAssistOnPowerLoss(GameTestHelper h) {
        for (var pos : BlockPos.betweenClosed(new BlockPos(1, 1, 1), new BlockPos(5, 5, 5))) {
            boolean outer = pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 1 || pos.getZ() == 5
                    || pos.getY() == 1 || pos.getY() == 5;
            h.setBlock(pos, outer ? Blocks.STONE : Blocks.WATER);
        }
        var wearer = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(3, 2, 3)));
        wearer.setGameMode(GameType.SURVIVAL);
        equip(wearer, 90_000);
        wearer.setAirSupply(8);
        wearer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0, false, false));
        h.succeedWhen(() -> {
            h.assertTrue(wearer.isInWater() && EnvironmentSuitArmor.underwaterOptics(wearer), "Player has not entered the powered dive");
            var swim = wearer.getAttribute(ForgeMod.SWIM_SPEED.get());
            h.assertTrue(swim != null, "Forge swim attribute is not available");
            h.assertTrue(wearer.getAirSupply() >= wearer.getMaxAirSupply() - 1
                            && Math.abs(swim.getValue() - 1.75 * swim.getBaseValue()) < 0.0001,
                    "Worn suit did not supply air and swim assist on the real world tick");
            wearer.setSprinting(true);
            double vanillaSprint = wearer.getAttributeValue(Attributes.MOVEMENT_SPEED);
            EnvironmentSuitArmor.updateLifeSupport(wearer);
            h.assertTrue(wearer.getAttributeValue(Attributes.MOVEMENT_SPEED) > vanillaSprint,
                    "Powered sprint assist did not engage");
            var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
            ((EnvironmentSuitArmor) boots.getItem()).setCharge(boots, 0);
            wearer.setAirSupply(20);
            EnvironmentSuitArmor.updateLifeSupport(wearer);
            h.assertTrue(!EnvironmentSuitArmor.underwaterOptics(wearer)
                            && swim.getValue() == swim.getBaseValue() && wearer.getAirSupply() == 20
                            && Math.abs(wearer.getAttributeValue(Attributes.MOVEMENT_SPEED) - vanillaSprint) < 0.0001
                            && wearer.hasEffect(MobEffects.NIGHT_VISION),
                    "Lost power leaked an assist or removed an independent night-vision effect");
            MainRegistry.LOGGER.info("HBM_ENVIRONMENT_WATER_PASS realWater=true air=true swim=true sprint=true powerLoss=true potionPreserved=true");
            wearer.discard();
        });
    }

    private static ServerPlayer wearer(GameTestHelper h, BlockPos at) {
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(at));
        wearer.setGameMode(GameType.SURVIVAL);
        return wearer;
    }

    static void equip(ServerPlayer wearer, long charge) {
        var set = pieces();
        for (int i = 0; i < set.size(); i++) {
            var stack = new ItemStack(set.get(i));
            ((EnvironmentSuitArmor) stack.getItem()).setCharge(stack, charge);
            wearer.setItemSlot(SLOTS[i], stack);
        }
    }
}
