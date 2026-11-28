package com.hbm_m.gametest;

import com.hbm_m.client.RangerSuitOptics;
import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.config.ModConfigKeybindHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.RemnantArmor;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class RemnantPpeClientSmoke {
    private static final AtomicInteger CAPTURES = new AtomicInteger();
    private static int phase, ticks, unlitBaseline;
    private static String screenshot;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || screenshot == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, screenshot, client.getMainRenderTarget(), ignored -> CAPTURES.incrementAndGet());
            screenshot = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 7) return true;
        if (++ticks > 400) throw new AssertionError("Remnant PPE client timed out at phase=" + phase);
        var player = client.player;
        var server = client.getSingleplayerServer();
        var owner = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        var rpa = RemnantPpeGameTests.remnants();
        var ncr = RemnantPpeGameTests.ranger();
        if (phase == 0) {
            var recipes = new ArrayList<>(rpa);
            recipes.add(ModItems.PARTS_LEGENDARY_TIER2.get());
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(recipes, "armor")) return false;
            verifyModel(client, "rpa", List.of("Chest", "Fan", "Glow"));
            verifyModel(client, "ncrpa", List.of("Helmet", "Eyes"));
            PowerArmorClientState.deactivateVATS();
            equip(client, rpa);
            phase++;
        } else if (phase == 1 && powered(client, rpa)) {
            if (RemnantArmor.hasRangerOptics(player)) throw new AssertionError("RPA gained NCR optics");
            client.setScreen(new InventoryScreen(player));
            screenshot = "hbm-remnants-power-armor.png";
            phase++;
        } else if (phase == 2 && CAPTURES.get() == 1) {
            requireRendered(client, rpa);
            client.setScreen(null);
            equip(client, ncr);
            phase++;
        } else if (phase == 3 && powered(client, ncr)) {
            KeyMapping.click(ModConfigKeybindHandler.POWER_ARMOR_VATS.getKey());
            phase++;
        } else if (phase == 4 && PowerArmorClientState.isVATSActive() && RangerSuitOptics.smokeLitUpdates > 0) {
            client.setScreen(new InventoryScreen(player));
            screenshot = "hbm-ncr-ranger-power-armor.png";
            phase++;
        } else if (phase == 5 && CAPTURES.get() == 2) {
            requireRendered(client, ncr);
            client.setScreen(null);
            unlitBaseline = RangerSuitOptics.smokeUnlitUpdates;
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(owner);
                sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NCRPA_BOOTS.get()));
                sp.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 6 && !PowerArmorClientState.canUseVats(player)
                && !PowerArmorClientState.isVATSActive() && RangerSuitOptics.smokeUnlitUpdates > unlitBaseline) {
            if (RemnantArmor.hasRangerOptics(player)) throw new AssertionError("Unpowered NCR optics remained enabled");
            MainRegistry.LOGGER.info("HBM_REMNANT_CLIENT_PASS originalWorn=8 variantMeshes=true paidOptics=true powerLoss=true jei={}", jei);
            phase++;
        }
        return phase == 7;
    }

    private static void equip(Minecraft client, List<Item> pieces) {
        var server = client.getSingleplayerServer();
        var owner = client.player.getUUID();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayer(owner);
            LegacyMetalPpeGameTests.wear(sp, pieces);
            for (var stack : sp.getArmorSlots()) ((RemnantArmor) stack.getItem()).setCharge(stack, 500_000);
            sp.inventoryMenu.broadcastFullState();
        });
    }

    private static boolean powered(Minecraft client, List<Item> pieces) {
        var p = client.player;
        for (int i = 0; i < pieces.size(); i++) if (!p.getItemBySlot(LegacyMetalPpeGameTests.SLOTS[i]).is(pieces.get(i))) return false;
        var strength = p.getEffect(MobEffects.DAMAGE_BOOST);
        return PowerArmorClientState.canUseVats(p) && strength != null && strength.getAmplifier() == 3;
    }

    private static void verifyModel(Minecraft client, String name, List<String> attachments) {
        var id = new ModelResourceLocation(RefStrings.resourceLocation(name + "_armor"), "inventory");
        if (!(client.getModelManager().getModel(id) instanceof AbstractMultipartBakedModel baked)
                || attachments.stream().anyMatch(part -> baked.getPart(part) == null))
            throw new AssertionError("Missing original armor group in " + id + ": " + attachments);
    }

    private static void requireRendered(Minecraft client, List<Item> pieces) {
        for (var piece : pieces) {
            var armor = (RemnantArmor) piece;
            var stack = new ItemStack(piece);
            var fallback = ResourceLocation.tryParse(armor.getArmorTexture(stack, client.player, armor.getEquipmentSlot(), null));
            if (fallback == null || client.getResourceManager().getResource(fallback).isEmpty())
                throw new AssertionError("Missing armor-layer texture " + fallback);
            if (!AbstractObjArmorLayer.smokeRenderedItems.contains(BuiltInRegistries.ITEM.getKey(piece))
                    || !(client.getItemRenderer().getItemModelShaper().getItemModel(stack) instanceof AbstractMultipartBakedModel))
                throw new AssertionError("Original worn or inventory armor mesh did not render: " + piece);
        }
    }
}
