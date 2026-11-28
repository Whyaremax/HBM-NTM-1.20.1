package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.bomb.BombEffectProfile;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_blast")
@PrefixGameTestTemplate(false)
public final class LayeredBlastGameTests {
    @GameTest(template = "empty", batch = "layered_bunker", timeoutTicks = 120)
    public static void lateSweepStillCountsArmorBrokenByThisBlast(GameTestHelper h) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(1, 180, 1));
        var glass = ModBlocks.REINFORCED_GLASS.get().defaultBlockState();
        for (int x = 1; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            level.setBlockAndUpdate(center.offset(x, y, z), glass);
        }
        var config = ModClothConfig.get();
        int oldBudget = config.explosionWorkBudget, oldDeadline = config.explosionTickTimeMs;
        Zombie late = null, exposed = null;
        try {
            var service = new ExplosionService();
            var id = service.enqueueScenario(level, RefStrings.resourceLocation("layered_late_gametest"), center, 11,
                    true, false, false, false, -1, false, false, true, BombEffectProfile.STANDARD);
            config.explosionWorkBudget = 27;
            config.explosionTickTimeMs = 100;
            service.tick(level.getServer());
            h.assertTrue(level.isEmptyBlock(center.east()), "First glass layer should have broken");
            late = zombie(h, center.east(3));
            exposed = zombie(h, center.west(3));
            var restored = ExplosionService.load(service.save(new CompoundTag()));
            config.explosionWorkBudget = 1500;
            for (int i = 0; i < 30 && restored.find(id).isPresent(); i++) restored.tick(level.getServer());
            h.assertTrue(restored.find(id).isEmpty() && level.getBlockState(center.east(2)) == glass,
                    "Crater did not finish with surviving inner glass");
            h.assertTrue(late.isAlive() && late.getHealth() == late.getMaxHealth() && !late.isOnFire(),
                    "Catch-up damage ignored the broken outer layer after reload");
            h.assertFalse(exposed.isAlive(), "Catch-up sweep missed the unprotected late mob");
            MainRegistry.LOGGER.info("HBM_LAYERED_LATE_PASS savedBreach=true protectedLateMob=true exposedLateMob=true");
        } finally {
            config.explosionWorkBudget = oldBudget;
            config.explosionTickTimeMs = oldDeadline;
            if (late != null) late.discard();
            if (exposed != null) exposed.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "layered_bunker", timeoutTicks = 120)
    public static void brokenOuterObsidianPaysForBunkerProtectionAfterReload(GameTestHelper h) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(1, 100, 1));
        int radius = 260;
        for (int dx : new int[] {-1, 1}) {
            Block inner = dx == 1 ? ModBlocks.DUCRETE.get() : ModBlocks.CONCRETE_SUPER.get();
            for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
                // The two walls abut without filling the blast origin.
                level.setBlockAndUpdate(center.offset(dx, y, z), Blocks.OBSIDIAN.defaultBlockState());
                level.setBlockAndUpdate(center.offset(2 * dx, y, z), inner.defaultBlockState());
            }
            var barrel = center.offset(3 * dx, 0, 0);
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            ((BarrelBlockEntity) level.getBlockEntity(barrel)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        }
        level.setBlockAndUpdate(center.south(2), ModBlocks.DUCRETE.get().defaultBlockState());
        level.setBlockAndUpdate(center.north(2), ModBlocks.CONCRETE_SUPER.get().defaultBlockState());
        level.setBlockAndUpdate(center.north(3), Blocks.BARREL.defaultBlockState());
        ((BarrelBlockEntity) level.getBlockEntity(center.north(3))).setItem(0, new ItemStack(Items.DIAMOND, 3));
        Zombie bunker = zombie(h, center.east(4));
        Zombie exposed = zombie(h, center.south(4));
        var config = ModClothConfig.get();
        int oldBudget = config.explosionWorkBudget, oldDeadline = config.explosionTickTimeMs;
        try {
            var service = new ExplosionService();
            var id = service.enqueueScenario(level, RefStrings.resourceLocation("layered_blast_gametest"), center, radius,
                    true, false, false, false, -1, false, false, true, BombEffectProfile.STANDARD);
            h.assertTrue(bunker.isAlive() && bunker.getHealth() == bunker.getMaxHealth() && !bunker.isOnFire(),
                    "The initial pulse injured the protected occupant");
            h.assertFalse(exposed.isAlive(), "Open-ground control survived the initial pulse");
            config.explosionWorkBudget = 27;
            config.explosionTickTimeMs = 100;
            service.tick(level.getServer());
            h.assertTrue(service.find(id).orElseThrow().cursor() == 27
                            && level.getBlockState(center.east()).isAir() && level.getBlockState(center.west()).isAir(),
                    "The blast did not spend precisely one shell breaching the outer walls");
            // The source world has already lost its first layer. Only the
            // serialized frontier can make the inner layers resist this blast.
            var restored = ExplosionService.load(service.save(new CompoundTag()));
            config.explosionWorkBudget = 9 * 9 * 9 - 27;
            restored.tick(level.getServer());
            h.assertTrue(restored.find(id).orElseThrow().cursor() == 729, "Reload did not resume under the assigned budget");
            h.assertTrue(level.getBlockState(center.east(2)).is(ModBlocks.DUCRETE.get())
                            && level.getBlockState(center.west(2)).is(ModBlocks.CONCRETE_SUPER.get()),
                    "Inner armor ignored energy lost while breaching obsidian");
            h.assertTrue(level.isEmptyBlock(center.south(2)) && level.isEmptyBlock(center.north(2)),
                    "Unlayered control blocks at the same distance incorrectly resisted the blast");
            for (int dx : new int[] {-3, 3}) {
                var entity = level.getBlockEntity(center.offset(dx, 0, 0));
                h.assertTrue(entity instanceof BarrelBlockEntity barrel && barrel.getItem(0).is(Items.DIAMOND)
                                && barrel.getItem(0).getCount() == 3,
                        "A shielded barrel or its contents were destroyed");
            }
            h.assertTrue(level.isEmptyBlock(center.north(3)), "Exposed barrel should not have blanket crater immunity");
            MainRegistry.LOGGER.info("HBM_LAYERED_BLAST_PASS breachedObsidian=true bothInnerMaterials=true inventory=true protectedMob=true openControls=true savedFrontier=true");
        } finally {
            config.explosionWorkBudget = oldBudget;
            config.explosionTickTimeMs = oldDeadline;
            bunker.discard();
            exposed.discard();
        }
        h.succeed();
    }

    private static Zombie zombie(GameTestHelper h, BlockPos pos) {
        Zombie zombie = EntityType.ZOMBIE.create(h.getLevel());
        if (zombie == null) throw new AssertionError("No test zombie");
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }
}
