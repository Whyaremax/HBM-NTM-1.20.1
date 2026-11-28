package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.PlayerHandler;
import com.hbm_m.recipe.CyclotronRecipes;
import com.hbm_m.util.ContaminationUtil;
import com.hbm_m.util.ContaminationUtil.ContaminationType;
import com.hbm_m.util.ContaminationUtil.HazardType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe_transplant")
@PrefixGameTestTemplate(false)
public final class RadiationPreventionGameTests {
    @GameTest(template = "empty", batch = "radiation_prevention")
    public static void originalIodineAndRadXRecipesUseRealMaterials(GameTestHelper h) {
        var iodine = new ItemStack(ModItems.getPowder(ModIngots.IODINE).get());
        var fluorite = new ItemStack(ModItems.FLUORITE.get());
        var coal = new ItemStack(ModItems.getPowders(ModPowders.COAL).get());
        var iodinePills = WatzProgressionGameTests.craft(h, "armor/pill_iodine", List.of(iodine, fluorite));
        var radx = WatzProgressionGameTests.craft(h, "armor/radx", List.of(coal, coal, fluorite));
        h.assertTrue(iodinePills.is(ModItems.PILL_IODINE.get()) && iodinePills.getCount() == 8
                        && radx.is(ModItems.RADX.get()) && radx.getCount() == 1,
                "HBM-only input materials no longer craft the original pill counts");
        h.succeed();
    }

    @GameTest(templateNamespace = "hbm_m_audit", template = "empty", batch = "radiation_source_chain")
    public static void cyclotronHasARegisteredRenewableIodineChain(GameTestHelper h) {
        var copperParticle = new ItemStack(ModItems.PART_COPPER.get());
        var coal = new ItemStack(ModItems.getPowders(ModPowders.COAL).get());
        var bromide = CyclotronRecipes.getOutput(copperParticle, coal);
        h.assertTrue(bromide != null && bromide.output().is(ModItems.getPowder(ModIngots.BROMINE).get()),
                "The Cyclotron could not produce the registered bromide powder from copper particle and coal dust");
        var iodine = CyclotronRecipes.getOutput(copperParticle, bromide.output());
        h.assertTrue(iodine != null && iodine.output().is(ModItems.getPowder(ModIngots.IODINE).get()),
                "The Cyclotron could not turn bromide powder into iodine powder");
        MainRegistry.LOGGER.info("HBM_IODINE_CYCLOTRON_PASS coalToBromide=true bromideToIodine=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radiation_prevention")
    public static void sioxClearsOnlyAsbestosBuildup(GameTestHelper h) {
        var coal = new ItemStack(ModItems.getPowders(ModPowders.COAL).get());
        var asbestos = new ItemStack(ModItems.getPowder(ModIngots.ASBESTOS).get());
        var bismuth = new ItemStack(ModItems.NUGGET_BISMUTH.get());
        var pills = WatzProgressionGameTests.craft(h, "armor/siox", List.of(coal, asbestos, bismuth));
        h.assertTrue(pills.is(ModItems.SIOX.get()) && pills.getCount() == 8, "Original SiOX recipe failed");
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setGameMode(GameType.SURVIVAL);
        var config = ModClothConfig.get();
        boolean before = config.enableAirborneAsbestos;
        try {
            config.enableAirborneAsbestos = true;
            HbmLivingProps.setAsbestos(p, 100);
            PlayerHandler.setPlayerRads(p, 30F);
            p.addEffect(new MobEffectInstance(ModEffects.ASBESTOS_CANCER.get(), 200));
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            consume(h, p, ModItems.SIOX.get());
            h.assertTrue(HbmLivingProps.getAsbestos(p) == 0 && PlayerHandler.getPlayerRads(p) == 30F
                            && p.hasEffect(ModEffects.ASBESTOS_CANCER.get()) && p.hasEffect(MobEffects.POISON),
                    "SiOX did not clear exposure, or also cleared existing dose/effects");
            config.enableAirborneAsbestos = false;
            var held = p.getItemInHand(InteractionHand.MAIN_HAND);
            h.assertTrue(held.use(h.getLevel(), p, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL
                            && held.getCount() == 1, "SiOX was consumed with asbestos exposure disabled");
        } finally {
            config.enableAirborneAsbestos = before;
            PlayerHandler.setPlayerRads(p, 0F);
            p.discard();
        }
        MainRegistry.LOGGER.info("HBM_SIOX_PASS exactBill=true clearedExposure=true noOtherEffects=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "radiation_prevention")
    public static void pillsShieldFutureExposureButDoNotTreatDoseOrBypass(GameTestHelper h) {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setGameMode(GameType.SURVIVAL);
        p.tickCount = 400; // Past the existing join grace period.
        var config = ModClothConfig.get();
        boolean original = config.enableRadiation;
        try {
            config.enableRadiation = true;
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
            PlayerHandler.setPlayerRads(p, 100F);
            consume(h, p, ModItems.PILL_IODINE.get());
            var iodine = p.getEffect(ModEffects.IODINE.get());
            h.assertTrue(iodine != null && iodine.getDuration() == 1_800 && p.hasEffect(MobEffects.POISON)
                            && PlayerHandler.getPlayerRads(p) == 100F,
                    "Iodine did not install its future-only buff, or acted as a general cure");
            checkDose(h, p, ContaminationType.CREATIVE, 100F, 79.4F);
            checkDose(h, p, ContaminationType.RAD_BYPASS, 20F, 20F);

            float treated = PlayerHandler.getPlayerRads(p);
            consume(h, p, ModItems.RADX.get());
            var radx = p.getEffect(ModEffects.RADX.get());
            h.assertTrue(radx != null && radx.getDuration() == 3_600 && PlayerHandler.getPlayerRads(p) == treated,
                    "Rad-X changed existing dose or did not restore the 3-minute status");
            var restored = MobEffectInstance.load(radx.save(new CompoundTag()));
            h.assertTrue(restored != null && restored.getEffect() == ModEffects.RADX.get()
                            && restored.getDuration() == radx.getDuration(), "Rad-X cannot survive vanilla effect serialization");
            checkDose(h, p, ContaminationType.CREATIVE, 100F, 63.1F);
            checkDose(h, p, ContaminationType.RAD_BYPASS, 20F, 20F);

            var helmet = new ItemStack(ModItems.HAZMAT_HELMET.get());
            p.setItemSlot(EquipmentSlot.HEAD, helmet);
            double shield = HazmatRegistry.getResistance(helmet) + .2D;
            checkDose(h, p, ContaminationType.CREATIVE, 100F, Math.round(1_000 * Math.pow(10, -shield)) / 10F);
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            float beforeTreatment = PlayerHandler.getPlayerRads(p);
            ModEffects.RADAWAY.get().applyEffectTick(p, 0);
            h.assertTrue(PlayerHandler.getPlayerRads(p) < beforeTreatment && p.hasEffect(ModEffects.RADX.get()),
                    "RadAway stopped treating dose while Rad-X was active");

            p.removeEffect(ModEffects.RADX.get());
            p.removeEffect(ModEffects.IODINE.get());
            checkDose(h, p, ContaminationType.CREATIVE, 100F, 100F);
            config.enableRadiation = false;
            var held = new ItemStack(ModItems.PILL_IODINE.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, held);
            var response = held.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(response.getResult() == InteractionResult.FAIL && held.getCount() == 1
                            && !p.hasEffect(ModEffects.IODINE.get()),
                    "Pill consumption was not disabled along with server radiation");
            checkDose(h, p, ContaminationType.CREATIVE, 100F, 0F);
            h.assertTrue(HbmLivingProps.getDigamma(p) == 0F, "These medicines modified the unrelated Digamma system");
        } finally {
            config.enableRadiation = original;
            PlayerHandler.setPlayerRads(p, 0);
            p.discard();
        }
        MainRegistry.LOGGER.info("HBM_RADIATION_PREVENTION_PASS iodine=90s radx=180s doseRetained=true bypassUnchanged=true");
        h.succeed();
    }

    private static void consume(GameTestHelper h, Player player, Item item) {
        var held = new ItemStack(item, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.assertTrue(held.use(h.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                        && player.getUseItem() == held && held.getCount() == 2,
                "The pill did not honor the normal use animation");
        var result = held.finishUsingItem(h.getLevel(), player);
        player.stopUsingItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, result);
        h.assertTrue(result.is(item) && result.getCount() == 1, "Pill use did not spend exactly one");
    }

    private static void checkDose(GameTestHelper h, Player p, ContaminationType type, float incoming, float expected) {
        float before = PlayerHandler.getPlayerRads(p);
        ContaminationUtil.contaminate(p, HazardType.RADIATION, type, incoming);
        float absorbed = PlayerHandler.getPlayerRads(p) - before;
        h.assertTrue(Math.abs(absorbed - expected) < .06F, type + " dose was " + absorbed + " rather than " + expected);
    }
}
