package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioTorchBlockEntity;
import com.hbm_m.client.render.implementations.RBMKWallDisplayRenderer;
import com.hbm_m.inventory.gui.GUIRadioInstrument;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;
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
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;

final class RBMKRadioControlClientSmoke {
    private static int phase, ticks, leverStart, leverStop;
    private static BlockPos lever, keypad, leverReceiver, keyReceiver;
    private static final AtomicBoolean menuShot = new AtomicBoolean(), worldShot = new AtomicBoolean();
    private static boolean sawMotion;
    private static final String LEVER_CHANNEL = "valve", KEY_CHANNEL = "lamp";

    private RBMKRadioControlClientSmoke() {}

    static boolean verify(Minecraft client) {
        if (phase == 12) return true;
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        if (++ticks > 650)
            throw new AssertionError("RBMK controls timed out at phase " + phase + " start=" + leverStart + " stop=" + leverStop
                    + " lever=" + RBMKWallDisplayRenderer.smokeLeverAt(lever) + " key=" + RBMKWallDisplayRenderer.smokeKeyLitAt(keypad, 3));
        var id = client.player.getUUID();
        if (phase == 0) {
            MinecraftForge.EVENT_BUS.addListener(RBMKRadioControlClientSmoke::listen);
            client.setScreen(null);
            lever = client.player.blockPosition().offset(20, 9, -21);
            keypad = lever.south(2);
            leverReceiver = lever.north(2);
            keyReceiver = keypad.south(2);
            phase = 1;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = p.serverLevel();
                for (int x = -2; x < 6; x++) for (int z = -4; z < 7; z++) {
                    level.setBlockAndUpdate(lever.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y < 3; y++)
                        if (!level.isEmptyBlock(lever.offset(x, y, z))) level.removeBlock(lever.offset(x, y, z), false);
                }
                level.setBlockAndUpdate(lever, ModBlocks.RBMK_LEVER.get().defaultBlockState()
                        .setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(keypad, ModBlocks.RBMK_KEYPAD.get().defaultBlockState()
                        .setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(leverReceiver, ModBlocks.RADIO_TORCH_RECEIVER.get().defaultBlockState());
                level.setBlockAndUpdate(keyReceiver, ModBlocks.RADIO_TORCH_RECEIVER.get().defaultBlockState());
                ((RadioTorchBlockEntity) level.getBlockEntity(leverReceiver)).configure(0, LEVER_CHANNEL, "", 0);
                ((RadioTorchBlockEntity) level.getBlockEntity(keyReceiver)).configure(0, KEY_CHANNEL, "", 1);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SCREWDRIVER.get()));
                p.setNoGravity(true);
                p.teleportTo(level, lever.getX() + 3.6, lever.getY(), lever.getZ() + 1.5, 90, 17);
            });
        } else if (phase == 1 && client.level.getBlockEntity(lever) instanceof RBMKPanelBlockEntity
                && client.player.getMainHandItem().is(ModItems.SCREWDRIVER.get()) && client.player.blockPosition().distSqr(lever) < 25) {
            use(client, lever, .65, .75);
            phase = 2;
        } else if (phase == 2 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, 8);
            fields.get(0).setValue(LEVER_CHANNEL);
            fields.get(1).setValue("Coolant");
            fields.get(2).setValue("11");
            fields.get(3).setValue("0");
            click(screen, 118, 61);
            click(screen, 218, 25);
            phase = 3;
        } else if (phase == 3 && enabled(client, lever, 0, LEVER_CHANNEL)) {
            close(client);
            use(client, keypad, .65, .75);
            phase = 4;
        } else if (phase == 4 && client.screen instanceof GUIRadioInstrument screen) {
            var fields = fields(screen, 16);
            fields.get(12).setValue(KEY_CHANNEL);
            fields.get(13).setValue("Lamp");
            fields.get(14).setValue("12");
            fields.get(15).setValue("00bbff");
            click(screen, 118, 61 + 3 * 36);
            click(screen, 136, 61 + 3 * 36);
            click(screen, 218, 25);
            phase = 5;
        } else if (phase == 5 && enabled(client, keypad, 3, KEY_CHANNEL)) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-radio-keypad-menu.png", client.getMainRenderTarget(), m -> menuShot.set(true));
            phase = 6;
        } else if (phase == 6 && menuShot.get()) {
            close(client);
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            phase = 7;
        } else if (phase == 7 && client.player.getMainHandItem().isEmpty()) {
            use(client, lever, .65, .75);
            use(client, keypad, .25, .25);
            phase = 8;
        } else if (phase == 8) {
            double progress = RBMKWallDisplayRenderer.smokeLeverAt(lever);
            if (progress > .10 && progress < .9) sawMotion = true;
            if (strength(client, leverReceiver) == 11 && strength(client, keyReceiver) == 12 && progress > .999
                    && RBMKWallDisplayRenderer.smokeKeyLitAt(keypad, 3) && sawMotion && leverStart == 1 && leverStop == 1) {
                client.options.hideGui = true;
                phase = 9;
            }
        } else if (phase == 9) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-radio-controls-world.png", client.getMainRenderTarget(), m -> worldShot.set(true));
            phase = 10;
        } else if (phase == 10 && worldShot.get()) {
            use(client, keypad, .25, .25);
            phase = 11;
        } else if (phase == 11 && strength(client, keyReceiver) == 0 && !RBMKWallDisplayRenderer.smokeKeyLitAt(keypad, 3)) {
            client.options.hideGui = false;
            phase = 12;
            MainRegistry.LOGGER.info("HBM_RBMK_RADIO_CONTROLS_CLIENT_PASS screwdriver=true leverAnimated=true audio=true latch=true signals=11,12,0");
            return true;
        }
        return false;
    }

    private static boolean enabled(Minecraft client, BlockPos pos, int i, String channel) {
        if (!(client.level.getBlockEntity(pos) instanceof RBMKPanelBlockEntity panel)) return false;
        var unit = panel.controls().get(i);
        return unit.active() && channel.equals(unit.channel());
    }
    private static int strength(Minecraft client, BlockPos pos) {
        return client.level.getBlockEntity(pos) instanceof RadioTorchBlockEntity rx ? rx.strength() : -1;
    }
    private static void listen(PlaySoundEvent event) {
        if (event.getSound() == null) return;
        if (event.getSound().getLocation().equals(ModSounds.RBMK_LEVER_START.getId())) leverStart++;
        if (event.getSound().getLocation().equals(ModSounds.RBMK_LEVER_STOP.getId())) leverStop++;
    }
    private static List<EditBox> fields(GUIRadioInstrument screen, int size) {
        List<EditBox> fields = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
        if (fields.size() != size || !screen.getMenu().slots.isEmpty()) throw new AssertionError("Wrong radio control menu");
        return fields;
    }
    private static void close(Minecraft client) { client.player.closeContainer(); client.setScreen(null); }
    private static void click(GUIRadioInstrument screen, int x, int y) {
        if (!screen.mouseClicked(screen.getGuiLeft() + x, screen.getGuiTop() + y, 0))
            throw new AssertionError("Radio control faceplate did not take input");
    }
    private static void use(Minecraft client, BlockPos pos, double y, double z) {
        var hit = new BlockHitResult(new Vec3(pos.getX() + .75, pos.getY() + y, pos.getZ() + z), Direction.EAST, pos, false);
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
            throw new AssertionError("Radio control did not accept physical interaction");
    }
}
