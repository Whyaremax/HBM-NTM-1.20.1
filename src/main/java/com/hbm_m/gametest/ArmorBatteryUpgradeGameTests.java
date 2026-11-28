package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ArmorBatteryUpgradeGameTests {
    private static final long BASE = 1_000_000;

    @GameTest(template = "empty", batch = "ppe_capacitor_packs")
    public static void eachUpgradeConsumesOriginalPaidAssemblerPack(GameTestHelper h) {
        var gold = WatzProgressionGameTests.assemble(h, "capacitor_gold_pack",
                List.of(new ItemStack(ModItems.PLATE_STEEL.get(), 8), new ItemStack(ModItems.WIRE_DENSE_GOLD.get(), 16)));
        var plastic = ModItems.getIngot(ModIngots.POLYMER).get();
        var niobium = WatzProgressionGameTests.assemble(h, "capacitor_niobium_pack",
                List.of(new ItemStack(plastic, 12), new ItemStack(ModItems.WIRE_DENSE_NIOBIUM.get(), 24)));
        var tantalumBill = List.of(new ItemStack(ModItems.getIngot(ModIngots.PVC).get(), 16),
                new ItemStack(ModItems.getIngot(ModIngots.TANTALIUM).get(), 24));
        var tantalum = WatzProgressionGameTests.assemble(h, "capacitor_tantalum_pack", tantalumBill);
        h.assertTrue(WatzProgressionGameTests.assemble(h, "capacitortantalum", tantalumBill)
                        .is(ModItems.CAPACITOR_TANTALUM.get()),
                "The existing tantalum component template was shadowed by the new pack");
        var packs = List.of(gold, niobium, tantalum);
        var upgrades = List.of(ModItems.ARMOR_BATTERY.get(), ModItems.ARMOR_BATTERY_MK2.get(), ModItems.ARMOR_BATTERY_MK3.get());
        var shells = List.of(ModItems.PLATE_STEEL.get(), plastic, ModItems.PLATE_GOLD.get());
        int[] rates = {10_000, 100_000, 500_000};
        for (int tier = 0; tier < packs.size(); tier++) {
            var pack = packs.get(tier);
            var fe = pack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            int rate = rates[tier];
            h.assertTrue(pack.getMaxStackSize() == 1 && fe.getMaxEnergyStored() == rate * 600 && fe.getEnergyStored() == 0
                            && fe.receiveEnergy(rate * 2, true) == rate && !pack.hasTag(),
                    "New capacitor pack has the wrong limits or simulation created free energy");
            h.assertTrue(fe.receiveEnergy(rate * 2, false) == rate && fe.extractEnergy(rate * 2, true) == rate
                            && fe.getEnergyStored() == rate && fe.extractEnergy(rate * 2, false) == rate,
                    "Capacitor pack does not conserve bidirectional Forge Energy");
            fe.receiveEnergy(rate, false); // A charged pack must still be accepted as one ingredient.
            var upgrade = upgrades.get(tier);
            var craftId = "armor/" + BuiltInRegistries.ITEM.getKey(upgrade).getPath();
            var p = new ItemStack(shells.get(tier));
            var w = new ItemStack(ModItems.WIRE_DENSE_MINGRADE.get());
            var crafted = WatzProgressionGameTests.craft(h, craftId,
                    List.of(p, w, p, p, pack, p, p, w, p));
            h.assertTrue(crafted.is(upgrade) && !crafted.hasTag()
                            && !crafted.getCapability(ForgeCapabilities.ENERGY).isPresent(),
                    "Crafted capacity upgrade carried free energy from the consumed pack");
            var recipe = h.getLevel().getRecipeManager().byKey(RefStrings.resourceLocation(craftId)).orElseThrow();
            h.assertTrue(recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(pack)),
                    "Recipe no longer accepts the original portable pack");
        }
        MainRegistry.LOGGER.info("HBM_ARMOR_CAPACITOR_PACKS_PASS paidAssembler=3 exactBills=true normalCapacitorKept=true feedAndExtract=true upgradesCrafted=3");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_armor_battery_swap")
    public static void fitChargeReloadAndDowngradeWithoutResurrectingEnergy(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 1, 2)));
        var armor = (ModArmorFSBPowered) ModItems.HEV_PLATE.get();
        var chest = new ItemStack(armor);
        var menu = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
        var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        var batterySlot = menu.getSlot(ArmorModificationHelper.battery);
        var upgrades = List.of(ModItems.ARMOR_BATTERY.get(), ModItems.ARMOR_BATTERY_MK2.get(), ModItems.ARMOR_BATTERY_MK3.get());
        var max = new long[]{1_250_000, 1_500_000, 2_000_000};
        try {
            center.set(new ItemStack(Items.IRON_CHESTPLATE));
            h.assertFalse(batterySlot.mayPlace(new ItemStack(upgrades.get(0))), "A passive vanilla chestplate accepted an unusable battery");
            center.remove(1);
            for (int i = 0; i < upgrades.size(); i++) {
                var module = new ItemStack(upgrades.get(i));
                center.set(chest);
                h.assertTrue(batterySlot.mayPlace(module), "Battery slot rejected a valid powered piece");
                batterySlot.set(module);
                chest = center.remove(1);
                h.assertTrue(armor.getMaxCharge(chest) == max[i] && armor.getCharge(chest) == 0
                                && chest.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).getMaxEnergyStored() == max[i],
                        "Fitted battery did not increase live FE capacity without creating charge");
            }
            var fe = chest.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(fe.receiveEnergy(100_000, true) == 10_000 && fe.getEnergyStored() == 0
                            && fe.receiveEnergy(100_000, false) == 10_000 && !fe.canExtract(),
                    "Equipped armor did not respond normally to a Forge Energy charger after fitting");
            var batteryAt = new BlockPos(1, 1, 1);
            h.setBlock(batteryAt, ModBlocks.MACHINE_BATTERY.get());
            var charger = (MachineBatteryBlockEntity) h.getBlockEntity(batteryAt);
            charger.setEnergyStored(15_000);
            charger.getInventory().setStackInSlot(1, chest);
            MachineBatteryBlockEntity.tick(h.getLevel(), charger.getBlockPos(), charger.getBlockState(), charger);
            h.assertTrue(armor.getCharge(chest) > 10_000 && armor.getCharge(chest) + charger.getEnergyStored() == 25_000,
                    "The real battery block lost or duplicated charge after the module swap");
            charger.getInventory().setStackInSlot(1, ItemStack.EMPTY);
            armor.setCharge(chest, 1_800_000);
            chest = ItemStack.of(chest.save(new CompoundTag()));
            h.assertTrue(armor.getCharge(chest) == 1_800_000 && armor.getMaxCharge(chest) == 2_000_000, "Payoff did not survive serialization");
            center.set(chest);
            var removed = batterySlot.remove(1);
            batterySlot.onTake(player, removed);
            chest = center.remove(1);
            h.assertTrue(removed.is(upgrades.get(2)) && armor.getCharge(chest) == BASE && chest.getTag().getLong("charge") == BASE,
                    "Taken module was lost or excess charge was only hidden");
            var cached = chest.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            chest.getOrCreateTag().putLong("charge", 1_800_000); // Simulates the old stale-capacity-save bug.
            ArmorModificationHelper.applyMod(chest, removed);
            h.assertTrue(cached.getEnergyStored() == BASE && cached.getMaxEnergyStored() == 2_000_000
                            && cached.receiveEnergy(1, false) == 1 && armor.getCharge(chest) == BASE + 1,
                    "Refitting revived old charge or detached an existing Forge Energy view");
            MainRegistry.LOGGER.info("HBM_ARMOR_BATTERY_SWAP_PASS caps=3 unpoweredRejected=true actualCharger=true saved=true overflowDiscarded=true cachedForgeView=true");
        } finally { player.discard(); }
        h.succeed();
    }
}
