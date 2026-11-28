package com.hbm_m.gametest;

import com.hbm_m.armormod.item.QueenOfSpadesItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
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
import net.minecraftforge.fml.ModList;

final class QueenOfSpadesClientSmoke {
    private static final AtomicBoolean IMAGE = new AtomicBoolean(), HIT = new AtomicBoolean(), CHIME = new AtomicBoolean(), REMOVED = new AtomicBoolean();
    private static volatile BlockPos lock;
    private static int stage, ticks;
    private static boolean capture, listening;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
            if (listening && event.getSound() != null && event.getSound().getLocation().equals(SoundEvents.ITEM_BREAK.getLocation())) CHIME.set(true);
        });
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            if (!(mc.screen instanceof AbstractContainerScreen<?> screen) || !(screen.getMenu() instanceof ArmorTableMenu menu)) return;
            if (!menu.getSlot(ArmorModificationHelper.helmet_only).getItem().is(ModItems.CARD_QOS.get())) return;
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-queen-of-spades.png", mc.getMainRenderTarget(), m -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (stage == 13) return true;
        if (++ticks > 540) throw new AssertionError("Queen of Spades client stalled at stage " + stage + " hit=" + HIT.get() + " sound=" + CHIME.get());
        var player = mc.player;
        var uuid = player.getUUID();
        var server = mc.getSingleplayerServer();
        var card = ModItems.CARD_QOS.get();
        boolean jei = ModList.get().isLoaded("jei");
        if (stage == 0) {
            if (jei && !HbmJeiPlugin.verifyQueenOfSpadesJei()) return false;
            player.closeContainer();
            mc.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                var chosen = QueenOfSpadesGameTests.findWinningPosition(level, new BlockPos(75, 250, -41));
                var target = RedRoomLockBlock.rewardPosition(chosen);
                for (int x = -2; x <= 3; x++) for (int z = 0; z <= 4; z++)
                    level.setBlockAndUpdate(chosen.offset(x, -2, z), ModBlocks.BRICK_RED.get().defaultBlockState());
                level.setBlockAndUpdate(chosen, ModBlocks.STONE_KEYHOLE.get().defaultBlockState().setValue(RedRoomLockBlock.SITE, true));
                level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(table(chosen), ModBlocks.ARMOR_TABLE.get().defaultBlockState());
                var bench = chosen.south().below();
                p.teleportTo(level, bench.getX() + .5, bench.getY(), bench.getZ() + .5, 0, 0);
                p.setGameMode(GameType.SURVIVAL);
                p.setHealth(p.getMaxHealth());
                p.removeAllEffects();
                p.getInventory().clearContent();
                p.getInventory().selected = 0;
                p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                p.getInventory().setItem(0, new ItemStack(ModItems.KEY_RED_CRACKED.get()));
                p.inventoryMenu.broadcastFullState();
                lock = chosen;
            });
        } else if (stage == 1) {
            player.getInventory().selected = 0;
            if (lock == null || !player.getMainHandItem().is(ModItems.KEY_RED_CRACKED.get())
                    || player.distanceToSqr(Vec3.atCenterOf(lock.south().below())) > 1) return false;
            use(mc, lock, Direction.SOUTH);
        } else if (stage == 2) {
            var target = RedRoomLockBlock.rewardPosition(lock);
            if (!player.getMainHandItem().isEmpty() || !mc.level.getBlockState(target).is(Blocks.CHEST)) return false;
            use(mc, target, Direction.NORTH);
        } else if (stage == 3) {
            if (!(player.containerMenu instanceof ChestMenu chest)) return false;
            var reward = chest.slots.stream().filter(s -> s.container != player.getInventory() && s.getItem().is(card)).findFirst();
            if (reward.isEmpty()) return false;
            quick(mc, chest, reward.get().index);
        } else if (stage == 4) {
            if (!player.getInventory().contains(new ItemStack(card))) return false;
            player.closeContainer();
            mc.setScreen(null);
            use(mc, table(lock), Direction.WEST);
        } else if (stage >= 5 && stage <= 8) {
            if (!(player.containerMenu instanceof ArmorTableMenu menu)) return false;
            if (stage == 5) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST).getItem().is(Items.IRON_CHESTPLATE)) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_SIDE_CHEST);
            } else if (stage == 6) {
                if (!menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN).getItem().is(Items.IRON_CHESTPLATE)) return false;
                var queen = menu.slots.stream().filter(s -> s.container == player.getInventory() && s.getItem().is(card)).findFirst();
                if (queen.isEmpty()) return false;
                quick(mc, menu, queen.get().index);
            } else if (stage == 7) {
                var slot = menu.getSlot(ArmorModificationHelper.helmet_only);
                if (!slot.getItem().is(card) || !(mc.screen instanceof AbstractContainerScreen<?> screen)) return false;
                double scale = mc.getWindow().getGuiScale();
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), (screen.getGuiLeft() + slot.x + 8) * scale,
                        (screen.getGuiTop() + slot.y + 8) * scale);
                capture = true;
            } else {
                if (!IMAGE.get()) return false;
                quick(mc, menu, ArmorTableMenu.SLOT_ARMOR_IN);
            }
        } else if (stage == 9) {
            if (!QueenOfSpadesItem.isFitted(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) return false;
            player.closeContainer();
            mc.setScreen(null);
            listening = true;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                float before = ArmorGameTests.measuredHealth(p);
                if (!DamageRollFixture.hurt(p, p.damageSources().magic(), 512, QueenOfSpadesGameTests.seed(0))
                        || ArmorGameTests.measuredHealth(p) != before || !p.isAlive() || !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING))
                    throw new AssertionError("The installed card failed to block a real lethal hit before First Aid");
                HIT.set(true);
            });
        } else if (stage == 10) {
            if (!HIT.get() || !CHIME.get()) return false;
            listening = false;
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                p.inventoryMenu.broadcastFullState();
                float before = ArmorGameTests.measuredHealth(p);
                if (!DamageRollFixture.hurt(p, p.damageSources().magic(), 4, QueenOfSpadesGameTests.seed(0))
                        || ArmorGameTests.measuredHealth(p) >= before) throw new AssertionError("Removed card still blocked a real hit");
                REMOVED.set(true);
            });
        } else if (stage == 11) {
            if (!REMOVED.get() || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return false;
        } else if (stage == 12) {
            MainRegistry.LOGGER.info("HBM_QUEEN_CLIENT_PASS realLock=true lootClick=true realTable=true lethalHitBlocked=true sound=true noCost=true removed=true jei={}", jei);
        }
        return ++stage == 13;
    }

    private static BlockPos table(BlockPos lock) { return lock.offset(2, -1, 1); }
    private static void quick(Minecraft mc, AbstractContainerMenu menu, int slot) {
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.QUICK_MOVE, mc.player);
    }
    private static void use(Minecraft mc, BlockPos pos, Direction face) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, .5), face, pos, false));
    }
}
