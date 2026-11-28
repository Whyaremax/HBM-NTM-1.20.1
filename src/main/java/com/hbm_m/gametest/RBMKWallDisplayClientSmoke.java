package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlManualBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.client.render.implementations.RBMKWallDisplayRenderer;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKToolItem;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/** A real client operates the survey tool and the screwdriver on the wall, not a mocked display. */
public final class RBMKWallDisplayClientSmoke {
    private static int phase, ticks;
    private static BlockPos display, rod;
    private static final AtomicBoolean saved = new AtomicBoolean();

    private RBMKWallDisplayClientSmoke() {}

    public static boolean verify(Minecraft client) {
        if (phase == 5) return true;
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.level == null) return false;
        var uuid = client.player.getUUID();
        if (++ticks > 420) throw new AssertionError("RBMK wall display client timed out at phase " + phase);
        if (phase == 0) {
            phase = 1;
            client.setScreen(null);
            client.options.hideGui = true;
            display = client.player.blockPosition().offset(26, 12, -25);
            rod = display.offset(1, 0, -2);
            RBMKWallDisplayRenderer.smokeRendered = false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setDayTime(6000); level.setWeatherParameters(6000, 0, false, false);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                for (int x = -3; x < 6; x++) for (int z = -4; z < 5; z++) {
                    level.setBlockAndUpdate(display.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y < 5; y++) level.removeBlock(display.offset(x, y, z), false);
                }
                var east = ModBlocks.RBMK_DISPLAY.get().defaultBlockState().setValue(RBMKPanelBlock.FACING, Direction.EAST);
                level.setBlockAndUpdate(display, east);
                level.setBlockAndUpdate(display.south(), ModBlocks.RBMK_DISPLAY_BLANK.get().defaultBlockState()
                        .setValue(RBMKPanelBlock.FACING, Direction.EAST));
                level.setBlockAndUpdate(rod, ModBlocks.RBMK_CONTROL.get().defaultBlockState());
                level.setBlockAndUpdate(rod.north(), ModBlocks.RBMK_ROD.get().defaultBlockState());
                level.setBlockAndUpdate(rod.west(), ModBlocks.RBMK_HEATER.get().defaultBlockState());
                var controller = (RBMKControlManualBlockEntity) level.getBlockEntity(rod);
                controller.setColorGroup(3);
                controller.setTarget(.75);
                controller.level = .75;
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RBMK_TOOL.get()));
                p.teleportTo(level, display.getX() + 3.45, display.getY(), display.getZ() + 1.4, 107, 16);
            });
        } else if (phase == 1 && client.level.getBlockEntity(display) instanceof RBMKPanelBlockEntity
                && client.player.getY() >= display.getY() - .1 && client.player.getMainHandItem().is(ModItems.RBMK_TOOL.get())) {
            var expected = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/rbmk/rbmk_display");
            for (var state : new net.minecraft.world.level.block.state.BlockState[]{
                    client.level.getBlockState(display), client.level.getBlockState(display.south())}) {
                var sprite = client.getBlockRenderer().getBlockModel(state).getParticleIcon().contents().name();
                if (!sprite.equals(expected)) throw new AssertionError("RBMK wall panel baked the wrong texture: " + sprite);
            }
            click(client, rod);
            phase = 2;
        } else if (phase == 2 && rod.equals(RBMKToolItem.readCenter(client.player.getMainHandItem(), client.level))) {
            click(client, display);
            phase = 3;
        } else if (phase == 3 && client.level.getBlockEntity(display) instanceof RBMKPanelBlockEntity panel
                && rod.equals(panel.origin()) && RBMKWallDisplayRenderer.smokeRendered
                && RBMKPanelBlockEntity.group(panel.cell(24)) == 3 && RBMKPanelBlockEntity.meter(panel.cell(24)) == 191
                && RBMKPanelBlockEntity.type(panel.cell(17)) == RBMKPanelBlockEntity.FUEL) {
            Screenshot.grab(client.gameDirectory, "hbm-rbmk-wall-display.png", client.getMainRenderTarget(), m -> saved.set(true));
            phase = 4;
            server.execute(() -> server.getPlayerList().getPlayer(uuid).setItemInHand(InteractionHand.MAIN_HAND,
                    new ItemStack(ModItems.SCREWDRIVER.get())));
        } else if (phase == 4 && client.player.getMainHandItem().is(ModItems.SCREWDRIVER.get())) {
            click(client, display);
            phase = 6;
        } else if (phase == 6 && saved.get() && client.level.getBlockEntity(display) instanceof RBMKPanelBlockEntity panel
                && panel.rotation() == 1 && RBMKPanelBlockEntity.type(panel.cell(23)) == RBMKPanelBlockEntity.FUEL
                && RBMKPanelBlockEntity.type(panel.cell(17)) != RBMKPanelBlockEntity.FUEL) {
            client.options.hideGui = false;
            MainRegistry.LOGGER.info("HBM_RBMK_WALL_DISPLAY_CLIENT_PASS originalTexture=true linked=true rotation=true rendered=true");
            phase = 5;
            return true;
        }
        return false;
    }

    private static void click(Minecraft client, BlockPos pos) {
        var hit = new BlockHitResult(pos.getCenter().add(.25, 0, 0), Direction.EAST, pos, false);
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
            throw new AssertionError("RBMK wall display smoke control did not consume click at " + pos);
    }
}
