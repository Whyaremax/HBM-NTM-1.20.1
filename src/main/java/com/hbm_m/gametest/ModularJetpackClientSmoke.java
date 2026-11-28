package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ModularJetpackItem;
import com.hbm_m.armormod.item.ModularJetpackItem.Group;
import com.hbm_m.armormod.item.ModularJetpackItem.Part;
import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.client.model.PortableJetpackLayer;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class ModularJetpackClientSmoke {
    private static final AtomicBoolean IMAGE = new AtomicBoolean();
    private static boolean capture;
    private static int phase, ticks;
    private static BlockPos pad;
    private static CameraType oldCamera;
    private static CompletableFuture<Double> serverY;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!capture || event.phase != TickEvent.Phase.END) return;
            var mc = Minecraft.getInstance();
            capture = false;
            Screenshot.grab(mc.gameDirectory, "hbm-modular-jetpack.png", mc.getMainRenderTarget(), message -> IMAGE.set(true));
        });
    }

    static boolean verify(Minecraft mc) {
        if (phase == 9) return true;
        var player = mc.player;
        if (++ticks > 420) {
            mc.options.keyJump.setDown(false);
            throw new AssertionError("Modular Jetpack stalled in phase " + phase + ", y=" + player.getY()
                    + ", visible parts=" + PortableJetpackLayer.smokeModularParts);
        }
        var server = mc.getSingleplayerServer();
        var uuid = player.getUUID();
        var worn = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (phase == 0) {
            if (ModList.get().isLoaded("jei") && !HbmJeiPlugin.verifyModularJetpackJei()) return false;
            if (!(mc.getModelManager().getModel(PortableJetpackLayer.MODULAR_MODEL) instanceof SteamFacilityBakedModel model))
                throw new AssertionError("Modular Jetpack worn model did not bake");
            for (var component : Map.of("Base", "base", "Tank", "tank", "ExtensionTanks", "tank", "Thrusters", "thruster",
                    "ThrusterLarge", "thruster_large", "Stabilizer", "stabilizer", "WingLeft", "wings", "WingRight", "wings").entrySet()) {
                var quads = model.part(component.getKey());
                if (quads.isEmpty() || quads.stream().anyMatch(q -> !q.getSprite().contents().name().getPath()
                        .equals("block/armor/jetpack/" + component.getValue())))
                    throw new AssertionError("Missing geometry or wrong jetpack material: " + component);
            }
            if (mc.getItemRenderer().getModel(new ItemStack(ModItems.JETPACK_MODULAR.get()), mc.level, player, 0)
                    .getParticleIcon().contents().name().equals(MissingTextureAtlasSprite.getLocation()))
                throw new AssertionError("Modular frame inventory model has no texture");
            oldCamera = mc.options.getCameraType();
            mc.setScreen(null);
            pad = player.blockPosition().offset(-6, 0, 5).atY(244);
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(uuid);
                var level = p.serverLevel();
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++)
                    level.setBlockAndUpdate(pad.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
                p.setGameMode(GameType.SURVIVAL);
                p.teleportTo(level, pad.getX() + .5, pad.getY() + 1, pad.getZ() + .5, 0F, 12F);
                p.setDeltaMovement(Vec3.ZERO);
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(ModItems.JETPACK_MODULAR.get()));
                p.getInventory().setItem(1, new ItemStack(ModItems.JETPACK_PARTS.get(Part.TANK_KEROSENE).get()));
                p.getInventory().setItem(2, new ItemStack(ModItems.JETPACK_PARTS.get(Part.THRUSTERS).get()));
                p.getInventory().setItem(3, new ItemStack(ModItems.JETPACK_PARTS.get(Part.STABILIZER).get()));
                p.getInventory().setItem(4, new ItemStack(ModItems.JETPACK_TANK.get()));
                p.inventoryMenu.broadcastFullState();
            });
        } else if (phase == 1) {
            if (!player.onGround() || player.distanceToSqr(Vec3.atCenterOf(pad.above())) > 1
                    || !player.getInventory().getItem(0).is(ModItems.JETPACK_MODULAR.get())) return false;
            use(mc, 0);
        } else if (phase == 2) {
            if (worn == null || !(worn.item() instanceof ModularJetpackItem)) return false;
            use(mc, 1);
        } else if (phase == 3) {
            if (worn == null || ModularJetpackItem.part(worn.pack(), Group.TANK) != Part.TANK_KEROSENE) return false;
            use(mc, 2);
        } else if (phase == 4) {
            if (worn == null || ModularJetpackItem.part(worn.pack(), Group.THRUSTER) != Part.THRUSTERS) return false;
            use(mc, 3);
        } else if (phase == 5) {
            if (worn == null || ModularJetpackItem.part(worn.pack(), Group.CONTROL) != Part.STABILIZER) return false;
            use(mc, 4);
        } else if (phase == 6) {
            if (worn == null || worn.item().fuel(worn.pack()) != 1_000) return false;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.options.keyJump.setDown(true);
        } else if (phase == 7) {
            mc.options.keyJump.setDown(true);
            if (worn == null || worn.item().fuel(worn.pack()) >= 1_000 || player.getY() < pad.getY() + 3
                    || !PortableJetpackLayer.smokeModularParts.equals(Set.of("Base", "Tank", "Thrusters", "Stabilizer"))) return false;
            serverY = CompletableFuture.supplyAsync(() -> server.getPlayerList().getPlayer(uuid).getY(), server);
            capture = true;
            mc.options.keyJump.setDown(false);
        } else if (phase == 8) {
            if (!IMAGE.get() || !serverY.isDone()) return false;
            if (serverY.join() < pad.getY() + 2) throw new AssertionError("No server ascent from the modular frame");
            mc.options.setCameraType(oldCamera);
            MainRegistry.LOGGER.info("HBM_MODULAR_JETPACK_CLIENT_PASS parts=8 actualInstallation=true refill=true paidAscent=true visibleSelection=true jei={}",
                    ModList.get().isLoaded("jei"));
        }
        return ++phase == 9;
    }

    private static void use(Minecraft mc, int slot) {
        mc.player.getInventory().selected = slot;
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
    }
}
