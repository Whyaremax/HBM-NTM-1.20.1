package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.client.render.implementations.RBMKColumnRenderer;
import com.hbm_m.inventory.gui.GUIRBMKControl;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/** Checks the submitted cap mesh and stitched sprite while operating a live rod in the client. */
final class RBMKControlCapClientSmoke {
    private static int phase, ticks;
    private static BlockPos plain, grouped, automatic;
    private static final AtomicBoolean raised = new AtomicBoolean(), inserted = new AtomicBoolean();

    private RBMKControlCapClientSmoke() {}

    static boolean verify(Minecraft client) {
        if (phase == 6) return true;
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        if (++ticks > 650)
            throw new AssertionError("RBMK cap smoke timed out at phase " + phase
                    + ": manual=" + draw(grouped) + ", automatic=" + draw(automatic));
        var id = client.player.getUUID();
        if (phase == 0) {
            client.setScreen(null);
            client.options.hideGui = true;
            RBMKColumnRenderer.smokeCapDraws.clear();
            plain = client.player.blockPosition().offset(14, 20, 13);
            grouped = plain.east(2);
            automatic = plain.east(4);
            phase = 1;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                var level = p.serverLevel();
                level.setDayTime(6000);
                level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                for (int x = -2; x <= 6; x++) for (int z = -2; z <= 5; z++) {
                    level.setBlockAndUpdate(plain.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y <= 7; y++)
                        if (!level.isEmptyBlock(plain.offset(x, y, z))) level.removeBlock(plain.offset(x, y, z), false);
                }
                var blocks = new RBMKColumnBlock[]{(RBMKColumnBlock) ModBlocks.RBMK_CONTROL.get(),
                    (RBMKColumnBlock) ModBlocks.RBMK_CONTROL_MOD.get(), (RBMKColumnBlock) ModBlocks.RBMK_CONTROL_AUTO.get()};
                var positions = new BlockPos[]{plain, grouped, automatic};
                for (int i = 0; i < blocks.length; i++) {
                    var block = blocks[i];
                    var state = block.defaultBlockState();
                    level.setBlockAndUpdate(positions[i], state);
                    block.setPlacedBy(level, positions[i], state, p, new ItemStack(block));
                }
                ((RBMKControlManualBlockEntity) level.getBlockEntity(grouped)).setColorGroup(2);
                var auto = (RBMKControlAutoBlockEntity) level.getBlockEntity(automatic);
                auto.configure(RBMKControlAutoBlockEntity.RBMKFunction.LINEAR, 65, 65, 100, 1200);
                auto.level = .65;
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setNoGravity(true);
                p.teleportTo(level, plain.getX() + 2.5, plain.getY() + 5.15, plain.getZ() + 5.1, 180, 30);
            });
        } else if (phase == 1 && draw(plain) != null && draw(grouped) != null && draw(automatic) != null
                && client.player.getY() > plain.getY() + 4 && client.player.getMainHandItem().isEmpty()) {
            requireSkin(draw(plain), "rbmk_control");
            requireSkin(draw(grouped), "rbmk_control_green");
            requireSkin(draw(automatic), "rbmk_control_auto");
            if (draw(plain).lift() != 0 || draw(grouped).lift() != 0 || Math.abs(draw(automatic).lift() - .65) > .001)
                throw new AssertionError("Initial cap pose disagrees with the synchronized rods");
            var pos = grouped.above(3);
            var hit = new BlockHitResult(pos.getCenter().add(0, .49, 0), Direction.UP, pos, false);
            if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
                throw new AssertionError("Cannot operate the top of the grouped control rod");
            phase = 2;
        } else if (phase == 2 && client.screen instanceof GUIRBMKControl screen) {
            if (!screen.mouseClicked(screen.getGuiLeft() + 130, screen.getGuiTop() + 30, 0))
                throw new AssertionError("The original 100% button missed the faceplate");
            client.player.closeContainer();
            client.setScreen(null);
            phase = 3;
        } else if (phase == 3 && client.level.getBlockEntity(grouped) instanceof RBMKControlManualBlockEntity rod
                && rod.targetLevel == 1 && draw(grouped) != null && draw(grouped).lift() > .30) {
            double lift = draw(grouped).lift();
            if (lift > rod.level + .00001 || Math.abs(lift - rod.level) > .09 || lift > .85)
                throw new AssertionError("Cap jumped to target instead of following the motor: " + lift + " vs " + rod.level);
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-control-caps-raised.png", client.getMainRenderTarget(),
                    m -> raised.set(true));
            phase = 4;
        } else if (phase == 4 && raised.get()) {
            phase = 5;
            server.execute(() -> server.getPlayerList().getPlayer(id).serverLevel()
                    .setBlockAndUpdate(grouped.north(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
        } else if (phase == 5 && client.level.getBlockEntity(grouped) instanceof RBMKControlManualBlockEntity rod
                && rod.level == 0 && rod.targetLevel == 0 && draw(grouped) != null && draw(grouped).lift() == 0) {
            requireSkin(draw(grouped), "rbmk_control_green");
            if (Math.abs(draw(automatic).lift() - .65) > .001)
                throw new AssertionError("Adjacent automatic cap moved during a local emergency insertion");
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-control-caps-inserted.png", client.getMainRenderTarget(),
                    m -> inserted.set(true));
            phase = 7;
        } else if (phase == 7 && inserted.get()) {
            client.options.hideGui = false;
            phase = 6;
            MainRegistry.LOGGER.info("HBM_RBMK_CONTROL_CAPS_CLIENT_PASS originalAtlas=true realMotor=true emergencyInsertion=true automaticIndependent=true");
            return true;
        }
        return false;
    }

    private static RBMKColumnRenderer.CapDraw draw(BlockPos p) { return RBMKColumnRenderer.smokeCapDraws.get(p); }

    private static void requireSkin(RBMKColumnRenderer.CapDraw draw, String skin) {
        if (!draw.artwork().toString().equals("hbm_m:block/rbmk/" + skin) || draw.triangles() < 12)
            throw new AssertionError("Cap submitted unexpected geometry or a missing sprite: " + draw);
    }
}
