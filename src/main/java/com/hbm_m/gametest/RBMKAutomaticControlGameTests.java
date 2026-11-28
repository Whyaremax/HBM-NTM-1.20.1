package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity.RBMKFunction;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.inventory.menu.RBMKControlMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RBMKAutomaticControlGameTests {
    private static final class ManualMotorProbe extends RBMKControlManualBlockEntity {
        ManualMotorProbe(BlockPos pos) { super(pos, ModBlocks.RBMK_CONTROL.get().defaultBlockState()); }
        void runMotor() { moveLevelToTarget(getLevel()); }
    }
    private static final class AutomaticMotorProbe extends RBMKControlAutoBlockEntity {
        AutomaticMotorProbe(BlockPos pos) { super(pos, ModBlocks.RBMK_CONTROL_AUTO.get().defaultBlockState()); }
        void runMotor() { moveLevelToTarget(getLevel()); }
    }
    private static RBMKControlAutoBlockEntity place(GameTestHelper h, boolean moderated) {
        BlockPos p = new BlockPos(2, 2, 2);
        var block = moderated ? ModBlocks.RBMK_CONTROL_MOD_AUTO.get() : ModBlocks.RBMK_CONTROL_AUTO.get();
        h.setBlock(p, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(p), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKControlAutoBlockEntity) h.getBlockEntity(p);
    }
    private static void tick(RBMKControlAutoBlockEntity be) {
        RBMKControlAutoBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static void close(GameTestHelper h, double actual, double expected, String message) {
        h.assertTrue(Math.abs(actual - expected) < 0.000001, message + ": " + actual + " != " + expected);
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void controlMotorNeverLoadsAbsentNeighborChunks(GameTestHelper h) {
        // Probe the actual inherited motor without placing a block (placement itself loads its chunk).
        // An already-inserted motor has no world writes, so any loaded chunk comes from its signal reads.
        BlockPos remote = new BlockPos(29_000_000, 200, 29_000_000);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            h.assertTrue(!h.getLevel().hasChunkAt(remote.offset(x * 16, 0, z * 16)), "Remote probe fixture is already loaded");
        var manual = new ManualMotorProbe(remote); manual.setLevel(h.getLevel()); manual.runMotor();
        var automatic = new AutomaticMotorProbe(remote); automatic.setLevel(h.getLevel()); automatic.runMotor();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            h.assertTrue(!h.getLevel().hasChunkAt(remote.offset(x * 16, 0, z * 16)), "Control signal probe forced a chunk load");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void threeResponseCurvesHaveBoundedEndpointsAndSafeDefaults(GameTestHelper h) {
        var be = place(h, false);
        h.assertTrue(be.levelLower == 0 && be.levelUpper == 0 && be.targetForHeat(1500) == 0,
                "Unconfigured automatic column withdraws its rods");
        double[] midpoint = {0.5, 0.75, 0.25};
        for (var function : RBMKFunction.values()) {
            h.assertTrue(be.configure(function, 100, 0, 100, 1100), "Valid curve rejected");
            close(h, be.targetForHeat(-200), 1, "Cold bound");
            close(h, be.targetForHeat(600), midpoint[function.ordinal()], "Curve interpolation");
            close(h, be.targetForHeat(5000), 0, "Hot bound");
            close(h, be.targetForHeat(Double.NaN), 0, "Non-finite sensor must insert rods");
        }
        h.assertTrue(!be.configure(null, 100, 0, 100, 1100)
                && !be.configure(RBMKFunction.LINEAR, Double.NaN, 0, 100, 1100)
                && !be.configure(RBMKFunction.LINEAR, 101, 0, 100, 1100)
                && !be.configure(RBMKFunction.LINEAR, 100, 0, 100, 100)
                && !be.configure(RBMKFunction.LINEAR, 100, 0, 1100, 100), "Unsafe curve accepted");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_auto", timeoutTicks = 60)
    public static void registeredTickerMovesRealModeratedColumnAndParticipatesInHeatNetwork(GameTestHelper h) {
        var be = place(h, true);
        be.configure(RBMKFunction.LINEAR, 20, 0, 100, 1100);
        h.assertTrue(be.isModerated(), "Moderated automatic column lost moderation");
        for (int y = 1; y <= 3; y++) h.assertBlockPresent(ModBlocks.RBMK_COLUMN_PART.get(), new BlockPos(2, 2 + y, 2));
        h.setBlock(new BlockPos(3, 2, 2), ModBlocks.RBMK_BLANK.get());
        var neighbor = (com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity) h.getBlockEntity(new BlockPos(3, 2, 2));
        neighbor.heat = 500;
        h.runAfterDelay(6, () -> {
            h.assertTrue(be.level > 0 && be.level <= 0.2 && be.targetLevel > 0, "Registered server ticker never moved automatic rods");
            h.assertTrue(be.heat > 20 && neighbor.heat < 500, "Automatic column bypassed centralized thermal exchange");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void redstoneAtEveryHeightLatchesUntilExplicitResume(GameTestHelper h) {
        var be = place(h, false);
        be.configure(RBMKFunction.LINEAR, 100, 0, 100, 1100);
        for (int y = 0; y < 4; y++) {
            BlockPos signal = new BlockPos(3, 2 + y, 2);
            be.handleSettingButton(RBMKControlAutoBlockEntity.RESUME);
            be.level = 0.5;
            h.setBlock(signal, Blocks.REDSTONE_BLOCK); tick(be);
            h.assertTrue(be.level == 0 && be.targetLevel == 0 && !be.isAutomaticEnabled(), "Redstone SCRAM failed at height " + y);
            h.assertTrue(!be.handleSettingButton(RBMKControlAutoBlockEntity.RESUME), "Resumed while emergency signal remained powered");
            h.setBlock(signal, Blocks.AIR); tick(be);
            h.assertTrue(be.level == 0 && !be.isAutomaticEnabled(), "Removing redstone silently restarted the reactor");
            h.assertTrue(be.handleSettingButton(RBMKControlAutoBlockEntity.RESUME), "Explicit resume rejected after clearing signal");
            tick(be);
            h.assertTrue(be.level > 0, "Explicit automatic resume did not move rods");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void curveModeAndOperatingStateSurviveNbtAndCorruptSettingsFailClosed(GameTestHelper h) {
        var be = place(h, false);
        be.configure(RBMKFunction.QUAD_DOWN, 30, 0, 150, 850);
        be.heat = 400; be.level = 0.2; be.targetLevel = 0.1;
        CompoundTag save = be.saveWithoutMetadata();
        var restored = new RBMKControlAutoBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel()); restored.load(save);
        h.assertTrue(restored.isAutomaticEnabled() && restored.function == RBMKFunction.QUAD_DOWN
                && restored.levelLower == 30 && restored.levelUpper == 0 && restored.heatLower == 150 && restored.heatUpper == 850
                && restored.heat == 400 && restored.level == 0.2 && restored.targetLevel == 0.1, "Saved running configuration changed");
        restored.scram(); restored.load(restored.saveWithoutMetadata());
        h.assertTrue(!restored.isAutomaticEnabled() && restored.level == 0 && restored.targetLevel == 0, "SCRAM latch was lost on reload");
        CompoundTag legacy = save.copy(); legacy.remove("automatic"); restored.load(legacy);
        h.assertTrue(!restored.isAutomaticEnabled() && restored.level == 0 && restored.targetLevel == 0
                && restored.levelLower == 30 && restored.heatLower == 150, "Unversioned run mode must fail closed without losing curve settings");
        for (String field : java.util.List.of("levelLower", "levelUpper", "heatLower", "heatUpper", "heat")) {
            CompoundTag corrupt = save.copy(); corrupt.putDouble(field, Double.NaN); restored.load(corrupt);
            h.assertTrue(!restored.isAutomaticEnabled() && restored.level == 0 && restored.targetLevel == 0
                    && Double.isFinite(restored.heat) && Double.isFinite(restored.targetForHeat(300)), "Corrupt field poisoned control simulation: " + field);
        }
        CompoundTag singular = save.copy(); singular.putDouble("heatUpper", 150); restored.load(singular);
        h.assertTrue(!restored.isAutomaticEnabled() && restored.targetLevel == 0, "Singular saved curve was accepted");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void serverMenuBoundsSettingsAndRejectsRemoteOrStaleInteraction(GameTestHelper h) {
        var be = place(h, false);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(5));
        try {
            var menu = new RBMKControlMenu(1, player.getInventory(), be);
            h.assertTrue(menu.slots.isEmpty(), "Automatic controls must not expose inventory slots");
            h.assertTrue(menu.clickMenuButton(player, 11) && be.levelLower == 5, "Cold withdrawal setting did not reach server");
            h.assertTrue(menu.clickMenuButton(player, 13) && be.levelUpper == 5, "Hot withdrawal setting did not reach server");
            h.assertTrue(menu.clickMenuButton(player, 15) && be.heatLower == 125, "Cold heat setting did not reach server");
            h.assertTrue(menu.clickMenuButton(player, 16) && be.heatUpper == 1175, "Hot heat setting did not reach server");
            h.assertTrue(menu.clickMenuButton(player, 2) && be.function == RBMKFunction.QUAD_UP, "Curve button did not reach server");
            h.assertTrue(!menu.clickMenuButton(player, 3) && !menu.clickMenuButton(player, Integer.MAX_VALUE), "Unknown menu button accepted");
            player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!menu.clickMenuButton(player, 11) && be.levelLower == 5, "Remote player configured reactor");
            player.setPos(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 0.5, be.getBlockPos().getZ() + 0.5);
            h.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
            h.assertTrue(!menu.clickMenuButton(player, 11), "Removed/stale reactor accepted menu control");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "rbmk_auto")
    public static void consoleAz5CannotBeUndoneByTheAutomaticCurve(GameTestHelper h) {
        var be = place(h, false);
        be.configure(RBMKFunction.LINEAR, 100, 0, 100, 1100);
        be.level = 0.5;
        h.setBlock(new BlockPos(5, 2, 2), ModBlocks.RBMK_CONSOLE.get());
        var console = (MachineRbmkConsoleBlockEntity) h.getBlockEntity(new BlockPos(5, 2, 2));
        console.reactorOrigin = be.getBlockPos();
        console.handleControl(h.getLevel(), 1, 0, 0, new int[0]);
        for (int i = 0; i < 20; i++) tick(be);
        h.assertTrue(!be.isAutomaticEnabled() && be.targetLevel == 0 && be.level == 0, "Automatic curve overrode console AZ-5");
        console.handleControl(h.getLevel(), 0, 0.25, 0, new int[]{0}); tick(be);
        h.assertTrue(!be.isAutomaticEnabled() && be.targetLevel == 0.25, "Selected console command did not retain manual override");
        var tab = new java.util.ArrayList<ItemStack>();
        com.hbm_m.main.CreativeModeTabEventHandler.populateFuelTab((stack, visibility) -> tab.add(stack));
        for (var block : java.util.List.of(ModBlocks.RBMK_CONTROL_AUTO.get(), ModBlocks.RBMK_CONTROL_MOD_AUTO.get()))
            h.assertTrue(tab.stream().filter(stack -> stack.is(block.asItem())).count() == 1, "Working automatic rod missing/duplicated in Fuel tab");
        for (String recipe : java.util.List.of("control_auto", "rbmk_control_mod_auto"))
            h.assertTrue(h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/" + recipe))
                    .orElseThrow().getIngredients().stream().allMatch(input -> input.getItems().length > 0), "Automatic rod recipe has missing ingredients");
        h.succeed();
    }
}
