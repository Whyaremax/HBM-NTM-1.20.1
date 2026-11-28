package com.hbm_m.gametest;

import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import com.hbm_m.powerarmor.DntRocketFlight;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.util.ArmorUtil;
import com.hbm_m.util.ContaminationUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class DntPoweredGameTests {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final long CHARGE = 1_000_000L;
    private DntPoweredGameTests() {}

    @GameTest(template = "empty", batch = "dnt_powered_shield")
    public static void dntSealsAndBlocksOrdinaryHitsButPaysForBlastLeakage(GameTestHelper h) throws Exception {
        var wearer = wearer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        attacker.setNoAi(true);
        try {
            equip(wearer, CHARGE);
            var armor = (DNTArmor) wearer.getItemBySlot(EquipmentSlot.CHEST).getItem();
            int totalProtection = 0;
            for (var slot : SLOTS) {
                var stack = wearer.getItemBySlot(slot);
                var piece = (DNTArmor) stack.getItem();
                totalProtection += piece.getDefense();
                h.assertTrue(piece.getMaterial().getRepairIngredient().test(new ItemStack(ModItems.PLATE_ARMOR_DNT.get())),
                        "Nano suit repairs still consume the placeholder material");
                piece.onArmorTick(stack, h.getLevel(), wearer);
                h.assertTrue(piece.getCharge(stack) == CHARGE - 115, "Original per-piece idle drain changed");
            }
            h.assertTrue(totalProtection == 20 && close(HazmatRegistry.getResistance(wearer), 5F)
                            && close(ContaminationUtil.calculateRadiationMod(wearer), 1e-5)
                            && ArmorUtil.checkForDigamma(wearer) && !ArmorUtil.checkForDigamma2(wearer)
                            && ArmorUtil.checkForHazmat(wearer) && ArmorUtil.checkAsbestosChestProtection(wearer)
                            && RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS) && RespiratorItem.blockGlare(wearer),
                    "DNT material, radiation or charged air seal is wrong");
            h.assertTrue(wearer.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 9
                            && wearer.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 7
                            && wearer.getEffect(MobEffects.JUMP).getAmplifier() == 2
                            && !wearer.hasEffect(MobEffects.MOVEMENT_SPEED), "Original Strength X, Haste VIII or Jump III is missing");
            h.assertTrue(PowerArmorClientState.canUseThermal(wearer) && PowerArmorClientState.canUseVats(wearer),
                    "Existing powered optics stopped recognizing DNT");
            var speed = wearer.getAttribute(Attributes.MOVEMENT_SPEED);
            wearer.setSprinting(true);
            double vanillaSprint = speed.getValue();
            DNTArmor.updateSprint(wearer);
            h.assertTrue(close(speed.getValue() - vanillaSprint, .25 * 1.3), "Original sprint-only addition did not stack with vanilla sprint");
            wearer.setSprinting(false);
            DNTArmor.updateSprint(wearer);
            h.assertTrue(close(speed.getValue(), speed.getBaseValue()), "Stopping left the sprint modifier installed");

            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, wearer) : null;
            h.assertTrue(!firstAid || limbs != null, "Real First Aid limb model is absent");
            float before = limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            h.assertTrue(!wearer.hurt(wearer.damageSources().mobAttack(attacker), 20)
                            && !wearer.hurt(wearer.damageSources().magic(), 20)
                            && close(before, limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs)),
                    "An ordinary or armor-bypassing magic hit escaped the powered shield");
            var fall = new LivingFallEvent(wearer, 18, 1);
            PowerArmorHandlers.onLivingFall(fall);
            var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
            h.assertTrue(fall.isCanceled() && armor.getCharge(chest) == CHARGE - 115,
                    "Immune hits or falls spent impact power instead of only idle power");

            var blast = new LivingHurtEvent(wearer, ModDamageSources.nuclearBlast(h.getLevel()), 11_000);
            PowerArmorHandlers.onLivingHurt(blast);
            h.assertTrue(close(blast.getAmount(), 11) && armor.getCharge(chest) == CHARGE - 115 - 200_000,
                    "Legacy nuclear blast leak fraction or post-shield energy debit is wrong");
            wearer.invulnerableTime = 0;
            wearer.hurt(wearer.damageSources().explosion(null, (Entity) null), 4_000);
            float afterBlast = limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            h.assertTrue(before > afterBlast && before - afterBlast <= 4.01F && wearer.isAlive(),
                    "A real blast didn't deliver only the attenuated damage to health/limbs: " + (before - afterBlast));

            var administrative = new LivingHurtEvent(wearer, wearer.damageSources().genericKill(), 52);
            PowerArmorHandlers.onLivingHurt(administrative);
            h.assertTrue(administrative.getAmount() == 52, "A powered suit intercepted administrative damage");
            var digammaType = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(com.hbm_m.damagesource.ModDamageTypes.DIGAMMA);
            var digamma = new LivingHurtEvent(wearer, new net.minecraft.world.damagesource.DamageSource(digammaType), 5);
            PowerArmorHandlers.onLivingHurt(digamma);
            h.assertTrue(digamma.getAmount() == 5, "A charged suit made advanced digamma recovery meaningless");
            wearer.setSprinting(true);
            DNTArmor.updateSprint(wearer);
            var boots = wearer.getItemBySlot(EquipmentSlot.FEET);
            ((DNTArmor) boots.getItem()).setCharge(boots, 0);
            DNTArmor.updateSprint(wearer);
            wearer.invulnerableTime = 0;
            // First Aid can route a larger hit into a single vital limb; keep the cutoff probe nonlethal.
            wearer.hurt(wearer.damageSources().mobAttack(attacker), 2);
            h.assertTrue((limbs == null ? wearer.getHealth() : ArmorGameTests.totalLimbHealth(limbs)) < afterBlast
                            && !RespiratorItem.blockExposure(wearer, Protection.LUNG_GAS)
                            && !PowerArmorClientState.canUseThermal(wearer)
                            && close(speed.getValue(), vanillaSprint)
                            && close(HazmatRegistry.getResistance(wearer), 5F),
                    "A dead boot battery retained active bonuses or removed passive shielding");
            MainRegistry.LOGGER.info("HBM_DNT_POWERED_SHIELD_PASS originalStats=true passive5=true blastFraction=.001 validLimbDamage={} zeroPowerRevokes=true", firstAid);
            h.succeed();
        } finally {
            attacker.discard();
            h.getLevel().removePlayerImmediately(wearer, Entity.RemovalReason.DISCARDED);
        }
    }

    @GameTest(template = "empty", batch = "dnt_rocket_intent", timeoutTicks = 50)
    public static void rocketBootsHoverCrouchAndRejectStaleOrMixedInput(GameTestHelper h) {
        var player = wearer(h, h.absolutePos(new BlockPos(2, 1, 2)).atY(237));
        equip(player, CHARGE);
        player.setNoGravity(true);
        player.setOnGround(false);
        player.setYRot(0);
        player.setXRot(0);
        player.fallDistance = 12;
        DntRocketFlight.acceptInput(player, true, true, 0);
        h.assertTrue(DntRocketFlight.tick(player) && close(player.getDeltaMovement().y, .2) && player.fallDistance == 0,
                "Fresh hold did not deliver original boost and fall reset");
        player.setDeltaMovement(.2, -1.4, .1);
        DntRocketFlight.acceptInput(player, true, false, 1);
        h.assertTrue(DntRocketFlight.tick(player) && close(player.getDeltaMovement().y, -1)
                        && close(player.getDeltaMovement().z, .355), "Automatic hover did not brake and steer forwards");
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0, -.25, 0);
        DntRocketFlight.acceptInput(player, false, false, 1);
        h.assertTrue(DntRocketFlight.tick(player) && close(player.getDeltaMovement().y, -.35),
                "Crouch did not permit a faster descent even with the boots toggled off");
        player.setShiftKeyDown(false);
        DntRocketFlight.acceptInput(player, false, true, 0);
        h.assertFalse(DntRocketFlight.tick(player), "Disabled boots kept the hover active");
        var below = player.blockPosition().below();
        h.getLevel().setBlockAndUpdate(below, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        player.setDeltaMovement(0, -.05, 0);
        DntRocketFlight.acceptInput(player, true, false, 0);
        h.assertFalse(DntRocketFlight.tick(player) || !close(player.getDeltaMovement().y, -.05),
                "Hover kept the boots from settling onto a solid floor");
        h.getLevel().removeBlock(below, false);

        h.runAfterDelay(2, () -> {
            // The first real tick establishes edge position; no client supplies these coordinates.
            DntRocketFlight.acceptInput(player, true, true, 0);
            player.setPos(player.position().add(0, 5, 0));
            h.assertFalse(DntRocketFlight.tick(player), "A teleport left the last flight command armed");
            DntRocketFlight.acceptInput(player, true, true, 2);
            h.assertFalse(DntRocketFlight.tick(player), "An impossible movement intent was accepted");
            DntRocketFlight.acceptInput(player, true, true, 0);
            h.assertTrue(DntRocketFlight.tick(player), "A valid reconnect to the input stream did not start thrust");
        });
        h.runAfterDelay(DntRocketFlight.INTENT_TICKS + 3, () -> {
            try {
                h.assertFalse(DntRocketFlight.tick(player), "A lost release packet allowed indefinite flight");
                DntRocketFlight.acceptInput(player, true, true, 0);
                var boots = player.getItemBySlot(EquipmentSlot.FEET);
                ((DNTArmor) boots.getItem()).setCharge(boots, 0);
                h.assertFalse(DntRocketFlight.tick(player), "Drained boots permitted thrust");
                ((DNTArmor) boots.getItem()).setCharge(boots, CHARGE);
                h.assertFalse(DntRocketFlight.tick(player), "Charging resumed old thrust without a new signal");
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                DntRocketFlight.acceptInput(player, true, true, 0);
                h.assertFalse(DntRocketFlight.tick(player), "Mixed boots accepted a new flight command");
                MainRegistry.LOGGER.info("HBM_DNT_ROCKET_INTENT_PASS boost=true steer=true hover=true crouch=true lostReleaseSafe=true noMixedOrDepletedFlight=true");
                h.succeed();
            } finally {
                DntRocketFlight.stop(player);
                h.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            }
        });
    }

    static void equip(ServerPlayer player, long charge) {
        var set = List.of(ModItems.DNT_HELMET.get(), ModItems.DNT_CHESTPLATE.get(), ModItems.DNT_LEGGINGS.get(), ModItems.DNT_BOOTS.get());
        for (int i = 0; i < SLOTS.length; i++) {
            var stack = new ItemStack(set.get(i));
            ((DNTArmor) stack.getItem()).setCharge(stack, charge);
            player.setItemSlot(SLOTS[i], stack);
        }
    }

    private static ServerPlayer wearer(GameTestHelper h, BlockPos at) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, at);
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        return player;
    }

    private static boolean close(double a, double b) { return Math.abs(a - b) < 1e-5; }
}
