package com.hbm_m.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.lib.RefStrings;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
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

/** Check synced set bonuses and capture the original full suit and mining armor on a real player. */
public final class PaAClientSmoke {
    private static final BlockPos WORKSPACE = new BlockPos(24, 249, -101);
    private static final BlockPos CRAFTING_TABLE = WORKSPACE.east(2);
    private static final String[] CRAFT_RECIPES = {"paa_helmet", "paa_chestplate", "paa_leggings", "paa_boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final AtomicInteger SCREENSHOTS = new AtomicInteger();
    private static int ticks, phase, capturedPhase = -1;
    private static int workStep, crafted, equipped;
    private static boolean takeRequested, contentsLogged;
    private static boolean requested;
    private static String pendingScreenshot;
    private static String previousJeiSearch;

    private PaAClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(PaAClientSmoke::afterRender);
    }

    private static void afterRender(TickEvent.RenderTickEvent event) {
        // Several client ticks can run against one old framebuffer on slow renderers.
        if (event.phase != TickEvent.Phase.END || pendingScreenshot == null) return;
        var client = Minecraft.getInstance();
        if (!(client.screen instanceof InventoryScreen)) return;
        if (previousJeiSearch != null && !HbmJeiPlugin.isPaABattleHazmatSearchVisible()) return;
        Screenshot.grab(client.gameDirectory, pendingScreenshot, client.getMainRenderTarget(),
                message -> SCREENSHOTS.incrementAndGet());
        pendingScreenshot = null;
        capturedPhase = phase;
    }

    public static boolean verify(Minecraft client) {
        if (phase == 5) return true;
        if (++ticks > 480) throw new AssertionError("PaA client timed out at phase " + phase
                + ", work step " + workStep + ", crafted " + crafted + ", equipped " + equipped);
        if (phase == 4) {
            if (SCREENSHOTS.get() != 2) return false;
            MainRegistry.LOGGER.info("HBM_PAA_CLIENT_PASS battlePieces=4 miningPieces=3 hasteSynced=true hasteExpires=true tooltips=8 sealStatus=true");
            phase = 5;
            return true;
        }
        List<Item> set = phase == 0 || phase == 3 ? List.of(ModItems.PAA_HELMET.get(), ModItems.PAA_CHESTPLATE.get(),
                ModItems.PAA_LEGGINGS.get(), phase == 0 ? ModItems.PAA_BOOTS.get() : Items.AIR)
                : List.of(Items.AIR, ModItems.PAA_MINING_CHESTPLATE.get(), ModItems.PAA_MINING_LEGGINGS.get(),
                phase == 1 ? ModItems.PAA_MINING_BOOTS.get() : ModItems.PAA_BOOTS.get());
        if (phase == 0 && !craftAndWearBattleSuit(client, set)) return false;
        if (phase != 0 && !requested) {
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                for (int i = 0; i < SLOTS.length; i++) player.setItemSlot(SLOTS[i], new ItemStack(set.get(i)));
                player.inventoryMenu.broadcastChanges();
            });
            requested = true;
            return false;
        }
        for (int i = 0; i < SLOTS.length; i++) {
            var stack = client.player.getItemBySlot(SLOTS[i]);
            if (set.get(i) == Items.AIR ? !stack.isEmpty() : !stack.is(set.get(i))) return false;
        }
        var haste = client.player.getEffect(MobEffects.DIG_SPEED);
        if (phase == 1 ? haste == null || haste.getAmplifier() != 0 : haste != null) return false;
        if (phase == 0) requireTooltip(client, ModItems.PAA_HELMET.get(), "paa_seal.active");
        if (phase == 2) requireMissingTooltip(client, "helmet", "chestplate", "leggings");
        if (phase == 3) requireMissingTooltip(client, "boots");
        if (phase < 2 && capturedPhase != phase) {
            String hint = phase == 0 ? "paa_battle_set" : "paa_mining_set";
            for (var item : set) if (item != Items.AIR) requireTooltip(client, item, hint);
            if (phase == 0) requireTooltip(client, ModItems.PLATE_PAA.get(), "paa_plate_source");
            if (!(client.screen instanceof InventoryScreen)) client.setScreen(new InventoryScreen(client.player));
            if (phase == 0 && previousJeiSearch == null && ModList.get().isLoaded("jei")) {
                var search = HbmJeiPlugin.openPaABattleHazmatClientSearch();
                if (search.isEmpty()) return false;
                previousJeiSearch = search.get();
            }
            pendingScreenshot = phase == 0 ? "hbm-paa-battle-hazmat.png" : "hbm-paa-mining.png";
            return false;
        }
        if (previousJeiSearch != null) {
            HbmJeiPlugin.closePaABattleHazmatClientSearch(previousJeiSearch);
            previousJeiSearch = null;
        }
        requested = false;
        phase++;
        return false;
    }

    private static boolean craftAndWearBattleSuit(Minecraft client, List<Item> pieces) {
        var player = client.player;
        if (workStep == 0) {
            var uuid = player.getUUID();
            var server = client.getSingleplayerServer();
            client.setScreen(null);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -2; x <= 3; x++) for (int z = -1; z <= 1; z++)
                    level.setBlockAndUpdate(WORKSPACE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                level.setBlockAndUpdate(CRAFTING_TABLE, Blocks.CRAFTING_TABLE.defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, WORKSPACE.getX() + .5, WORKSPACE.getY(), WORKSPACE.getZ() + .5, -90, 0);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.removeEffect(MobEffects.DIG_SPEED);
                // Give exactly the finished material bill; the server test runs the entire blast furnace batch.
                p.getInventory().setItem(9, new ItemStack(ModItems.PLATE_PAA.get(), 23));
                p.getInventory().setItem(10, new ItemStack(Items.GLASS_PANE, 2));
                p.getInventory().setItem(11, new ItemStack(ModItems.PLATE_IRON.get()));
                p.inventoryMenu.broadcastChanges(); // The plate pickup criterion unlocks the recipe-book entries.
                p.inventoryMenu.broadcastFullState();
            });
            workStep = 1;
        } else if (workStep == 1) {
            if (player.distanceToSqr(Vec3.atCenterOf(WORKSPACE)) >= .6
                    || !client.level.getBlockState(CRAFTING_TABLE).is(Blocks.CRAFTING_TABLE)) return false;
            client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(CRAFTING_TABLE), Direction.WEST, CRAFTING_TABLE, false));
            workStep = 2;
        } else if (workStep == 2) {
            if (!(client.screen instanceof CraftingScreen screen)) return false;
            var menu = screen.getMenu();
            if (crafted == pieces.size()) {
                if (player.getInventory().countItem(ModItems.PLATE_PAA.get()) != 0
                        || player.getInventory().countItem(ModItems.PLATE_IRON.get()) != 0
                        || player.getInventory().countItem(Items.GLASS_PANE) != 0)
                    throw new AssertionError("Crafted Battle Hazmat did not consume the exact material bill");
                player.closeContainer();
                client.setScreen(new InventoryScreen(player));
                workStep = 5;
                return false;
            }
            var recipe = client.level.getRecipeManager().byKey(RefStrings.resourceLocation("armor/" + CRAFT_RECIPES[crafted]))
                    .orElseThrow();
            if (!player.getRecipeBook().contains(recipe)) return false;
            client.gameMode.handlePlaceRecipe(menu.containerId, recipe, false);
            workStep = 3;
        } else if (workStep == 3) {
            if (!(client.screen instanceof CraftingScreen screen) || !screen.getMenu().getSlot(0).getItem().is(pieces.get(crafted)))
                return false;
            client.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 0, 0, ClickType.QUICK_MOVE, player);
            workStep = 4;
        } else if (workStep == 4) {
            if (player.getInventory().countItem(pieces.get(crafted)) != 1) return false;
            crafted++;
            workStep = 2;
        } else if (equipped < pieces.size()) {
            var menu = player.inventoryMenu;
            var item = pieces.get(equipped);
            if (takeRequested) {
                if (!player.getItemBySlot(SLOTS[equipped]).is(item)) return false;
                equipped++;
                takeRequested = false;
            } else {
                var slot = menu.slots.stream().filter(s -> s.index >= 9 && s.index < 45 && s.getItem().is(item)).findFirst()
                        .orElseThrow(() -> new AssertionError("Crafted Battle Hazmat piece absent from inventory: " + item));
                client.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, ClickType.QUICK_MOVE, player);
                takeRequested = true;
            }
        } else {
            if (!contentsLogged) {
                MainRegistry.LOGGER.info("HBM_PAA_PLAYER_CRAFT_PASS recipeBook=4 craftingOutput=4 equippedSlots=4 exactMaterials=true");
                contentsLogged = true;
            }
            return true;
        }
        return false;
    }

    private static void requireMissingTooltip(Minecraft client, String... parts) {
        String missing = String.join(", ", java.util.Arrays.stream(parts)
                .map(part -> Component.translatable("tooltip.hbm_m.paa_seal." + part).getString()).toList());
        String expected = Component.translatable("tooltip.hbm_m.paa_seal.missing", missing).getString();
        var status = requireTooltip(client, ModItems.PAA_HELMET.get(), "paa_seal.missing");
        if (!expected.equals(status.getString())) throw new AssertionError("Incorrect Battle Hazmat status: " + status.getString());
    }

    private static Component requireTooltip(Minecraft client, Item item, String hint) {
        String key = "tooltip.hbm_m." + hint;
        var matches = new ItemStack(item).getTooltipLines(client.player, TooltipFlag.NORMAL).stream()
                .filter(line -> line.getContents() instanceof TranslatableContents value && value.getKey().equals(key)
                        && !line.getString().equals(key)).toList();
        if (matches.size() != 1) throw new AssertionError("Expected one localized " + hint + " tooltip for " + item);
        return matches.get(0);
    }
}
