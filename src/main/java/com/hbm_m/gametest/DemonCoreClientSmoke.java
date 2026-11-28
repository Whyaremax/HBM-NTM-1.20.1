package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.concurrent.atomic.AtomicBoolean;

final class DemonCoreClientSmoke {
    private static final AtomicBoolean SAVED = new AtomicBoolean();
    private static int stage, ticks;
    private static BlockPos platform;
    private static boolean capture;

    private DemonCoreClientSmoke() {}

    static void init() { MinecraftForge.EVENT_BUS.addListener(DemonCoreClientSmoke::afterRender); }

    static boolean verify(Minecraft client) {
        if (stage == 5) return true;
        if (++ticks > 300) throw new AssertionError("Core interaction timed out at stage " + stage + " with " + client.screen);
        switch (stage) {
            case 0 -> {
                client.setScreen(null);
                platform = new BlockPos(client.player.getBlockX(), 180, client.player.getBlockZ());
                var server = client.getSingleplayerServer();
                var uuid = client.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) throw new AssertionError("Missing player for core interaction");
                    var level = player.serverLevel();
                    for (var pos : BlockPos.betweenClosed(platform.offset(-3, 0, -2), platform.offset(3, 0, 6)))
                        level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
                    player.getInventory().setItem(0, new ItemStack(ModItems.DEMON_CORE_OPEN.get()));
                    player.getInventory().selected = 0;
                    player.teleportTo(level, platform.getX() + .5, platform.getY() + 1, platform.getZ() + .5, 0F, 10F);
                    player.inventoryMenu.broadcastChanges();
                });
                stage++;
            }
            case 1 -> {
                if (!client.player.blockPosition().equals(platform.above())
                        || !client.player.getMainHandItem().is(ModItems.DEMON_CORE_OPEN.get())) return false;
                KeyMapping.click(client.options.keyDrop.getKey());
                stage++;
            }
            case 2 -> {
                var nearby = client.level.getEntitiesOfClass(ItemEntity.class, new AABB(platform).inflate(5, 3, 5));
                boolean settled = nearby.stream().anyMatch(e -> e.getItem().is(ModItems.DEMON_CORE_CLOSED.get()));
                boolean tool = nearby.stream().anyMatch(e -> e.getItem().is(ModItems.SCREWDRIVER.get()));
                if (!client.player.getMainHandItem().isEmpty() || !settled || !tool) return false;
                if (ModList.get().isLoaded("jei")) {
                    if (!HbmJeiPlugin.openDemonCoreClientSmoke()) return false;
                    stage++;
                } else {
                    stage = 4;
                }
            }
            case 3 -> {
                if (!HbmJeiPlugin.hasDrawnDemonCoreClientSmoke()) return false;
                capture = true;
            }
            default -> {
                boolean jei = ModList.get().isLoaded("jei");
                if (jei && !SAVED.get()) return false;
                MainRegistry.LOGGER.info("HBM_DEMON_CORE_CLIENT_PASS vanillaDropKey=true serverDroppedCoreAndTool=true renderedJei={}", jei);
                stage = 5;
                return true;
            }
        }
        return false;
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !capture) return;
        var client = Minecraft.getInstance();
        Screenshot.grab(client.gameDirectory, "hbm-demon-core-jei.png", client.getMainRenderTarget(), message -> SAVED.set(true));
        capture = false;
        stage++;
    }
}
