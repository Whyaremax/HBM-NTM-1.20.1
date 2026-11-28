package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioReadoutState;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.radio.RadioBus;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKRadioReadoutGameTests {
    @GameTest(template = "silex_beam", batch = "rbmk_readouts", timeoutTicks = 90)
    public static void radioReadoutsObserveThresholdsHoldPollMaskAndPersist(GameTestHelper h) {
        var lampPos = new BlockPos(2, 2, 2);
        var numPos = lampPos.east();
        var graphPos = numPos.east();
        h.setBlock(lampPos, ModBlocks.RBMK_INDICATOR.get());
        h.setBlock(numPos, ModBlocks.RBMK_NUMITRON.get());
        h.setBlock(graphPos, ModBlocks.RBMK_GRAPH.get());
        var lamp = (RBMKPanelBlockEntity) h.getBlockEntity(lampPos);
        var num = (RBMKPanelBlockEntity) h.getBlockEntity(numPos);
        var graph = (RBMKPanelBlockEntity) h.getBlockEntity(graphPos);
        var channel = "read-" + lamp.getBlockPos().getX();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, lamp.getBlockPos().above());
        var menu = new RadioInstrumentMenu(4, lamp);
        try {
            h.assertTrue(menu.slots.isEmpty() && !menu.apply(player, 5, channel, "", "40", "47", "55cc22", 1),
                    "Readout accepted an edit from an unopened menu");
            player.containerMenu = menu;
            h.assertTrue(menu.apply(player, 5, channel, "Held", "40", "47", "55cc22", 1)
                    && menu.apply(player, 0, channel, "Poll", "40", "47", "22cc55", 3)
                    && menu.apply(player, 1, channel, "Inverted", "60", "40", "66cc55", 1)
                    && !menu.apply(player, 6, channel, "", "", "", "55cc22", 1)
                    && !menu.apply(player, 5, channel, "", "", "", "zzzzzz", 1), "Lamp menu validation failed");
        } finally { player.discard(); }
        h.assertTrue(num.configureReadout(0, channel, "Tubes", "63", "", "", 9)
                && !num.configureReadout(0, channel, "Tubes", "128", "", "", 9), "Digit mask wasn't validated");
        h.assertTrue(graph.configureReadout(0, channel, "Auto", "", "", "", 1)
                && graph.configureReadout(1, channel, "Polling", "10", "60", "", 3)
                && !graph.configureReadout(1, channel, "Bad range", "60", "10", "", 3), "Graph range wasn't validated");
        int sampleOffset = Math.floorMod(3 - h.getLevel().getGameTime(), 10);
        h.runAfterDelay(sampleOffset + 10, () -> {
            RadioBus.send(h.getLevel(), channel, "46.6");
            h.runAfterDelay(3, () -> h.assertTrue(lamp.readouts().get(5).lit() && !lamp.readouts().get(1).lit()
                    && num.readouts().get(0).digits().equals("0000047"), "Range end or held value was lost"));
            h.runAfterDelay(11, () -> {
                var auto = graph.readouts().get(0);
                var poll = graph.readouts().get(1);
                h.assertTrue(!lamp.readouts().get(0).lit() && lamp.readouts().get(5).lit(), "Poll did not expire, or hold expired");
                h.assertTrue(auto.sample(29) == 47 && auto.plotMin() == 0 && auto.plotMax() == 47
                        && poll.sample(29) == 47 && poll.plotMin() == 10 && poll.plotMax() == 60,
                        "One-shot sample between plot ticks was missed or bounds were ignored");
                var restoredGraph = new RBMKPanelBlockEntity(graph.getBlockPos(), graph.getBlockState());
                restoredGraph.load(graph.saveWithoutMetadata());
                var restoredLamp = new RBMKPanelBlockEntity(lamp.getBlockPos(), lamp.getBlockState());
                restoredLamp.load(lamp.saveWithoutMetadata());
                var remote = new RBMKPanelBlockEntity(num.getBlockPos(), num.getBlockState());
                remote.handleUpdateTag(num.getUpdateTag());
                h.assertTrue(restoredGraph.readouts().get(0).sample(29) == 47 && restoredLamp.readouts().get(5).lit()
                        && restoredLamp.readouts().get(5).color() == 0x55cc22 && remote.readouts().get(0).mask() == 63
                        && remote.readouts().get(0).digits().equals("0000047"), "Persistence or client synchronization lost display state");
                h.runAfterDelay(10, () -> {
                    h.assertTrue(auto.sample(29) == 47 && poll.sample(29) == 0 && poll.sample(28) == 47,
                            "Silent channel failed to advance only the polling trace");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "rbmk_readouts")
    public static void tubeFormattingIsBoundedAndOriginalSurvivalRecipesCraft(GameTestHelper h) {
        h.assertTrue(RadioReadoutState.formatDigits(-47, false, true).equals("-000047")
                && RadioReadoutState.formatDigits(Long.MIN_VALUE, false, false).equals("-999999")
                && RadioReadoutState.formatDigits(Long.MAX_VALUE, true, false).endsWith("E")
                && RadioReadoutState.formatDigits(Long.MIN_VALUE, true, true).length() == 7,
                "Invalid raw, negative or abbreviated number formatting");
        var e = ItemStack.EMPTY;
        var pane = new ItemStack(Blocks.GLASS_PANE);
        var coil = new ItemStack(ModItems.COIL_TUNGSTEN.get());
        var plate = new ItemStack(ModItems.PLATE_COPPER.get());
        var tube = WatzProgressionGameTests.craft(h, "rbmk/numitron_circuit", List.of(pane, e, e, coil, e, e, plate, e, e));
        h.assertTrue(tube.is(ModItems.CIRCUIT_NUMITRON.get()) && tube.getCount() == 3, "Cannot craft the three Numitron circuits");
        var receiver = new ItemStack(ModBlocks.RADIO_TORCH_RECEIVER.get());
        var casing = new ItemStack(ModBlocks.RBMK_DISPLAY_BLANK.get());
        var indicator = WatzProgressionGameTests.craft(h, "rbmk/indicator", List.of(receiver, e, e, coil, e, e, casing, e, e));
        var graph = WatzProgressionGameTests.craft(h, "rbmk/graph",
                List.of(receiver, e, e, new ItemStack(ModItems.CRT_DISPLAY.get()), e, e, casing, e, e));
        var numitron = WatzProgressionGameTests.craft(h, "rbmk/numitron", List.of(e, receiver, e,
                tube.copyWithCount(1), tube.copyWithCount(1), tube.copyWithCount(1), e, casing, e));
        h.assertTrue(indicator.is(ModBlocks.RBMK_INDICATOR.get().asItem()) && graph.is(ModBlocks.RBMK_GRAPH.get().asItem())
                && numitron.is(ModBlocks.RBMK_NUMITRON.get().asItem()), "Legacy readout progression cannot craft all three blocks");
        h.succeed();
    }
}
