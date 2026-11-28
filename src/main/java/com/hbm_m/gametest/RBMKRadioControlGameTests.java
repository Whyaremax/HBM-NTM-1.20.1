package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.block.machines.rbmk.RadioTorchBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioControlState;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import com.hbm_m.item.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class RBMKRadioControlGameTests {
    private static final BlockPos PANEL = new BlockPos(4, 2, 4), RX = PANEL.south(2), TX = PANEL.north(2);

    @GameTest(template = "silex_beam", batch = "rbmk_radio_controls", timeoutTicks = 85)
    public static void leverSendsOnlyAtContactAndMidStrokeReloadDoesNotDropTheSignal(GameTestHelper h) {
        var lever = panel(h, true);
        var receiver = receiver(h, RX, channel(h, "throw"), 0);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, lever.getBlockPos().east(2));
        var menu = new RadioInstrumentMenu(9, lever);
        player.containerMenu = menu;
        h.assertTrue(menu.apply(player, 0, channel(h, "throw"), "Valve", "11", "2", "", 1),
                "Valid lever configuration rejected");
        h.assertTrue(!menu.apply(player, 0, channel(h, "throw"), "Valve", "x".repeat(65), "2", "", 1),
                "Unbounded lever payload accepted");
        h.assertTrue(!hit(h, lever, player, Direction.WEST, .8, .8)
                && !hit(h, lever, player, Direction.EAST, .8, .25), "Wrong face or inactive lever operated");
        h.assertTrue(hit(h, lever, player, Direction.EAST, .8, .8), "Enabled lever did not move");
        h.runAfterDelay(5, () -> {
            var inFlight = lever.controls().get(0);
            h.assertTrue(inFlight.engaged() && inFlight.progress() > 0 && inFlight.progress() < RadioControlState.LEVER_TICKS
                    && receiver.strength() == 0, "Lever broadcast before contacting the endpoint");
            lever.load(lever.saveWithoutMetadata());
            h.assertTrue(inFlight.equals(lever.controls().get(0)), "A saved lever changed position or configuration");
            h.runAfterDelay(12, () -> {
                h.assertTrue(lever.controls().get(0).progress() == 10 && receiver.strength() == 11, "On stroke failed");
                h.assertTrue(hit(h, lever, player, Direction.EAST, .8, .8), "Lever could not return");
                h.runAfterDelay(15, () -> {
                    h.assertTrue(lever.controls().get(0).progress() == 0 && receiver.strength() == 2, "Off stroke sent the wrong signal");
                    player.discard();
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "silex_beam", batch = "rbmk_radio_controls", timeoutTicks = 70)
    public static void keypadSendsOnePulseButKeepsASeparatePolledKeyLatched(GameTestHelper h) {
        var keypad = panel(h, false);
        var pulse = receiver(h, RX, channel(h, "pulse"), 1);
        var latched = receiver(h, RX.east(), channel(h, "held"), 1);
        h.assertTrue(keypad.configureControl(0, channel(h, "pulse"), "Pulse", "7", "", "dd0033", 1)
                && keypad.configureControl(3, channel(h, "held"), "Hold", "10", "", "2266dd", 3),
                "Keypad configuration rejected");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, keypad.getBlockPos().east());
        int[] pulseTicks = {0};
        h.onEachTick(() -> { if (pulse.strength() == 7) pulseTicks[0]++; });
        h.assertTrue(hit(h, keypad, player, Direction.EAST, .8, .8)
                && hit(h, keypad, player, Direction.EAST, .2, .2), "Keypad face quadrants did not match their controls");
        h.assertTrue(keypad.controls().get(0).pressed() && keypad.controls().get(3).pressed(), "Keys did not animate");
        var restored = new RBMKPanelBlockEntity(keypad.getBlockPos(), keypad.getBlockState());
        restored.load(keypad.saveWithoutMetadata());
        h.assertTrue(!restored.controls().get(0).pressed() && restored.controls().get(3).pressed(),
                "A momentary button was persisted, or a latching key was lost");
        h.runAfterDelay(12, () -> {
            h.assertTrue(pulseTicks[0] == 1 && pulse.strength() == 0 && !keypad.controls().get(0).pressed()
                    && latched.strength() == 10 && keypad.controls().get(3).pressed(), "Pulse was repeated or latch went quiet");
            h.assertTrue(hit(h, keypad, player, Direction.EAST, .2, .2), "Could not release the latching key");
            h.runAfterDelay(5, () -> {
                h.assertTrue(latched.strength() == 0 && !keypad.controls().get(3).pressed(), "Released keypad kept broadcasting");
                player.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "silex_beam", batch = "rbmk_radio_controls", timeoutTicks = 70)
    public static void senderReadsItsBackSideAndNeverPowersItsOwnNeighbors(GameTestHelper h) {
        var receiver = receiver(h, RX, channel(h, "input"), 2);
        h.setBlock(TX, ModBlocks.RADIO_TORCH_SENDER.get().defaultBlockState().setValue(RadioTorchBlock.FACING, Direction.EAST));
        var sender = (RadioTorchBlockEntity) h.getBlockEntity(TX);
        h.assertTrue(sender.configure(16, "alarm", "", 0) && sender.configure(1, "clear", "", 0)
                && sender.configure(0, channel(h, "input"), "", 2)
                && receiver.configure(13, "alarm", "", 0) && receiver.configure(2, "clear", "", 0),
                "Custom sender/receiver mapping not accepted");
        h.setBlock(TX.west(), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(8, () -> {
            h.assertTrue(sender.strength() == 15 && receiver.strength() == 12
                    && h.getLevel().getSignal(sender.getBlockPos(), Direction.EAST) == 0, "Sender input or isolation is wrong");
            h.setBlock(TX.west(), Blocks.AIR);
            h.runAfterDelay(8, () -> {
                h.assertTrue(sender.strength() == 0 && receiver.strength() == 1, "Sender did not transmit on falling input");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "rbmk_radio_controls")
    public static void originalRecipesCraftSenderLeverAndKeypad(GameTestHelper h) {
        var e = ItemStack.EMPTY;
        var tx = WatzProgressionGameTests.craft(h, "rbmk/radio_sender", List.of(new ItemStack(Items.GLOWSTONE_DUST), e, e,
                new ItemStack(Blocks.REDSTONE_TORCH), e, e, new ItemStack(Items.QUARTZ), e, e));
        h.assertTrue(tx.getCount() == 4 && tx.is(ModBlocks.RADIO_TORCH_SENDER.get().asItem()), "Sender recipe changed");
        var casing = new ItemStack(ModBlocks.RBMK_DISPLAY_BLANK.get());
        var lever = WatzProgressionGameTests.craft(h, "rbmk/radio_lever", List.of(tx.copyWithCount(1), e, e,
                new ItemStack(Items.COPPER_INGOT), e, e, casing, e, e));
        var keypad = WatzProgressionGameTests.craft(h, "rbmk/radio_keypad", List.of(tx.copyWithCount(1), e, e,
                new ItemStack(ModItems.VACUUM_TUBE.get()), e, e, casing, e, e));
        h.assertTrue(lever.is(ModBlocks.RBMK_LEVER.get().asItem()) && keypad.is(ModBlocks.RBMK_KEYPAD.get().asItem()),
                "Legacy panel recipes did not load");
        h.succeed();
    }

    private static RBMKPanelBlockEntity panel(GameTestHelper h, boolean lever) {
        h.setBlock(PANEL, (lever ? ModBlocks.RBMK_LEVER.get() : ModBlocks.RBMK_KEYPAD.get()).defaultBlockState()
                .setValue(RBMKPanelBlock.FACING, Direction.EAST));
        return (RBMKPanelBlockEntity) h.getBlockEntity(PANEL);
    }
    private static String channel(GameTestHelper h, String label) { return label + h.absolutePos(PANEL).getX(); }
    private static RadioTorchBlockEntity receiver(GameTestHelper h, BlockPos pos, String channel, int flags) {
        h.setBlock(pos, ModBlocks.RADIO_TORCH_RECEIVER.get());
        var receiver = (RadioTorchBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(receiver.configure(0, channel, "", flags), "Receiver refused configuration");
        return receiver;
    }
    private static boolean hit(GameTestHelper h, RBMKPanelBlockEntity panel, Player player, Direction direction, double y, double z) {
        var pos = panel.getBlockPos();
        var hit = new BlockHitResult(new Vec3(pos.getX() + .75, pos.getY() + y, pos.getZ() + z), direction, pos, false);
        return panel.getBlockState().use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction();
    }
}
