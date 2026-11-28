package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity.RBMKFunction;
import com.hbm_m.inventory.gui.GUIRBMKControl;
import com.hbm_m.main.MainRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Mouse interactions exercise the same menu packets as an ordinary client. */
public final class RBMKAutoClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static final AtomicBoolean ready = new AtomicBoolean();
    private static final AtomicBoolean screenshotSaved = new AtomicBoolean();

    private RBMKAutoClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 7) return true;
        if (++ticks > 300) throw new AssertionError("Automatic RBMK control client smoke timed out at phase " + phase
                + " screen=" + client.screen + " menu=" + (client.player == null ? null : client.player.containerMenu)
                + " blockEntity=" + (client.level == null || pos == null ? null : client.level.getBlockEntity(pos)));
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; client.setScreen(null);
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(-32, 8, 32);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                player.closeContainer();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 4; z++) for (int y = -1; y < 5; y++)
                    level.setBlockAndUpdate(pos.offset(x, y, z), (y == -1 ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
                var block = (RBMKColumnBlock) ModBlocks.RBMK_CONTROL_AUTO.get();
                level.setBlockAndUpdate(pos, block.defaultBlockState());
                block.setPlacedBy(level, pos, block.defaultBlockState(), player, new ItemStack(block));
                var control = (RBMKControlAutoBlockEntity) level.getBlockEntity(pos);
                if (!control.configure(RBMKFunction.LINEAR, 50, 0, 100, 1200))
                    throw new AssertionError("Cannot configure a valid automatic rod");
                player.teleportTo(level, pos.getX() + 2.5, pos.getY() + 1, pos.getZ() + 3.5, 145, 15);
                ready.set(true);
            });
        } else if (phase == 1 && ready.get()
                && client.level.getBlockEntity(pos) instanceof RBMKControlAutoBlockEntity control && control.levelLower == 50) {
            phase = 10;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (RBMKControlAutoBlockEntity) player.serverLevel().getBlockEntity(pos);
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(pos));
            });
        } else if (phase == 10 && client.screen instanceof GUIRBMKControl screen) {
            if (!screen.fitsViewport() || !client.player.containerMenu.slots.isEmpty())
                throw new AssertionError("Automatic rod screen is clipped or has inventory slots");
            var fields = screen.children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).toList();
            if (fields.size() != 4) throw new AssertionError("Legacy faceplate does not offer all four editable settings");
            fields.get(1).setValue("55");
            fields.get(2).setValue("1175");
            if (!screen.mouseClicked(screen.getGuiLeft() + 70, screen.getGuiTop() + 63, 0)
                    || !screen.mouseClicked(screen.getGuiLeft() + 43, screen.getGuiTop() + 75, 0))
                throw new AssertionError("Automatic rod settings widgets were not clickable");
            phase = 2;
        } else if (phase == 2 && client.screen instanceof GUIRBMKControl screen
                && client.level.getBlockEntity(pos) instanceof RBMKControlAutoBlockEntity control
                && control.levelLower == 55 && control.heatUpper == 1175 && control.function == RBMKFunction.QUAD_UP) {
            screen.mouseClicked(screen.getGuiLeft() + 40, screen.getGuiTop() + 115, 0);
            phase = 3; after = ticks + 12;
        } else if (phase == 3 && ticks >= after && client.screen instanceof GUIRBMKControl screen
                && client.level.getBlockEntity(pos) instanceof RBMKControlAutoBlockEntity control
                && !control.isAutomaticEnabled() && control.level == 0 && control.targetLevel == 0) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-auto-control.png", client.getMainRenderTarget(), m -> screenshotSaved.set(true));
            screen.mouseClicked(screen.getGuiLeft() + 120, screen.getGuiTop() + 115, 0); phase = 4;
        } else if (phase == 4 && client.level.getBlockEntity(pos) instanceof RBMKControlAutoBlockEntity control
                && control.isAutomaticEnabled() && control.targetLevel == 0.55 && control.level > 0 && screenshotSaved.get()) {
            phase = 5; ready.set(false); client.player.closeContainer(); client.setScreen(null);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
                ready.set(true);
            });
        } else if (phase == 5 && ready.get() && client.player.position().distanceTo(returnPos) < 2) {
            phase = 7;
            MainRegistry.LOGGER.info("HBM_RBMK_AUTO_CLIENT_SMOKE_PASS viewport=true settings=true curve=true scram=true resume=true sync=true");
            return true;
        }
        if (ticks == 80) {
            var be = client.level.getBlockEntity(pos);
            MainRegistry.LOGGER.info("HBM_AUTO_CLIENT_DIAGNOSTIC phase={} screen={} menu={} blockEntity={} cold={}",
                    phase, client.screen, client.player.containerMenu, be,
                    be instanceof RBMKControlAutoBlockEntity automatic ? automatic.levelLower : -1);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var actual = (RBMKControlAutoBlockEntity) player.serverLevel().getBlockEntity(pos);
                MainRegistry.LOGGER.info("HBM_AUTO_SERVER_DIAGNOSTIC menu={} cold={} pos={} player={}",
                        player.containerMenu, actual.levelLower, pos, player.position());
            });
        }
        return false;
    }
}
