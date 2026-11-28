package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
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

/** A live player equips Wild Pegasus, survives an actual lethal hit, then inspects the used bottle. */
final class ArmorRevivalClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -38);
    private static final BlockPos TABLE = BENCH.east(2);
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static boolean capture;
    private static int stage, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            var mc = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.END || !capture || !(mc.screen instanceof AbstractContainerScreen<?> screen)
                    || !(screen.getMenu() instanceof ArmorTableMenu)) return;
            Screenshot.grab(mc.gameDirectory, "hbm-revival-used-bottle.png", mc.getMainRenderTarget(), m -> CAPTURED.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 11) return true;
        if (++ticks > 480) throw new AssertionError("Armor revival client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var bottle = ModItems.WILD_P.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyRevivalJei()) return false;
            requireCharges(mc, new ItemStack(bottle), 3);
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 2; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, -90, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                p.getInventory().setItem(1, new ItemStack(bottle));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) return false;
            open(mc);
        } else if (stage >= 2 && stage <= 4) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 2) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS).getItem().is(Items.IRON_LEGGINGS)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS);
            } else if (stage == 3) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_LEGGINGS)) return false;
                var slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(bottle)).findFirst();
                if (slot.isEmpty()) return false;
                click(mc, menu, slot.get().index);
            } else {
                if (!menu.getSlot(ArmorModificationHelper.extra).getItem().is(bottle)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 5) {
            if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.LEGS), ArmorModificationHelper.extra).is(bottle)) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> ArmorRevivalGameTests.lethal(server.getPlayerList().getPlayer(uuid)));
        } else if (stage == 6) {
            var fitted = ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.LEGS), ArmorModificationHelper.extra);
            if (!player.isAlive() || player.getHealth() <= 0) throw new AssertionError("Revived client has zero health");
            if (!fitted.is(bottle) || fitted.getDamageValue() != 1 || !player.hasEffect(MobEffects.DAMAGE_RESISTANCE)) return false;
            requireCharges(mc, fitted, 2);
        } else if (stage == 7) {
            open(mc);
        } else if (stage == 8) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)
                    || !menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS).getItem().is(Items.IRON_LEGGINGS)) return false;
            click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_LEGS);
        } else if (stage == 9) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu) || !menu.getSlot(ArmorModificationHelper.extra).getItem().is(bottle)) return false;
            var upgrade = menu.getSlot(ArmorModificationHelper.extra);
            requireCharges(mc, upgrade.getItem(), 2);
            if (mc.screen instanceof AbstractContainerScreen<?> screen) {
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),
                        (screen.getGuiLeft() + upgrade.x + 8) * mc.getWindow().getGuiScale(),
                        (screen.getGuiTop() + upgrade.y + 8) * mc.getWindow().getGuiScale());
            }
            capture = true;
        } else if (stage == 10) {
            if (!CAPTURED.get()) return false;
            MainRegistry.LOGGER.info("HBM_REVIVAL_CLIENT_PASS tableClicks=true realLethalHit=true positiveHealth=true chargeSynced=2 resistance=true jei={}", jei);
        }
        return ++stage == 11;
    }

    private static void requireCharges(Minecraft mc, ItemStack stack, int charges) {
        if (stack.getTooltipLines(mc.player, TooltipFlag.NORMAL).stream().noneMatch(line -> line.getString().contains("Revives left: " + charges)))
            throw new AssertionError("Missing localized bottle charge count " + charges);
    }

    private static void open(Minecraft mc) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
