package com.hbm_m.gametest;

import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class StandaloneHeadgearClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static final AtomicBoolean ISOLATED = new AtomicBoolean();
    private static final AtomicBoolean ISOLATION_CHECKED = new AtomicBoolean();
    private static BlockPos feet, southLight, eastLight;
    private static String capture;
    private static int phase, ticks, waitUntil;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), text -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 10) return true;
        if (++ticks > 340) throw new AssertionError("Standalone headgear client timed out at " + phase
                + " (south=" + light(client, southLight) + ", east=" + light(client, eastLight) + ")");
        var helmet = client.player.getItemBySlot(EquipmentSlot.HEAD);
        var uuid = client.player.getUUID();
        var server = client.getSingleplayerServer();
        boolean jei = ModList.get().isLoaded("jei");
        switch (phase) {
            case 0 -> {
                if (jei && !HbmJeiPlugin.verifyMaskOfInfamyRecipe()) return false;
                feet = client.player.blockPosition().offset(32, 0, -12).atY(160);
                southLight = feet.above().south(11);
                eastLight = feet.above().east(11);
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    var level = player.serverLevel();
                    player.removeAllEffects();
                    player.closeContainer();
                    for (var pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, -1, 2)))
                        level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                    for (int y = 0; y <= 3; y++) for (int off = -2; off <= 2; off++) {
                        level.setBlockAndUpdate(feet.offset(off, y, 12), Blocks.STONE.defaultBlockState());
                        level.setBlockAndUpdate(feet.offset(12, y, off), Blocks.STONE.defaultBlockState());
                    }
                    level.setBlockAndUpdate(southLight, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(eastLight, Blocks.AIR.defaultBlockState());
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.MASK_OF_INFAMY.get()));
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0;
                    player.teleportTo(level, feet.getX() + .5, feet.getY(), feet.getZ() + .5, 0, 0);
                    player.inventoryMenu.broadcastChanges();
                });
                phase++;
            }
            case 1 -> {
                if (!helmet.is(ModItems.MASK_OF_INFAMY.get()) || client.player.distanceToSqr(Vec3.atBottomCenterOf(feet)) > 1) return false;
                client.setScreen(new InventoryScreen(client.player));
                capture = "hbm-mask-of-infamy.png";
                phase++;
            }
            case 2 -> {
                if (IMAGES.get() != 1) return false;
                client.setScreen(null);
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    player.closeContainer();
                    player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.NO9.get()));
                    player.inventoryMenu.broadcastChanges();
                });
                phase++;
            }
            case 3 -> {
                if (!helmet.is(ModItems.NO9.get()) || light(client, southLight) != 0 || light(client, eastLight) != 0
                        || !client.level.getBlockState(southLight.south()).is(Blocks.STONE)) return false;
                client.player.setYRot(0);
                client.player.setXRot(0);
                toggle();
                waitUntil = ticks + 8;
                phase++;
            }
            case 4 -> {
                if (!MiningHelmetItem.isLampOn(helmet) || light(client, southLight) < 14 || ticks < waitUntil) return false;
                if (!client.level.getBlockState(southLight).isAir()) throw new AssertionError("Lamp placed a client block");
                server.execute(() -> {
                    var level = server.getPlayerList().getPlayer(uuid).serverLevel();
                    ISOLATED.set(level.getBlockState(southLight).isAir() && level.getBrightness(LightLayer.BLOCK, southLight) == 0);
                    ISOLATION_CHECKED.set(true);
                });
                client.setScreen(new InventoryScreen(client.player));
                capture = "hbm-no9-lamp.png";
                phase++;
            }
            case 5 -> {
                if (IMAGES.get() != 2 || !ISOLATION_CHECKED.get()) return false;
                if (!ISOLATED.get() || !AbstractObjArmorLayer.smokeRenderedItems.contains(ModItems.NO9.getId()))
                    throw new AssertionError("Lamp escaped to the server or its worn OBJ was not rendered");
                client.setScreen(null);
                client.player.setYRot(-90);
                phase++;
            }
            case 6 -> {
                if (light(client, eastLight) < 14 || light(client, southLight) != 0) return false;
                toggle();
                waitUntil = ticks + 8;
                phase++;
            }
            case 7 -> {
                if (MiningHelmetItem.isLampOn(helmet) || light(client, eastLight) != 0 || ticks < waitUntil) return false;
                toggle();
                phase++;
            }
            case 8 -> {
                if (!MiningHelmetItem.isLampOn(helmet) || light(client, eastLight) < 14) return false;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                    player.inventoryMenu.broadcastChanges();
                });
                phase++;
            }
            case 9 -> {
                if (!helmet.isEmpty() || light(client, eastLight) != 0) return false;
                MainRegistry.LOGGER.info("HBM_STANDALONE_HEADGEAR_CLIENT_PASS realKey=true wornObj=true movesLight=true cleansLight=true clientOnly=true maskJei={}", jei);
                phase++;
                return true;
            }
            default -> throw new AssertionError("Invalid standalone headgear test phase " + phase);
        }
        return false;
    }

    private static int light(Minecraft client, BlockPos pos) {
        return pos == null ? -1 : client.level.getBrightness(LightLayer.BLOCK, pos);
    }

    private static void toggle() {
        KeyMapping.click(ModConfigKeybindHandler.TOGGLE_MINING_LAMP.getKey());
    }
}
