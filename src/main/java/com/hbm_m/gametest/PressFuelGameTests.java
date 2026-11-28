package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.inventory.menu.MachinePressMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_press")
@PrefixGameTestTemplate(false)
public final class PressFuelGameTests {
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final int FUEL_MENU_SLOT = 36;

    @GameTest(template = "empty", batch = "press_fuel")
    public static void fourBambooPayForOneActualStrokeWithoutRounding(GameTestHelper h) {
        var press = place(h);
        var menu = menu(h, press);
        var inventory = press.getInventory();
        var automation = press.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var fuel = new ItemStack(Items.BAMBOO, 4);
        h.assertTrue(automation.insertItem(0, fuel, false).isEmpty(), "Automation rejected vanilla bamboo");
        h.assertTrue(automation.insertItem(1, new ItemStack(ModItems.STAMP_IRON_PLATE.get()), false).isEmpty()
                && automation.insertItem(2, new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()), false).isEmpty(),
                "Press did not accept the normal steel plate inputs");
        for (int i = 1; i <= 4; i++) {
            tick(h, press);
            h.assertTrue(menu.getBurnTime() == 50 * i, "A bamboo piece did not add exactly 50 furnace ticks");
        }
        for (int i = 0; i < 500 && inventory.getStackInSlot(3).isEmpty(); i++) tick(h, press);
        h.assertTrue(inventory.getStackInSlot(3).is(ModItems.PLATE_STEEL.get())
                && inventory.getStackInSlot(3).getCount() == 1 && inventory.getStackInSlot(2).isEmpty()
                && inventory.getStackInSlot(0).isEmpty() && menu.getBurnTime() == 0,
                "Four bamboo did not pay exactly once for a real Press product");
        MainRegistry.LOGGER.info("HBM_PRESS_BAMBOO_STROKE_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "press_fuel")
    public static void recipeTypedForgeFuelsUseTheSameMenuAutomationAndConsumptionRules(GameTestHelper h) {
        var press = place(h);
        var player = player(h);
        var menu = (MachinePressMenu) press.createMenu(1, player.getInventory(), player);
        var automation = press.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var tinyFuel = new ItemStack(Items.DIRT);
        tinyFuel.getOrCreateTag().putBoolean("hbm_m:press_test_fuel", true);
        Consumer<FurnaceFuelBurnTimeEvent> hook = event -> {
            var stack = event.getItemStack();
            if (stack.is(Items.DIRT) && stack.hasTag() && stack.getTag().getBoolean("hbm_m:press_test_fuel"))
                event.setBurnTime(event.getRecipeType() == RecipeType.SMELTING ? 3 : 0);
        };
        MinecraftForge.EVENT_BUS.addListener(hook);
        try {
            h.assertTrue(!menu.getSlot(FUEL_MENU_SLOT).mayPlace(new ItemStack(Items.DIRT))
                            && !automation.isItemValid(0, new ItemStack(Items.DIRT)),
                    "Non-fuel dirt entered the fuel slot");
            h.assertTrue(ForgeHooks.getBurnTime(tinyFuel, null) == 0
                            && menu.getSlot(FUEL_MENU_SLOT).mayPlace(tinyFuel) && automation.isItemValid(0, tinyFuel),
                    "The menu or automation ignored stack NBT or the furnace recipe context");
            player.getInventory().setItem(9, tinyFuel.copy());
            h.assertTrue(!menu.quickMoveStack(player, 0).isEmpty() && player.getInventory().getItem(9).isEmpty(),
                    "Shift-click could not insert real Forge event fuel");
            tick(h, press);
            h.assertTrue(menu.getBurnTime() == 3 && menu.isBurning() && !menu.isHeated()
                            && press.getInventory().getStackInSlot(0).isEmpty(),
                    "Stack-dependent fuel below one second was lost or not consumed");
            for (var item : java.util.List.of(ModItems.LIGNITE.get(), ModItems.LIGNITE_POWDER.get(), ModItems.COAL_COKE.get())) {
                var sample = new ItemStack(item);
                h.assertTrue(menu.getSlot(FUEL_MENU_SLOT).mayPlace(sample) && automation.isItemValid(0, sample),
                        "HBM furnace fuel unavailable to the Press: " + sample);
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(hook);
            player.getInventory().clearContent();
        }
        MainRegistry.LOGGER.info("HBM_PRESS_FORGE_FUEL_PASS");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "press_fuel")
    public static void bucketReturnAndLargeBurnTimeSurviveMenuTransportAndReload(GameTestHelper h) {
        var press = place(h);
        var inventory = press.getInventory();
        var menu = menu(h, press);
        var automation = press.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(automation.insertItem(0, new ItemStack(Items.LAVA_BUCKET), false).isEmpty(),
                "Press did not accept a lava bucket");
        tick(h, press);
        h.assertTrue(menu.getBurnTime() == 20_000 && inventory.getStackInSlot(0).is(Items.BUCKET),
                "Press did not return an empty bucket after one ignition");
        press.load(press.saveWithoutMetadata());
        tick(h, press);
        h.assertTrue(menu.getBurnTime() == 20_000 && ItemStack.matches(automation.extractItem(0, 64, false), new ItemStack(Items.BUCKET))
                && inventory.getStackInSlot(0).isEmpty(), "Save/load reburned or duplicated the bucket");

        var at = PRESS.east(3);
        h.setBlock(at, ModBlocks.PRESS.get());
        var largePress = (MachinePressBlockEntity) h.getBlockEntity(at);
        var largeFuel = new ItemStack(ModItems.SOLID_FUEL_PRESTO_TRIPLET_BF.get());
        h.assertTrue(largePress.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new)
                .insertItem(0, largeFuel, false).isEmpty(), "Press did not accept prolonged HBM fuel");
        tick(h, largePress);
        largePress.load(largePress.saveWithoutMetadata());
        var player = player(h);
        var data = largePress.getBlockEntityData();
        var clientData = new SimpleContainerData(data.getCount());
        var clientMenu = new MachinePressMenu(2, player.getInventory(), largePress, clientData);
        var wire = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (int i = 0; i < data.getCount(); i++) {
                wire.clear();
                new ClientboundContainerSetDataPacket(2, i, data.get(i)).write(wire);
                var received = new ClientboundContainerSetDataPacket(wire);
                clientMenu.setData(received.getId(), received.getValue());
            }
        } finally {
            wire.release();
        }
        h.assertTrue(clientMenu.getBurnTime() == 400_000 && clientMenu.getFuelPerOperation() == 200
                        && clientMenu.getMaxSpeed() == 400 && largePress.getInventory().getStackInSlot(0).isEmpty(),
                "Large fuel was truncated in signed-short menu data, lost in NBT, or broke another gauge");
        MainRegistry.LOGGER.info("HBM_PRESS_FUEL_REMAINDER_PASS");
        h.succeed();
    }

    private static MachinePressBlockEntity place(GameTestHelper h) {
        h.setBlock(PRESS, ModBlocks.PRESS.get());
        return (MachinePressBlockEntity) h.getBlockEntity(PRESS);
    }

    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h) {
        return FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "[hbm-press-fuel]"));
    }

    private static MachinePressMenu menu(GameTestHelper h, MachinePressBlockEntity press) {
        var player = player(h);
        return (MachinePressMenu) press.createMenu(1, player.getInventory(), player);
    }

    private static void tick(GameTestHelper h, MachinePressBlockEntity press) {
        MachinePressBlockEntity.tick(h.getLevel(), press.getBlockPos(), press.getBlockState(), press);
    }
}
