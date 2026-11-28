package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ModArmorFSB;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.powerarmor.RemnantArmor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.hbm_m.gametest.LegacyMetalPpeGameTests.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class RemnantPpeGameTests {
    static List<Item> remnants() { return List.of(ModItems.RPA_HELMET.get(), ModItems.RPA_PLATE.get(), ModItems.RPA_LEGS.get(), ModItems.RPA_BOOTS.get()); }
    static List<Item> ranger() { return List.of(ModItems.NCRPA_HELMET.get(), ModItems.NCRPA_PLATE.get(), ModItems.NCRPA_LEGS.get(), ModItems.NCRPA_BOOTS.get()); }

    @GameTest(template = "empty", batch = "remnant_progression")
    public static void alexandriteLootAndLegendaryPartsCraftAllRemnantsArmor(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .containsKey(RefStrings.resourceLocation("ore_alexandrite_placed")), "Alexandrite's natural placed feature is missing");
        var at = new BlockPos(1, 1, 1);
        h.setBlock(at, ModBlocks.ORE_ALEXANDRITE.get());
        var ore = h.getBlockState(at);
        var diamond = new ItemStack(Items.DIAMOND_PICKAXE);
        h.assertTrue(ore.is(BlockTags.MINEABLE_WITH_PICKAXE) && ore.is(BlockTags.NEEDS_DIAMOND_TOOL)
                && !new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore) && diamond.isCorrectToolForDrops(ore),
                "Natural Alexandrite has the wrong harvest tier");
        var natural = Block.getDrops(ore, level, h.absolutePos(at), null, null, diamond);
        h.assertTrue(natural.size() == 1 && natural.get(0).is(ModItems.GEM_ALEXANDRITE.get()) && natural.get(0).getCount() == 1,
                "Alexandrite ore did not yield a gem");
        var fortune = diamond.copy(); fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
        for (int i = 0; i < 32; i++) {
            int gems = Block.getDrops(ore, level, h.absolutePos(at), null, null, fortune).stream().mapToInt(ItemStack::getCount).sum();
            h.assertTrue(gems >= 1 && gems <= 2, "Fortune bypassed the original two-gem cap");
        }
        var silk = diamond.copy(); silk.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(Block.getDrops(ore, level, h.absolutePos(at), null, null, silk).get(0).is(ModBlocks.ORE_ALEXANDRITE.get().asItem()),
                "Silk Touch did not preserve the ore");

        var chain = ModItems.getIngot(ModIngots.CHAINSSTEEL).get();
        var bismuth = ModItems.getIngot(ModIngots.BISMUTH).get();
        var gem = natural.get(0);
        var parts = WatzProgressionGameTests.craft(h, "armor/parts_legendary_tier2",
                List.of(new ItemStack(chain), new ItemStack(bismuth), gem, gem));
        h.assertTrue(parts.is(ModItems.PARTS_LEGENDARY_TIER2.get()) && parts.getCount() == 1, "Original Tier 2 bill changed");
        var dismantled = WatzProgressionGameTests.craft(h, "armor/parts_legendary_from_tier2", List.of(parts));
        h.assertTrue(dismantled.is(ModItems.PARTS_LEGENDARY.get()) && dismantled.getCount() == 3, "Tier 2 decomposition changed");
        var inputs = Map.of('P', ModItems.PLATE_ARMOR_AJR.get(), 'K', ModItems.PLATE_KEVLAR.get(),
                'L', parts.getItem(), 'M', ModItems.MOTOR_DESH.get(), 'F', ModItems.GAS_MASK_FILTER_COMBO.get());
        String[] grids = {"KPKPLP F ", "P PMLMPKP", "MPMKLKP P", "KLKP P"};
        String[] suffix = {"helmet", "plate", "legs", "boots"};
        for (int i = 0; i < suffix.length; i++) {
            var bill = new ArrayList<ItemStack>();
            for (char key : grids[i].toCharArray()) bill.add(key == ' ' ? ItemStack.EMPTY : new ItemStack(inputs.get(key)));
            var piece = WatzProgressionGameTests.craft(h, "armor/rpa_" + suffix[i], bill);
            h.assertTrue(piece.is(remnants().get(i)) && piece.getItem() instanceof RemnantArmor armor && armor.getCharge(piece) == 0,
                    "The Remnants recipe produced the wrong or pre-charged piece");
        }
        MainRegistry.LOGGER.info("HBM_REMNANT_CRAFT_PASS deepGem=true fortuneCapped=true legendaryParts=true originalBills=4 uncharged=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remnant_protection")
    public static void remnantSuitsChargeAndProtectOnlyAsMatchingSets(GameTestHelper h) throws Exception {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(p);
        var mob = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 1, 3)); mob.setNoAi(true);
        try {
            var laser = new DamageSource(h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.LASER));
            var radiation = new DamageSource(h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.RADIATION));
            for (var set : List.of(remnants(), ranger())) {
                boolean ncr = set.equals(ranger());
                wear(p, set);
                h.assertTrue(!ModArmorFSB.hasFSBArmor(p), "Uncharged gear activated its full set");
                close(h, HazmatRegistry.getResistance(p), ncr ? 1.7F : 2F, "Passive legacy radiation shielding");
                for (var slot : SLOTS) {
                    var stack = p.getItemBySlot(slot);
                    var armor = (RemnantArmor) stack.getItem();
                    h.assertTrue(armor.getEquipmentSlot() == slot && armor.getMaxCharge(stack) == 2_500_000
                            && armor.getSpecs().consumption == 2_000 && armor.getSpecs().drain == 25 && !stack.isDamageableItem(),
                            "Wrong powered capacity, impact draw, equipment slot or durability");
                    var energy = stack.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
                    h.assertTrue(energy.receiveEnergy(50_000, true) == 10_000 && armor.getCharge(stack) == 0
                            && energy.receiveEnergy(50_000, false) == 10_000 && !energy.canExtract(), "FE charging contract changed");
                    armor.setCharge(stack, 500_000);
                    var restored = ItemStack.of(stack.save(new CompoundTag()));
                    h.assertTrue(armor.getCharge(restored) == 500_000 && restored.is(stack.getItem()), "Saved powered state or ID changed");
                    p.setItemSlot(slot, restored);
                }
                h.assertTrue(PowerArmorClientState.canUseVats(p) && RemnantArmor.hasRangerOptics(p) == ncr,
                        "Wrong optics or HUD for the powered set");
                for (var hazard : Protection.values()) h.assertTrue(RespiratorItem.blockExposure(p, hazard), "Charged suit did not seal");
                var chest = p.getItemBySlot(EquipmentSlot.CHEST);
                var item = (RemnantArmor) chest.getItem();
                item.onArmorTick(chest, h.getLevel(), p);
                h.assertTrue(item.getCharge(chest) == 499_975 && p.hasEffect(MobEffects.DAMAGE_BOOST)
                        && p.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 3, "Drain or Strength IV failed");
                expect(h, p, p.damageSources().mobAttack(mob), 40, 5.25F);
                h.assertTrue(item.getCharge(chest) == 479_975, "Powered impact did not spend energy");
                expect(h, p, p.damageSources().onFire(), 20, 1);
                expect(h, p, p.damageSources().explosion(mob, mob), 27, 9);
                expect(h, p, laser, 50, ncr ? 20F : 6.25F);
                expect(h, p, radiation, 50, 50);
                var fall = new LivingFallEvent(p, 9F, 1F);
                PowerArmorHandlers.onLivingFall(fall);
                h.assertTrue(fall.isCanceled(), "Powered hard-landing protection was not active");
                p.setItemSlot(EquipmentSlot.FEET, new ItemStack((ncr ? remnants() : ranger()).get(3)));
                ((RemnantArmor) p.getItemBySlot(EquipmentSlot.FEET).getItem()).setCharge(p.getItemBySlot(EquipmentSlot.FEET), 500_000);
                h.assertTrue(!ModArmorFSB.hasFSBArmorIgnoreCharge(p) && !PowerArmorClientState.canUseVats(p)
                        && !RespiratorItem.blockExposure(p, Protection.LUNG_GAS), "Mixed variants retained set bonuses");
                expect(h, p, laser, 50, 50);
                var mixedFall = new LivingFallEvent(p, 9F, 1F);
                PowerArmorHandlers.onLivingFall(mixedFall);
                h.assertFalse(mixedFall.isCanceled(), "Mixed suit granted free fall immunity");
                p.removeAllEffects();
            }
            wear(p, remnants());
            for (var stack : p.getArmorSlots()) ((RemnantArmor) stack.getItem()).setCharge(stack, 500_000);
            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", Player.class).invoke(null, p) : null;
            h.assertTrue(!firstAid || limbs != null, "No First Aid limb model");
            float before = limbs == null ? p.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            var source = p.damageSources().mobAttack(mob);
            float incoming = source.scalesWithDifficulty() ? switch (h.getLevel().getDifficulty()) {
                case PEACEFUL -> 0F;
                case EASY -> 31F;
                case NORMAL -> 60F;
                case HARD -> 90F;
            } : 60F;
            long expectedCharge = 500_000L - (long) Math.ceil(incoming / 4F) * 2_000;
            p.hurt(source, 60F);
            float after = limbs == null ? p.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            var chest = p.getItemBySlot(EquipmentSlot.CHEST);
            long remaining = ((RemnantArmor) chest.getItem()).getCharge(chest);
            h.assertTrue(after < before && remaining == expectedCharge,
                    "Real powered hit health: " + before + " -> " + after + "; charge: " + remaining + ", expected " + expectedCharge);
            MainRegistry.LOGGER.info("HBM_REMNANT_PPE_PASS firstAid={} paidFE=true savedCharge=true legacyDamage=true sealed=true mixedSafe=true", firstAid);
        } finally { p.discard(); mob.discard(); }
        h.succeed();
    }
}
