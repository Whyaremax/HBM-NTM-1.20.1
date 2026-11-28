package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

final class HeartUpgradeClientSmoke {
    private static final BlockPos BENCH = new BlockPos(24, 249, -54);
    private static final BlockPos CRAFT = BENCH.east(2);
    private static final BlockPos TABLE = BENCH.west(2);
    private static final AtomicBoolean SCREENSHOT = new AtomicBoolean();
    private static boolean capture;
    private static int stage, ticks;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            var mc = Minecraft.getInstance();
            if (!capture || event.phase != TickEvent.Phase.END || !(mc.screen instanceof AbstractContainerScreen<?> screen)
                    || !(screen.getMenu() instanceof ArmorTableMenu)) return;
            Screenshot.grab(mc.gameDirectory, "hbm-heart-upgrade-table.png", mc.getMainRenderTarget(), m -> SCREENSHOT.set(true));
            capture = false;
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 11) return true;
        if (++ticks > 440) throw new AssertionError("Heart upgrade client stalled at stage " + stage);
        var player = mc.player;
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var darkness = ModItems.HEART_FAB.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyHeartUpgradeJei()) return false;
            var tip = new ItemStack(darkness).getTooltipLines(player, TooltipFlag.NORMAL);
            if (tip.stream().noneMatch(line -> line.getString().contains("+30 hearts"))
                    || tip.stream().noneMatch(line -> line.getString().contains("chest armor only")))
                throw new AssertionError("Missing localized Heart of Darkness tooltip");
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -3; x <= 3; x++) for (int z = -2; z <= 2; z++)
                    level.setBlockAndUpdate(BENCH.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(CRAFT, Blocks.CRAFTING_TABLE.defaultBlockState());
                level.setBlockAndUpdate(TABLE, ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, BENCH.getX() + .5, BENCH.getY(), BENCH.getZ() + .5, -90, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.getInventory().setItem(9, new ItemStack(ModItems.HEART_BOOSTER.get()));
                p.getInventory().setItem(10, new ItemStack(ModItems.HEART_BOOSTER.get()));
                p.getInventory().setItem(11, new ItemStack(ModItems.BILLET_POLONIUM.get(), 4));
                p.getInventory().setItem(12, new ItemStack(ModItems.LIGNITE_COKE.get(), 2));
                p.getInventory().setItem(13, new ItemStack(ModItems.COIN_WORM.get()));
                p.inventoryMenu.broadcastChanges();
                p.inventoryMenu.broadcastFullState();
            });
        } else if (stage == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(BENCH)) >= .6 || !mc.level.getBlockState(CRAFT).is(Blocks.CRAFTING_TABLE)) return false;
            open(mc, CRAFT, Direction.WEST);
        } else if (stage == 2) {
            if (!(mc.screen instanceof CraftingScreen screen)) return false;
            var recipe = mc.level.getRecipeManager().byKey(RefStrings.resourceLocation("armor/heart_fab")).orElseThrow();
            if (!player.getRecipeBook().contains(recipe)) return false;
            mc.gameMode.handlePlaceRecipe(screen.getMenu().containerId, recipe, false);
        } else if (stage == 3) {
            if (!(mc.screen instanceof CraftingScreen screen) || !screen.getMenu().getSlot(0).getItem().is(darkness)) return false;
            mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 0, 0, ClickType.QUICK_MOVE, player);
        } else if (stage == 4) {
            if (player.getInventory().countItem(darkness) != 1) return false;
            for (var item : new net.minecraft.world.item.Item[]{ModItems.HEART_BOOSTER.get(), ModItems.BILLET_POLONIUM.get(),
                    ModItems.LIGNITE_COKE.get(), ModItems.COIN_WORM.get()}) {
                if (player.getInventory().countItem(item) != 0) throw new AssertionError("Heart of Darkness left an unspent ingredient: " + item);
            }
            player.closeContainer();
            mc.setScreen(null);
        } else if (stage == 5) {
            open(mc, TABLE, Direction.EAST);
        } else if (stage >= 6 && stage <= 9) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 6) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 7) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_CHESTPLATE)) return false;
                var slot = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(darkness)).findFirst();
                if (slot.isEmpty()) return false;
                click(mc, menu, slot.get().index);
            } else if (stage == 8) {
                if (!menu.getSlot(ArmorModificationHelper.extra).getItem().is(darkness)) return false;
                capture = true;
            } else {
                if (!SCREENSHOT.get()) return false;
                click(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 10) {
            if (!ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.CHEST), ArmorModificationHelper.extra).is(darkness)
                    || player.getAttributeValue(Attributes.MAX_HEALTH) != 80D) return false;
            MainRegistry.LOGGER.info("HBM_HEART_CLIENT_PASS recipeBook=true paidFinalCraft=true tableClicks=true maxHealthSynced=80 jei={}", jei);
        }
        return ++stage == 11;
    }

    private static void open(Minecraft mc, BlockPos pos, Direction face) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(face.getStepX() * .5, 0, 0), face, pos, false));
    }

    private static void click(Minecraft mc, ArmorTableMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
}
