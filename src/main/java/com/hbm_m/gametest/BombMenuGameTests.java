package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.bomb.DataDrivenBombBlockEntity;
import com.hbm_m.bomb.BombDefinitionManager;
import com.hbm_m.inventory.menu.DataDrivenBombMenu;
import com.hbm_m.main.MainRegistry;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class BombMenuGameTests {
    @GameTest(template = "empty", batch = "bomb_menu")
    public static void bombMenuUsesOwnClientSlotsAndCannotShiftTakeArmedComponents(GameTestHelper h) {
        var at = new BlockPos(1, 1, 1);
        h.setBlock(at, ModBlocks.NUKE_FAT_MAN.get());
        var bomb = (DataDrivenBombBlockEntity) h.getBlockEntity(at);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(at.above()));
        var inventory = player.getInventory();
        var definition = BombDefinitionManager.require(bomb.definitionId());
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var server = new DataDrivenBombMenu(1, inventory, bomb);
            DataDrivenBombMenu.writeOpenData(buffer, bomb);
            var client = new DataDrivenBombMenu(1, inventory, buffer);
            h.assertTrue(!buffer.isReadable() && client.slots.size() == definition.slotCount() + 36
                    && client.layout().id().equals(definition.guiLayout()), "Client menu geometry did not round-trip");
            h.assertTrue(!server.isReady(), "Empty bomb menu reported ready");
            var clean = bomb.saveWithoutMetadata();
            for (int i = 0; i < definition.slotCount(); i++) {
                var required = BuiltInRegistries.ITEM.get(definition.fixedComponents().get(i).get(0));
                h.assertTrue(client.requirements(i).contains(required) && !client.getSlot(i).mayPlace(new ItemStack(Items.STICK)),
                        "Fixed-slot hints or client placement filter did not round-trip");
                bomb.setItem(i, new ItemStack(required));
            }
            h.assertTrue(server.isReady() && !client.getSlot(0).hasItem(), "Client slot is aliased to the world block entity");
            h.assertTrue(bomb.arm(), "Fixture could not lock a complete assembly");
            try {
                var armed = bomb.saveWithoutMetadata();
                armed.putInt("FuseRemaining", 72_000);
                bomb.load(armed);
                server.setSynchronizer(new ContainerSynchronizer() {
                    @Override public void sendInitialData(AbstractContainerMenu menu, NonNullList<ItemStack> stacks, ItemStack carried, int[] data) {
                        for (int i = 0; i < data.length; i++) client.setData(i, (short) data[i]);
                        for (int i = 0; i < definition.slotCount(); i++) client.getSlot(i).set(stacks.get(i).copy());
                    }
                    @Override public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) { }
                    @Override public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) { }
                    @Override public void sendDataChange(AbstractContainerMenu menu, int index, int value) { }
                });
                var installed = bomb.getItem(0).copy();
                h.assertTrue(client.isArmed() && client.isReady() && client.fuseRemaining() == 72_000
                        && ItemStack.matches(client.getSlot(0).getItem(), installed)
                        && !client.getSlot(0).mayPickup(player), "Armed slots or full-width fuse did not synchronize");
                h.assertTrue(server.quickMoveStack(player, 0).isEmpty()
                        && ItemStack.matches(installed, bomb.getItem(0)) && inventory.isEmpty()
                        && !bomb.canTakeItemThroughFace(0, installed, Direction.DOWN),
                        "Armed assembly allowed extraction or changed the installed stack");
            } finally {
                bomb.disarm();
            }
            h.assertTrue(!server.quickMoveStack(player, 0).isEmpty() && inventory.contains(client.getSlot(0).getItem()),
                    "Defused assembly could not recover its component");
            bomb.load(clean);
            h.assertTrue(bomb.isEmpty() && !server.isReady(), "Loading an empty snapshot retained stale component stacks");
            h.assertTrue(server.quickMoveStack(player, -1).isEmpty() && server.quickMoveStack(player, 999).isEmpty(),
                    "Invalid shift-click indices could change the inventory");
            MainRegistry.LOGGER.info("HBM_BOMB_MENU_PASS localSlots=true serverHints=true longFuse72000=true armedShiftClickAndHopperLocked=true safeRecovery=true staleSlotsCleared=true");
        } finally {
            buffer.release();
            player.discard();
        }
        h.succeed();
    }
}
