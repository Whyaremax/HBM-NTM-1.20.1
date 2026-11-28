package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.inventory.menu.AnvilMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.special.HotForgingIngot;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class DntMetallurgyGameTests {
    private static final BlockPos ANVIL = new BlockPos(2, 1, 2);
    private static final BlockPos FURNACE = new BlockPos(4, 1, 2);
    private static final TagKey<Item> NO_EMC = TagKey.create(Registries.ITEM, RefStrings.resourceLocation("projecte_no_emc"));

    private DntMetallurgyGameTests() {}

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "dnt_chainsteel")
    public static void chainsteelUsesTenPaidHotFolds(GameTestHelper h) {
        var empty = ItemStack.EMPTY;
        var cold = WatzProgressionGameTests.craft(h, "chainsteel/dust_steel", List.of(
                new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()),
                new ItemStack(ModItems.getPowders(ModPowders.COAL).get()), empty, empty, empty, empty, empty, empty, empty));
        h.assertTrue(cold.is(ModItems.dustedSteel(0, false).get()), "Steel and coal dust did not produce base Dusted Steel");
        h.setBlock(FURNACE, Blocks.FURNACE);
        var furnace = (FurnaceBlockEntity) h.getBlockEntity(FURNACE);
        furnace.setItem(1, new ItemStack(Items.COAL_BLOCK, 2));
        h.setBlock(ANVIL, ModBlocks.ANVIL_STEEL.get());
        var wearer = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(ANVIL.above()));
        try {
            for (int fold = 0; fold < ModItems.CHAINSTEEL_FOLDS; fold++) {
                // Exercise each recurrence with two physically smelted inputs. Its count
                // invariant proves the ten levels require 2^10 base ingots for one output.
                furnace.setItem(0, cold.copyWithCount(2));
                for (int tick = 0; tick < 405; tick++) FurnaceBlockEntity.serverTick(h.getLevel(),
                        furnace.getBlockPos(), furnace.getBlockState(), furnace);
                var first = furnace.removeItem(2, 1);
                var second = furnace.removeItem(2, 1);
                var correctStage = ModItems.dustedSteel(fold, true).get();
                int stageHeat = 200 - 10 * fold;
                h.assertTrue(first.is(correctStage) && second.is(correctStage) && first.is(NO_EMC)
                                && HotForgingIngot.heat(first) == stageHeat && furnace.getItem(0).isEmpty(),
                        "Incorrect paid reheating or heat price at fold " + fold);
                if (fold == 0) {
                    var tooLow = (AnvilBlockEntity) h.getBlockEntity(ANVIL);
                    tooLow.getItemHandler().setStackInSlot(0, first.copy());
                    tooLow.getItemHandler().setStackInSlot(1, second.copy());
                    h.assertTrue(tooLow.getItemHandler().getStackInSlot(2).isEmpty(), "Tier two accepted hot folding");
                    tooLow.getItemHandler().setStackInSlot(0, empty);
                    tooLow.getItemHandler().setStackInSlot(1, empty);
                    h.setBlock(ANVIL, Blocks.AIR);
                    h.setBlock(ANVIL, ModBlocks.ANVIL_DESH.get());
                }
                var anvil = (AnvilBlockEntity) h.getBlockEntity(ANVIL);
                var slots = anvil.getItemHandler();
                slots.setStackInSlot(0, cold);
                slots.setStackInSlot(1, second);
                h.assertTrue(slots.getStackInSlot(2).isEmpty(), "Anvil accepted a cold folded ingot");
                slots.setStackInSlot(0, new ItemStack(ModItems.dustedSteel((fold + 1) % 10, true).get()));
                h.assertTrue(slots.getStackInSlot(2).isEmpty(), "Anvil mixed different fold grades");
                wearer.getInventory().setItem(0, first);
                cool(wearer, stageHeat / 2);
                var saved = ItemStack.of(first.save(new CompoundTag()));
                cool(wearer, 1);
                slots.setStackInSlot(0, first);
                h.assertTrue(slots.getStackInSlot(2).isEmpty(), "Anvil accepted an ingot below half heat");
                wearer.getInventory().setItem(0, empty);
                slots.setStackInSlot(0, saved);
                var menu = new AnvilMenu(1, wearer.getInventory(), anvil);
                menu.clicked(38, 0, ClickType.PICKUP, wearer);
                var produced = menu.getCarried();
                menu.setCarried(empty);
                var expected = fold == 9 ? ModItems.getIngot(ModIngots.CHAINSTEEL_HOT).get()
                        : ModItems.dustedSteel(fold + 1, true).get();
                h.assertTrue(produced.is(expected) && produced.is(NO_EMC) && produced.getCount() == 1
                                && HotForgingIngot.heat(produced) == (stageHeat - 10) * 3 / 4
                                && slots.getStackInSlot(0).isEmpty() && slots.getStackInSlot(1).isEmpty(),
                        "Taking fold " + (fold + 1) + " did not debit two hot inputs and preserve their mean heat");
                wearer.getInventory().setItem(0, produced);
                cool(wearer, stageHeat);
                cold = wearer.getInventory().getItem(0);
                var cooledGrade = fold == 9 ? ModItems.getIngot(ModIngots.CHAINSSTEEL).get()
                        : ModItems.dustedSteel(fold + 1, false).get();
                h.assertTrue(cold.is(cooledGrade) && cold.getCount() == 1, "Cooling lost the completed fold");
                wearer.getInventory().setItem(0, empty);
            }
            h.assertTrue(cold.is(ModItems.getIngot(ModIngots.CHAINSSTEEL).get()), "Terminal ingot is not the published Chainsteel item");
        } finally {
            wearer.discard();
        }
        MainRegistry.LOGGER.info("HBM_DNT_CHAINSTEEL_PASS furnace=true folds=10 twoInOneOut=true heatSaved=true hotNoEmc=true");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_ppe", template = "empty", batch = "dnt_plating")
    public static void paidDntPlatingAndLunarUpgrades(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(ANVIL.above()));
        var plate = ModItems.PLATE_ARMOR_DNT.get();
        var platingId = RefStrings.resourceLocation("anvil/particle/craft_plate_armor_dnt");
        try {
            var level = h.getLevel();
            h.assertTrue(level.getRecipeManager().byKey(RefStrings.resourceLocation("armor/plate_armor_dnt")).isEmpty(),
                    "The old DNT plate shortcut still bypasses the tier-seven bill");
            var inv = player.getInventory();
            inv.setItem(0, new ItemStack(ModItems.PLATE_DINEUTRONIUM.get(), 49));
            inv.setItem(1, new ItemStack(ModItems.PARTICLE_SPARKTICLE.get(), 13));
            inv.setItem(2, new ItemStack(ModItems.PLATE_ARMOR_FAU.get(), 64));
            inv.setItem(3, new ItemStack(ModItems.PLATE_ARMOR_FAU.get(), 9));
            h.setBlock(ANVIL, ModBlocks.ANVIL_SCHRABIDATE.get());
            var anvil = (AnvilBlockEntity) h.getBlockEntity(ANVIL);
            anvil.setSelectedRecipeId(platingId);
            var before = inv.save(new ListTag());
            h.assertTrue(!anvil.craft(player, true) && before.equals(inv.save(new ListTag())), "Tier-six anvil took a tier-seven material bill");
            h.setBlock(ANVIL, Blocks.AIR);
            h.setBlock(ANVIL, ModBlocks.ANVIL_DNT.get());
            anvil = (AnvilBlockEntity) h.getBlockEntity(ANVIL);
            anvil.setSelectedRecipeId(platingId);
            h.assertTrue(anvil.craft(player, true)
                            && count(player, plate) == 12 && count(player, ModItems.PLATE_DINEUTRONIUM.get()) == 1
                            && count(player, ModItems.PARTICLE_SPARKTICLE.get()) == 1 && count(player, ModItems.PLATE_ARMOR_FAU.get()) == 1,
                    "Anvil did not consume exactly 4 DNT plates, 1 Sparkticle and 6 FAU plates per armor plate");
            var paidPlate = inv.items.stream().filter(stack -> stack.is(plate)).findFirst().orElseThrow();
            var chainsteel = ModItems.getIngot(ModIngots.CHAINSSTEEL).get();
            assertArmor(h, player, paidPlate, chainsteel, "helmet", ModItems.BJ_HELMET.get(),
                    ModItems.QUANTUM_CIRCUIT.get(), ModItems.DNT_HELMET.get(), EquipmentSlot.HEAD);
            assertArmor(h, player, paidPlate, chainsteel, "boots", ModItems.BJ_BOOTS.get(),
                    ModItems.DEMON_CORE_CLOSED.get(), ModItems.DNT_BOOTS.get(), EquipmentSlot.FEET);
        } finally {
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_DNT_PLATING_PASS tierSeven=true exactBatch=true originalHelmet=true originalBoots=true charged=true");
        h.succeed();
    }

    private static void assertArmor(GameTestHelper h, Player player, ItemStack plate, Item chainsteel, String part,
                                    Item lunar, Item special, Item expected, EquipmentSlot slot) {
        var result = WatzProgressionGameTests.craft(h, "armor/dnt_" + part,
                List.of(plate, new ItemStack(special), plate, plate, new ItemStack(lunar), plate,
                        plate, new ItemStack(chainsteel), plate));
        h.assertTrue(result.is(expected) && result.getItem() instanceof DNTArmor armor && armor.getEquipmentSlot() == slot
                        && armor.getCharge(result) == 0
                        && result.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new)
                                .receiveEnergy(1_000, false) == 1_000,
                "DNT Lunar upgrade did not create valid rechargeable armor: " + part);
        player.setItemSlot(slot, result);
        h.assertTrue(player.getItemBySlot(slot).is(expected), "Restored armor does not equip");
    }

    private static int count(Player player, Item item) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void cool(Player owner, int ticks) {
        for (int i = 0; i < ticks; i++) {
            var slot = owner.getInventory().getItem(0);
            if (!(slot.getItem() instanceof HotForgingIngot hot)) break;
            hot.inventoryTick(slot, owner.level(), owner, 0, true);
        }
    }
}
