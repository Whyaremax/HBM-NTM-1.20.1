package com.hbm_m.gametest;

import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.EuphemiumArmorItem;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.util.ArmorUtil;
import com.hbm_m.util.ContaminationUtil;
import com.hbm_m.recipe.ExposureChamberProcess;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class EuphemiumArmorGameTests {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static List<Item> pieces() { return List.of(ModItems.EUPHEMIUM_HELMET.get(), ModItems.EUPHEMIUM_PLATE.get(),
            ModItems.EUPHEMIUM_LEGS.get(), ModItems.EUPHEMIUM_BOOTS.get()); }

    @GameTest(template = "empty", batch = "euphemium_armor_progression")
    public static void workingExposureChamberAndAssemblerSupplyTheOriginalFourArmorBills(GameTestHelper h) {
        var chamber = ExposureChamberGameTests.place(h, h.absolutePos(new BlockPos(3, 1, 4)).atY(196).south(81), Direction.NORTH);
        var ingot = ModItems.getIngot(ModIngots.EUPHEMIUM).get();
        var plutonium = ModItems.getIngot(ModIngots.PLUTONIUM).get();
        int ingots = 0;
        for (int batch = 0; batch < 5; batch++) {
            int count = batch < 4 ? 8 : 6;
            h.assertTrue(chamber.items().insertItem(CAPSULE, ExposureChamberProcess.Particle.DARK.capsule(), false).isEmpty()
                            && chamber.items().insertItem(FEED, new ItemStack(plutonium, count), false).isEmpty(), "Paid Dark Matter batch would not load");
            for (int tick = 0; tick < 200 * count; tick++) { chamber.addEnergy(10_000); chamber.tick(); }
            var output = chamber.items().extractItem(PRODUCT, 64, false);
            h.assertTrue(output.is(ingot) && output.getCount() == count && chamber.energy().getEnergyStored() == 0,
                    "Paid exposure yielded the wrong ingot or amount");
            ingots += output.getCount();
        }
        h.assertTrue(ingots == 38 && chamber.items().extractItem(SHELL, 64, false).getCount() == 5,
                "Full suit and watch did not start with the exact paid batch quantities");

        var watch = WatzProgressionGameTests.craft(h, "armor/watch", List.of(new ItemStack(Items.BLUE_DYE),
                new ItemStack(ModItems.BILLET_YHARONITE.get()), new ItemStack(Items.BLUE_DYE), new ItemStack(ingot),
                new ItemStack(Items.CLOCK), new ItemStack(ingot), new ItemStack(Items.BLUE_DYE),
                new ItemStack(ModItems.BILLET_YHARONITE.get()), new ItemStack(Items.BLUE_DYE)));
        h.assertTrue(watch.is(ModItems.WATCH.get()) && watch.getMaxStackSize() == 1 && watch.getRarity() == Rarity.EPIC,
                "Original Broken Pocket Watch bill, stack limit or rarity missing");
        ingots -= 2;
        Item plate = ModItems.PLATE_EUPHEMIUM.get();
        int plates = 0;
        while (ingots >= 3) {
            var result = WatzProgressionGameTests.assemble(h, "plate_euphemium_from_ingots", List.of(new ItemStack(ingot, 3)));
            h.assertTrue(result.is(plate) && result.getCount() == 2, "Working Assembler did not produce two paid plates");
            ingots -= 3;
            plates += result.getCount();
        }
        var p = new ItemStack(plate);
        var e = ItemStack.EMPTY;
        var crafted = List.of(
                WatzProgressionGameTests.craft(h, "armor/euphemium_helmet", List.of(p,p,p,p,e,p)),
                WatzProgressionGameTests.craft(h, "armor/euphemium_plate", List.of(p,watch,p,p,p,p,p,p,p)),
                WatzProgressionGameTests.craft(h, "armor/euphemium_legs", List.of(p,p,p,p,e,p,p,e,p)),
                WatzProgressionGameTests.craft(h, "armor/euphemium_boots", List.of(p,e,p,p,e,p)));
        h.assertTrue(plates == 24 && ingots == 0, "The exact original four suit bills could not be met with paid plate production");
        for (int index = 0; index < crafted.size(); index++) {
            var restored = ItemStack.of(crafted.get(index).save(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(restored.is(pieces().get(index)) && restored.getItem() instanceof EuphemiumArmorItem armor
                            && armor.getEquipmentSlot() == SLOTS[index] && restored.getRarity() == Rarity.EPIC,
                    "Crafted piece was not epic wearable armor after save/load: " + restored);
        }
        MainRegistry.LOGGER.info("HBM_EUPHEMIUM_CRAFT_PASS paidExposureIngots=38 assembledPlates=24 pocketWatch=true wearableRecipes=4");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "euphemium_protection")
    public static void nativeDamageAndFirstAidHonorTheCompleteSuitButNotOnePiece(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        zombie.setNoAi(true);
        try {
            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", Player.class).invoke(null, player) : null;
            h.assertTrue(!firstAid || limbs != null, "Real First Aid limb model missing");
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(pieces().get(0)));
            h.assertTrue(!EuphemiumArmorItem.wearsSet(player) && !ArmorUtil.checkForHaz2(player)
                            && HazmatRegistry.getResistance(player) == 2F && RespiratorItem.blockGlare(player),
                    "Helmet granted a full suit bonus or failed passive shielding");
            for (var hazard : Protection.values()) h.assertTrue(RespiratorItem.blockExposure(player, hazard), "Sealed helmet missed " + hazard);
            float start = health(player, limbs);
            player.hurt(player.damageSources().mobAttack(zombie), 3);
            h.assertTrue(health(player, limbs) < start, "A helmet alone canceled real combat damage");
            for (int index = 1; index < SLOTS.length; index++) player.setItemSlot(SLOTS[index], new ItemStack(pieces().get(index)));
            h.assertTrue(EuphemiumArmorItem.wearsSet(player) && ArmorUtil.checkForHazmat(player)
                            && ArmorUtil.checkForHaz2(player) && ArmorUtil.checkAsbestosChestProtection(player)
                            && HazmatRegistry.getResistance(player) == 10F
                            && Math.abs(ContaminationUtil.calculateRadiationMod(player) - 1e-10F) < 1e-14,
                    "Full suit seal or passive radiation shielding was incorrect");
            player.setDeltaMovement(.25, -1.5, .5);
            player.fallDistance = 32;
            player.getFoodData().setFoodLevel(4);
            player.getFoodData().setSaturation(0);
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            ((EuphemiumArmorItem) chest.getItem()).onArmorTick(chest, level, player);
            h.assertTrue(player.getDeltaMovement().y == -.25 && player.getDeltaMovement().x == .25 && player.fallDistance == 0
                            && player.getFoodData().getFoodLevel() == 20 && player.getFoodData().getSaturationLevel() == 20
                            && player.getEffect(MobEffects.REGENERATION).getAmplifier() == 127 && player.hasEffect(MobEffects.FIRE_RESISTANCE),
                    "Full suit did not brake, feed and apply its original healing and fire protection");
            var landing = new LivingFallEvent(player, 30, 1);
            PowerArmorHandlers.onLivingFall(landing);
            h.assertTrue(landing.isCanceled() && landing.getDamageMultiplier() == 0, "Complete suit took an ordinary fall");
            float full = health(player, limbs);
            player.invulnerableTime = 0;
            h.assertTrue(!player.hurt(player.damageSources().mobAttack(zombie), 100)
                            && !player.hurt(player.damageSources().magic(), 100)
                            && !player.hurt(ModDamageSources.nuclearBlast(level), 100)
                            && health(player, limbs) == full, "Damage escaped the full suit into health or real limbs");
            chest.hurtAndBreak(Integer.MAX_VALUE, player, ignored -> { throw new AssertionError("Indestructible armor broke"); });
            chest.setDamageValue(10_000);
            h.assertTrue(!chest.isEmpty() && chest.getDamageValue() == 0, "Armor generated wear");
            var digamma = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.DIGAMMA));
            h.assertTrue(!EuphemiumArmorItem.blocksHit(player, player.damageSources().genericKill())
                            && !EuphemiumArmorItem.blocksHit(player, player.damageSources().fellOutOfWorld())
                            && !EuphemiumArmorItem.blocksHit(player, digamma), "Suit incorrectly blocks deliberate bypass sources");
            player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(zombie), 2);
            h.assertTrue(health(player, limbs) < full && !ArmorUtil.checkForHazmat(player)
                            && RespiratorItem.blockExposure(player, Protection.MONOXIDE),
                    "Losing boots retained full immunity or broke the independent helmet seal");
            MainRegistry.LOGGER.info("HBM_EUPHEMIUM_PROTECTION_PASS firstAid={} setHitCanceled=true partialHitDelivered=true legacyShielding=10 indestructible=true", firstAid);
            h.succeed();
        } finally {
            zombie.discard();
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
    }

    private static float health(Player player, Object limbs) throws Exception {
        return limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
    }
}
