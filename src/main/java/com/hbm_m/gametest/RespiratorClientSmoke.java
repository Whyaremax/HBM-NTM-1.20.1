package com.hbm_m.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.client.model.RespiratorModels;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.protection.RespiratorItem.Style;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.sound.ModSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;

/** Graphical fixture: real player equipment, one actual client use and all legacy face shapes. */
public final class RespiratorClientSmoke {
    private record Fixture(String item, String screenshot, Style style, boolean filter, boolean mounted) {
        Fixture(String item, String screenshot, Style style, boolean filter) {
            this(item, screenshot, style, filter, false);
        }
    }

    private static final List<Fixture> FIXTURES = List.of(
            new Fixture("gas_mask", "gas_mask_empty", Style.STANDARD, false),
            new Fixture("gas_mask", "gas_mask", Style.STANDARD, true),
            new Fixture("gas_mask_m65", "gas_mask_m65", Style.M65, true),
            new Fixture("gas_mask_mono", "gas_mask_mono", Style.MONO, true),
            new Fixture("gas_mask_olde", "gas_mask_olde", Style.OLDE, true),
            new Fixture("hazmat_helmet_red", "hazmat_helmet_red", Style.RED_HOOD, true),
            new Fixture("hazmat_helmet_grey", "hazmat_helmet_grey", Style.GREY_HOOD, true),
            new Fixture("liquidator_helmet", "liquidator_helmet", Style.LIQUIDATOR, true),
            new Fixture("goggles", "goggles", Style.GOGGLES, false),
            new Fixture("iron_helmet", "attachment_mask", Style.M65, true, true),
            new Fixture("iron_helmet", "attachment_mask_mono", Style.MONO, true, true));
    private static final AtomicInteger screenshots = new AtomicInteger();
    private static final AtomicInteger filterSounds = new AtomicInteger();
    private static int index, ticks, firstRender, renderedTicks;
    private static boolean requested, reported;

    private RespiratorClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener(RespiratorClientSmoke::onSound);
    }

    private static void onSound(PlaySoundEvent event) {
        if (event.getSound() != null && event.getSound().getLocation().equals(ModSounds.FILTER_SCREW.getId()))
            filterSounds.incrementAndGet();
    }

    public static boolean verify(Minecraft client) {
        if (reported) return true;
        if (++ticks > 700) throw new AssertionError("Respirator client timed out at model " + index);
        var server = client.getSingleplayerServer();
        if (server == null || client.player == null || client.gameMode == null) return false;
        if (index == FIXTURES.size()) {
            if (screenshots.get() != FIXTURES.size()) return false;
            MainRegistry.LOGGER.info("HBM_RESPIRATOR_CLIENT_PASS syncedRealRightClick=true sourceFilterSound=true wornFixtures={} renderedScreenshots={}",
                    FIXTURES.size(), screenshots.get());
            reported = true;
            return true;
        }

        Fixture fixture = FIXTURES.get(index);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(fixture.mounted() ? "minecraft" : "hbm_m", fixture.item()));
        if (!requested) {
            client.setScreen(null);
            if (index == 1) {
                if (!client.player.getMainHandItem().is(ModItems.GAS_MASK_FILTER.get())) return false;
                if (!client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND).consumesAction()) {
                    throw new AssertionError("Real client use of a cartridge with a mask equipped was rejected");
                }
            } else {
                var uuid = client.player.getUUID();
                boolean install = fixture.filter();
                boolean leaveFilterInHand = index == 0;
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(uuid);
                    if (player == null) return;
                    player.setGameMode(GameType.SURVIVAL);
                    ItemStack helmet = new ItemStack(item);
                    if (fixture.mounted()) ArmorModificationHelper.applyMod(helmet, new ItemStack(fixture.style() == Style.MONO
                            ? ModItems.ATTACHMENT_MASK_MONO.get() : ModItems.ATTACHMENT_MASK.get()));
                    player.setItemSlot(EquipmentSlot.HEAD, helmet);
                    ItemStack filter = new ItemStack(fixture.style() == Style.MONO
                            ? ModItems.GAS_MASK_FILTER_MONO.get() : ModItems.GAS_MASK_FILTER.get());
                    player.setItemInHand(InteractionHand.MAIN_HAND, install || leaveFilterInHand ? filter : ItemStack.EMPTY);
                    if (install) player.gameMode.useItem(player, player.level(), filter, InteractionHand.MAIN_HAND);
                    player.inventoryMenu.broadcastChanges();
                });
            }
            firstRender = RespiratorModels.smokeRenders;
            renderedTicks = 0;
            requested = true;
            return false;
        }

        ItemStack observed = client.player.getItemBySlot(EquipmentSlot.HEAD);
        if (!observed.is(item) || fixture.filter() == FilterCarrier.getFilter(FilterCarrier.getWornMask(observed)).isEmpty()) return false;
        if (index == 1) {
            if (filterSounds.get() > 1) throw new AssertionError("One cartridge installation played the sound twice");
            if (!client.player.getMainHandItem().isEmpty() || filterSounds.get() != 1) return false;
        }
        if (!(client.screen instanceof InventoryScreen)) client.setScreen(new InventoryScreen(client.player));
        if (RespiratorModels.smokeRenders <= firstRender || RespiratorModels.smokeStyle != fixture.style()
                || RespiratorModels.smokeFilterVisible != fixture.filter() || ++renderedTicks < 5) return false;
        String texture = "textures/models/respirator/" + fixture.style().texture + ".png";
        if (client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m", texture)).isEmpty()) {
            throw new AssertionError("Missing worn mask texture: " + texture);
        }
        Screenshot.grab(client.gameDirectory, "hbm-respirator-" + fixture.screenshot() + ".png",
                client.getMainRenderTarget(), message -> screenshots.incrementAndGet());
        requested = false;
        index++;
        return false;
    }
}
