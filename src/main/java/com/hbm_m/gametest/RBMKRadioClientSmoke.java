package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.block.machines.rbmk.RadioTorchBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.client.render.implementations.RBMKGaugeRenderer;
import com.hbm_m.inventory.gui.GUIRadioInstrument;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/** Configures a real reader, gauge and receiver through the original graphical faceplates. */
final class RBMKRadioClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos rod, reader, gauge, receiver;
    private static final String CHANNEL = "rod-lift";
    private static final AtomicBoolean menuShot = new AtomicBoolean(), worldShot = new AtomicBoolean();

    private RBMKRadioClientSmoke() {}
    static boolean verify(Minecraft client) {
        if (phase == 9) return true;
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        if (++ticks > 650) throw new AssertionError("RBMK radio client timed out in phase " + phase);
        var id = client.player.getUUID();
        if (phase == 0) {
            client.setScreen(null);
            gauge = client.player.blockPosition().offset(22, 10, 22);
            reader = gauge.north(2);
            rod = reader.west();
            receiver = gauge.south(2);
            phase = 1;
            RBMKGaugeRenderer.smokeDrawn = null;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = p.serverLevel();
                for (int x = -2; x < 6; x++) for (int z = -4; z < 5; z++) {
                    level.setBlockAndUpdate(gauge.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y < 5; y++)
                        if (!level.isEmptyBlock(gauge.offset(x, y, z))) level.removeBlock(gauge.offset(x, y, z), false);
                }
                level.setBlockAndUpdate(rod, ModBlocks.RBMK_CONTROL.get().defaultBlockState());
                var controller = (RBMKControlManualBlockEntity) level.getBlockEntity(rod);
                controller.setTarget(.64);
                controller.level = .64;
                level.setBlockAndUpdate(reader, ModBlocks.RADIO_TORCH_READER.get().defaultBlockState()
                        .setValue(RadioTorchBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(gauge, ModBlocks.RBMK_GAUGE.get().defaultBlockState()
                        .setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(receiver, ModBlocks.RADIO_TORCH_RECEIVER.get().defaultBlockState());
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setNoGravity(true);
                p.teleportTo(level, gauge.getX() + 3.35, gauge.getY(), gauge.getZ() + .5, 90, 19);
            });
        } else if (phase == 1 && client.level.getBlockEntity(reader) instanceof RadioTorchBlockEntity
                && client.player.blockPosition().distSqr(gauge) < 25) {
            verifyTorchModel(client, reader, "block/rtty_reader");
            click(client, reader);
            phase = 2;
        } else if (phase == 2 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, 16);
            fields.get(0).setValue(CHANNEL);
            fields.get(1).setValue("extraction");
            click(screen, 181, 25);
            click(screen, 218, 25);
            phase = 3;
        } else if (phase == 3 && client.level.getBlockEntity(reader) instanceof RadioTorchBlockEntity tx
                && tx.polling() && tx.channel(0).equals(CHANNEL)) {
            close(client);
            click(client, gauge);
            phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, 20);
            fields.get(0).setValue("00dd44");
            fields.get(1).setValue("Withdrawal");
            fields.get(2).setValue(CHANNEL);
            click(screen, 118, 61);
            click(screen, 136, 61);
            click(screen, 218, 25);
            phase = 5;
            after = ticks + 6;
        } else if (phase == 5 && ticks >= after && client.level.getBlockEntity(gauge) instanceof RBMKPanelBlockEntity display
                && display.gauges().get(0).value() == 64 && display.gauges().get(0).active()) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-radio-gauge-menu.png", client.getMainRenderTarget(), m -> menuShot.set(true));
            phase = 6;
        } else if (phase == 6 && menuShot.get()) {
            close(client);
            click(client, receiver);
            phase = 7;
        } else if (phase == 7 && client.screen instanceof GUIRadioInstrument screen) {
            fields(screen, 17).get(0).setValue(CHANNEL);
            click(screen, 218, 25);
            phase = 8;
        } else if (phase == 8 && client.level.getBlockEntity(receiver) instanceof RadioTorchBlockEntity rx
                && rx.strength() == 15 && gauge.equals(RBMKGaugeRenderer.smokeDrawn) && RBMKGaugeRenderer.smokeFirstAngle > 30) {
            verifyTorchModel(client, receiver, "block/rtty_rec_on");
            close(client);
            client.options.hideGui = true;
            phase = 10;
            after = ticks + 3;
        } else if (phase == 10 && ticks >= after) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-radio-gauge-world.png", client.getMainRenderTarget(), m -> worldShot.set(true));
            phase = 11;
        } else if (phase == 11 && worldShot.get()) {
            client.options.hideGui = false;
            phase = 9;
            MainRegistry.LOGGER.info("HBM_RBMK_RADIO_CLIENT_PASS readerConfigured=true gaugeValue=64 needleDrawn=true digitalReceiver=15");
            return true;
        }
        return false;
    }
    private static List<EditBox> fields(GUIRadioInstrument screen, int expected) {
        var result = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
        if (result.size() != expected || !screen.getMenu().slots.isEmpty()) throw new AssertionError("Wrong radio faceplate");
        return result;
    }
    private static void close(Minecraft client) {
        client.player.closeContainer();
        client.setScreen(null);
    }
    private static void click(GUIRadioInstrument screen, int x, int y) {
        if (!screen.mouseClicked(screen.getGuiLeft() + x, screen.getGuiTop() + y, 0))
            throw new AssertionError("Radio faceplate button did not accept input");
    }
    private static void click(Minecraft client, BlockPos pos) {
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter().add(.26, 0, 0), Direction.EAST, pos, false)).consumesAction())
            throw new AssertionError("Radio device did not open at " + pos);
    }
    private static void verifyTorchModel(Minecraft client, BlockPos pos, String artwork) {
        var state = client.level.getBlockState(pos);
        var model = client.getBlockRenderer().getBlockModel(state);
        if (model.getQuads(state, null, net.minecraft.util.RandomSource.create(42),
                        net.minecraftforge.client.model.data.ModelData.EMPTY, net.minecraft.client.renderer.RenderType.cutout()).stream()
                .noneMatch(quad -> quad.getSprite().contents().name().getPath().equals(artwork)))
            throw new AssertionError("Missing stitched radio torch artwork: " + artwork);
    }
}
