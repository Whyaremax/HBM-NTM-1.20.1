package com.hbm_m.gametest;

import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.item.protection.SchrabidiumArmorItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.util.ArmorUtil;
import com.hbm_m.util.ContaminationUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class LegacyMetalPpeGameTests {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static final String[] MATERIALS = {"cobalt", "starmetal", "schrabidium"};

    static List<List<Item>> sets() {
        return List.of(
                List.of(ModItems.COBALT_HELMET.get(), ModItems.COBALT_CHESTPLATE.get(), ModItems.COBALT_LEGGINGS.get(), ModItems.COBALT_BOOTS.get()),
                List.of(ModItems.STARMETAL_HELMET.get(), ModItems.STARMETAL_CHESTPLATE.get(), ModItems.STARMETAL_LEGGINGS.get(), ModItems.STARMETAL_BOOTS.get()),
                List.of(ModItems.SCHRABIDIUM_HELMET.get(), ModItems.SCHRABIDIUM_PLATE.get(), ModItems.SCHRABIDIUM_LEGS.get(), ModItems.SCHRABIDIUM_BOOTS.get()));
    }

    @GameTest(template = "empty", batch = "legacy_metal_armor_crafting")
    public static void originalCobaltStarmetalSchrabidiumUpgradeChain(GameTestHelper h) {
        var sets = sets();
        var ingots = List.of(ModItems.getIngot(ModIngots.COBALT).get(), ModItems.getIngot(ModIngots.STARMETAL).get(),
                ModItems.getIngot(ModIngots.SCHRABIDIUM).get());
        String[][] cobalt = {{"EEE", "E E"}, {"E E", "EEE", "EEE"}, {"EEE", "E E", "E E"}, {"E E", "E E"}};
        String[][] star = {{"EEE", "EBE"}, {"EBE", "EEE", "EEE"}, {"EEE", "EBE", "E E"}, {"E E", "EBE"}};
        String[][] schrab = {{"EEE", "EBE", " P "}, {"EBE", "EPE", "EEE"}, {"EEE", "EBE", "EPE"}, {"EPE", "EBE"}};
        var grids = List.of(cobalt, star, schrab);
        int[] baseDurability = {11, 16, 15, 13}, multipliers = {70, 150, 100}, defense = {3, 8, 6, 3}, enchant = {60, 100, 50};
        var prior = new ItemStack[4];
        int[] counts = new int[3];
        for (int tier = 0; tier < sets.size(); tier++) {
            var metal = ingots.get(tier);
            for (int slot = 0; slot < SLOTS.length; slot++) {
                var piece = sets.get(tier).get(slot);
                String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(piece).getPath();
                var bills = grid(grids.get(tier)[slot], Map.of('E', new ItemStack(metal), 'P',
                        new ItemStack(ModItems.PELLET_CHARGED.get()), 'B', tier == 0 ? ItemStack.EMPTY : prior[slot]));
                counts[tier] += (int) bills.stream().filter(stack -> stack.is(metal)).count();
                var crafted = WatzProgressionGameTests.craft(h, (tier == 2 ? "armor/" : "crafting/") + id, bills);
                crafted.setDamageValue(13);
                var restored = ItemStack.of(crafted.save(new CompoundTag()));
                h.assertTrue(restored.is(piece) && restored.getItem() instanceof ArmorItem armor
                                && armor.getEquipmentSlot() == SLOTS[slot] && armor.getDefense() == defense[slot]
                                && armor.getEnchantmentValue() == enchant[tier] && restored.getDamageValue() == 13
                                && restored.getMaxDamage() == baseDurability[slot] * multipliers[tier]
                                && armor.isValidRepairItem(restored, new ItemStack(ingots.get(tier))),
                        "Wrong armor, stats, repair, or saved wear: " + id);
                prior[slot] = restored;
            }
        }
        h.assertTrue(java.util.Arrays.equals(counts, new int[]{24, 24, 23}), "Original three tiers used the wrong amount of metal");
        MainRegistry.LOGGER.info("HBM_LEGACY_METAL_PPE_CRAFT_PASS tiers=3 exactRecipes=12 originalStats=true savedWear=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "legacy_metal_armor_protection")
    public static void sealedHelmetPassiveRadiationAndMatchingSetProtection(GameTestHelper h) throws Exception {
        var level = h.getLevel();
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var pig = h.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        pig.setNoAi(true);
        var tiers = sets();
        try {
            var sources = player.damageSources();
            var physical = sources.mobAttack(pig);
            for (int tier = 0; tier < tiers.size(); tier++) {
                wear(player, tiers.get(tier));
                expect(h, player, physical, 20, new float[]{16.2F, 12.75F, 3.5F}[tier]);
                expect(h, player, sources.magic(), 9, new float[]{9F, 7.2F, 2F}[tier]);
                close(h, HazmatRegistry.getResistance(player), new float[]{.125F, 1F, 3F}[tier], "Full set radiation weight");
            }
            for (int index = 1; index < SLOTS.length; index++) player.setItemSlot(SLOTS[index], ItemStack.EMPTY);
            h.assertTrue(!SchrabidiumArmorItem.wearsSet(player) && !ArmorUtil.checkForHazmat(player) && RespiratorItem.blockGlare(player),
                    "Independent helmet lost its visor or gained full set protection");
            for (var hazard : Protection.values())
                h.assertTrue(RespiratorItem.blockExposure(player, hazard), "Built-in helmet seal missed " + hazard);
            close(h, HazmatRegistry.getResistance(player), .6F, "Independent helmet radiation weight");
            expect(h, player, physical, 20, 20);
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            h.assertFalse(RespiratorItem.blockExposure(player, Protection.LUNG_GAS), "Generic headgear gained a seal");
            wear(player, tiers.get(2));
            h.assertTrue(ArmorUtil.checkForHazmat(player) && !ArmorUtil.checkForHaz2(player)
                            && ArmorUtil.checkAsbestosChestProtection(player) && !ArmorUtil.checkForDigamma(player),
                    "Schrabidium's full seal tier was wrong");
            close(h, ContaminationUtil.calculateRadiationMod(player), .001F, "Full suit radiation multiplier");
            expect(h, player, sources.genericKill(), 25, 25);
            expect(h, player, sources.fellOutOfWorld(), 25, 25);
            var types = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
            expect(h, player, new DamageSource(types.getHolderOrThrow(ModDamageTypes.DIGAMMA)), 25, 25);
            expect(h, player, new DamageSource(types.getHolderOrThrow(ModDamageTypes.ASBESTOS)), 25, 25);

            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 4));
            var chest = player.getItemBySlot(EquipmentSlot.CHEST);
            var suit = (SchrabidiumArmorItem) chest.getItem();
            suit.onArmorTick(chest, level, player);
            h.assertTrue(player.getEffect(MobEffects.MOVEMENT_SPEED).getAmplifier() == 2
                            && player.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == 4
                            && player.getEffect(MobEffects.JUMP).getAmplifier() == 1
                            && player.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 2,
                    "Missing source set effects, or a stronger potion was overwritten");
            player.removeEffect(MobEffects.DIG_SPEED);
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(tiers.get(1).get(3)));
            suit.onArmorTick(chest, level, player);
            h.assertTrue(!player.hasEffect(MobEffects.DIG_SPEED) && !ArmorUtil.checkForHazmat(player)
                            && !ArmorUtil.checkAsbestosChestProtection(player), "Mixed armor retained a full set effect or seal");
            expect(h, player, physical, 20, 20);

            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                    .getMethod("getDamageModel", net.minecraft.world.entity.player.Player.class).invoke(null, player) : null;
            h.assertTrue(!firstAid || limbs != null, "Missing real First Aid limb model");
            float health = limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            wear(player, tiers.get(2));
            player.hurt(physical, 8F);
            close(h, limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs), health, "Below-threshold real damage");
            player.invulnerableTime = 0;
            // Use a heavy hit so both the threshold and the local armor point
            // reductions leave a meaningful amount for First Aid to distribute.
            var hit = new LivingHurtEvent(player, physical, 42);
            PowerArmorHandlers.onLivingHurt(hit);
            close(h, hit.getAmount(), 11.2F, "Heavy hit before limb armor");
            boolean accepted = player.hurt(physical, 42F);
            float after = limbs == null ? player.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            h.assertTrue(after < health, "Heavy hit did not reach health or limbs (accepted=" + accepted
                    + ", before=" + health + ", after=" + after + ")");
            MainRegistry.LOGGER.info("HBM_LEGACY_METAL_PPE_DAMAGE_PASS firstAid={} tierThresholds=true partialDose=true builtInSeal=true matchingBuffs=true bypasses=true", firstAid);
        } finally {
            player.discard();
            pig.discard();
        }
        h.succeed();
    }

    static List<ItemStack> grid(String[] rows, Map<Character, ItemStack> keys) {
        var items = new ArrayList<ItemStack>();
        for (var row : rows) for (char key : row.toCharArray()) items.add(keys.getOrDefault(key, ItemStack.EMPTY));
        return items;
    }

    static void wear(LivingEntity entity, List<Item> armor) {
        for (int slot = 0; slot < SLOTS.length; slot++) entity.setItemSlot(SLOTS[slot], new ItemStack(armor.get(slot)));
    }

    static void expect(GameTestHelper h, LivingEntity wearer, DamageSource source, float input, float expected) {
        var event = new LivingHurtEvent(wearer, source, input);
        PowerArmorHandlers.onLivingHurt(event);
        close(h, event.getAmount(), expected, "Damage for " + source.getMsgId());
    }

    static void close(GameTestHelper h, float actual, float expected, String label) {
        h.assertTrue(Math.abs(actual - expected) < .0001F, label + " was " + actual + ", expected " + expected);
    }
}
