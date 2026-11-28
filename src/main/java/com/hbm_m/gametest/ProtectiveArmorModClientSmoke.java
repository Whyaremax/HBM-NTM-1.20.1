package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ArmorTooltipHandler;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ProtectiveArmorModClientSmoke {
    private static final BlockPos WALKWAY = new BlockPos(13, 248, -119);
    private static final BlockPos TABLE = WALKWAY.east(2);
    private static final int PADS = ArmorModificationHelper.boots_only;
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static boolean capture, sawCharge;
    private static int phase, ticks;
    private static Vec3 returnPos;
    private static float yaw, pitch;

    private ProtectiveArmorModClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || !capture) return;
            var mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, "hbm-static-pads-armor-table.png", mc.getMainRenderTarget(),
                    message -> CAPTURED.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 8) return true;
        if (++ticks > 450) {
            client.options.keyUp.setDown(false);
            throw new AssertionError("Protective armor mod client stalled at " + phase);
        }
        var player = client.player;
        var server = client.getSingleplayerServer();
        var uuid = player.getUUID();
        var staticPads = ModItems.PADS_STATIC.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            var recipes = ProtectiveArmorModGameTests.craftableMods();
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(recipes, "armor")) return false;
            var items = List.of(recipes.get(0), recipes.get(1), recipes.get(2), recipes.get(3), ModItems.ARMOR_POLISH.get());
            var hints = List.of("50%", "75%", "25%", "dropped armor", "5%");
            for (int i = 0; i < items.size(); i++) {
                var stack = new ItemStack(items.get(i));
                String hint = hints.get(i);
                if (stack.getTooltipLines(player, TooltipFlag.NORMAL).stream().noneMatch(line -> line.getString().contains(hint))
                        || client.getItemRenderer().getModel(stack, client.level, player, 0) == client.getModelManager().getMissingModel())
                    throw new AssertionError("Missing protective mod icon or localized tooltip: " + stack);
            }
            returnPos = player.position();
            yaw = player.getYRot(); pitch = player.getXRot();
            client.setScreen(null);
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                var level = wearer.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -2; z <= 12; z++)
                    level.setBlockAndUpdate(WALKWAY.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                wearer.setGameMode(GameType.SURVIVAL);
                var floor = Vec3.atBottomCenterOf(WALKWAY);
                wearer.teleportTo(level, floor.x, floor.y, floor.z, 0, 0);
                wearer.setDeltaMovement(Vec3.ZERO);
                wearer.getInventory().clearContent();
                wearer.removeAllEffects();
                var pieces = ClassicArmorGameTests.pieces("t51");
                for (int i = 0; i < pieces.size(); i++)
                    wearer.setItemSlot(ClassicArmorGameTests.SLOTS[i], new ItemStack(pieces.get(i)));
                wearer.getInventory().setItem(1, new ItemStack(staticPads));
                wearer.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1 && player.distanceToSqr(Vec3.atCenterOf(WALKWAY)) < .6
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.T51_BOOTS.get())
                && client.level.getBlockState(TABLE).is(ModBlocks.ARMOR_TABLE.get())) {
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(TABLE).add(-.5, 0, 0), Direction.WEST, TABLE, false));
            phase++;
        } else if (phase == 2 && player.containerMenu instanceof ArmorTableMenu menu
                && menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_BOOTS).getItem().is(ModItems.T51_BOOTS.get())) {
            click(client, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_BOOTS);
            phase++;
        } else if (phase == 3 && player.containerMenu instanceof ArmorTableMenu menu
                && menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(ModItems.T51_BOOTS.get())) {
            int slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(staticPads))
                    .mapToInt(s -> s.index).findFirst().orElse(-1);
            if (slot < 0) return false;
            click(client, menu, slot);
            phase++;
        } else if (phase == 4 && player.containerMenu instanceof ArmorTableMenu menu
                && menu.getSlot(PADS).getItem().is(staticPads)) {
            capture = true;
            phase++;
        } else if (phase == 5 && CAPTURED.get() && player.containerMenu instanceof ArmorTableMenu menu) {
            click(client, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            phase++;
        } else if (phase == 6 && ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.FEET), PADS).is(staticPads)) {
            var boots = player.getItemBySlot(EquipmentSlot.FEET);
            if (ArmorTooltipHandler.getModificationsTooltip(boots, true).stream().flatMap(List::stream)
                    .noneMatch(line -> line.getString().contains("trickle-charges")))
                throw new AssertionError("Worn Static Pads lost their installed-effect tooltip");
            var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (((ModArmorFSBPowered) helmet.getItem()).getCharge(helmet) != 0)
                throw new AssertionError("Static Pads charged before moving");
            player.closeContainer();
            client.setScreen(null);
            client.options.keyUp.setDown(true);
            phase++;
        } else if (phase == 7) {
            var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
            if (helmet.getItem() instanceof ModArmorFSBPowered power && power.getCharge(helmet) > 0) sawCharge = true;
            if (!sawCharge || player.getZ() < WALKWAY.getZ() + 1.5) return false;
            client.options.keyUp.setDown(false);
            server.execute(() -> {
                var wearer = server.getPlayerList().getPlayer(uuid);
                wearer.getInventory().clearContent();
                wearer.teleportTo(wearer.serverLevel(), returnPos.x, returnPos.y, returnPos.z, yaw, pitch);
                wearer.setDeltaMovement(Vec3.ZERO);
                wearer.inventoryMenu.broadcastFullState();
            });
            MainRegistry.LOGGER.info("HBM_PROTECTIVE_MOD_CLIENT_PASS tableClicks=true staticChargeSynced=true tooltips=5 recipesJei={}", jei);
            phase++;
        }
        return phase == 8;
    }

    private static void click(Minecraft client, ArmorTableMenu menu, int slot) {
        client.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, client.player);
    }
}
