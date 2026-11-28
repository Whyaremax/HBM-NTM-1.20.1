package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.BallsOTronPrime;
import com.hbm_m.entity.projectile.BossShotEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.DNTArmor;
import com.hbm_m.util.ContaminationUtil;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class WormPrimeGameTests {
    private WormPrimeGameTests() { }

    @GameTest(template = "empty", batch = "worm_prime_progression", timeoutTicks = 120)
    public static void paidSummonerDefeatAndLunarLeggings(GameTestHelper h) {
        var level = h.getLevel();
        var recipe = level.getRecipeManager().byKey(RefStrings.resourceLocation("ballsotron")).orElseThrow();
        h.assertTrue(recipe instanceof com.hbm_m.recipe.AssemblerRecipe assembly && assembly.getDuration() == 1200
                        && assembly.getPowerConsumption() == 100, "The original 120,000 HE assembly bill was altered");
        var summoner = WatzProgressionGameTests.assemble(h, "ballsotron", List.of(
                new ItemStack(ModItems.PLATE_WELDED_TITANIUM.get(), 32), new ItemStack(ModItems.getIngot(ModIngots.RUBBER).get(), 64),
                new ItemStack(ModItems.MOTOR.get(), 64), new ItemStack(ModItems.WIRE_DENSE_GOLD.get(), 64),
                new ItemStack(ModBlocks.getIngotBlock(ModIngots.URANIUM238).get(), 10), new ItemStack(ModItems.MECH_KEY.get())));
        h.assertTrue(summoner.is(ModItems.SPAWN_WORM.get()) && summoner.getCount() == 1, "Paid assembler did not return a spawner");
        var base = h.absolutePos(new BlockPos(3, 1, 3)).atY(255);
        loadArena(h, base, 32);
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, base.east(5));
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, summoner);
        var hit = new BlockHitResult(Vec3.atCenterOf(base).add(0, .5, 0), Direction.UP, base, false);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        var obstruction = base.above(4);
        level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
        h.assertTrue(!summoner.useOn(context).consumesAction() && summoner.getCount() == 1,
                "An obstructed summon consumed the item");
        level.removeBlock(obstruction, false);
        h.assertTrue(summoner.useOn(context).consumesAction() && player.getMainHandItem().isEmpty(),
                "Survival right-click did not consume exactly one paid spawner");
        var region = new AABB(base).inflate(14);
        var bosses = level.getEntitiesOfClass(BallsOTronPrime.class, region);
        h.assertTrue(bosses.size() == 1, "Expected one authoritative boss, not independent segment mobs");
        var boss = bosses.get(0);
        try {
            h.assertTrue(boss.hull() == 15000 && ContaminationUtil.isRadImmune(boss) && boss.getParts().length == 74,
                    "Original hull, radiation immunity or chain length is missing");
            var segment = boss.getParts()[11];
            h.assertTrue(level.getEntityOrPart(segment.getId()) == segment && segment.getParent() == boss,
                    "Forge did not index the detached tail hitbox for player attacks");
            h.assertTrue(segment.hurt(level.damageSources().playerAttack(player), 150F) && boss.hull() == 14850F,
                    "A hit to the body did not lower exactly the same health pool");
            h.assertTrue(!segment.hurt(level.damageSources().mobAttack(boss), 900) && !boss.hurt(level.damageSources().inWall(), 2),
                    "Own contacts or ordinary rock damaged the burrowing hull");
            var xyz = segment.center();
            var tag = boss.saveWithoutId(new CompoundTag());
            var loaded = ModEntities.BALLS_O_TRON_PRIME.get().create(level);
            h.assertTrue(loaded != null, "Could not reconstruct the registered boss type");
            boss.discard();
            h.assertTrue(level.getEntityOrPart(segment.getId()) == null, "Old tail hitboxes leaked after unload");
            loaded.load(tag);
            h.assertTrue(level.addFreshEntity(loaded) && loaded.hasChain() && loaded.getUUID().equals(boss.getUUID())
                            && loaded.hull() == 14850 && loaded.getParts()[11].center().distanceTo(xyz) < .03
                            && level.getEntityOrPart(loaded.getParts()[11].getId()) == loaded.getParts()[11],
                    "Restored boss lost health, identity, or the synchronized tail");
            try {
                loaded.invulnerableTime = 0;
                h.assertTrue(loaded.getParts()[30].hurt(level.damageSources().playerAttack(player), 16000)
                                && loaded.isDeadOrDying(), "A lethal body hit did not finish the same boss");
                loaded.die(level.damageSources().playerAttack(player));
                var coins = player.getInventory().items.stream().filter(s -> s.is(ModItems.COIN_WORM.get())).toList();
                h.assertTrue(coins.size() == 1 && coins.get(0).getCount() == 1
                                && level.getEntitiesOfClass(ItemEntity.class, region, item -> item.getItem().is(ModItems.COIN_WORM.get())).isEmpty(),
                        "A nearby survival player did not get exactly one Worm Coin");
                var menu = new CraftingMenu(44, player.getInventory(), ContainerLevelAccess.create(level, base));
                var plate = new ItemStack(ModItems.PLATE_ARMOR_DNT.get());
                var lunar = new ItemStack(ModItems.BJ_LEGS.get());
                var chainsteel = new ItemStack(ModItems.getIngot(ModIngots.CHAINSSTEEL).get());
                // CraftingMenu indexes: result 0, normal 3x3 grid 1–9. Move the genuine reward into the center of the top row.
                var coin = player.getInventory().removeItem(player.getInventory().items.indexOf(coins.get(0)), 1);
                for (int slot : List.of(1, 3, 4, 6, 7, 9)) menu.getSlot(slot).set(plate.copy());
                menu.getSlot(5).set(new ItemStack(ModItems.AJR_LEGGINGS.get()));
                menu.getSlot(8).set(chainsteel);
                menu.getSlot(2).set(coin);
                h.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Interim AJR base still matches the Worm Coin bill");
                menu.getSlot(5).set(lunar);
                var leggings = menu.getSlot(0).remove(1);
                h.assertTrue(leggings.is(ModItems.DNT_LEGGINGS.get()), "Original bill did not craft DNT leggings");
                menu.getSlot(0).onTake(player, leggings);
                for (int slot = 1; slot < 10; slot++) h.assertTrue(menu.getSlot(slot).getItem().isEmpty(), "Craft did not pay slot " + slot);
                h.assertTrue(leggings.getItem() instanceof DNTArmor armor && armor.getCharge(leggings) == 0
                                && leggings.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(1000, false) == 1000,
                        "The original DNT leggings are not rechargeable");
                player.setItemSlot(EquipmentSlot.LEGS, leggings);
                h.assertTrue(player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.DNT_LEGGINGS.get()), "Crafted leggings can't be worn");
            } finally { loaded.discard(); }
        } finally {
            boss.discard();
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
        MainRegistry.LOGGER.info("HBM_WORM_PRIME_PROGRESSION_PASS paidAssembly=true survivalSpawn=true multipartSave=true exactCoin=true legacyLeggings=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "worm_prime_encounter", timeoutTicks = 120)
    public static void circleConsumesOneKeyAndTheSegmentsFireIndependentShots(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2, 1, 2)).atY(250);
        loadArena(h, base, 64);
        var circle = ModBlocks.BRICK_JUNGLE_CIRCLE.get();
        level.setBlockAndUpdate(base, circle.defaultBlockState());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, base.east(5));
        player.setGameMode(GameType.SURVIVAL);
        var key = new ItemStack(ModItems.MECH_KEY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        var hit = new BlockHitResult(Vec3.atCenterOf(base).add(0, .5, 0), Direction.UP, base, false);
        var region = new AABB(base).inflate(80);
        h.assertTrue(level.getBlockState(base).use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && key.isEmpty() && level.getBlockState(base).is(ModBlocks.BRICK_JUNGLE_CRACKED.get()),
                "The Mechanist's Circle did not trade a key for its one-use encounter");
        h.assertTrue(!level.getBlockState(base).use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction(),
                "A cracked circle can start another encounter");
        var worm = level.getEntitiesOfClass(BallsOTronPrime.class, region).stream().findFirst().orElseThrow();
        try {
            h.assertTrue(worm.getY() == 300 && worm.getDeltaMovement().y < 0, "The circle lost its legacy descending arrival");
            Vec3 start = worm.position();
            // Keep a living survival target in a clear, loaded lane while the head closes distance.
            for (int tick = 0; tick < 32; tick++) {
                player.setPos(worm.getX() + 27, worm.getY(), worm.getZ());
                worm.tick();
            }
            h.assertTrue(worm.getX() - start.x > 10 && worm.getParts()[0].center().distanceTo(worm.headCenter()) > 3.4,
                    "The head did not pursue the target and pull its body along");
            var shots = level.getEntitiesOfClass(BossShotEntity.class, region, shot -> shot.getOwner() == worm);
            h.assertTrue(shots.stream().filter(shot -> shot.kind() == BossShotEntity.Kind.WORM_LASER).count() == 5
                            && shots.stream().filter(shot -> shot.kind() == BossShotEntity.Kind.WORM_BOLT).count() >= 1,
                    "Expected the five-shot head volley and bounded segment lasers");
            for (var shot : shots) {
                h.assertTrue(!shot.canHitEntity(worm.getParts()[0]), "A laser could collide with its own tail");
                shot.discard();
            }
        } finally {
            worm.discard();
            level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        }
        MainRegistry.LOGGER.info("HBM_WORM_PRIME_ENCOUNTER_PASS circleOnce=true pursuing=true headVolley=5 segmentLasers=true");
        h.succeed();
    }

    private static void loadArena(GameTestHelper h, BlockPos base, int radius) {
        for (int x = -radius; x <= radius; x += 16) for (int z = -radius; z <= radius; z += 16)
            h.getLevel().getChunk(base.offset(x, 0, z)); // Fixture only. The actual boss never forces any chunk.
    }
}
