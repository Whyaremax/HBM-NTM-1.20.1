package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.menu.ChemicalPlantLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ChemicalPlantLayoutGameTests {
    @GameTest(template = "empty", batch = "chemical_layout")
    public static void signedShortMenuPacketsPreserveActualPlantPowerAndProgress(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2); h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var saved = plant.saveWithoutMetadata();
        saved.putLong("energy", 4_000_123_456L); saved.putLong("capacity", 8_000_654_321L);
        saved.putDouble("Progress_0", 65_000); saved.putInt("MaxProgress_0", 90_000); saved.putBoolean("didProcess", true);
        plant.load(saved);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, plant.getBlockPos().above(4));
        try {
            var wire = new net.minecraft.world.inventory.SimpleContainerData(13);
            for (int i = 0; i < 13; i++) wire.set(i, (short) plant.getMenuData().get(i));
            var received = new com.hbm_m.inventory.menu.MachineChemicalPlantMenu(1, player.getInventory(), plant, wire);
            h.assertTrue(received.getEnergyStored() == 4_000_123_456L && received.getMaxEnergyStored() == 8_000_654_321L,
                    "Actual plant menu loses energy bits in vanilla signed-short packets");
            h.assertTrue(received.getProgress() == 65_000 && received.getMaxProgress() == 90_000 && received.getDidProcess(),
                    "Actual plant menu loses long duration or processing state");
            h.assertTrue(received.getProgressScaled(70) == 50, "Plant progress scaling overflowed");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "chemical_layout")
    public static void realMenuSlotsStayInsideCompactPanelAndShareLiveInventory(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, plant.getBlockPos().above(4));
        try {
            var menu = plant.createMenu(1, player.getInventory(), player);
            h.assertTrue(menu != null && menu.slots.size() == 58, "Chemical plant lost machine/player slots");
            for (var slot : menu.slots) {
                h.assertTrue(slot.x >= 1 && slot.y >= 1 && slot.x + 17 <= ChemicalPlantLayout.WIDTH
                        && slot.y + 17 <= ChemicalPlantLayout.HEIGHT, "Chemical plant slot frame escapes panel: " + slot.index);
            }
            h.assertTrue(menu.getSlot(22).y == ChemicalPlantLayout.INVENTORY_Y
                    && menu.getSlot(49).y == ChemicalPlantLayout.HOTBAR_Y, "Player inventory does not match its drawn frames");
            player.getInventory().setItem(9, new ItemStack(ModBlocks.CHEMICAL_PLANT.get()));
            h.assertTrue(menu.getSlot(22).getItem().is(ModBlocks.CHEMICAL_PLANT.get().asItem()),
                    "Compacted player inventory is a detached display copy");
            var input = new ItemStack(net.minecraft.world.item.Items.IRON_INGOT);
            plant.getInventory().setStackInSlot(4, input);
            h.assertTrue(ItemStack.matches(menu.getSlot(4).getItem(), input), "Machine menu no longer shares the real input inventory");
        } finally {
            player.discard();
        }
        h.succeed();
    }
}
