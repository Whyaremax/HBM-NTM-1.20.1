package com.hbm_m.gametest;

import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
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
public final class ReactiveArmorGameTests {
    static List<Item> items() {
        return List.of(ModItems.QUARTZ_PLUTONIUM.get(), ModItems.MORNING_GLORY.get(), ModItems.SPIDER_MILK.get());
    }

    @GameTest(template = "empty", batch = "ppe_reactive_loot")
    public static void reactiveUpgradesHaveLiveLootAndAFurnaceBonus(GameTestHelper h) {
        var level = h.getLevel();
        var offset = new BlockPos(2, 2, 2);
        var pos = h.absolutePos(offset);
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, pos.above());
        var spider = EntityType.SPIDER.create(level);
        var quartz = ModItems.QUARTZ_PLUTONIUM.get();
        try {
            p.setGameMode(GameType.SURVIVAL);
            var table = level.getServer().getLootData().getLootTable(RedRoomLockBlock.LOOT);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .create(LootContextParamSets.CHEST);
            var found = new HashSet<Item>();
            for (int salt = 1; salt <= 256; salt++) table.getRandomItems(params, salt).forEach(stack -> found.add(stack.getItem()));
            h.assertTrue(found.containsAll(items()), "Missing upgrade from the actual locked Red Room loot table");
            h.assertFalse(level.getRecipeManager().getRecipes().stream().anyMatch(recipe ->
                    items().contains(recipe.getResultItem(level.registryAccess()).getItem())), "Loot-only mod gained a fake recipe");

            var drops = new ArrayList<ItemEntity>();
            var lethal = p.damageSources().playerAttack(p);
            spider.getRandom().setSeed(MedicalArmorGameTests.seed(500, 0));
            MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(spider, lethal, drops, 0, true));
            h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(ModItems.SPIDER_MILK.get()),
                    "Spider Milk did not drop on player-attributed kill");
            drops.clear();
            spider.getRandom().setSeed(MedicalArmorGameTests.seed(500, 0));
            MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(spider, spider.damageSources().fall(), drops, 0, false));
            h.assertTrue(drops.isEmpty(), "A natural spider death dropped the upgrade");

            var furnace = cook(h, offset, new ItemStack(Items.RAW_IRON));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 0));
            takeFromFurnace(p, furnace);
            h.assertTrue(p.getInventory().countItem(quartz) == 0, "A different ingot paid the quartz bonus");
            furnace = cook(h, offset, new ItemStack(ModItems.URANIUM_RAW.get()));
            var uranium = ModItems.getIngot(ModIngots.URANIUM).get();
            h.assertTrue(furnace.getItem(2).is(uranium), "Normal furnace did not make the owned uranium ingot");
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 0));
            takeFromFurnace(p, furnace);
            h.assertTrue(p.getInventory().countItem(uranium) == 1 && p.getInventory().countItem(quartz) == 1
                            && furnace.getItem(2).isEmpty(), "Real manual result take did not pay exactly one quartz bonus");
            takeFromFurnace(p, furnace);
            h.assertTrue(p.getInventory().countItem(quartz) == 1, "Empty furnace result repeated the bonus");
            furnace = cook(h, offset, new ItemStack(ModItems.URANIUM_RAW.get()));
            var furnaceMenu = new FurnaceMenu(2, p.getInventory(), furnace, new SimpleContainerData(4));
            p.getRandom().setSeed(MedicalArmorGameTests.seed(64, 0));
            furnaceMenu.clicked(2, 0, ClickType.PICKUP, p);
            h.assertTrue(furnaceMenu.getCarried().is(uranium) && p.getInventory().countItem(quartz) == 2
                            && furnace.getItem(2).isEmpty(), "Regular furnace click did not pay one quartz bonus");
        } finally { p.discard(); spider.discard(); }
        MainRegistry.LOGGER.info("HBM_REACTIVE_LOOT_PASS liveRedRoom=true playerSpiderDrop=true normalFurnaceBonus=true onlyOwnedIngot=true noRepeat=true");
        h.succeed();
    }

    static FurnaceBlockEntity cook(GameTestHelper h, BlockPos offset, ItemStack input) {
        h.setBlock(offset, Blocks.AIR);
        h.setBlock(offset, Blocks.FURNACE);
        var pos = h.absolutePos(offset);
        var furnace = (FurnaceBlockEntity) h.getLevel().getBlockEntity(pos);
        furnace.setItem(0, input);
        furnace.setItem(1, new ItemStack(Items.COAL));
        for (int i = 0; i < 600 && furnace.getItem(2).isEmpty(); i++)
            AbstractFurnaceBlockEntity.serverTick(h.getLevel(), pos, h.getLevel().getBlockState(pos), furnace);
        h.assertTrue(furnace.getItem(0).isEmpty() && !furnace.getItem(2).isEmpty(), "Ordinary cooking did not consume the input");
        return furnace;
    }

    static void takeFromFurnace(ServerPlayer p, FurnaceBlockEntity furnace) {
        new FurnaceMenu(1, p.getInventory(), furnace, new SimpleContainerData(4)).quickMoveStack(p, 2);
    }

    @GameTest(template = "empty", batch = "ppe_reactive_hits")
    public static void reactiveHitEffectsUseRealDamageAndRespectFirstAid(GameTestHelper h) {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var config = ModClothConfig.get();
        boolean prior = config.enableRadiation;
        var quartz = ModItems.QUARTZ_PLUTONIUM.get();
        var glory = ModItems.MORNING_GLORY.get();
        var attacker = EntityType.PIG.create(h.getLevel());
        try {
            config.enableRadiation = true;
            p.setGameMode(GameType.SURVIVAL);
            CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(p);
            var source = p.damageSources().generic();
            var chest = MedicalArmorGameTests.fit(h, p, Items.IRON_CHESTPLATE, quartz);
            p.getInventory().add(chest.copy());
            HbmLivingProps.setRadEnv(p, 12F);
            HbmLivingProps.setRadiation(p, 27F);
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(p, source, 3F));
            h.assertTrue(HbmLivingProps.getRadiation(p) == 27F, "Unworn quartz lowered the dose");
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.of(chest.save(new CompoundTag())));
            p.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, p, Items.IRON_LEGGINGS, quartz));
            // Quartz only needs a positive hit. Keep two setup hits below one vital limb's
            // health even if First Aid randomly concentrates both hits in that same limb.
            p.hurt(source, .5F);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 7F && HbmLivingProps.getRadEnv(p) == 12F,
                    "Two quartz upgrades did not remove 20 personal RAD without touching exposure");
            var emptyHit = new LivingHurtEvent(p, source, 0F);
            PowerArmorHandlers.onLivingHurt(emptyHit);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 7F, "Zero damage triggered the quartz");
            p.invulnerableTime = 0;
            p.hurt(source, .5F);
            h.assertTrue(HbmLivingProps.getRadiation(p) == 0F, "Radiation reduction did not clamp to zero");
            h.assertTrue(p.isAlive(), "Quartz setup hits killed the Glory test fixture");
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.HEAD, MedicalArmorGameTests.fit(h, p, Items.IRON_HELMET, glory));

            p.getRandom().setSeed(MedicalArmorGameTests.seed(20, 1));
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(p, source, 3F));
            h.assertFalse(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Glory procced on a non-winning roll");
            p.getRandom().setSeed(MedicalArmorGameTests.seed(20, 0));
            PowerArmorHandlers.onLivingHurt(new LivingHurtEvent(p, p.damageSources().fellOutOfWorld(), 3F));
            h.assertFalse(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Glory protected a bypass-invulnerability hit");
            float before = ArmorGameTests.measuredHealth(p);
            p.invulnerableTime = 0;
            p.getRandom().setSeed(MedicalArmorGameTests.seed(20, 0));
            p.hurt(p.damageSources().mobAttack(attacker), 6F);
            var resistance = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
            h.assertTrue(resistance != null && resistance.getAmplifier() == 4 && resistance.getDuration() == 100,
                    "Real hit did not grant Resistance V for five seconds");
            h.assertTrue(ArmorGameTests.measuredHealth(p) == before, "Resistance V did not protect the triggering hit");
        } finally {
            HbmLivingProps.setRadiation(p, 0F);
            HbmLivingProps.setRadEnv(p, 0F);
            config.enableRadiation = prior;
            p.discard();
            attacker.discard();
        }
        MainRegistry.LOGGER.info("HBM_REACTIVE_IMPACT_PASS firstAid={} actualHit=true quartzStacks=true noAmbientChange=true gloryProtectsTrigger=true",
                ModList.get().isLoaded("firstaid"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_reactive_cleanses", timeoutTicks = 60)
    public static void wornGloryAndMilkRemoveOnlyTheirIntendedEffects(GameTestHelper h) {
        var p = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setGameMode(GameType.SURVIVAL);
        p.setNoGravity(true);
        var milk = ModItems.SPIDER_MILK.get();
        var cancer = ModEffects.ASBESTOS_CANCER.get();
        var berylliosis = ModEffects.BERYLLIOSIS.get();
        p.getInventory().add(new ItemStack(milk));
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 198));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 198));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200));
        p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        p.addEffect(new MobEffectInstance(cancer, 200));
        p.addEffect(new MobEffectInstance(berylliosis, 200));
        h.startSequence().thenExecuteAfter(2, () -> {
            h.assertTrue(p.hasEffect(MobEffects.WITHER) && p.hasEffect(MobEffects.POISON), "Carried milk acted as worn protection");
            p.setItemSlot(EquipmentSlot.HEAD, MedicalArmorGameTests.fit(h, p, Items.IRON_HELMET, ModItems.MORNING_GLORY.get()));
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(!p.hasEffect(MobEffects.WITHER) && p.hasEffect(MobEffects.POISON), "Morning Glory removed more or less than Wither");
            p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            p.setItemSlot(EquipmentSlot.FEET, MedicalArmorGameTests.fit(h, p, Items.IRON_BOOTS, milk));
            p.addEffect(new MobEffectInstance(MobEffects.WITHER, 198));
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(!p.hasEffect(MobEffects.WITHER) && !p.hasEffect(MobEffects.POISON) && !p.hasEffect(MobEffects.WEAKNESS)
                            && p.hasEffect(MobEffects.DIG_SPEED) && p.hasEffect(MobEffects.GLOWING)
                            && p.hasEffect(cancer) && p.hasEffect(berylliosis), "Spider Milk cleansed the wrong effects");
            p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 198));
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(p.hasEffect(MobEffects.POISON), "Milk protection remained after armor removal");
            p.discard();
            MainRegistry.LOGGER.info("HBM_REACTIVE_CLEANSE_PASS realTicks=true gloryWitherOnly=true milkOrdinaryDebuffs=true keepsExposureDisease=true removedStops=true");
        }).thenSucceed();
    }
}
