package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKConsoleTelemetry;
import com.hbm_m.blockentity.machines.rbmk.RBMKConsoleTelemetry.Metric;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.network.RBMKConsoleControlPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKConsoleTelemetryGameTests {
    private static final int LATEST = RBMKConsoleTelemetry.WINDOW - 1;

    @GameTest(template = "empty", batch = "extended_edition")
    public static void liveTelemetrySharesRealColumnMetricsAndPersistsSettings(GameTestHelper h) {
        var origin = new BlockPos(1, 1, 1);
        var consolePos = origin.south();
        h.setBlock(origin, ModBlocks.RBMK_ROD_MOD.get());
        h.setBlock(origin.east(), ModBlocks.RBMK_ROD_MOD.get());
        h.setBlock(origin.east(2), ModBlocks.RBMK_CONTROL.get());
        h.setBlock(consolePos, ModBlocks.RBMK_CONSOLE.get());
        var console = (MachineRbmkConsoleBlockEntity) h.getBlockEntity(consolePos);
        console.setReactorOrigin(h.absolutePos(origin));
        var rod = (RBMKRodBlockEntity) h.getBlockEntity(origin);
        var loaded = new ItemStack(ModItems.RBMK_FUEL_LEU235.get());
        RBMKRodItem.setYield(loaded, RBMKRodItem.getYield(loaded) * .75);
        RBMKRodItem.setHullHeat(loaded, 375);
        RBMKRodItem.setPoison(loaded, 12.5);
        rod.load(loaded);
        rod.heat = 213;
        rod.lastFluxQuantity = 20;
        var otherRod = (RBMKRodBlockEntity) h.getBlockEntity(origin.east());
        otherRod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        otherRod.lastFluxQuantity = 30;
        ((RBMKControlBlockEntity) h.getBlockEntity(origin.east(2))).level = .75;
        sample(h, console);
        var telemetry = console.telemetry;
        h.assertTrue(telemetry.historyAt(LATEST) == 500, "Default graph did not add fuel fluxes");
        int[] values = {2130, 3750, 250, 125, 200, 750};
        for (int i = 0; i < values.length; i++) {
            int column = i == values.length - 1 ? 2 : 0;
            console.handleControl(h.getLevel(), RBMKConsoleControlPacket.ACTION_ASSIGN_SCREEN, 0, i,
                    new int[]{column, column, 14, -1, MachineRbmkConsoleBlockEntity.AREA});
            h.assertTrue(telemetry.panelColumnCount(i) == 2 && telemetry.panelReading(i) == values[i],
                    "Wrong reading for " + telemetry.panelMetric(i) + ": " + telemetry.panelReading(i));
        }
        console.handleControl(h.getLevel(), RBMKConsoleControlPacket.ACTION_CYCLE_HISTORY, 0, 0, new int[0]);
        console.handleControl(h.getLevel(), RBMKConsoleControlPacket.ACTION_ASSIGN_HISTORY, 0, 0, new int[]{0, 0, 14});
        h.assertTrue(telemetry.graphMetric() == Metric.COLUMN_HEAT && telemetry.historyAt(LATEST) == -1,
                "Metric change retained incomparable history");
        sample(h, console);
        var mirror = new MachineRbmkConsoleBlockEntity(console.getBlockPos(), console.getBlockState());
        mirror.onDataPacket(null, (ClientboundBlockEntityDataPacket) console.getUpdatePacket());
        h.assertTrue(mirror.columns[0] != null && mirror.columns[14] == null
                && mirror.telemetry.panelReading(1) == 3750, "Periodic packet dropped live column data");
        rod.heat = 255;
        sample(h, console);
        mirror.onDataPacket(null, (ClientboundBlockEntityDataPacket) console.getUpdatePacket());
        h.assertTrue(mirror.telemetry.historyAt(LATEST - 1) == 2130 && mirror.telemetry.historyAt(LATEST) == 2550
                && mirror.telemetry.panelReading(0) == 2550, "Live packets did not advance history and readouts");
        mirror.load(console.saveWithFullMetadata());
        h.assertTrue(mirror.reactorOrigin.equals(console.reactorOrigin)
                && mirror.telemetry.graphMetric() == Metric.COLUMN_HEAT && mirror.telemetry.graphColumnCount() == 2
                && mirror.telemetry.panelColumnCount(2) == 2 && mirror.telemetry.historyAt(LATEST) == 2550
                && mirror.columns[0] == null && mirror.telemetry.panelReading(0) == -1,
                "Saved config/history did not survive without stale live column data");
        mirror.setReactorOrigin(console.reactorOrigin.south(4));
        h.assertTrue(mirror.telemetry.graphColumnCount() == 0 && mirror.telemetry.panelColumnCount(2) == 0
                && mirror.telemetry.historyAt(LATEST) == -1, "Relinking carried settings for old grid cells");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "extended_edition")
    public static void telemetryMigratesLegacyHistoryAndBoundsBadSavedData(GameTestHelper h) {
        var tag = new CompoundTag();
        int[] flux = new int[20];
        flux[18] = -5;
        flux[19] = 82;
        tag.putIntArray("flux", flux);
        var telemetry = new RBMKConsoleTelemetry(MachineRbmkConsoleBlockEntity.AREA);
        telemetry.load(tag, true);
        h.assertTrue(telemetry.graphMetric() == Metric.TOTAL_FLUX && telemetry.historyAt(LATEST) == 820
                && telemetry.historyAt(LATEST - 1) == -1 && telemetry.historyAt(0) == -1,
                "Legacy 20-point flux history migrated incorrectly");
        telemetry.load(tag, false);
        h.assertTrue(telemetry.historyAt(LATEST) == -1, "Unlinked console retained legacy history");
        var config = telemetry.save();
        config.putString("graphMetric", "unknown");
        config.putIntArray("graphColumns", new int[]{7, 7, -1, 999});
        config.putIntArray("history", new int[]{Integer.MAX_VALUE, -2});
        tag.put("telemetry", config);
        telemetry.load(tag, true);
        h.assertTrue(telemetry.graphMetric() == Metric.TOTAL_FLUX && telemetry.graphColumnCount() == 1
                && telemetry.historyAt(LATEST) == -1, "Malformed telemetry did not resolve to bounded defaults");
        config.putInt("version", 999);
        telemetry.load(tag, true);
        h.assertTrue(telemetry.graphColumnCount() == 0, "Unknown protocol version did not reset");
        h.succeed();
    }

    private static void sample(GameTestHelper h, MachineRbmkConsoleBlockEntity console) {
        for (int i = 0; i < 20; i++) MachineRbmkConsoleBlockEntity.tick(
                h.getLevel(), console.getBlockPos(), console.getBlockState(), console);
    }
}
