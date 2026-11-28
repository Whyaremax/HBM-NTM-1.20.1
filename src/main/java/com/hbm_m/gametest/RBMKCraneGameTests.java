package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKCraneConsoleBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Stage;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Target;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKStorageBlockEntity;
import com.hbm_m.inventory.menu.RBMKCraneMenu;
import com.hbm_m.inventory.menu.RBMKStorageMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKCraneGameTests {
    private static final BlockPos CRANE = new BlockPos(3, 1, 4), ROD = new BlockPos(10, 1, 4), STORE = ROD.south();

    @GameTest(template = "silex_beam", batch = "rbmk_crane")
    public static void craneCarriesExactRodThroughReloadWithoutStaleStorageCopies(GameTestHelper h) {
        var crane = place(h);
        var rod = (RBMKRodBlockEntity) h.getBlockEntity(ROD);
        var storage = (RBMKStorageBlockEntity) h.getBlockEntity(STORE);
        var fuel = new ItemStack(ModItems.RBMK_FUEL_LEU235.get());
        RBMKRodItem.setHullHeat(fuel, 140);
        RBMKRodItem.setCoreHeat(fuel, 155);
        RBMKRodItem.setYield(fuel, RBMKRodItem.getYield(fuel) * .65);
        RBMKRodItem.setPoison(fuel, 11);
        rod.load(fuel);
        var player = bind(h, crane);
        var menu = new RBMKCraneMenu(1, crane);
        var storageScreen = new RBMKStorageMenu(2, player.getInventory(), storage);
        h.assertTrue(menu.slots.isEmpty() && menu.clickMenuButton(player, (byte) RBMKCraneMenu.HOIST), "Signed menu-button ID cannot start pickup");
        tick(h, crane, 11);
        var preCommit = crane.saveWithoutMetadata();
        crane.load(preCommit);
        h.assertTrue(crane.stage() == Stage.LOWER && !crane.hasCargo() && !menu.clickMenuButton(player, RBMKCraneMenu.RIGHT),
                "Restoring descent reserved or moved fuel or allowed midstroke travel");
        tick(h, crane, 14);
        h.assertTrue(crane.stage() == Stage.RAISE && rod.provideNext().isEmpty() && ItemStack.matches(fuel, crane.cargoSnapshot()),
                "Pickup lost the rod's original state or left a copy in the column");
        crane.load(crane.saveWithoutMetadata());
        tick(h, crane, 25);
        h.assertTrue(ItemStack.matches(fuel, crane.cargoSnapshot()) && rod.provideNext().isEmpty(),
                "Reload during return stroke replayed the transfer");
        h.assertTrue(menu.clickMenuButton(player, (byte) RBMKCraneMenu.RIGHT), "Rotated right control did not target storage");
        tick(h, crane, 20);
        h.assertTrue(crane.position(crane.cell()).equals(h.absolutePos(STORE)) && crane.target() == Target.DEPOSIT,
                "Rotated carriage cell did not resolve the storage column");
        h.assertTrue(menu.clickMenuButton(player, RBMKCraneMenu.HOIST), "Storage refused the carried rod");
        tick(h, crane, 50);
        h.assertTrue(!crane.hasCargo() && ItemStack.matches(fuel, storageScreen.getSlot(11).getItem()),
                "An open storage screen did not see the same inventory as the crane");
        storageScreen.getSlot(7).setChanged();
        h.assertTrue(ItemStack.matches(fuel, storage.inventory.getItem(11)), "An open storage menu erased the delivered rod");
        h.runAfterDelay(11, () -> {
            h.assertTrue(crane.requestStroke(), "Stored rod did not compact to the crane pickup slot");
            tick(h, crane, 50);
            storageScreen.getSlot(7).setChanged();
            h.assertTrue(ItemStack.matches(fuel, crane.cargoSnapshot()) && storageScreen.getSlot(0).getItem().isEmpty()
                    && storage.inventory.isEmpty(), "A stale storage screen could recreate a rod after pickup");
            var pos = crane.getBlockPos();
            var dropArea = new AABB(pos).inflate(2);
            var previousDrops = h.getLevel().getEntitiesOfClass(ItemEntity.class, dropArea).stream()
                    .map(ItemEntity::getUUID).collect(java.util.stream.Collectors.toSet());
            h.getLevel().removeBlock(pos, false);
            var newRods = h.getLevel().getEntitiesOfClass(ItemEntity.class, dropArea,
                    item -> !previousDrops.contains(item.getUUID()) && ItemStack.matches(item.getItem(), fuel));
            h.assertTrue(newRods.size() == 1,
                    "Breaking a loaded crane did not recover exactly its single original rod");
            newRods.get(0).discard();
            h.succeed();
        });
    }

    @GameTest(template = "silex_beam", batch = "rbmk_crane")
    public static void closedHotObstructedAndOutOfRangeRequestsAreRejected(GameTestHelper h) {
        var crane = place(h);
        var rod = (RBMKRodBlockEntity) h.getBlockEntity(ROD);
        var fuel = new ItemStack(ModItems.RBMK_FUEL_LEU235.get());
        RBMKRodItem.setCoreHeat(fuel, 201);
        rod.load(fuel);
        var player = bind(h, crane);
        var menu = new RBMKCraneMenu(3, crane);
        h.assertTrue(!crane.requestTravel(-1) && !crane.requestTravel(Integer.MAX_VALUE) && crane.target() == Target.TOO_HOT
                && !menu.clickMenuButton(player, RBMKCraneMenu.HOIST), "Malicious target or too-hot fuel was accepted");
        RBMKRodItem.setCoreHeat(rod.provideNext(), 20);
        h.setBlock(ROD.above(4), Blocks.STONE);
        h.assertTrue(crane.target() == Target.OBSTRUCTED && !crane.requestStroke(), "Hoist ignored a solid block in its path");
        h.setBlock(ROD.above(4), Blocks.AIR);
        h.assertTrue(crane.requestStroke(), "Open cold column was rejected");
        tick(h, crane, 24);
        rod.setLidState(2);
        tick(h, crane, 26);
        h.assertTrue(crane.stage() == Stage.IDLE && crane.target() == Target.LID_CLOSED && !crane.hasCargo()
                && !rod.provideNext().isEmpty(), "Closing a lid midstroke failed to block the commit");
        player.setPos(40_000, 70, 40_000);
        rod.setLidState(0);
        h.assertTrue(!menu.clickMenuButton(player, RBMKCraneMenu.HOIST), "A player far away still controlled the crane");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "rbmk_crane")
    public static void survivalBillsCraftConsoleToolAndStorage(GameTestHelper h) {
        var blank = new ItemStack(ModBlocks.RBMK_BLANK.get());
        var e = ItemStack.EMPTY;
        var casing = WatzProgressionGameTests.craft(h, "rbmk/deco_rbmk", List.of(blank, e, e, e, e, e, e, e, e));
        h.assertTrue(casing.is(ModBlocks.DECO_RBMK.get().asItem()) && casing.getCount() == 8, "Legacy casing yield changed");
        var d = casing.copyWithCount(1);
        var b = new ItemStack(ModItems.getIngot(ModIngots.BORON).get());
        var console = WatzProgressionGameTests.craft(h, "rbmk/crane_console", List.of(
                b, new ItemStack(ModItems.ANALOG_CIRCUIT.get()), d, d, d, d, e, e, e));
        h.assertTrue(console.is(ModBlocks.RBMK_CRANE_CONSOLE.get().asItem()), "No paid console");
        var lead = new ItemStack(ModItems.getIngot(ModIngots.LEAD).get());
        var iron = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(WatzProgressionGameTests.craft(h, "rbmk/survey_tool", List.of(e, lead, e, e, iron, lead, iron, e, e))
                .is(ModItems.RBMK_TOOL.get()), "No paid survey tool");
        var crate = new ItemStack(ModItems.CRATE_STEEL.get());
        h.assertTrue(WatzProgressionGameTests.craft(h, "rbmk/storage", List.of(blank, crate, crate, e, e, e, e, e, e))
                .is(ModBlocks.RBMK_STORAGE.get().asItem()), "No paid storage column");
        h.succeed();
    }

    private static RBMKCraneConsoleBlockEntity place(GameTestHelper h) {
        h.setBlock(ROD, ModBlocks.RBMK_ROD.get());
        h.setBlock(STORE, ModBlocks.RBMK_STORAGE.get());
        h.setBlock(CRANE, ModBlocks.RBMK_CRANE_CONSOLE.get().defaultBlockState().setValue(RBMKCraneConsoleBlock.FACING, Direction.EAST));
        return (RBMKCraneConsoleBlockEntity) h.getBlockEntity(CRANE);
    }
    private static Player bind(GameTestHelper h, RBMKCraneConsoleBlockEntity crane) {
        var player = h.makeMockPlayer();
        var center = h.absolutePos(ROD);
        var tool = new ItemStack(ModItems.RBMK_TOOL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.setPos(Vec3.atCenterOf(crane.getBlockPos()));
        for (var pos : List.of(center, crane.getBlockPos())) {
            h.getLevel().getBlockState(pos).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
        h.assertTrue(center.equals(crane.center()), "Physical survey tool failed to bind marked reactor center");
        return player;
    }
    private static void tick(GameTestHelper h, RBMKCraneConsoleBlockEntity crane, int ticks) {
        for (int i = 0; i < ticks; i++)
            RBMKCraneConsoleBlockEntity.tick(h.getLevel(), crane.getBlockPos(), crane.getBlockState(), crane);
    }
}
