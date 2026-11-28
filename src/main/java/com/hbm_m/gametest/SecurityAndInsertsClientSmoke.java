package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ArmorTooltipHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

final class SecurityAndInsertsClientSmoke {
    private static final int INSERT = ArmorModificationHelper.kevlar;
    private static final BlockPos TABLE = new BlockPos(8, 240, -134);
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static String image;
    private static int phase, ticks;
    private static double baseSpeed;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || image == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, image, client.getMainRenderTarget(), result -> IMAGES.incrementAndGet());
            image = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 9) return true;
        if (++ticks > 500) throw new AssertionError("Security/insert client timed out at phase=" + phase);
        var player = client.player;
        var server = client.getSingleplayerServer();
        var uuid = player.getUUID();
        var pieces = SecurityAndInsertsGameTests.suit();
        var steel = ModItems.INSERT_STEEL.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei) {
                var outputs = new ArrayList<>(pieces);
                outputs.addAll(SecurityAndInsertsGameTests.insertRecipes());
                outputs.add(ModItems.INGOT_GH336.get());
                outputs.add(ModBlocks.POLONIUM210_BLOCK.get().asItem());
                if (!HbmJeiPlugin.verifyArmorRecipes(outputs, "armor")) return false;
            }
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.removeAllEffects();
                sp.getInventory().clearContent();
                LegacyMetalPpeGameTests.wear(sp, pieces);
                var insert = new ItemStack(steel);
                insert.setDamageValue(insert.getMaxDamage() - 1);
                sp.getInventory().setItem(1, insert);
                sp.serverLevel().setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                sp.inventoryMenu.broadcastChanges();
            });
            phase++;
        } else if (phase == 1 && player.getItemBySlot(EquipmentSlot.CHEST).is(pieces.get(1))
                && client.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) {
            baseSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(0, 0, -.5), Direction.NORTH, TABLE, false));
            phase++;
        } else if (phase == 2 && player.containerMenu instanceof ArmorTableMenu menu
                && menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(pieces.get(1))) {
            click(client, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            phase++;
        } else if (phase == 3 && player.containerMenu instanceof ArmorTableMenu menu
                && menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(pieces.get(1))) {
            int slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(steel))
                    .mapToInt(s -> s.index).findFirst().orElse(-1);
            if (slot < 0) return false;
            click(client, menu, slot);
            phase++;
        } else if (phase == 4 && player.containerMenu instanceof ArmorTableMenu menu && client.screen != null
                && menu.getSlot(INSERT).getItem().is(steel) && menu.getSlot(INSERT).getItem().getDamageValue() == 999) {
            var mounted = menu.getSlot(INSERT).getItem();
            if (mounted.getTooltipLines(player, TooltipFlag.NORMAL).stream().noneMatch(line -> line.getString().contains("1/1000")))
                throw new AssertionError("Insert tooltip did not show the one remaining hit");
            image = "hbm-security-insert-table.png";
            phase++;
        } else if (phase == 5 && IMAGES.get() == 1 && player.containerMenu instanceof ArmorTableMenu menu) {
            click(client, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            phase++;
        } else if (phase == 6 && ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.CHEST), INSERT).is(steel)
                && Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseSpeed * .95) < .0001) {
            var tooltip = ArmorTooltipHandler.getModificationsTooltip(player.getItemBySlot(EquipmentSlot.CHEST), true);
            if (tooltip.isEmpty() || tooltip.get().stream().noneMatch(line -> line.getString().contains("1/1000")))
                throw new AssertionError("Worn armor tooltip lost the insert's hit count");
            player.closeContainer();
            client.setScreen(new InventoryScreen(player));
            image = "hbm-security-armor.png";
            phase++;
        } else if (phase == 7 && IMAGES.get() == 2) {
            client.setScreen(null);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.invulnerableTime = 0;
                sp.hurt(sp.damageSources().cactus(), 4F);
            });
            phase++;
        } else if (phase == 8 && player.getItemBySlot(EquipmentSlot.CHEST).is(pieces.get(1))
                && ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.CHEST), INSERT).isEmpty()
                && Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - baseSpeed) < .0001) {
            MainRegistry.LOGGER.info("HBM_SECURITY_INSERT_CLIENT_PASS realTableClicks=true wornSet=true remainingWearSynced=true speedRestored=true jei={}", jei);
            phase++;
        }
        return phase == 9;
    }

    private static void click(Minecraft client, ArmorTableMenu menu, int slot) {
        client.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }
}
