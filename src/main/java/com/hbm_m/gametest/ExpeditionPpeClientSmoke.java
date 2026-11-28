package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.hbm_m.worldgen.ExpeditionSiteStructure;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

import java.util.concurrent.atomic.AtomicInteger;

final class ExpeditionPpeClientSmoke {
    private static final AtomicInteger SAVED = new AtomicInteger();
    private static final BlockPos ANCHOR = new BlockPos(24, 250, -145);
    private static final BlockPos LOCK = ANCHOR.offset(0, -8, -4);
    private static String image;
    private static int phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || image == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, image, client.getMainRenderTarget(), result -> SAVED.incrementAndGet());
            image = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 9) return true;
        if (++ticks > 600) throw new AssertionError("Expedition armor client timed out at phase=" + phase);
        var p = client.player;
        var server = client.getSingleplayerServer();
        var uuid = p.getUUID();
        if (phase == 0) {
            PowerArmorClientState.deactivateVATS();
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.removeAllEffects();
                LegacyMetalPpeGameTests.wear(sp, ExpeditionPpeGameTests.taurun());
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 1 && hasStrength(p, 0) && p.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.TAURUN_PLATE.get())) {
            if (PowerArmorClientState.canUseVats(p)) throw new AssertionError("Taurun gained the Trenchmaster HUD");
            client.setScreen(new InventoryScreen(p));
            image = "hbm-taurun-armor.png";
            phase++;
        } else if (phase == 2 && SAVED.get() == 1) {
            requireRendered(ExpeditionPpeGameTests.taurun());
            client.setScreen(null);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                LegacyMetalPpeGameTests.wear(sp, ExpeditionPpeGameTests.trench());
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 3 && hasStrength(p, 2) && p.hasEffect(MobEffects.DIG_SPEED) && PowerArmorClientState.canUseVats(p)) {
            KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_VATS.getKey());
            phase++;
        } else if (phase == 4 && PowerArmorClientState.isVATSActive()) {
            client.setScreen(new InventoryScreen(p));
            image = "hbm-trenchmaster-armor.png";
            phase++;
        } else if (phase == 5 && SAVED.get() == 2) {
            requireRendered(ExpeditionPpeGameTests.trench());
            client.setScreen(null);
            p.getInventory().selected = 0;
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                var room = new ExpeditionSiteStructure.SitePiece(ANCHOR, true, 711);
                room.placeSite(sp.serverLevel(), room.getBoundingBox());
                var at = LOCK.south(2).below();
                sp.teleportTo(sp.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
                sp.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                sp.getInventory().selected = 0;
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEY_RED_CRACKED.get()));
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 6 && client.level.getBlockState(LOCK).is(ModBlocks.STONE_KEYHOLE.get())
                && p.getMainHandItem().is(ModItems.KEY_RED_CRACKED.get()) && p.distanceToSqr(Vec3.atCenterOf(LOCK)) < 10) {
            client.gameMode.useItemOn(p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(LOCK).add(0, 0, .5), Direction.SOUTH, LOCK, false));
            phase++;
        } else if (phase == 7 && p.getMainHandItem().isEmpty() && client.level.getBlockState(LOCK).getValue(RedRoomLockBlock.OPENED)
                && client.level.getBlockState(RedRoomLockBlock.rewardPosition(LOCK)).is(Blocks.CHEST)) {
            image = "hbm-unlocked-red-room.png";
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.TAURUN_BOOTS.get()));
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 8 && SAVED.get() == 3 && p.getItemBySlot(EquipmentSlot.FEET).is(ModItems.TAURUN_BOOTS.get())
                && !PowerArmorClientState.canUseVats(p) && !PowerArmorClientState.isVATSActive() && !p.hasEffect(MobEffects.DIG_SPEED)) {
            MainRegistry.LOGGER.info("HBM_EXPEDITION_CLIENT_PASS originalWorn=8 liveHud=true mixedRevoked=true realKey=true lootChestSynced=true");
            phase++;
        }
        return phase == 9;
    }

    private static boolean hasStrength(net.minecraft.world.entity.player.Player player, int level) {
        var effect = player.getEffect(MobEffects.DAMAGE_BOOST);
        return effect != null && effect.getAmplifier() == level;
    }

    private static void requireRendered(java.util.List<net.minecraft.world.item.Item> items) {
        for (var piece : items) {
            if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(piece)))
                throw new AssertionError("Original armor OBJ did not render: " + piece);
        }
    }
}
