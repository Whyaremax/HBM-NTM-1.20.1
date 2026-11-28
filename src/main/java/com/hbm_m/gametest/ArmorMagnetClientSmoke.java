package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ArmorMagnetItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

/** Exercise the live armor table, registered key mapping and server entity tracking. */
final class ArmorMagnetClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -90);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static final double DROP_Z = BENCH.getZ() + 8.5;
    private static volatile int enabledDrop, disabledDrop;
    private static int phase, ticks;
    private static long observeUntil;
    private static boolean capture, trackedPull;
    private static volatile boolean probingOff;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private ArmorMagnetClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            var client = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.END || !capture
                    || !(client.screen instanceof AbstractContainerScreen<?> screen)
                    || !(screen.getMenu() instanceof ArmorTableMenu)) return;
            Screenshot.grab(client.gameDirectory, "hbm-armor-magnet-table.png", client.getMainRenderTarget(),
                    message -> CAPTURED.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 11) return true;
        if (++ticks > 440) throw new AssertionError("Armor magnet client stalled at phase " + phase);
        var player = client.player;
        var uuid = player.getUUID();
        var server = client.getSingleplayerServer();
        var magnet = ModItems.INDUSTRIAL_MAGNET.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorMagnetJei()) return false;
            var tiers = ArmorMagnetGameTests.tiers();
            var ranges = new int[] {5, 8, 12};
            for (int i = 0; i < ranges.length; i++) {
                String range = ranges[i] + " blocks";
                if (new ItemStack(tiers.get(i)).getTooltipLines(player, TooltipFlag.NORMAL).stream()
                        .noneMatch(line -> line.getString().contains(range))) throw new AssertionError("Missing magnet range " + range);
            }
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            client.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 10; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, -90, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.getPersistentData().remove(Player.PERSISTED_NBT_TAG); // Fresh preference in the disposable scene.
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                p.getInventory().setItem(1, new ItemStack(magnet));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6
                    || !client.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (phase >= 2 && phase <= 5) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (phase == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET).getItem().is(Items.IRON_HELMET)) return false;
                click(client, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_HELMET);
            } else if (phase == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_HELMET)) return false;
                int slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(magnet))
                        .mapToInt(s -> s.index).findFirst().orElse(-1);
                if (slot < 0) return false;
                click(client, menu, slot);
            } else if (phase == 4) {
                if (!menu.getSlot(ArmorModificationHelper.extra).getItem().is(magnet)) return false;
                capture = true;
            } else {
                if (!CAPTURED.get()) return false;
                click(client, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (phase == 6) {
            if (!ArmorMagnetItem.wearsMagnet(player)) return false;
            player.closeContainer();
            client.setScreen(null);
            server.execute(() -> enabledDrop = spawn(server.getPlayerList().getPlayer(uuid), Items.COPPER_INGOT));
        } else if (phase == 7) {
            if (enabledDrop > 0 && client.level.getEntity(enabledDrop) instanceof ItemEntity drop && drop.getZ() < DROP_Z - 1)
                trackedPull = true;
            if (!trackedPull || player.getInventory().countItem(Items.COPPER_INGOT) != 1) return false;
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_ARMOR_MAGNET.getKey());
        } else if (phase == 8) {
            if (disabledDrop == 0) {
                if (!probingOff) {
                    probingOff = true;
                    server.execute(() -> {
                        var p = server.getPlayerList().getPlayer(uuid);
                        if (!ArmorMagnetItem.isEnabled(p)) disabledDrop = spawn(p, Items.STRING);
                        probingOff = false;
                    });
                }
                return false;
            }
            if (!(client.level.getEntity(disabledDrop) instanceof ItemEntity)) return false;
            observeUntil = client.level.getGameTime() + 16;
        } else if (phase == 9) {
            if (!(client.level.getEntity(disabledDrop) instanceof ItemEntity drop) || Math.abs(drop.getZ() - DROP_Z) > .1)
                throw new AssertionError("Disabled armor magnet did not leave the drop alone");
            if (client.level.getGameTime() < observeUntil) return false;
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_ARMOR_MAGNET.getKey());
        } else if (phase == 10) {
            if (player.getInventory().countItem(Items.STRING) != 1) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.getInventory().clearContent();
                p.teleportTo(p.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
            });
            MainRegistry.LOGGER.info("HBM_ARMOR_MAGNET_CLIENT_PASS tableClicks=true realToggleKey=true trackedPull=true disabledStable=true normalPickup=true jei={}", jei);
        }
        return ++phase == 11;
    }

    private static int spawn(ServerPlayer player, Item item) {
        var drop = new ItemEntity(player.serverLevel(), BENCH.getX() + .5, BENCH.getY() + .16, DROP_Z,
                new ItemStack(item), 0, 0, 0);
        drop.setNoGravity(true);
        drop.setNoPickUpDelay();
        if (!player.serverLevel().addFreshEntity(drop)) throw new AssertionError("Could not spawn a real magnet test drop");
        return drop.getId();
    }

    private static void click(Minecraft client, ArmorTableMenu menu, int slot) {
        client.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }
}
