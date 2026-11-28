package com.hbm_m.gametest;

import com.hbm_m.client.render.projectile.NcrRocketRenderer;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.entity.projectile.NcrRocketEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.NcrRanged;
import com.hbm_m.powerarmor.NcrRocketAmmo;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class NcrRocketClientSmoke {
    private static final BlockPos STAGE = new BlockPos(28, 245, -114);
    private static final AtomicBoolean CAPTURED = new AtomicBoolean();
    private static int phase, ticks, shotAt;
    private static boolean grab;
    private static Vec3 returnPos;
    private static float returnYaw, returnPitch;
    private static ItemStack oldSlot;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (!grab || event.phase != TickEvent.Phase.END || NcrRocketRenderer.smokeRenderFrames == 0) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, "hbm-ncr-ranged.png", client.getMainRenderTarget(), ignored -> CAPTURED.set(true));
            grab = false;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 6) return true;
        if (++ticks > 360) throw new AssertionError("NCR ranged client stalled at phase " + phase
                + "; rendered frames=" + NcrRocketRenderer.smokeRenderFrames);
        var player = client.player;
        var server = client.getSingleplayerServer();
        var uuid = player.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyNcrRocketRecipes()) return false;
            var models = client.getModelManager();
            if (models.getModel(NcrRocketRenderer.MODEL) == models.getMissingModel())
                throw new AssertionError("Missing baked legacy NCR rocket mesh");
            for (var ammo : NcrRocketAmmo.values()) {
                var sprite = client.getItemRenderer().getModel(new ItemStack(ammo.item()), client.level, player, 0).getParticleIcon();
                if (!sprite.contents().name().getPath().equals("item/ammo_rocket_" + ammo.id))
                    throw new AssertionError("Wrong cartridge sprite: " + sprite.contents().name());
            }
            returnPos = player.position();
            returnYaw = player.getYRot();
            returnPitch = player.getXRot();
            oldSlot = player.getInventory().getItem(1).copy();
            client.setScreen(null);
            client.options.setCameraType(CameraType.FIRST_PERSON);
            player.getInventory().selected = 0;
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                var level = sp.serverLevel();
                for (int x = -3; x <= 3; x++) for (int z = -1; z < 26; z++)
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                // A distant wool target gives both projectiles a few real frames to be observed.
                for (int x = -3; x <= 3; x++) for (int y = 0; y < 4; y++)
                    level.setBlockAndUpdate(STAGE.offset(x, y, 24), Blocks.WHITE_WOOL.defaultBlockState());
                sp.setGameMode(GameType.SURVIVAL);
                var base = Vec3.atBottomCenterOf(STAGE);
                sp.teleportTo(level, base.x, base.y, base.z, 0, 0);
                LegacyMetalPpeGameTests.wear(sp, RemnantPpeGameTests.ranger());
                sp.getInventory().selected = 0;
                sp.getInventory().setItem(0, new ItemStack(ModItems.GUN_PA_RANGED.get()));
                sp.getInventory().setItem(1, new ItemStack(NcrRocketAmmo.HE.item(), 2));
                sp.inventoryMenu.broadcastFullState();
            });
            phase++;
        } else if (phase == 1 && NcrRanged.canFire(player) && player.distanceToSqr(Vec3.atBottomCenterOf(STAGE)) < 1
                && player.getInventory().getItem(1).getCount() == 2) {
            KeyMapping.click(client.options.keyAttack.getKey());
            shotAt = ticks;
            phase++;
        } else if (phase == 2 && player.getInventory().getItem(1).getCount() == 1 && visible(client, true)) {
            grab = true;
            phase++;
        } else if (phase == 3 && ticks >= shotAt + 18 && CAPTURED.get()) {
            KeyMapping.click(client.options.keyUse.getKey());
            phase++;
        } else if (phase == 4 && player.getInventory().getItem(1).isEmpty() && visible(client, false)) {
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                for (var rocket : sp.serverLevel().getEntitiesOfClass(NcrRocketEntity.class, area())) rocket.discard();
                sp.getInventory().setItem(0, ItemStack.EMPTY);
                sp.getInventory().setItem(1, oldSlot.copy());
                sp.inventoryMenu.broadcastFullState();
                sp.teleportTo(sp.serverLevel(), returnPos.x, returnPos.y, returnPos.z, returnYaw, returnPitch);
            });
            phase++;
        } else if (phase == 5 && player.getMainHandItem().isEmpty() && player.distanceToSqr(returnPos) < 2) {
            MainRegistry.LOGGER.info("HBM_NCR_ROCKET_CLIENT_PASS realKeys=2 ammoSync=true syncedModes=true legacyMesh=true recipesJei={}", jei);
            phase++;
        }
        return phase == 6;
    }

    private static AABB area() { return new AABB(STAGE).inflate(32); }

    private static boolean visible(Minecraft client, boolean guided) {
        return client.level.getEntitiesOfClass(NcrRocketEntity.class, area()).stream()
                .anyMatch(rocket -> rocket.guided() == guided && !rocket.isLingering());
    }
}
