package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnPartBlock;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKToolItem;
import com.hbm_m.inventory.menu.RBMKControlMenu;
import com.hbm_m.network.RBMKControlCurvePacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKFaceplateGameTests {
    private static final BlockPos ROD = new BlockPos(2, 2, 2);

    @GameTest(template = "empty", batch = "rbmk_faceplate")
    public static void manualPresetsAndLegacyGroupsAreServerAuthoritative(GameTestHelper h) {
        h.setBlock(ROD, ModBlocks.RBMK_CONTROL_MOD.get());
        var rod = (RBMKControlManualBlockEntity) h.getBlockEntity(ROD);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, rod.getBlockPos().above());
        try {
            var menu = new RBMKControlMenu(1, player.getInventory(), rod);
            h.assertTrue(menu.slots.isEmpty(), "Manual faceplate acquired inventory slots");
            for (int i = 0; i < 5; i++) {
                h.assertTrue(menu.clickMenuButton(player, RBMKControlMenu.FIRST_PRESET + i)
                        && rod.targetLevel == i * .25, "Manual withdrawal preset ignored");
                h.assertTrue(menu.clickMenuButton(player, RBMKControlMenu.FIRST_COLOR + i)
                        && rod.color == i, "Manual color group ignored");
            }
            var saved = new RBMKControlManualBlockEntity(rod.getBlockPos(), rod.getBlockState());
            saved.load(rod.saveWithoutMetadata());
            h.assertTrue(saved.targetLevel == 1 && saved.color == 4, "Faceplate settings did not survive a save");
            h.assertTrue(menu.clickMenuButton(player, RBMKControlMenu.CLEAR_COLOR) && rod.color == -1,
                    "Manual color group could not be cleared");
            h.assertTrue(!menu.clickMenuButton(player, RBMKControlMenu.CLEAR_COLOR + 1) && rod.color == -1,
                    "Invalid group button was accepted");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_faceplate")
    public static void exactCurveCommitIsAtomicBoundedAndDoesNotResumeAScram(GameTestHelper h) {
        h.setBlock(ROD, ModBlocks.RBMK_CONTROL_AUTO.get());
        var rod = (RBMKControlAutoBlockEntity) h.getBlockEntity(ROD);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, rod.getBlockPos().above());
        try {
            var menu = new RBMKControlMenu(1, player.getInventory(), rod);
            rod.scram();
            h.assertTrue(menu.slots.isEmpty() && !menu.applyCurve(player, 2, 67, 13, 234, 987),
                    "Unopened rod menu accepted a settings request");
            player.containerMenu = menu;
            var request = new RBMKControlCurvePacket(menu.containerId, 2, 67, 13, 234, 987);
            var buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                request.write(buffer);
                h.assertTrue(request.equals(RBMKControlCurvePacket.decode(buffer)) && !buffer.isReadable(),
                        "Exact curve packet did not round-trip");
            } finally { buffer.release(); }
            h.assertTrue(menu.applyCurve(player, request.curve(), request.coldRod(), request.hotRod(),
                    request.coldHeat(), request.hotHeat()), "Valid analog settings were not applied");
            h.assertTrue(rod.function == RBMKControlAutoBlockEntity.RBMKFunction.QUAD_DOWN
                    && rod.levelLower == 67 && rod.levelUpper == 13 && rod.heatLower == 234 && rod.heatUpper == 987
                    && !rod.isAutomaticEnabled() && rod.level == 0 && rod.targetLevel == 0,
                    "Exact settings changed or resumed an emergency shutdown");
            for (int[] invalid : new int[][]{{3, 67, 13, 234, 987}, {0, 101, 13, 234, 987},
                    {0, 67, -1, 234, 987}, {0, 67, 13, 234, 234}, {0, 67, 13, 234, 1501}}) {
                h.assertTrue(!menu.applyCurve(player, invalid[0], invalid[1], invalid[2], invalid[3], invalid[4])
                        && rod.levelLower == 67 && rod.heatUpper == 987, "Invalid request applied part of the curve");
            }
            player.containerMenu = player.inventoryMenu;
            h.assertTrue(!menu.applyCurve(player, 0, 0, 0, 100, 200), "Closed rod menu accepted configuration");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "rbmk_faceplate")
    public static void wallDisplayUsesSurveyToolRotatesAndMigratesOnlyItsOwnOldParts(GameTestHelper h) {
        BlockPos panelPos = new BlockPos(4, 2, 4), center = new BlockPos(6, 2, 4);
        var world = h.getLevel();
        h.setBlock(center, ModBlocks.RBMK_CONTROL.get());
        h.setBlock(center.east(), ModBlocks.RBMK_CONTROL_AUTO.get());
        var manual = (RBMKControlManualBlockEntity) h.getBlockEntity(center);
        manual.level = .5;
        manual.color = 2;
        h.setBlock(panelPos, ModBlocks.RBMK_DISPLAY.get().defaultBlockState().setValue(RBMKPanelBlock.FACING, Direction.EAST));
        var display = (RBMKPanelBlockEntity) h.getBlockEntity(panelPos);
        var switchState = h.getBlockState(panelPos);
        h.assertTrue(switchState.getCollisionShape(world, display.getBlockPos()).max(Direction.Axis.X) == .75,
                "Panel has the old full-depth reactor-column collision");
        h.assertTrue(h.getBlockState(panelPos.above()).isAir(), "A new display built an invisible shaft");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, display.getBlockPos().south());
        var hit = new BlockHitResult(display.getBlockPos().getCenter(), Direction.EAST, display.getBlockPos(), false);
        try {
            ItemStack tool = new ItemStack(ModItems.RBMK_TOOL.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, tool);
            RBMKToolItem.mark(tool, world, manual.getBlockPos());
            h.assertTrue(switchState.use(world, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                    "Survey tool cannot be used on the mapped panel");
            int sample = display.cell(24);
            h.assertTrue(manual.getBlockPos().equals(display.origin()) && RBMKPanelBlockEntity.type(sample) == RBMKPanelBlockEntity.MANUAL
                    && RBMKPanelBlockEntity.group(sample) == 2 && RBMKPanelBlockEntity.meter(sample) == 128
                    && RBMKPanelBlockEntity.type(display.cell(25)) == RBMKPanelBlockEntity.AUTOMATIC,
                    "The wall map did not capture rods, group and movement");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SCREWDRIVER.get()));
            h.assertTrue(switchState.use(world, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                    && display.rotation() == 1 && RBMKPanelBlockEntity.type(display.cell(17)) == RBMKPanelBlockEntity.AUTOMATIC,
                    "Screwdriver did not rotate the physical map");
            var reloaded = new RBMKPanelBlockEntity(display.getBlockPos(), switchState);
            reloaded.load(display.saveWithoutMetadata());
            h.assertTrue(manual.getBlockPos().equals(reloaded.origin()) && reloaded.rotation() == 1,
                    "Map link and rotation did not save");
            reloaded.handleUpdateTag(display.getUpdateTag());
            h.assertTrue(reloaded.cell(24) == display.cell(24) && reloaded.cell(17) == display.cell(17),
                    "Network snapshot lost the packed data");
            h.assertTrue(!display.link(display.getBlockPos().east(RBMKPanelBlockEntity.MAX_LINK_DISTANCE + 1)),
                    "Out-of-range link was accepted");
        } finally { player.discard(); }
        CompoundTag old = new CompoundTag();
        old.putDouble("displayValue", 0);
        display.load(old);
        var proxy = ModBlocks.RBMK_COLUMN_PART.get().defaultBlockState();
        h.setBlock(panelPos.above(), proxy.setValue(RBMKColumnPartBlock.OFFSET, 1));
        h.setBlock(panelPos.above(2), Blocks.GLASS);
        h.setBlock(panelPos.above(3), proxy.setValue(RBMKColumnPartBlock.OFFSET, 2));
        RBMKPanelBlockEntity.tick(world, display.getBlockPos(), switchState, display);
        h.assertTrue(h.getBlockState(panelPos).is(ModBlocks.RBMK_DISPLAY.get()) && h.getBlockState(panelPos.above()).isAir()
                && h.getBlockState(panelPos.above(2)).is(Blocks.GLASS)
                && h.getBlockState(panelPos.above(3)).is(ModBlocks.RBMK_COLUMN_PART.get()),
                "Legacy panel migration did not preserve unrelated blocks");
        h.succeed();
    }
}
