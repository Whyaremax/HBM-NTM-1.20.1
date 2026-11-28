package com.hbm_m.gametest;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ArmorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

final class CombineAndRobesClientSmoke {
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static String capture;
    private static int phase, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(), result -> IMAGES.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 7) return true;
        if (++ticks > 900) throw new AssertionError("Combine/robes client timed out: phase=" + phase
                + " maxHealth=" + client.player.getMaxHealth() + " using=" + client.player.isUsingItem()
                + " held=" + client.player.getMainHandItem() + " stable=" + client.player.hasEffect(ModEffects.STABILITY.get())
                + " gear=" + client.player.getInventory().armor + " effects=" + client.player.getActiveEffects());
        if (phase >= 3 && !client.player.isAlive()) throw new AssertionError("The robe smoke player died before finishing the health-cap check");
        var server = client.getSingleplayerServer();
        var uuid = client.player.getUUID();
        var slots = LegacyMetalPpeGameTests.SLOTS;
        var combine = CombineAndRobesGameTests.combine();
        var robes = CombineAndRobesGameTests.robes();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            var pieces = new ArrayList<>(combine);
            pieces.addAll(robes);
            if (jei && !HbmJeiPlugin.verifyCombineAndRobesRecipes(pieces)) return false;
            for (String layer : new String[]{"cmb_layer_1", "cmb_layer_2", "robes_layer_1", "robes_layer_2"}) {
                if (client.getResourceManager().getResource(RefStrings.resourceLocation("textures/models/armor/" + layer + ".png")).isEmpty())
                    throw new AssertionError("Missing worn armor asset: " + layer);
            }
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.closeContainer();
                player.getInventory().clearContent();
                player.removeAllEffects();
                // Enter survival before opening the portrait inventory. A creative
                // inventory can ignore server changes to the backing armor grid.
                var level = player.serverLevel();
                var stage = new BlockPos(8, 240, -136);
                level.setBlockAndUpdate(stage.below(), Blocks.STONE.defaultBlockState());
                player.teleportTo(level, stage.getX() + .5, stage.getY(), stage.getZ() + .5, 0, 0);
                HbmLivingProps.setRadiation(player, 0);
                HbmLivingProps.setDigamma(player, 0);
                player.setGameMode(GameType.SURVIVAL);
                for (int i = 0; i < 4; i++) player.setItemSlot(slots[i], new ItemStack(combine.get(i)));
                player.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1) {
            if (client.gameMode.getPlayerMode() != GameType.SURVIVAL) return false;
            for (int i = 0; i < 4; i++) if (!client.player.getItemBySlot(slots[i]).is(combine.get(i))) return false;
            var speed = client.player.getEffect(MobEffects.MOVEMENT_SPEED);
            var haste = client.player.getEffect(MobEffects.DIG_SPEED);
            var strength = client.player.getEffect(MobEffects.DAMAGE_BOOST);
            if (speed == null || speed.getAmplifier() != 2 || haste == null || haste.getAmplifier() != 2
                    || strength == null || strength.getAmplifier() != 4) return false;
            client.setScreen(new InventoryScreen(client.player));
            capture = "hbm-combine-armor.png";
            phase++;
        } else if (phase == 2 && IMAGES.get() == 1) {
            client.setScreen(null);
            client.player.getInventory().selected = 0;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.removeAllEffects();
                // Equip the exact kit verified in the server's crafting/table test.
                for (int i = 0; i < 4; i++) {
                    var piece = new ItemStack(robes.get(i));
                    if (i == 1) {
                        ArmorModificationHelper.applyMod(piece, new ItemStack(ModItems.IRON_CLADDING.get()));
                        ArmorModificationHelper.applyMod(piece, new ItemStack(ModItems.INJECTOR_KNIFE.get()));
                    }
                    player.setItemSlot(slots[i], piece);
                }
                player.getInventory().selected = 0;
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FIVE_HTP.get()));
                player.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 3 && client.player.getMainHandItem().is(ModItems.FIVE_HTP.get())) {
            for (int i = 0; i < 4; i++) if (!client.player.getItemBySlot(slots[i]).is(robes.get(i))) return false;
            client.options.keyUse.setDown(true);
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            phase++;
        } else if (phase == 4 && client.player.getMainHandItem().isEmpty() && client.player.hasEffect(ModEffects.STABILITY.get())) {
            client.options.keyUse.setDown(false);
            for (int i = 0; i < 4; i++) if (!client.player.getItemBySlot(slots[i]).is(robes.get(i))) return false;
            if (client.player.hasEffect(MobEffects.DIG_SPEED) || client.player.hasEffect(MobEffects.DAMAGE_BOOST)
                    || client.player.getMaxHealth() >= 3) return false;
            // Shield eligibility is authoritative on the server and exercised
            // in its contamination test; the client proves the visible cap.
            client.setScreen(new InventoryScreen(client.player));
            capture = "hbm-digamma-robes.png";
            phase++;
        } else if (phase == 5 && IMAGES.get() == 2) {
            client.setScreen(null);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                player.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 6 && client.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)
                && client.player.getMaxHealth() >= 19.99F && !ArmorUtil.checkForDigamma2(client.player)) {
            MainRegistry.LOGGER.info("HBM_COMBINE_ROBES_CLIENT_PASS wornSets=2 buffsSynced=true realPillUse=true oneHeartSynced=true restored=true jei={}", jei);
            phase++;
        }
        return phase == 7;
    }
}
