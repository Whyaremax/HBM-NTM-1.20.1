package com.hbm_m.gametest;

import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.compat.jei.HbmJeiPlugin;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.RemnantArmor;
import com.hbm_m.powerarmor.RemnantMelee;
import com.hbm_m.powerarmor.render.RemnantMeleeClient;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;

final class RemnantMeleeClientSmoke {
    private static final BlockPos STAGE = new BlockPos(8, 246, -117);
    private static final AtomicInteger IMAGES = new AtomicInteger();
    private static int phase, ticks;
    private static volatile int dummyId;
    private static String screenshot;
    private static Vec3 returnPosition;
    private static float returnYaw, returnPitch;

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.RenderTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END || screenshot == null) return;
            var client = Minecraft.getInstance();
            Screenshot.grab(client.gameDirectory, screenshot, client.getMainRenderTarget(), ignored -> IMAGES.incrementAndGet());
            screenshot = null;
        });
    }

    static boolean verify(Minecraft client) {
        if (phase == 9) return true;
        if (++ticks > 400) throw new AssertionError("Remnant melee client timed out at phase=" + phase
                + " frames=" + RemnantMeleeClient.smokeArmFrames + " ack=" + RemnantMeleeClient.smokeAccepted);
        var p = client.player;
        var server = client.getSingleplayerServer();
        var uuid = p.getUUID();
        boolean jei = ModList.get().isLoaded("jei");
        if (phase == 0) {
            if (jei && !HbmJeiPlugin.verifyArmorRecipes(List.of(ModItems.GUN_PA_MELEE.get()), "armor")) return false;
            var controller = new ItemStack(ModItems.GUN_PA_MELEE.get());
            var itemModel = client.getItemRenderer().getItemModelShaper().getItemModel(controller);
            if (!(itemModel instanceof AbstractMultipartBakedModel)) throw new AssertionError("Controller has no modeled original arms");
            returnPosition = p.position();
            returnYaw = p.getYRot(); returnPitch = p.getXRot();
            client.setScreen(null);
            client.options.setCameraType(CameraType.FIRST_PERSON);
            p.getInventory().selected = 0;
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                var level = sp.serverLevel();
                for (int x = -2; x <= 2; x++) for (int z = -1; z <= 5; z++)
                    level.setBlockAndUpdate(STAGE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
                sp.setGameMode(GameType.SURVIVAL);
                Vec3 base = Vec3.atBottomCenterOf(STAGE);
                sp.teleportTo(level, base.x, base.y, base.z, 0, 15);
                sp.removeAllEffects();
                LegacyMetalPpeGameTests.wear(sp, RemnantPpeGameTests.remnants());
                sp.getInventory().selected = 0;
                sp.setItemInHand(InteractionHand.MAIN_HAND, controller.copy());
                sp.inventoryMenu.broadcastFullState();
                var pig = EntityType.PIG.create(level);
                if (pig == null) throw new AssertionError("Could not create melee dummy");
                pig.moveTo(base.x, base.y, base.z + 2.4, 180, 0);
                pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
                pig.setHealth(80);
                pig.setNoAi(true);
                pig.setNoGravity(true);
                level.addFreshEntity(pig);
                dummyId = pig.getId();
            });
            phase++;
        } else if (phase == 1 && RemnantMelee.suit(p) == RemnantArmor.Suit.REMNANTS
                && RemnantMeleeClient.smokeArmFrames > 0 && p.distanceToSqr(Vec3.atBottomCenterOf(STAGE)) < 1
                && p.level().getEntity(dummyId) instanceof Pig pig && pig.getHealth() == 80F) {
            client.options.keyAttack.setDown(true);
            KeyMapping.click(client.options.keyAttack.getKey());
            phase++;
        } else if (phase == 2 && RemnantMeleeClient.smokeAccepted == 1 && RemnantMeleeClient.smokePunchFrames > 0
                && p.level().getEntity(dummyId) instanceof Pig pig && pig.getHealth() <= 65F) {
            screenshot = "hbm-remnants-melee-punch.png";
            phase++;
        } else if (phase == 3 && IMAGES.get() == 1 && RemnantMeleeClient.smokeAccepted == 2
                && p.level().getEntity(dummyId) instanceof Pig pig && pig.getHealth() == 20F) {
            client.options.keyAttack.setDown(false);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                LegacyMetalPpeGameTests.wear(sp, RemnantPpeGameTests.ranger());
                sp.inventoryMenu.broadcastFullState();
                if (sp.serverLevel().getEntity(dummyId) instanceof Pig dummy) dummy.setHealth(50F);
            });
            phase++;
        } else if (phase == 4 && RemnantMelee.suit(p) == RemnantArmor.Suit.NCR_RANGER && ticks % 20 == 0
                && p.level().getEntity(dummyId) instanceof Pig pig && pig.getHealth() == 50F) {
            // After the first animation finishes, exercise a distinct input and attack.
            KeyMapping.click(client.options.keyUse.getKey());
            phase++;
        } else if (phase == 5) {
            if (RemnantMeleeClient.smokeAccepted == 2 && ticks % 20 == 0) KeyMapping.click(client.options.keyUse.getKey());
            if (RemnantMeleeClient.smokeAccepted == 3 && RemnantMeleeClient.smokeSweepFrames > 0
                    && p.level().getEntity(dummyId) instanceof Pig pig && pig.getHealth() == 15F) {
                screenshot = "hbm-ncr-melee-sweep.png";
                phase++;
            }
        } else if (phase == 6 && IMAGES.get() == 2) {
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(uuid);
                sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                sp.inventoryMenu.broadcastFullState();
                if (sp.serverLevel().getEntity(dummyId) instanceof Pig pig) pig.discard();
                sp.teleportTo(sp.serverLevel(), returnPosition.x, returnPosition.y, returnPosition.z, returnYaw, returnPitch);
            });
            phase++;
        } else if (phase == 7 && p.getMainHandItem().isEmpty() && p.distanceToSqr(returnPosition) < 2) {
            MainRegistry.LOGGER.info("HBM_REMNANT_MELEE_CLIENT_PASS realKeys=true serverHits=true modes=2 firstPersonMeshes=true heldRepeats=true jei={}", jei);
            phase = 9;
        }
        return phase == 9;
    }
}
