package com.hbm_m.gametest;

import com.hbm_m.armormod.item.BackTeslaItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.model.BackTeslaLayer;
import com.hbm_m.client.render.TeslaArcRenderer;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSBPowered;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class TeslaEquipmentClientSmoke {
    private static final BlockPos BENCH = new BlockPos(42, 249, -24);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final BlockPos STATUE = BENCH.offset(-2, 0, 5);
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static int stage, ticks, initialFrames, initialArcs;
    private static boolean capture;
    private static volatile int witness = -1;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null || BackTeslaLayer.renderedFrames <= initialFrames || TeslaArcRenderer.renderedFrames <= initialArcs) return;
            try (var frame = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                if (!arcPixels(frame)) return;
            }
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-back-tesla.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 11) return true;
        if (++ticks > 600) throw new AssertionError("Back Tesla smoke stalled at stage " + stage
                + " worn=" + BackTeslaLayer.renderedFrames + " arcs=" + TeslaArcRenderer.renderedFrames);
        var local = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = local.getUUID();
        var item = ModItems.BACK_TESLA.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && (!HbmJeiPlugin.verifyArmorRecipes(List.of(item), "armor")
                    || !HbmJeiPlugin.verifyArmorRecipes(List.of(ModBlocks.TESLA.get().asItem(), ModBlocks.METEOR_BATTERY.get().asItem(),
                    ModBlocks.MACHINE_TRANSFORMER.get().asItem()), "crafting"))) return false;
            local.closeContainer();
            mc.setScreen(null);
            initialFrames = BackTeslaLayer.renderedFrames;
            initialArcs = TeslaArcRenderer.renderedFrames;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -5; x <= 5; x++) for (int z = -6; z <= 7; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                level.setBlockAndUpdate(STATUE, ModBlocks.TESLA.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 9);
                p.removeAllEffects();
                p.getInventory().clearContent();
                TeslaEquipmentGameTests.installSuit(p);
                p.getInventory().setItem(1, new ItemStack(item));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (!local.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.HEV_PLATE.get())
                    || local.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6) return false;
            mc.gameMode.useItemOn(local, InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (stage >= 2 && stage <= 4) {
            if (!(local.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(ModItems.HEV_PLATE.get())) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(ModItems.HEV_PLATE.get())) return false;
                var pack = menu.slots.stream().filter(slot -> slot.container == local.getInventory() && slot.getItem().is(item)).findFirst();
                if (pack.isEmpty()) return false;
                quick(mc, menu, pack.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.plate_only).getItem().is(item)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (!BackTeslaItem.isFitted(local.getItemBySlot(EquipmentSlot.CHEST))) return false;
            local.closeContainer();
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.showSubtitles().set(true);
        } else if (stage == 6) {
            if (BackTeslaLayer.renderedFrames <= initialFrames) return false;
            var model = mc.getBlockRenderer().getBlockModel(mc.level.getBlockState(STATUE));
            if (model == mc.getModelManager().getMissingModel()) throw new AssertionError("Placed coil has no original baked model");
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                var mob = EntityType.HUSK.create(level);
                mob.setPos(p.getX() + 2.6, p.getY(), p.getZ() + 3.1);
                mob.setNoAi(true);
                mob.setNoGravity(true);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400);
                mob.setHealth(400);
                if (!level.addFreshEntity(mob)) throw new AssertionError("Husk fixture failed to spawn");
                witness = mob.getId();
            });
        } else if (stage == 7) {
            var chest = local.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof ModArmorFSBPowered powered) || powered.getCharge(chest) >= 30_000L
                    || TeslaArcRenderer.renderedFrames <= initialArcs) return false;
            capture = true;
        } else if (stage == 8) {
            if (!IMAGE.get()) return false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var mob = p.serverLevel().getEntity(witness);
                if (mob != null) mob.discard();
                p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 9) {
            if (!local.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return false;
            initialFrames = BackTeslaLayer.renderedFrames;
        } else if (stage == 10) {
            if (BackTeslaLayer.renderedFrames != initialFrames) throw new AssertionError("Removed backpack still draws on the player");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            MainRegistry.LOGGER.info("HBM_TESLA_CLIENT_PASS realTable=true model=true worldCoil=true paidChargeSynced=true arcPixels=true removed=true jei={}", jei);
        }
        return ++stage == 11;
    }

    private static boolean arcPixels(com.mojang.blaze3d.platform.NativeImage frame) {
        int count = 0;
        for (int y = frame.getHeight() / 4; y < 3 * frame.getHeight() / 4; y++) {
            for (int x = frame.getWidth() / 4; x < 3 * frame.getWidth() / 4; x++) {
                int color = frame.getPixelRGBA(x, y);
                if ((color & 255) == 135 && (color >> 8 & 255) == 204 && (color >> 16 & 255) == 255 && ++count >= 4) return true;
            }
        }
        return false;
    }

    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
