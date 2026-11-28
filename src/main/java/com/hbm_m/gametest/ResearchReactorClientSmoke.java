package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.hbm_m.client.render.implementations.ResearchReactorRenderer;
import com.hbm_m.inventory.gui.GUIResearchReactor;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.item.ModItems;
import dev.architectury.registry.menu.MenuRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Exercises the actual renderer and menu packet flow in the disposable client. */
public final class ResearchReactorClientSmoke {
    private static int phase, ticks, after;
    private static BlockPos pos;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    public static boolean verify(Minecraft client) {
        if (phase == 6) return true;
        if (++ticks > 300) throw new AssertionError("Research client smoke timed out at phase " + phase);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null) return false;
        var uuid = client.player.getUUID();
        if (phase == 0) {
            phase = 1; after = ticks + 25; client.setScreen(null); ResearchReactorRenderer.smokeRendered = false;
            ResearchReactorRenderer.smokeDrawnParts.clear();
            returnPos = client.player.position(); returnYaw = client.player.getYRot(); returnPitch = client.player.getXRot();
            pos = client.player.blockPosition().offset(96, 12, 96);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid); var level = player.serverLevel();
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) for (int y = -2; y < 6; y++) {
                    boolean shell = y == -2 || (Math.abs(x) == 2 || Math.abs(z) == 2) && Math.abs(x) <= 2 && Math.abs(z) <= 2 && y < 4;
                    level.setBlockAndUpdate(pos.offset(x, y, z), shell ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(pos, ModBlocks.REACTOR_SMALL.get().defaultBlockState());
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y < 4; y++)
                    if (x != 0 || z != 0 || y < 0 || y > 2)
                        level.setBlockAndUpdate(pos.offset(x, y, z), Blocks.WATER.defaultBlockState());
                var be = (ResearchReactorBlockEntity) level.getBlockEntity(pos);
                be.inventory.setItem(0, new ItemStack(ModItems.PLATE_FUEL_RA226BE.get()));
                be.inventory.setItem(1, new ItemStack(ModItems.PLATE_FUEL_U235.get()));
                be.inventory.setItem(12, new ItemStack(Items.GOLD_INGOT)); be.setTarget(0.5);
                player.teleportTo(level, pos.getX() + 4.5, pos.getY() + 1, pos.getZ() + 4.5, 135, 0);
                player.clearFire();
            });
        } else if (phase == 1 && ticks >= after && ResearchReactorRenderer.smokeRendered
                && ResearchReactorRenderer.smokeDrawnParts.containsAll(java.util.List.of("research_base", "research_rods"))) {
            for (String path : java.util.List.of("research_base", "research_rods")) {
                var model = client.getModelManager().getModel(ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machines/" + path));
                if (model == client.getModelManager().getMissingModel()) throw new AssertionError("Missing research OBJ model: " + path);
            }
            Screenshot.grab(client.gameDirectory, "hbm-research-reactor.png", client.getMainRenderTarget(), m -> {});
            phase = 2;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var be = (ResearchReactorBlockEntity) player.serverLevel().getBlockEntity(pos);
                player.teleportTo(player.serverLevel(), pos.getX() + 2.5, pos.getY() + 1.5, pos.getZ() + 2.5, 135, 20);
                MenuRegistry.openExtendedMenu(player, be, b -> b.writeBlockPos(pos));
            });
        } else if (phase == 2 && client.screen instanceof GUIResearchReactor screen && client.player.containerMenu.slots.size() == 50
                && !client.player.containerMenu.getSlot(0).getItem().isEmpty()) {
            if (!screen.fitsViewport()) throw new AssertionError("Research GUI clips outside the client viewport");
            client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 0);
            phase = 3; after = ticks + 20;
        } else if (phase == 3 && ticks >= after && client.level.getBlockEntity(pos) instanceof ResearchReactorBlockEntity be
                && be.targetLevel == 0 && be.rodLevel == 0) {
            Screenshot.grab(client.gameDirectory, "hbm-research-reactor-gui.png", client.getMainRenderTarget(), m -> {});
            client.gameMode.handleInventoryButtonClick(client.player.containerMenu.containerId, 1); phase = 4;
        } else if (phase == 4 && client.level.getBlockEntity(pos) instanceof ResearchReactorBlockEntity be && be.targetLevel == 0.5 && be.totalFlux > 0) {
            phase = 5; client.player.closeContainer(); client.setScreen(null);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(player.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
            });
        } else if (phase == 5 && client.player.position().distanceTo(returnPos) < 2) {
            phase = 6;
            MainRegistry.LOGGER.info("HBM_RESEARCH_CLIENT_SMOKE_PASS model=true slots=50 scram=true restart=true sync=true");
            return true;
        }
        return false;
    }
}
