package com.hbm_m.gametest;

import com.hbm_m.armormod.item.LifeExtenderItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.overlay.LifeExtenderOverlay;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class LifeExtenderClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -22);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static int stage, ticks;
    private static boolean capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null || LifeExtenderOverlay.tenths() != 170) return;
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-life-extender.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 10) return true;
        if (++ticks > 560) throw new AssertionError("Life Extender client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var item = ModItems.AUSTRALIUM_III.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyLifeExtenderJei()) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                level.setBlockAndUpdate(BENCH.south(3), ModBlocks.ORE_AUSTRALIUM.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 11);
                p.removeAllEffects();
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                p.getInventory().setItem(1, new ItemStack(item));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (!player.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)
                    || player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (stage >= 2 && stage <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.LEATHER_CHESTPLATE)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.LEATHER_CHESTPLATE)) return false;
                var upgrade = menu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem().is(item)).findFirst();
                if (upgrade.isEmpty()) return false;
                quick(mc, menu, upgrade.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.kevlar).getItem().is(item)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (!LifeExtenderItem.isFitted(player)) return false;
            player.closeContainer();
            mc.setScreen(null);
        } else if (stage == 6) {
            if (LifeExtenderOverlay.tenths() != 250) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.invulnerableTime = 0;
                float before = p.getHealth();
                p.hurt(p.damageSources().magic(), 8);
                if (p.getHealth() != before || LifeExtenderItem.charge(p) != 17) throw new AssertionError("Live shield failed before limb damage");
            });
        } else if (stage == 7) {
            if (LifeExtenderOverlay.tenths() != 170) return false;
            capture = true;
        } else if (stage == 8) {
            if (!IMAGE.get()) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 9) {
            if (LifeExtenderItem.isFitted(player) || LifeExtenderOverlay.tenths() != -1) return false;
            MainRegistry.LOGGER.info("HBM_LIFE_EXTENDER_CLIENT_PASS realTable=true hud25=true liveHit17=true hudRemoved=true jei={}", jei);
        }
        return ++stage == 10;
    }

    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
