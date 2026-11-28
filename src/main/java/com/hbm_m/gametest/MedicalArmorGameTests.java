package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.handler.MedicalArmorLoot;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class MedicalArmorGameTests {
    @GameTest(template = "empty", batch = "ppe_medical_loot")
    public static void medicalModsComeFromOriginalKindsOfLoot(GameTestHelper h) {
        var level = h.getLevel();
        var position = h.absolutePos(new BlockPos(1, 2, 1));
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, position);
        var bandaid = ModItems.BANDAID.get();
        var serum = ModItems.SERUM.get();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(position))
                .create(LootContextParamSets.CHEST);
        var tables = level.getServer().getLootData();
        var mineshaft = tables.getLootTable(BuiltInLootTables.ABANDONED_MINESHAFT);
        var redRoom = tables.getLootTable(RedRoomLockBlock.LOOT);
        h.assertTrue(mineshaft.getPool(MedicalArmorLoot.SERUM_POOL) != null, "Mineshaft pool did not load");
        boolean chestSerum = false, roomSerum = false, roomBandaid = false;
        for (long seed = 1; seed <= 160; seed++) {
            chestSerum |= mineshaft.getRandomItems(params, seed).stream().anyMatch(s -> s.is(serum));
            var room = redRoom.getRandomItems(params, seed);
            roomSerum |= room.stream().anyMatch(s -> s.is(serum));
            roomBandaid |= room.stream().anyMatch(s -> s.is(bandaid));
        }
        var cow = EntityType.COW.create(level);
        var caveSpider = EntityType.CAVE_SPIDER.create(level);
        var rules = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        var before = rules.get();
        try {
            h.assertTrue(chestSerum && roomSerum && roomBandaid, "Medical upgrades were not available in real loot rolls");
            h.assertFalse(level.getRecipeManager().getRecipes().stream().anyMatch(r -> {
                var output = r.getResultItem(level.registryAccess());
                return output.is(bandaid) || output.is(serum);
            }), "The legacy loot-only upgrades acquired a crafting recipe");
            rules.set(true, level.getServer());
            requireDrop(h, p, cow, bandaid, 500, true);
            requireDrop(h, p, caveSpider, serum, 100, true);
            var drops = new ArrayList<ItemEntity>();
            cow.getRandom().setSeed(seed(500, 0));
            MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(cow, cow.damageSources().fall(), drops, 0, false));
            h.assertTrue(drops.isEmpty(), "An environmental animal death produced a Band-Aid");
            rules.set(false, level.getServer());
            requireDrop(h, p, caveSpider, serum, 100, false);
        } finally {
            rules.set(before, level.getServer());
            p.discard(); cow.discard(); caveSpider.discard();
        }
        MainRegistry.LOGGER.info("HBM_MEDICAL_LOOT_PASS redRoomBoth=true mineshaftSerum=true attributedMobLoot=true lootOnly=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_bandaid")
    public static void bandaidCancelsRealHitAndRestoresHealth(GameTestHelper h) throws ReflectiveOperationException {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var bandaid = ModItems.BANDAID.get();
        boolean firstAid = ModList.get().isLoaded("firstaid");
        try {
            p.setGameMode(GameType.SURVIVAL);
            CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(p);
            float maximum = ArmorGameTests.measuredHealth(p);
            if (firstAid) {
                var model = Class.forName("ichttt.mods.firstaid.common.util.CommonUtils")
                        .getMethod("getDamageModel", Player.class).invoke(null, p);
                for (String part : List.of("LEFT_ARM", "RIGHT_LEG", "HEAD")) {
                    var limb = model.getClass().getField(part).get(model);
                    limb.getClass().getMethod("damage", float.class, Player.class, boolean.class)
                            .invoke(limb, 1F, p, false);
                }
            } else {
                p.setHealth(4F);
            }
            float injured = ArmorGameTests.measuredHealth(p);
            h.assertTrue(injured < maximum, "No injury before the Band-Aid test");
            p.getInventory().add(new ItemStack(bandaid));
            p.getRandom().setSeed(seed(100, 0));
            var source = p.damageSources().generic();
            var bare = new LivingHurtEvent(p, source, 8F);
            com.hbm_m.powerarmor.PowerArmorHandlers.onLivingHurt(bare);
            h.assertTrue(bare.getAmount() == 8F && ArmorGameTests.measuredHealth(p) == injured,
                    "A carried but unfitted Band-Aid triggered");

            var fitted = fit(h, p, Items.IRON_CHESTPLATE, bandaid);
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.of(fitted.save(new CompoundTag())));
            p.getRandom().setSeed(seed(100, 3));
            var edge = new LivingHurtEvent(p, source, 8F);
            com.hbm_m.powerarmor.PowerArmorHandlers.onLivingHurt(edge);
            h.assertTrue(edge.getAmount() == 8F && ArmorGameTests.measuredHealth(p) == injured,
                    "Band-Aid triggered on the fourth roll value");
            p.getRandom().setSeed(seed(100, 0));
            var bypass = new LivingHurtEvent(p, p.damageSources().fellOutOfWorld(), 8F);
            com.hbm_m.powerarmor.PowerArmorHandlers.onLivingHurt(bypass);
            h.assertTrue(bypass.getAmount() == 8F && ArmorGameTests.measuredHealth(p) == injured,
                    "Band-Aid stopped a bypass-invulnerability hit");

            p.getRandom().setSeed(seed(100, 0));
            p.hurt(source, 10F);
            float restored = ArmorGameTests.measuredHealth(p);
            h.assertTrue(Math.abs(restored - maximum) < .001, "Real damage did not heal fully: " + restored + " versus " + maximum);
            h.assertTrue(ArmorModificationHelper.pryMod(p.getItemBySlot(EquipmentSlot.CHEST), ArmorModificationHelper.extra).is(bandaid),
                    "Triggering consumed the fitted Band-Aid");
        } finally { p.discard(); }
        MainRegistry.LOGGER.info("HBM_BANDAID_PASS firstAid={} realHit=true fullRecovery=true carriedOff=true bypassOff=true fittedPersists=true", firstAid);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_serum", timeoutTicks = 50)
    public static void serumConvertsPoisonButOnlyWhileWorn(GameTestHelper h) {
        var p = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var serum = ModItems.SERUM.get();
        p.setGameMode(GameType.SURVIVAL);
        p.setNoGravity(true);
        p.getInventory().add(new ItemStack(serum));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 199, 0));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        h.startSequence()
                .thenExecuteAfter(2, () -> {
                    h.assertTrue(p.hasEffect(MobEffects.POISON) && !p.hasEffect(MobEffects.DAMAGE_BOOST),
                            "Carried Serum acted without worn armor");
                    h.assertTrue(fit(h, p, Items.IRON_HELMET, serum).is(Items.IRON_HELMET)
                                    && fit(h, p, Items.IRON_LEGGINGS, serum).is(Items.IRON_LEGGINGS)
                                    && fit(h, p, Items.IRON_BOOTS, serum).is(Items.IRON_BOOTS),
                            "Serum is missing an original armor slot");
                    p.setItemSlot(EquipmentSlot.CHEST, fit(h, p, Items.IRON_CHESTPLATE, serum));
                })
                .thenExecuteAfter(2, () -> {
                    var strength = p.getEffect(MobEffects.DAMAGE_BOOST);
                    h.assertTrue(!p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.WEAKNESS) && strength != null
                                    && strength.getAmplifier() == 4 && strength.getDuration() >= 96 && strength.getDuration() <= 100,
                            "Serum did not replace only Poison with Strength V for five seconds");
                    p.removeEffect(MobEffects.DAMAGE_BOOST);
                    p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                    p.addEffect(new MobEffectInstance(MobEffects.POISON, 199, 0));
                })
                .thenExecuteAfter(2, () -> {
                    h.assertTrue(p.hasEffect(MobEffects.POISON) && !p.hasEffect(MobEffects.DAMAGE_BOOST),
                            "Serum protection stayed after removal");
                    p.discard();
                    MainRegistry.LOGGER.info("HBM_ARMOR_SERUM_PASS realTicks=true slots=4 poisonOnly=true strengthFive=true noCarriedEffect=true removalClears=true");
                }).thenSucceed();
    }

    static long seed(int bound, int result) {
        for (long seed = 0; seed < 100_000; seed++) if (RandomSource.create(seed).nextInt(bound) == result) return seed;
        throw new AssertionError("Could not find deterministic random seed");
    }

    private static void requireDrop(GameTestHelper h, ServerPlayer p, LivingEntity mob, Item item, int bound, boolean drop) {
        var drops = new ArrayList<ItemEntity>();
        long selected = seed(bound, 0);
        if (mob.getType() == EntityType.CAVE_SPIDER) {
            // Spiders have their own separate milk roll before the cave-spider Serum roll.
            for (long test = 0; test < 100_000; test++) {
                var rng = RandomSource.create(test);
                if (rng.nextInt(500) != 0 && rng.nextInt(bound) == 0) { selected = test; break; }
            }
        }
        mob.getRandom().setSeed(selected);
        MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(mob, p.damageSources().playerAttack(p), drops, 0, true));
        h.assertTrue(drop ? drops.size() == 1 && drops.get(0).getItem().is(item) : drops.isEmpty(), "Wrong rare loot for " + mob);
    }

    static ItemStack fit(GameTestHelper h, ServerPlayer p, Item armor, Item upgrade) {
        var table = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
        var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        center.set(new ItemStack(armor));
        var slot = table.getSlot(ArmorModificationHelper.extra);
        h.assertTrue(slot.mayPlace(new ItemStack(upgrade)), "Medical mod did not fit the Special table slot");
        slot.set(new ItemStack(upgrade));
        var result = center.remove(1);
        h.assertTrue(ArmorModificationHelper.pryMod(result, ArmorModificationHelper.extra).is(upgrade), "Fitting lost the medical upgrade");
        return result;
    }
}
