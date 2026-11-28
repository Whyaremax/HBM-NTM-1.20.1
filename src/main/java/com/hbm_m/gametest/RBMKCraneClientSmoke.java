package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Stage;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Target;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKStorageBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.implementations.RBMKCraneRenderer;
import com.hbm_m.inventory.gui.GUIRBMKCrane;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.item.rbmk.RBMKToolItem;
import com.hbm_m.main.MainRegistry;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Binds and operates the crane with actual client interactions, and observes the world and menu draw paths. */
final class RBMKCraneClientSmoke {
    private static final Set<String> GANTRY_PARTS = Set.of("Girder", "Main", "Lift", "Tube", "Carriage");
    private static final Set<String> CAB_PARTS = Set.of("Console_Coonsole", "Joystick", "Meter1", "Meter2", "Lamp1", "Lamp2");
    private static final AtomicBoolean controlsCaptured = new AtomicBoolean(), worldCaptured = new AtomicBoolean();
    private static volatile BlockPos center, console, storage;
    private static int phase, ticks;
    private static boolean renderedStroke, renderedTravel;

    static boolean verify(Minecraft client) {
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        var crane = console != null && client.level.getBlockEntity(console) instanceof RBMKCraneConsoleBlockEntity be ? be : null;
        if (++ticks > 620) throw new AssertionError("RBMK crane client timed out at phase " + phase
                + " stage=" + (crane == null ? null : crane.stage()) + " cargo=" + (crane != null && crane.hasCargo())
                + " target=" + (client.screen instanceof GUIRBMKCrane screen ? screen.getMenu().target() : null)
                + " parts=" + RBMKCraneRenderer.smokeParts);
        if (phase == 0) {
            var item = new ItemStack(ModBlocks.RBMK_CRANE_CONSOLE.get());
            if (!(client.getItemRenderer().getModel(item, client.level, client.player, 0) instanceof SteamFacilityBakedModel cab)
                    || CAB_PARTS.stream().anyMatch(part -> cab.part(part).isEmpty())
                    || !(client.getModelManager().getModel(RBMKCraneRenderer.GANTRY) instanceof SteamFacilityBakedModel gantry)
                    || GANTRY_PARTS.stream().anyMatch(part -> gantry.part(part).isEmpty())) {
                throw new AssertionError("Original console/gantry did not bake as independent textured parts");
            }
            for (var part : GANTRY_PARTS) {
                if (gantry.part(part).stream().anyMatch(quad -> !quad.getSprite().contents().name().toString().equals("hbm_m:block/machine/rbmk_crane")))
                    throw new AssertionError("Original gantry texture did not bind: " + part);
            }
            client.setScreen(null);
            client.options.hideGui = false;
            client.gui.getChat().clearMessages(false);
            RBMKCraneRenderer.smokeParts.clear();
            int x = client.player.blockPosition().getX() + 27, z = client.player.blockPosition().getZ() + 35;
            phase = 1;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = player.serverLevel();
                level.setDayTime(6000);
                level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                level.setWeatherParameters(6000, 0, false, false);
                center = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                storage = center.east();
                console = center.offset(-5, 0, 4);
                for (int a = -6; a <= 4; a++) for (int b = -3; b <= 7; b++) {
                    var at = center.offset(a, 0, b);
                    level.setBlockAndUpdate(at.below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    for (int y = 0; y <= 5; y++) if (!level.isEmptyBlock(at.above(y))) level.removeBlock(at.above(y), false);
                }
                var rod = (RBMKColumnBlock) ModBlocks.RBMK_ROD.get();
                var store = (RBMKColumnBlock) ModBlocks.RBMK_STORAGE.get();
                level.setBlockAndUpdate(center, rod.defaultBlockState()); rod.setPlacedBy(level, center, rod.defaultBlockState(), player, new ItemStack(rod));
                level.setBlockAndUpdate(storage, store.defaultBlockState()); store.setPlacedBy(level, storage, store.defaultBlockState(), player, new ItemStack(store));
                // Use a cooled, depleted rod. A fresh LEU rod self-heats even
                // without neighbors; the crane correctly rejects it when hot.
                var spent = new ItemStack(ModItems.RBMK_FUEL_LEU235.get());
                RBMKRodItem.setYield(spent, 0);
                ((RBMKRodBlockEntity) level.getBlockEntity(center)).load(spent);
                level.setBlockAndUpdate(console, ModBlocks.RBMK_CRANE_CONSOLE.get().defaultBlockState());
                player.getInventory().setItem(player.getInventory().selected, new ItemStack(ModItems.RBMK_TOOL.get()));
                player.teleportTo(level, x + .5, center.getY(), z + 3.5, 180, 0);
            });
        } else if (phase == 1 && center != null && crane != null
                && client.player.getMainHandItem().is(ModItems.RBMK_TOOL.get())
                && client.player.position().distanceTo(Vec3.atBottomCenterOf(center).add(0, 0, 3)) < 1) {
            use(client, center.above());
            phase = 2;
        } else if (phase == 2 && center.equals(RBMKToolItem.readCenter(client.player.getMainHandItem(), client.level))) {
            phase = 3;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.teleportTo(p.serverLevel(), console.getX() + .5, console.getY(), console.getZ() + 2.8, 180, 0);
            });
        } else if (phase == 3 && client.player.position().distanceTo(Vec3.atBottomCenterOf(console).add(0, 0, 2.3)) < 1) {
            use(client, console.east());
            phase = 4;
        } else if (phase == 4 && crane != null && center.equals(crane.center())) {
            phase = 5;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
            });
        } else if (phase == 5 && client.player.getMainHandItem().isEmpty()) {
            use(client, console.east());
            phase = 6;
        } else if (phase == 6 && client.screen instanceof GUIRBMKCrane screen && screen.getMenu().target() == Target.PICK_UP) {
            if (!screen.getMenu().slots.isEmpty()) throw new AssertionError("Crane display incorrectly exposes an inventory");
            screen.keyPressed(GLFW.GLFW_KEY_SPACE, 0, 0);
            phase = 7;
        } else if (crane != null && phase >= 7) {
            renderedStroke |= RBMKCraneRenderer.smokeHoist > .15;
            renderedTravel |= RBMKCraneRenderer.smokeX > .15 && RBMKCraneRenderer.smokeX < .95;
            if (phase == 7 && crane.stage() == Stage.IDLE && crane.hasCargo() && client.screen instanceof GUIRBMKCrane screen) {
                Screenshot.grab(client.gameDirectory, "hbm-rbmk-crane-controls.png", client.getMainRenderTarget(), ignored -> controlsCaptured.set(true));
                screen.mouseClicked(screen.getGuiLeft() + 10 + 8 * 10 + 4, screen.getGuiTop() + 25 + 7 * 10 + 4, 0);
                phase = 8;
            } else if (phase == 8 && crane.stage() == Stage.IDLE && crane.position(crane.cell()).equals(storage)
                    && client.screen instanceof GUIRBMKCrane screen && screen.getMenu().target() == Target.DEPOSIT) {
                screen.keyPressed(GLFW.GLFW_KEY_SPACE, 0, 0);
                phase = 9;
            } else if (phase == 9 && crane.stage() == Stage.LOWER) {
                client.player.closeContainer();
                client.options.hideGui = true;
                phase = 10;
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(uuid);
                    p.setNoGravity(true);
                    p.teleportTo(p.serverLevel(), center.getX() + 11, center.getY() + 11, center.getZ() + 21, 154, 19);
                });
            } else if (phase == 10 && client.screen == null && client.player.getY() > center.getY() + 8
                    && client.level.getBlockEntity(storage) instanceof RBMKStorageBlockEntity delivered
                    && !crane.hasCargo() && delivered.provideNext().is(ModItems.RBMK_FUEL_LEU235.get())) {
                if (RBMKRodItem.getYield(delivered.provideNext()) != 0) throw new AssertionError("Crane changed the depleted rod");
                if (!renderedStroke || !renderedTravel || !RBMKCraneRenderer.smokeParts.containsAll(GANTRY_PARTS)
                        || !RBMKCraneRenderer.smokeParts.containsAll(CAB_PARTS)) throw new AssertionError("Original hoist or bridge motion did not render");
                Screenshot.grab(client.gameDirectory, "hbm-rbmk-crane-world.png", client.getMainRenderTarget(), ignored -> worldCaptured.set(true));
                phase = 11;
            } else if (phase == 11 && controlsCaptured.get() && worldCaptured.get()) {
                client.options.hideGui = false;
                MainRegistry.LOGGER.info("HBM_RBMK_CRANE_CLIENT_PASS surveyTool=true realMenu=true slotless=true animatedGantry=true animatedHoist=true deposited=true");
                return true;
            }
        }
        return false;
    }
    private static void use(Minecraft client, BlockPos target) {
        var hit = new BlockHitResult(Vec3.atCenterOf(target).add(0, 0, .48), Direction.SOUTH, target, false);
        if (!client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit).consumesAction())
            throw new AssertionError("RBMK block refused client use at " + target);
    }
}
