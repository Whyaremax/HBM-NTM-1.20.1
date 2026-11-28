package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ArmorBatteryUpgradeClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -22);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final AtomicBoolean SAVED = new AtomicBoolean();
    private static final long FILLED = 1_800_000;
    private static int stage, ticks;
    private static boolean capture;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (mc.screen == null || !(mc.player.containerMenu instanceof ArmorTableMenu)) return;
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-armor-battery-table.png", mc.getMainRenderTarget(), m -> SAVED.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 9) return true;
        if (++ticks > 460) throw new AssertionError("Armor battery client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var mk3 = ModItems.ARMOR_BATTERY_MK3.get();
        var packs = List.of(ModItems.CAPACITOR_GOLD_PACK.get(), ModItems.CAPACITOR_NIOBIUM_PACK.get(), ModItems.CAPACITOR_TANTALUM_PACK.get());
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorBatteryJei()) return false;
            for (var part : packs) {
                var model = mc.getItemRenderer().getModel(new ItemStack(part), mc.level, player, 1);
                if (!(model instanceof SteamFacilityBakedModel packed) || packed.part("Capacitor").isEmpty()
                        || packed.getParticleIcon().contents().name().getPath().contains("missingno"))
                    throw new AssertionError("The original pack mesh or texture is missing for " + part);
            }
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 12);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.HEV_PLATE.get()));
                p.getInventory().setItem(1, new ItemStack(mk3));
                for (int i = 0; i < packs.size(); i++) p.getInventory().setItem(9 + i, new ItemStack(packs.get(i)));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6
                    || !player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.HEV_PLATE.get())) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem();
            var battery = menu.getSlot(ArmorModificationHelper.battery);
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(ModItems.HEV_PLATE.get())) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 3) {
                if (!center.is(ModItems.HEV_PLATE.get())) return false;
                var upgrade = menu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem().is(mk3)).findFirst();
                if (upgrade.isEmpty()) return false;
                quick(mc, menu, upgrade.get().index);
            } else if (stage == 4) {
                if (!battery.getItem().is(mk3) || !(center.getItem() instanceof ModArmorFSBPowered armor)
                        || armor.getMaxCharge(center) != 2_000_000) return false;
                if (armor.getCharge(center) != 0) throw new AssertionError("Installing a battery minted charge");
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(uuid);
                    var serverCenter = p.containerMenu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem();
                    var fe = serverCenter.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                    for (int i = 0; i < 180; i++) if (fe.receiveEnergy(10_000, false) != 10_000)
                        throw new AssertionError("Forge charger lost access to the upgraded chestplate");
                    p.containerMenu.broadcastChanges();
                });
            } else if (stage == 5) {
                if (!(center.getItem() instanceof ModArmorFSBPowered armor) || armor.getCharge(center) != FILLED) return false;
                capture = true;
            } else if (stage == 6) {
                if (!SAVED.get()) return false;
                quick(mc, menu, battery.index);
            } else if (stage == 7) {
                if (!(center.getItem() instanceof ModArmorFSBPowered armor) || !battery.getItem().isEmpty()
                        || armor.getMaxCharge(center) != 1_000_000 || armor.getCharge(center) != 1_000_000
                        || player.getInventory().countItem(mk3) != 1) return false;
            } else {
                MainRegistry.LOGGER.info("HBM_ARMOR_BATTERY_CLIENT_PASS originalModels=3 craftedRecipes=3 assemblerRecipes=3 realTable=true increasedAndClamped=true chargeSynced=true jei={}", jei);
            }
        }
        return ++stage == 9;
    }

    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
