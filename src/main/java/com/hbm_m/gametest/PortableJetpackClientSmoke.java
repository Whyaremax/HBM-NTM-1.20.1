package com.hbm_m.gametest;

import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.model.PortableJetpackLayer;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

final class PortableJetpackClientSmoke {
    private static final AtomicBoolean IMAGE = new AtomicBoolean(), THRUST_SOUND = new AtomicBoolean(), REFILL_SOUND = new AtomicBoolean();
    private static boolean capture;
    private static int phase, ticks, start;
    private static BlockPos pad, table;
    private static double hover;
    private static CompletableFuture<Double> serverHeight;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
            if (phase < 6 || event.getSound() == null) return;
            var sound = event.getSound().getLocation();
            if (sound.equals(ModSounds.JETPACK_THRUST.get().getLocation())) THRUST_SOUND.set(true);
            if (sound.equals(ModSounds.JETPACK_TANK.get().getLocation())) REFILL_SOUND.set(true);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-portable-jetpack.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 11) return true;
        if (++ticks > 420) {
            mc.options.keyJump.setDown(false);
            throw new AssertionError("Portable pack stalled at phase " + phase + " y=" + mc.player.getY() + " thrust=" + THRUST_SOUND.get()
                    + " refill=" + REFILL_SOUND.get() + " render=" + PortableJetpackLayer.lastRendered);
        }
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var pack = ModItems.JETPACK_BREAK.get();
        if (phase == 0) {
            if (!HbmJeiPlugin.verifyPortableJetpackJei()) return false;
            mc.setScreen(null);
            pad = player.blockPosition().offset(8, 0, 6).atY(248);
            table = pad.north(2).above();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
                    level.setBlockAndUpdate(pad.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(table, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, pad.getX() + .5, pad.getY() + 1, pad.getZ() + .5, 0F, 0F);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.getInventory().setItem(0, new ItemStack(ModItems.JETPACK_TANK.get()));
                p.getInventory().setItem(1, new ItemStack(pack));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (!player.onGround() || player.distanceToSqr(Vec3.atCenterOf(pad.above())) > 1
                    || !mc.level.getBlockState(table).is(ModBlocks.ARMOR_TABLE.get())) return false;
            player.getInventory().selected = 0;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(table).add(0, 0, .5), Direction.SOUTH, table, false));
        } else if (phase >= 2 && phase <= 5) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (phase == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (phase == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_CHESTPLATE)) return false;
                var source = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(pack)).findFirst();
                if (source.isEmpty()) return false;
                quick(mc, menu, source.get().index);
            } else if (phase == 4) {
                if (!menu.getSlot(ArmorModificationHelper.plate_only).getItem().is(pack)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            } else {
                var worn = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
                if (worn == null || !worn.installed()) return false;
                player.closeContainer();
                mc.setScreen(null);
            }
        } else if (phase == 6) {
            if (!player.getMainHandItem().is(ModItems.JETPACK_TANK.get())) return false;
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        } else if (phase == 7) {
            var worn = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
            if (worn == null || worn.item().fuel(worn.pack()) != 1_000 || !REFILL_SOUND.get() || !player.getMainHandItem().isEmpty()) return false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            start = ticks;
            mc.options.keyJump.setDown(true);
        } else if (phase == 8) {
            mc.options.keyJump.setDown(true);
            if (ticks - start < 15 || player.getY() < pad.getY() + 4 || !THRUST_SOUND.get()
                    || PortableJetpackLayer.lastRendered != PortableJetpackItem.Profile.BUILDER) return false;
            var worn = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
            if (worn == null || worn.item().fuel(worn.pack()) >= 1_000) return false;
            serverHeight = CompletableFuture.supplyAsync(() -> server.getPlayerList().getPlayer(uuid).getY(), server);
            capture = true;
            mc.options.keyJump.setDown(false);
            hover = player.getY();
            start = ticks;
        } else if (phase == 9) {
            if (!IMAGE.get() || !serverHeight.isDone() || ticks - start < 20) return false;
            if (serverHeight.join() < pad.getY() + 3 || player.getY() < hover - 1)
                throw new AssertionError("No server ascent/Builder braking after release: " + serverHeight.join() + " / " + player.getY());
            hover = player.getY();
            KeyMapping.click(ModConfigKeybindHandler.TOGGLE_LUNAR_JETPACK.getKey());
        } else if (phase == 10) {
            if (player.getY() > hover - 1.5) return false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            MainRegistry.LOGGER.info("HBM_PORTABLE_JETPACK_CLIENT_PASS realTable=true realRefill=true realKeys=true serverAscent=true paid=true hover=true toggle=true originalRenderer=true jei=true");
        }
        return ++phase == 11;
    }

    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
