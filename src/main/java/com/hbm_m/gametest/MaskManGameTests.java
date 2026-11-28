package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.MaskManEntity;
import com.hbm_m.entity.projectile.BossShotEntity;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.MaskManEncounters;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.util.ContaminationUtil;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class MaskManGameTests {
    private MaskManGameTests() {}

    @GameTest(template = "empty", batch = "mask_man_progression", timeoutTicks = 160)
    public static void radiationEncounterPaysTheOriginalMechanicalKey(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(2, 1, 2)).atY(145);
        for (int x = -48; x <= 48; x += 16) for (int z = -48; z <= 48; z += 16) level.getChunk(origin.offset(x, 0, z));
        var region = new AABB(origin.getX() - 50, level.getMinBuildHeight(), origin.getZ() - 50,
                origin.getX() + 51, level.getMaxBuildHeight(), origin.getZ() + 51);
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "DntMaskTest"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setPos(origin.getX() + .5, origin.getY(), origin.getZ() + .5);

        var settings = ModClothConfig.get();
        boolean on = settings.enableMaskManEncounters, underground = settings.maskManRequiresUnderground;
        boolean radiation = settings.enableRadiation;
        int seconds = settings.maskManDelaySeconds, dose = settings.maskManMinimumDose;
        MaskManEntity boss = null;
        try {
            settings.enableRadiation = true;
            settings.enableMaskManEncounters = true;
            settings.maskManRequiresUnderground = true;
            settings.maskManDelaySeconds = 5;
            settings.maskManMinimumDose = 50;
            // A local overhang makes the player underground without touching
            // the candidate surface terrain away from them.
            level.setBlockAndUpdate(origin.above(6), Blocks.STONE.defaultBlockState());
            HbmLivingProps.setRadiation(player, 55F);
            for (int tick = 0; tick < 8; tick++) MaskManEncounters.sample(player);
            h.assertTrue(level.getEntitiesOfClass(MaskManEntity.class, region).isEmpty(), "Dose alone bypassed the Acidizer milestone");
            var acidizer = ModItems.CRYSTALLIZER.get();
            var placedStat = Stats.ITEM_USED.get(acidizer);
            player.getStats().setValue(player, placedStat, 1);
            HbmLivingProps.setRadiation(player, 49F);
            for (int tick = 0; tick < 8; tick++) MaskManEncounters.sample(player);
            h.assertTrue(level.getEntitiesOfClass(MaskManEntity.class, region).isEmpty(), "A dose below the gate spawned the encounter");
            HbmLivingProps.setRadiation(player, 55F);
            for (int tick = 0; tick < 4; tick++) MaskManEncounters.sample(player);
            h.assertTrue(level.getEntitiesOfClass(MaskManEntity.class, region).isEmpty(), "Encounter did not wait out the configured delay");
            // The production search rejects obstructed/water sites. Allow it
            // to retry naturally if this disposable world's first choices fail.
            for (int tick = 0; tick < 20 && boss == null; tick++) {
                MaskManEncounters.sample(player);
                boss = level.getEntitiesOfClass(MaskManEntity.class, region).stream().findFirst().orElse(null);
            }
            h.assertTrue(boss != null, "No Mask Man spawned at a loaded surface site");
            for (int tick = 0; tick < 10; tick++) MaskManEncounters.sample(player);
            h.assertTrue(level.getEntitiesOfClass(MaskManEntity.class, region).size() == 1,
                    "Repeated qualifying samples spawned over an active encounter");
            h.assertTrue(boss.getMaxHealth() == 1000 && boss.getHealth() == 1000 && ContaminationUtil.isRadImmune(boss),
                    "Original boss health or radiation immunity was lost");
            h.assertTrue(!boss.hurt(level.damageSources().onFire(), 100) && boss.getHealth() == 1000,
                    "Fire bypassed the Mask Man's immunity");
            h.assertTrue(boss.hurt(level.damageSources().playerAttack(player), 100) && boss.getHealth() == 925,
                    "High damage did not use the original diminishing return");
            var tag = boss.saveWithoutId(new CompoundTag());
            var loaded = ModEntities.MASK_MAN.get().create(level);
            h.assertTrue(loaded != null, "Could not reconstruct the registered boss type");
            loaded.load(tag);
            h.assertTrue(loaded.getHealth() == 925 && ContaminationUtil.isRadImmune(loaded), "Boss did not retain its phase health through save and load");
            var at = boss.getBoundingBox().inflate(5);
            boss.invulnerableTime = 0;
            boss.setHealth(1);
            h.assertTrue(boss.hurt(level.damageSources().playerAttack(player), 10) && boss.isDeadOrDying(), "Survival damage could not finish the boss");
            var drops = level.getEntitiesOfClass(ItemEntity.class, at);
            var coins = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.COIN_MASKMAN.get())).toList();
            h.assertTrue(coins.size() == 1 && coins.get(0).getCount() == 1, "Defeat did not award exactly one Mask Man Coin");
            h.assertTrue(drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.BOTTLED_CLOUD.get()))
                    .mapToInt(ItemStack::getCount).sum() == 1, "The genuine Mask Man did not drop one Bottled Cloud");
            h.assertTrue(drops.stream().map(ItemEntity::getItem).anyMatch(stack -> stack.is(ModItems.GAS_MASK_M65.get())
                    && FilterCarrier.getFilter(stack).is(ModItems.GAS_MASK_FILTER_COMBO.get())), "Legacy filtered mask loot is missing");
            var bolt = new ItemStack(ModItems.BOLT_STEEL.get());
            var empty = ItemStack.EMPTY;
            var standardKey = WatzProgressionGameTests.craft(h, "armor/key", List.of(empty, empty, bolt, empty, bolt, empty,
                    new ItemStack(ModItems.PLATE_STEEL.get()), empty, empty));
            var forged = new ItemStack(ModItems.getIngot(ModIngots.METEORITE_FORGED).get());
            var largeKey = WatzProgressionGameTests.craft(h, "armor/mech_key", List.of(forged, coins.get(0), forged, forged,
                    standardKey, forged, forged, forged, forged));
            h.assertTrue(largeKey.is(ModItems.MECH_KEY.get()) && largeKey.getCount() == 1, "Genuine boss coin did not pay the key bill");
            MainRegistry.LOGGER.info("HBM_MASK_MAN_KEY_PASS actualSpawn=true acidizerDoseTimer=true healthSave=true actualCoin=true legacyKey=true");
        } finally {
            if (boss != null) boss.discard();
            settings.enableMaskManEncounters = on;
            settings.maskManRequiresUnderground = underground;
            settings.maskManDelaySeconds = seconds;
            settings.maskManMinimumDose = dose;
            HbmLivingProps.setRadiation(player, 0);
            settings.enableRadiation = radiation;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mask_man_projectiles")
    public static void bossShotsHitCreaturesButStopAtBlocks(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2, 1, 2)).atY(270);
        var source = new BlockPos(Math.floorDiv(base.getX(), 16) * 16 + 3, base.getY(), base.getZ());
        var open = source.east(6);
        level.getChunk(source);
        level.getChunk(open);
        var boss = ModEntities.MASK_MAN.get().create(level);
        var target = EntityType.IRON_GOLEM.create(level);
        h.assertTrue(boss != null && target != null, "Failed to create the fixtures");
        boss.moveTo(Vec3.atBottomCenterOf(source));
        target.moveTo(Vec3.atBottomCenterOf(open));
        boss.setNoAi(true);
        target.setNoAi(true);
        h.assertTrue(level.addFreshEntity(boss) && level.addFreshEntity(target), "Server rejected the projectile fixture entities");
        Vec3 start = Vec3.atCenterOf(source.east(2).above());
        Vec3 aim = Vec3.atCenterOf(open.above());
        var bounds = new AABB(source).inflate(10);
        // A fixture high above the world needs a floor so the target remains
        // in the swept lane once its entity section has begun tracking.
        level.setBlockAndUpdate(open.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(source.below(), Blocks.STONE.defaultBlockState());
        h.runAfterDelay(2, () -> checkShots(h, boss, target, source, start, aim, bounds));
    }

    private static void checkShots(GameTestHelper h, MaskManEntity boss, net.minecraft.world.entity.animal.IronGolem target,
            BlockPos source, Vec3 start, Vec3 aim, AABB bounds) {
        var level = h.getLevel();
        h.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.animal.IronGolem.class, bounds).contains(target)
                && target.canBeHitByProjectile(), "Open target was not tracked or pickable");
        level.setBlockAndUpdate(source.east(4).above(), Blocks.STONE.defaultBlockState());
        BossShotEntity.fire(level, boss, BossShotEntity.Kind.BURST, start, aim, 0);
        h.assertTrue(level.getEntitiesOfClass(BossShotEntity.class, bounds).size() == 1, "Burst did not spawn within its loaded arena");
        runShots(level, bounds);
        h.assertTrue(target.getHealth() == 100 && level.getEntitiesOfClass(BossShotEntity.class, bounds).isEmpty(),
                "A wall failed to stop the boss shot");
        level.removeBlock(source.east(4).above(), false);
        BossShotEntity.fire(level, boss, BossShotEntity.Kind.BOLT, start, aim, 0);
        var spawned = level.getEntitiesOfClass(BossShotEntity.class, bounds);
        h.assertTrue(spawned.size() == 1, "Bolt did not spawn within its loaded arena");
        h.assertTrue(spawned.get(0).canHitEntity(target), "Projectile ownership filter rejected the open target");
        var controlHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level, spawned.get(0), start, aim,
                new AABB(start, aim).inflate(2), entity -> entity == target);
        h.assertTrue(controlHit != null, "Vanilla could not intersect the controlled open target at " + target.getBoundingBox());
        runShots(level, bounds);
        h.assertTrue(target.getHealth() < 100 && target.isAlive() && level.getEntitiesOfClass(BossShotEntity.class, bounds).isEmpty(),
                "Boss bolt did not hit open target: health=" + target.getHealth() + ", target=" + target.getBoundingBox()
                        + ", projectile=" + spawned.get(0).position() + ", removed=" + spawned.get(0).isRemoved());
        boss.discard();
        target.discard();
        MainRegistry.LOGGER.info("HBM_MASK_MAN_SHOT_PASS blockStops=true realDamage=true boundedEntityLifetime=true");
        h.succeed();
    }

    private static void runShots(net.minecraft.server.level.ServerLevel level, AABB box) {
        for (int i = 0; i < 8; i++) for (var shot : level.getEntitiesOfClass(BossShotEntity.class, box)) shot.tick();
    }
}
