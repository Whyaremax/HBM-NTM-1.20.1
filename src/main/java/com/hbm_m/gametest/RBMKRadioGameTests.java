package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RadioTorchBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.radio.RadioBus;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKRadioGameTests {
    private static final BlockPos ROD = new BlockPos(3, 2, 3), READER = ROD.east(), RECEIVER = ROD.south(2), GAUGE = RECEIVER.east();

    @GameTest(template = "silex_beam", batch = "rbmk_radio", timeoutTicks = 70)
    public static void actualReaderMovesGaugeAndReceiverAndPollingExpires(GameTestHelper h) {
        h.setBlock(ROD, ModBlocks.RBMK_CONTROL.get());
        var rod = (RBMKControlManualBlockEntity) h.getBlockEntity(ROD);
        rod.setTarget(.47);
        rod.level = .47;
        h.setBlock(READER, ModBlocks.RADIO_TORCH_READER.get().defaultBlockState().setValue(RadioTorchBlock.FACING, Direction.EAST));
        h.setBlock(RECEIVER, ModBlocks.RADIO_TORCH_RECEIVER.get());
        h.setBlock(GAUGE, ModBlocks.RBMK_GAUGE.get());
        var reader = (RadioTorchBlockEntity) h.getBlockEntity(READER);
        var receiver = (RadioTorchBlockEntity) h.getBlockEntity(RECEIVER);
        var panel = (RBMKPanelBlockEntity) h.getBlockEntity(GAUGE);
        var channel = "test-" + h.absolutePos(READER).getX();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, panel.getBlockPos().above());
        var menu = new RadioInstrumentMenu(1, panel);
        try {
            h.assertTrue(menu.slots.isEmpty() && !menu.apply(player, 0, channel, "Position", "0", "100", "00ff88", 3),
                    "An unopened instrument menu accepted a configuration");
            player.containerMenu = menu;
            h.assertTrue(menu.apply(player, 0, channel, "Position", "0", "100", "00ff88", 3), "Gauge settings refused");
            h.assertTrue(!menu.apply(player, 0, channel, "Position", "42", "42", "00ff88", 3), "Invalid bounds applied");
        } finally { player.discard(); }
        h.assertTrue(panel.configureGauge(1, channel, "Held", "100", "0", "ff8800", 1), "Inverted gauge rejected");
        h.assertTrue(reader.configure(0, channel, "extraction", 0) && reader.configure(8, "", "", 1), "Reader settings refused");
        h.assertTrue(receiver.configure(10, "47", "", 0) && receiver.configure(0, channel, "", 3), "Receiver remap settings refused");
        h.runAfterDelay(8, () -> {
            h.assertTrue(panel.gauges().get(0).value() == 47 && panel.gauges().get(1).value() == 47
                    && panel.gauges().get(1).angle(47) == 26.5, "The gauge did not receive the real rod withdrawal");
            h.assertTrue(receiver.strength() == 9 && h.getLevel().getSignal(receiver.getBlockPos(), Direction.NORTH) == 9,
                    "Receiver did not emit mapped redstone strength");
            var restored = new RBMKPanelBlockEntity(panel.getBlockPos(), panel.getBlockState());
            restored.load(panel.saveWithoutMetadata());
            h.assertTrue(restored.gauges().get(0).equals(panel.gauges().get(0)), "Gauge config or last value was lost on disk");
            h.setBlock(READER, Blocks.AIR);
            h.runAfterDelay(5, () -> {
                h.assertTrue(panel.gauges().get(0).value() == 0 && panel.gauges().get(1).value() == 47
                        && receiver.strength() == 0, "Quiet channel did not zero polling instruments or disrupted a held value");
                h.succeed();
            });
        });
    }

    @GameTest(template = "silex_beam", batch = "rbmk_radio", timeoutTicks = 70)
    public static void numericChannelsAggregateAndNeverCrossDimensions(GameTestHelper h) {
        h.setBlock(GAUGE, ModBlocks.RBMK_GAUGE.get());
        var panel = (RBMKPanelBlockEntity) h.getBlockEntity(GAUGE);
        var channel = "mix-" + h.absolutePos(GAUGE).getX();
        panel.configureGauge(0, channel, "Sum", "0", "100", "0088ff", 1);
        var nether = h.getLevel().getServer().getLevel(Level.NETHER);
        h.assertTrue(nether != null, "No second dimension");
        RadioBus.send(nether, channel, "1000");
        RadioBus.send(h.getLevel(), channel, "7");
        RadioBus.send(h.getLevel(), channel, "13");
        h.assertTrue(panel.gauges().get(0).value() == 0, "Same-tick signal leaked through the bus");
        h.runAfterDelay(6, () -> {
            h.assertTrue(panel.gauges().get(0).value() == 20, "Numeric channels did not sum locally");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "rbmk_radio")
    public static void originalRecipesPayForBothTorchesAndTheGauge(GameTestHelper h) {
        var e = ItemStack.EMPTY;
        var g = new ItemStack(Items.GLOWSTONE_DUST);
        var r = new ItemStack(Blocks.REDSTONE_TORCH);
        var i = new ItemStack(ModItems.VACUUM_TUBE.get());
        var reader = WatzProgressionGameTests.craft(h, "rbmk/radio_reader", List.of(e, g, e, i, r, i, e, e, e));
        var receiver = WatzProgressionGameTests.craft(h, "rbmk/radio_receiver",
                List.of(g, e, e, r, e, e, new ItemStack(Items.IRON_INGOT), e, e));
        h.assertTrue(reader.is(ModBlocks.RADIO_TORCH_READER.get().asItem()) && reader.getCount() == 4
                && receiver.is(ModBlocks.RADIO_TORCH_RECEIVER.get().asItem()) && receiver.getCount() == 4,
                "Legacy radio recipes changed yield or failed");
        var gauge = WatzProgressionGameTests.craft(h, "rbmk/gauge",
                List.of(receiver.copyWithCount(1), e, e, i, e, e, new ItemStack(ModBlocks.RBMK_DISPLAY_BLANK.get()), e, e));
        h.assertTrue(gauge.is(ModBlocks.RBMK_GAUGE.get().asItem()), "Gauge cannot be crafted from radio parts");
        h.succeed();
    }
}
