package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.block.machines.rbmk.RadioTorchBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.client.render.implementations.RBMKWallDisplayRenderer;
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
import net.minecraft.world.phys.Vec3;

final class RBMKRadioReadoutClientSmoke {
    private static final String CHANNEL = "readout-live";
    private static final AtomicBoolean menuShot = new AtomicBoolean(), worldShot = new AtomicBoolean();
    private static int phase, ticks;
    private static BlockPos lamp, tubes, graph;

    private RBMKRadioReadoutClientSmoke() {}

    static boolean verify(Minecraft client) {
        if (phase == 11) return true;
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        if (++ticks > 800) throw new AssertionError("RBMK readouts timed out at phase " + phase
                + " render=" + RBMKWallDisplayRenderer.smokeReadoutAt(lamp, 0) + ","
                + RBMKWallDisplayRenderer.smokeReadoutAt(tubes, 1) + "," + RBMKWallDisplayRenderer.smokeReadoutAt(graph, 2));
        if (phase == 0) {
            var id = client.player.getUUID();
            client.setScreen(null);
            lamp = client.player.blockPosition().offset(12, 6, -11);
            tubes = lamp.north();
            graph = tubes.north();
            phase++;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = p.serverLevel();
                for (int x = -3; x < 6; x++) for (int z = -4; z < 3; z++) {
                    level.setBlockAndUpdate(lamp.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y < 4; y++) {
                        var pos = lamp.offset(x, y, z);
                        if (x == -1) level.setBlockAndUpdate(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                        else if (!level.isEmptyBlock(pos)) level.removeBlock(pos, false);
                    }
                }
                level.setBlockAndUpdate(lamp, ModBlocks.RBMK_INDICATOR.get().defaultBlockState().setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(tubes, ModBlocks.RBMK_NUMITRON.get().defaultBlockState().setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(graph, ModBlocks.RBMK_GRAPH.get().defaultBlockState().setValue(RBMKPanelBlock.FACING, Direction.EAST));
                var rodPos = lamp.offset(-3, 0, 1);
                var readerPos = rodPos.east();
                level.setBlockAndUpdate(rodPos, ModBlocks.RBMK_CONTROL.get().defaultBlockState());
                var rod = (RBMKControlManualBlockEntity) level.getBlockEntity(rodPos);
                rod.setTarget(.47);
                rod.level = .47;
                level.setBlockAndUpdate(readerPos, ModBlocks.RADIO_TORCH_READER.get().defaultBlockState().setValue(RadioTorchBlock.FACING, Direction.EAST));
                var reader = (RadioTorchBlockEntity) level.getBlockEntity(readerPos);
                reader.configure(0, CHANNEL, "extraction", 0);
                reader.configure(8, "", "", 1);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setNoGravity(true);
                p.teleportTo(level, tubes.getX() + 3.3, tubes.getY() - .25, tubes.getZ() + .5, 90, 15);
            });
        } else if (phase == 1 && client.player.blockPosition().distSqr(tubes) < 24 && instrument(client, tubes) != null) {
            use(client, lamp);
            phase++;
        } else if (phase == 2 && client.screen instanceof GUIRadioInstrument screen) {
            var first = fields(screen, lamp, 15);
            first.get(0).setValue("draft");
            click(screen, 68, 21);
            var last = fields(screen, lamp, 15);
            last.get(10).setValue(CHANNEL);
            last.get(11).setValue("WITHDRAWAL");
            last.get(12).setValue("30ff60");
            last.get(13).setValue("45");
            last.get(14).setValue("49");
            click(screen, 118, 44 + 2 * 36);
            click(screen, 218, 16);
            click(screen, 16, 21);
            if (!fields(screen, lamp, 15).get(0).getValue().equals("draft"))
                throw new AssertionError("Changing pages lost an uncommitted lamp draft");
            click(screen, 68, 21);
            phase++;
        } else if (phase == 3 && instrument(client, lamp).readouts().get(5).lit()) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-readout-lamps.png", client.getMainRenderTarget(), m -> menuShot.set(true));
            phase++;
        } else if (phase == 4 && menuShot.get()) {
            close(client);
            use(client, tubes);
            phase++;
        } else if (phase == 5 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, tubes, 4);
            fields.get(0).setValue(CHANNEL);
            fields.get(1).setValue("EXTRACTION %");
            click(screen, 132, 61);
            click(screen, 132, 81); // Disable the left-most tube.
            click(screen, 218, 25);
            phase++;
        } else if (phase == 6 && instrument(client, tubes).readouts().get(0).value() == 47
                && instrument(client, tubes).readouts().get(0).mask() == 63) {
            close(client);
            use(client, graph);
            phase++;
        } else if (phase == 7 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, graph, 8);
            fields.get(0).setValue(CHANNEL);
            fields.get(1).setValue("ROD POSITION");
            fields.get(2).setValue("0");
            fields.get(3).setValue("100");
            click(screen, 118, 61);
            click(screen, 218, 25);
            phase++;
        } else if (phase == 8 && instrument(client, graph).readouts().get(0).sample(29) == 47) {
            close(client);
            client.options.hideGui = true;
            phase++;
        } else if (phase == 9 && RBMKWallDisplayRenderer.smokeReadoutAt(lamp, 0) == 32
                && RBMKWallDisplayRenderer.smokeReadoutAt(tubes, 1) == 6 && RBMKWallDisplayRenderer.smokeReadoutAt(graph, 2) == 1) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-readouts-world.png", client.getMainRenderTarget(), m -> worldShot.set(true));
            phase++;
        } else if (phase == 10 && worldShot.get()) {
            client.options.hideGui = false;
            phase++;
            MainRegistry.LOGGER.info("HBM_RBMK_RADIO_READOUTS_CLIENT_PASS pages=2 observed=47 lamp=5 renderedDigits=6 rollingTrace=true");
            return true;
        }
        return false;
    }

    private static RBMKPanelBlockEntity instrument(Minecraft client, BlockPos pos) {
        return client.level.getBlockEntity(pos) instanceof RBMKPanelBlockEntity panel ? panel : null;
    }
    private static List<EditBox> fields(GUIRadioInstrument screen, BlockPos pos, int size) {
        var fields = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
        if (fields.size() != size || !screen.getMenu().slots.isEmpty() || !screen.getMenu().instrument().getBlockPos().equals(pos))
            throw new AssertionError("Wrong or non-slotless RBMK readout screen at " + pos + ": " + fields.size());
        return fields;
    }
    private static void close(Minecraft client) { client.player.closeContainer(); client.setScreen(null); }
    private static void click(GUIRadioInstrument screen, int x, int y) {
        if (!screen.mouseClicked(screen.getGuiLeft() + x, screen.getGuiTop() + y, 0))
            throw new AssertionError("Readout faceplate did not accept input at " + x + "," + y);
    }
    private static void use(Minecraft client, BlockPos pos) {
        var hit = new BlockHitResult(new Vec3(pos.getX() + .75, pos.getY() + .5, pos.getZ() + .5), Direction.EAST, pos, false);
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
            throw new AssertionError("Readout did not accept interaction at " + pos);
    }
}
