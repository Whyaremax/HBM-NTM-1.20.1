package com.hbm_m.powerarmor.render;

import com.hbm_m.client.model.AbstractMultipartBakedModel;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.network.NcrRangedInputPacket;
import com.hbm_m.network.RemnantMeleeInputPacket;
import com.hbm_m.powerarmor.NcrRanged;
import com.hbm_m.powerarmor.RemnantArmor.Suit;
import com.hbm_m.powerarmor.RemnantMelee;
import com.hbm_m.powerarmor.RemnantMelee.Move;
import com.hbm_m.powerarmor.layer.AbstractObjArmorLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RefStrings.MODID, value = Dist.CLIENT)
public final class RemnantMeleeClient {
    private static final ModelResourceLocation REMNANT_MODEL = new ModelResourceLocation(RefStrings.resourceLocation("rpa_armor"), "inventory");
    private static final ModelResourceLocation RANGER_MODEL = new ModelResourceLocation(RefStrings.resourceLocation("ncrpa_armor"), "inventory");
    private static final boolean VERIFY = Boolean.getBoolean("hbm_m.clientSmoke");
    private static LocalPlayer owner;
    private static Move active;
    private static long started, repeatAt;
    private static boolean attackLatch, useLatch, rocketAttackLatch, rocketUseLatch;
    public static int smokeArmFrames, smokePunchFrames, smokeSweepFrames, smokeAccepted;

    private RemnantMeleeClient() {}

    @SubscribeEvent public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND || (!event.isAttack() && !event.isUseItem())) return;
        if (player.getMainHandItem().is(ModItems.GUN_PA_RANGED.get())) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (client.screen == null && NcrRanged.canFire(player)) {
                if (event.isAttack() && !rocketAttackLatch) {
                    rocketAttackLatch = true;
                    NcrRangedInputPacket.send(true);
                } else if (event.isUseItem() && !rocketUseLatch) {
                    rocketUseLatch = true;
                    NcrRangedInputPacket.send(false);
                }
            }
            return;
        }
        if (!player.getMainHandItem().is(ModItems.GUN_PA_MELEE.get())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (client.screen != null || RemnantMelee.suit(player) == null) return;
        if (event.isAttack() && !attackLatch) {
            attackLatch = true;
            repeatAt = player.level().getGameTime() + Move.PUNCH.duration;
            RemnantMeleeInputPacket.send(false);
        } else if (event.isUseItem() && !useLatch) {
            useLatch = true;
            RemnantMeleeInputPacket.send(true);
        }
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        var player = client.player;
        if (owner != player) {
            owner = player;
            active = null;
            attackLatch = useLatch = rocketAttackLatch = rocketUseLatch = false;
        }
        if (!client.options.keyAttack.isDown()) attackLatch = rocketAttackLatch = false;
        if (!client.options.keyUse.isDown()) useLatch = rocketUseLatch = false;
        var suit = RemnantMelee.suit(player);
        if (suit == null || client.screen != null) {
            active = null;
            return;
        }
        long now = player.level().getGameTime();
        if (active != null && (now < started || now - started >= active.duration)) active = null;
        if (suit == Suit.REMNANTS && attackLatch && client.options.keyAttack.isDown() && now >= repeatAt && active == null) {
            repeatAt = now + Move.PUNCH.duration;
            RemnantMeleeInputPacket.send(false);
        }
    }

    public static void acceptMotion(Move move) {
        var player = Minecraft.getInstance().player;
        var suit = RemnantMelee.suit(player);
        if (suit == null || move.ranger() != (suit == Suit.NCR_RANGER)) return;
        owner = player;
        active = move;
        started = player.level().getGameTime();
        repeatAt = started + move.duration;
        if (VERIFY) smokeAccepted++;
    }

    @SubscribeEvent public static void drawHands(RenderHandEvent event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        var suit = RemnantMelee.suit(player);
        if (suit == null || client.getCameraEntity() != player) return;
        if (event.getHand() == InteractionHand.OFF_HAND) { event.setCanceled(true); return; }
        if (!event.getItemStack().is(ModItems.GUN_PA_MELEE.get())) return;
        boolean ranger = suit == Suit.NCR_RANGER;
        if (!(client.getModelManager().getModel(ranger ? RANGER_MODEL : REMNANT_MODEL) instanceof AbstractMultipartBakedModel model)
                || model.getPart("LeftArm") == null || model.getPart("RightArm") == null) return;
        event.setCanceled(true);
        float age = active == null ? -1 : (player.level().getGameTime() - started) + event.getPartialTick();
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, -.32 - .44 * event.getEquipProgress(), -1.36);
        pose.scale(.107F, -.107F, -.107F);
        drawArm(event, model, pose, false, ranger, age);
        drawArm(event, model, pose, true, ranger, age);
        pose.popPose();
        if (VERIFY) {
            smokeArmFrames++;
            if (active == Move.PUNCH && age >= 0 && age < active.duration) smokePunchFrames++;
            if (active == Move.SWEEP && age >= 0 && age < active.duration) smokeSweepFrames++;
        }
    }

    private static void drawArm(RenderHandEvent event, AbstractMultipartBakedModel model, PoseStack pose, boolean right, boolean ranger, float age) {
        float sign = right ? -1F : 1F; // Original meshes' left arm is on positive X before the camera transform.
        float strike = 0, cross = 0, turn = 0, strong = 0;
        if (active != null && active.ranger() == ranger && age >= 0 && age < active.duration) {
            if (!active.heavy()) {
                int hit = right ? active.firstImpact : active.secondImpact;
                int other = right ? active.secondImpact : active.firstImpact;
                strike = pulse(age, hit, ranger ? 5 : 3, ranger ? 10 : 5);
                cross = pulse(age, other, ranger ? 5 : 3, ranger ? 10 : 5);
            } else {
                strong = pulse(age, active.firstImpact, ranger ? 3 : 3, ranger ? 12 : 7);
                turn = pulse(age, ranger ? 2 : 5, ranger ? 2 : 5, ranger ? 17 : 12);
            }
        }
        pose.pushPose();
        pose.translate(sign * (2 - 7 * strike + (ranger ? -2 : 2) * turn - 3 * strong), 3.4 * strong, 5 * strike + 5.5 * strong);
        pose.mulPose(Axis.XP.rotationDegrees(60 + (ranger ? 34 : -20) * cross - (ranger ? 52 : 7) * strong));
        pose.translate(sign * 5.8, 7.1, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(sign * ((ranger ? 78 : 60) * strike + (ranger ? 7 : 32) * strong)));
        pose.mulPose(Axis.YP.rotationDegrees(sign * (56 + 15 * strike + (ranger ? -77 : 42) * turn)));
        pose.translate(-sign * 5.8, -7.1, 0);
        AbstractObjArmorLayer.drawAtlasPart(pose, event.getMultiBufferSource(), model.getPart(right ? "RightArm" : "LeftArm"), event.getPackedLight());
        pose.popPose();
    }

    private static float pulse(float tick, int peak, int windup, int recovery) {
        float progress = tick <= peak ? (tick - peak + windup) / windup : (peak + recovery - tick) / recovery;
        return Mth.sin(Mth.clamp(progress, 0, 1) * Mth.HALF_PI);
    }
}
