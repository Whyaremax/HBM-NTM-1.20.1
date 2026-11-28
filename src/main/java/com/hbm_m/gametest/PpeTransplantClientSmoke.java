package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/** Lightweight visual gate for the restored wearables, without unrelated progression scenes. */
final class PpeTransplantClientSmoke {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final AtomicInteger captures = new AtomicInteger();
    private static int ticks, stage;
    private static boolean requested, screenshotQueued;
    private static String capture;

    private PpeTransplantClientSmoke() {}

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || capture == null) return;
            var client = Minecraft.getInstance();
            if (!(client.screen instanceof InventoryScreen)) return;
            Screenshot.grab(client.gameDirectory, capture, client.getMainRenderTarget(),
                    ignored -> captures.incrementAndGet());
            capture = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (stage == 2) return true;
        if (++ticks > 360) throw new AssertionError("Hat/scrap armor client smoke stalled at stage " + stage);
        List<Item> gear = stage == 0 ? List.of(ModItems.NOSSY_HAT.get(), Items.AIR, Items.AIR, Items.AIR)
                : List.of(ModItems.DNT_SCRAP_HELMET.get(), ModItems.DNT_SCRAP_CHESTPLATE.get(),
                        ModItems.DNT_SCRAP_LEGGINGS.get(), ModItems.DNT_SCRAP_BOOTS.get());
        if (!requested) {
            var uuid = client.player.getUUID();
            var server = client.getSingleplayerServer();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.closeContainer();
                for (int i = 0; i < gear.size(); i++) player.setItemSlot(SLOTS[i], new ItemStack(gear.get(i)));
                player.inventoryMenu.broadcastChanges();
            });
            requested = true;
            return false;
        }
        for (int i = 0; i < gear.size(); i++) {
            var equipped = client.player.getItemBySlot(SLOTS[i]);
            if (gear.get(i) == Items.AIR ? !equipped.isEmpty() : !equipped.is(gear.get(i))) return false;
            if (!equipped.isEmpty() && client.getItemRenderer().getModel(equipped, client.level, client.player, 0)
                    == client.getModelManager().getMissingModel()) throw new AssertionError("Missing inventory model: " + equipped);
        }
        if (!(client.screen instanceof InventoryScreen)) client.setScreen(new InventoryScreen(client.player));
        if (stage == 0) {
            assertHatMesh(client);
            if (!AbstractObjArmorLayer.smokeRenderedItems.contains(ModItems.NOSSY_HAT.getId())) return false;
        }
        if (!screenshotQueued) {
            capture = stage == 0 ? "hbm-fabulous-hat.png" : "hbm-scrap-dineutronium.png";
            screenshotQueued = true;
        }
        if (captures.get() <= stage) return false;
        stage++;
        requested = screenshotQueued = false;
        client.setScreen(null);
        if (stage == 2) MainRegistry.LOGGER.info("HBM_PPE_TRANSPLANT_ARMOR_CLIENT_PASS hatObj=true scrapPieces=4 inventoryModels=true");
        return stage == 2;
    }

    private static void assertHatMesh(Minecraft client) {
        var location = new ModelResourceLocation(RefStrings.resourceLocation("nossy_hat_armor"), "inventory");
        if (!(client.getModelManager().getModel(location) instanceof AbstractMultipartBakedModel hat)
                || hat.getPart("Helmet") == null) throw new AssertionError("Missing worn hat model");
        var part = hat.getPart("Helmet");
        var quads = new java.util.ArrayList<>(part.getQuads(null, null, RandomSource.create(0L)));
        for (var face : Direction.values()) quads.addAll(part.getQuads(null, face, RandomSource.create(0L)));
        var sprite = RefStrings.resourceLocation("block/armor/nossy_hat");
        if (quads.isEmpty() || quads.stream().anyMatch(quad -> !quad.getSprite().contents().name().equals(sprite)))
            throw new AssertionError("Worn hat must have rendered geometry using the original hat texture");
    }
}
