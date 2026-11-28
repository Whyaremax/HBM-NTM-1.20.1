package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class WireCutterClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -22);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final AtomicBoolean SAVED = new AtomicBoolean();
    private static volatile int witness;
    private static boolean capture;
    private static int stage, wait;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (mc.screen != null || mc.level == null || !(mc.level.getEntity(witness) instanceof Creeper)) return;
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-golden-wire-cutter.png", mc.getMainRenderTarget(), m -> SAVED.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 9) return true;
        if (++wait > 460) throw new AssertionError("Golden Wire Cutter client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var cutter = ModItems.DEFUSER_GOLD.get();
        var uuid = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(List.of(cutter), "armor")) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                level.removeBlock(BENCH.south(2), false);
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, 0, 9);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                p.getInventory().setItem(1, new ItemStack(cutter));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !player.getItemBySlot(EquipmentSlot.FEET).is(Items.IRON_BOOTS)) return false;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(
                    Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
        } else if (stage >= 2 && stage <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_BOOTS).getItem().is(Items.IRON_BOOTS)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_BOOTS);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_BOOTS)) return false;
                var upgrade = menu.slots.stream().filter(slot -> slot.container == player.getInventory() && slot.getItem().is(cutter)).findFirst();
                if (upgrade.isEmpty()) return false;
                quick(mc, menu, upgrade.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.extra).getItem().is(cutter)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.FEET), ArmorModificationHelper.extra).is(cutter)) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                var creeper = EntityType.CREEPER.create(level);
                creeper.setPos(p.getX(), p.getY(), p.getZ() + 3.3);
                creeper.setNoAi(true);
                creeper.setNoGravity(true);
                creeper.ignite();
                if (!level.addFreshEntity(creeper)) throw new AssertionError("Unable to add real creeper fixture");
                witness = creeper.getId();
            });
        } else if (stage == 6) {
            if (!(mc.level.getEntity(witness) instanceof Creeper mob) || mob.isIgnited()
                    || mc.level.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(2),
                    e -> e.getItem().is(ModItems.SAFETY_FUSE.get())).isEmpty()) return false;
            capture = true;
        } else if (stage == 7) {
            if (!SAVED.get()) return false;
        } else if (stage == 8) {
            MainRegistry.LOGGER.info("HBM_GOLD_CUTTER_CLIENT_PASS realTable=true syncedBoots=true fuseCleared=true oneDropVisible=true jei={}", jei);
        }
        return ++stage == 9;
    }

    private static void quick(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
