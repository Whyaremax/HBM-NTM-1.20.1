package com.hbm_m.gametest;

import com.hbm_m.armormod.item.WeatherCharmItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.PedestalBlockEntity;
import com.hbm_m.client.render.implementations.PedestalRenderer;
import com.hbm_m.client.render.projectile.NaturalMeteorRenderer;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.NaturalMeteorEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

/** Actual player installs a chest charm, observes the live hazard, and sees a tracked natural meteor. */
final class WeatherCharmClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -22);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final BlockPos BROADCASTER = BENCH.north(4);
    private static final BlockPos PEDESTAL = BENCH.south(2);
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static final AtomicBoolean PEDESTAL_IMAGE = new AtomicBoolean();
    private static volatile int meteorId;
    private static int stage, ticks;
    private static boolean capture;
    private static boolean capturePedestal;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture && !capturePedestal) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null || mc.level == null) return;
            if (capture && mc.level.getEntity(meteorId) != null) {
                Screenshot.grab(mc.gameDirectory, "hbm-natural-meteor-charm.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
                capture = false;
            }
            if (capturePedestal && mc.level.getBlockEntity(PEDESTAL) instanceof PedestalBlockEntity pedestal && pedestal.hasItem()) {
                Screenshot.grab(mc.gameDirectory, "hbm-meteor-charm-pedestal.png", mc.getMainRenderTarget(), m -> PEDESTAL_IMAGE.set(true));
                capturePedestal = false;
            }
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 15) return true;
        if (++ticks > 540) throw new AssertionError("Weather charm client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var charm = ModItems.METEOR_CHARM.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyWeatherCharmJei()) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -5; z <= 8; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, -26);
                p.setDeltaMovement(Vec3.ZERO);
                p.removeAllEffects();
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.getInventory().setItem(1, new ItemStack(charm));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (stage >= 2 && stage <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_CHESTPLATE)) return false;
                var slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(charm)).findFirst();
                if (slot.isEmpty()) return false;
                click(mc, menu, slot.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.helmet_only).getItem().is(charm)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (WeatherCharmItem.wornMode(player) != WeatherCharmItem.Mode.PREVENT) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.serverLevel().setBlockAndUpdate(BROADCASTER, ModBlocks.BROADCASTER_PC.get().defaultBlockState());
            });
        } else if (stage == 6) {
            if (!player.hasEffect(MobEffects.CONFUSION)) return false;
            if (!player.isAlive()) throw new AssertionError("Meteor Charm wearer died to the broadcaster");
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.setBlockAndUpdate(BROADCASTER, Blocks.AIR.defaultBlockState());
                p.removeEffect(MobEffects.CONFUSION);
                var meteor = ModEntities.NATURAL_METEOR.get().create(level);
                meteor.setSafeImpact(true);
                meteor.setPos(p.getX(), p.getY() + 5.0, p.getZ() + 12);
                meteor.setDeltaMovement(.02, -.045, .02);
                if (!level.addFreshEntity(meteor)) throw new AssertionError("Cannot spawn natural meteor client fixture");
                meteorId = meteor.getId();
            });
        } else if (stage == 7) {
            if (player.hasEffect(MobEffects.CONFUSION) || !(mc.level.getEntity(meteorId) instanceof NaturalMeteorEntity meteor)
                    || !meteor.safeImpact()) return false;
            if (!(mc.getEntityRenderDispatcher().getRenderer(meteor) instanceof NaturalMeteorRenderer))
                throw new AssertionError("Natural meteor did not resolve to the legacy cube renderer");
            capture = true;
        } else if (stage == 8) {
            if (!IMAGE.get()) return false;
        } else if (stage == 9) {
            MainRegistry.LOGGER.info("HBM_WEATHER_CLIENT_PASS chestTable=true liveBroadcaster=true meteorTracked=true safeSynced=true originalRenderer=true jei={}", jei);
            mc.gui.setOverlayMessage(Component.empty(), false);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                if (level.getEntity(meteorId) != null) level.getEntity(meteorId).discard();
                level.setBlockAndUpdate(PEDESTAL, ModBlocks.PEDESTAL.get().defaultBlockState());
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(charm));
                p.inventoryMenu.broadcastFullState();
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 14);
            });
        } else if (stage == 10) {
            if (!player.getMainHandItem().is(charm) || !(mc.level.getBlockEntity(PEDESTAL) instanceof PedestalBlockEntity)) return false;
            usePedestal(mc);
        } else if (stage == 11) {
            if (!player.getMainHandItem().isEmpty()
                    || !(mc.level.getBlockEntity(PEDESTAL) instanceof PedestalBlockEntity pedestal)
                    || !pedestal.displayedItem().is(charm)) return false;
            if (!(mc.getBlockEntityRenderDispatcher().getRenderer(pedestal) instanceof PedestalRenderer))
                throw new AssertionError("Pedestal's visible item renderer was not registered");
            capturePedestal = true;
        } else if (stage == 12) {
            if (!PEDESTAL_IMAGE.get()) return false;
            usePedestal(mc);
        } else if (stage == 13) {
            if (!player.getMainHandItem().is(charm)
                    || !(mc.level.getBlockEntity(PEDESTAL) instanceof PedestalBlockEntity pedestal)
                    || pedestal.hasItem()) return false;
        } else if (stage == 14) {
            MainRegistry.LOGGER.info("HBM_WEATHER_PEDESTAL_CLIENT_PASS realUse=true syncedItem=true renderer=true emptyHandReturn=true jei={}", jei);
        }
        return ++stage == 15;
    }

    private static void usePedestal(Minecraft mc) {
        if (!mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(PEDESTAL).add(0, .5, 0), Direction.UP, PEDESTAL, false)).consumesAction())
            throw new AssertionError("Live pedestal click did not consume the action");
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
