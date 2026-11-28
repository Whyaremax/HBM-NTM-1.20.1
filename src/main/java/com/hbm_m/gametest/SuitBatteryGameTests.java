package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.HEVArmor;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class SuitBatteryGameTests {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET);

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "suit_battery")
    public static void sourceRecipesAndConversionsPreservePaidBatteryCount(GameTestHelper h) {
        var wire = new ItemStack(ModItems.WIRE_GOLD.get());
        var cobalt = new ItemStack(ModItems.getPowder(ModIngots.COBALT).get());
        var insulator = new ItemStack(ModItems.INSULATOR.get());
        var redstone = new ItemStack(Items.REDSTONE);
        var e = ItemStack.EMPTY;
        for (boolean reverse : new boolean[] {false, true}) {
            var made = WatzProgressionGameTests.craft(h, "armor/suit_battery" + (reverse ? "_reversed" : ""),
                    List.of(e, wire, e, insulator, reverse ? cobalt : redstone, insulator,
                            insulator, reverse ? redstone : cobalt, insulator));
            h.assertTrue(made.is(ModItems.SUIT_BATTERY.get()) && made.getCount() == 4
                            && made.getMaxStackSize() == 4 && !made.getCapability(ForgeCapabilities.ENERGY).isPresent(),
                    "Legacy batch did not yield four one-use, non-capability batteries");
            var placed = WatzProgressionGameTests.craft(h, "armor/suit_battery_to_block",
                    List.of(made.copyWithCount(1), e, e, e, e, e, e, e, e));
            h.assertTrue(placed.is(ModBlocks.HEV_BATTERY.get().asItem()) && placed.getCount() == 1, "Placement conversion multiplied cells");
            var portable = WatzProgressionGameTests.craft(h, "armor/suit_battery_from_block",
                    List.of(placed, e, e, e, e, e, e, e, e));
            h.assertTrue(portable.is(ModItems.SUIT_BATTERY.get()) && portable.getCount() == 1, "Portable conversion multiplied cells");
        }
        MainRegistry.LOGGER.info("HBM_SUIT_BATTERY_RECIPES_PASS bothSourceShapes=true roundtripOneToOne=true noFEOutput=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "suit_battery")
    public static void batterySpendsExactlyOnePickupWithoutChargingAnInvalidSuit(GameTestHelper h) {
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        wearer.setGameMode(GameType.SURVIVAL);
        var pieces = List.of(ModItems.HEV_HELMET.get(), ModItems.HEV_PLATE.get(), ModItems.HEV_LEGS.get(), ModItems.HEV_BOOTS.get());
        var hand = InteractionHand.MAIN_HAND;
        var level = h.getLevel();
        var block = ModBlocks.HEV_BATTERY.get();
        var at = new BlockPos(2, 1, 1);
        var pos = h.absolutePos(at);
        var hit = new BlockHitResult(Vec3.atLowerCornerWithOffset(pos, .5, .375, .5), Direction.UP, pos, false);
        try {
            var battery = new ItemStack(ModItems.SUIT_BATTERY.get(), 2);
            wearer.setItemInHand(hand, battery);
            h.setBlock(at, block);
            var state = level.getBlockState(pos);
            h.assertTrue(state.getShape(level, pos).bounds().getXsize() == .25
                            && state.getCollisionShape(level, pos).bounds().getYsize() == .375
                            && state.getLightEmission() == 10,
                    "Pickup has the wrong collision or light");
            for (int i = 0; i < pieces.size(); i++) wearer.setItemSlot(SLOTS.get(i), new ItemStack(pieces.get(i)));
            var helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
            wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.T51_HELMET.get()));
            h.assertFalse(wearer.gameMode.useItem(wearer, level, battery, hand).consumesAction(),
                    "Mixed armor activated portable battery");
            h.assertFalse(state.use(level, wearer, hand, hit).consumesAction(), "Mixed armor activated the placed pickup");
            h.assertTrue(battery.getCount() == 2 && level.getBlockState(pos).is(block), "A rejected activation spent a battery");
            wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
            var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
            ((HEVArmor) boots.getItem()).setCharge(boots, 990_000);
            h.assertTrue(!HEVArmor.hasPoweredSeal(wearer) && wearer.gameMode.useItem(wearer, level, battery, hand).consumesAction()
                            && battery.getCount() == 1 && HEVArmor.hasPoweredSeal(wearer),
                    "Portable battery did not restore the full suit or consume exactly one use");
            for (var slot : SLOTS) {
                var piece = wearer.getItemBySlot(slot);
                var loaded = ItemStack.of(piece.save(new CompoundTag()));
                long expected = slot == EquipmentSlot.FEET ? 1_000_000 : 150_000;
                h.assertTrue(charge(piece) == expected && charge(loaded) == expected, "Portable charge or cap is wrong in " + slot);
            }
            wearer.setShiftKeyDown(true);
            h.assertFalse(state.use(level, wearer, hand, hit).consumesAction(), "Sneaking spent a placed cell");
            wearer.setShiftKeyDown(false);
            h.assertTrue(state.use(level, wearer, hand, hit).consumesAction() && level.getBlockState(pos).isAir(),
                    "Placed cell did not consume itself");
            h.assertFalse(state.use(level, wearer, hand, hit).consumesAction(), "Stale block interaction granted a second charge");
            h.assertTrue(charge(helmet) == 300_000 && charge(boots) == 1_000_000 && battery.getCount() == 1,
                    "Placed cell did not pay exactly once or spent the held cell");
            h.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(pos).inflate(2)).isEmpty(), "Using the block dropped a reclaimable cell");
            for (var worn : wearer.getArmorSlots()) ((HEVArmor) worn.getItem()).setCharge(worn, 1_000_000);
            h.setBlock(at, block);
            h.assertFalse(state.use(level, wearer, hand, hit).consumesAction()
                            || wearer.gameMode.useItem(wearer, level, battery, hand).consumesAction(),
                    "A full suit wasted a cell");
            h.assertTrue(battery.getCount() == 1 && level.getBlockState(pos).is(block), "A full suit changed the pickup or inventory");
            h.assertTrue(level.destroyBlock(pos, true), "Unused placeable pickup could not be recovered");
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(pos).inflate(2));
            h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(block.asItem()) && drops.get(0).getItem().getCount() == 1,
                    "Breaking an unused pickup did not return exactly one block");
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_SUIT_BATTERY_USE_PASS mixedRejected=true paidOnce=true chargeClamped=true emptySuitRestored=true noDropOnUse=true recoverUnused=true");
        h.succeed();
    }

    static long charge(ItemStack piece) {
        return piece.getItem() instanceof ModArmorFSBPowered powered ? powered.getCharge(piece) : -1;
    }
}
