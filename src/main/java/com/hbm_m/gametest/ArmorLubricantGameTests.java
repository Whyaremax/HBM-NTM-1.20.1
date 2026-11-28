package com.hbm_m.gametest;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.CyberCrabAssemblerBlock;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.mob.CyberCrabEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ArmorLubricantGameTests {
    @GameTest(template = "empty", batch = "ppe_vt40_wear", timeoutTicks = 60)
    public static void fittedOilReducesWearWithoutRepairingOrHealing(GameTestHelper h) {
        var p = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setNoGravity(true);
        p.setGameMode(GameType.SURVIVAL);
        var oil = ModItems.WD40.get();
        var fitted = MedicalArmorGameTests.fit(h, p, Items.IRON_CHESTPLATE, oil);
        fitted.setDamageValue(10);
        var reloaded = ItemStack.of(fitted.save(new CompoundTag()));
        h.assertTrue(ArmorModificationHelper.pryMod(reloaded, ArmorModificationHelper.extra).is(oil), "VT-40 was lost on reload");
        var worn = new ItemStack(Items.IRON_CHESTPLATE);
        p.setItemSlot(EquipmentSlot.CHEST, worn);
        p.getRandom().setSeed(MedicalArmorGameTests.seed(5, 1));
        reloaded.hurtAndBreak(1, p, l -> {});
        h.assertTrue(reloaded.getDamageValue() == 11, "Unworn VT-40 prevented wear");
        p.getInventory().add(new ItemStack(oil));
        p.getRandom().setSeed(MedicalArmorGameTests.seed(5, 1));
        worn.hurtAndBreak(2, p, l -> {});
        h.assertTrue(worn.getDamageValue() == 2, "Oil carried in inventory protected unfitted armor");
        p.setItemSlot(EquipmentSlot.CHEST, reloaded);
        for (int roll = 0; roll < 5; roll++) {
            reloaded.setDamageValue(11);
            p.getRandom().setSeed(MedicalArmorGameTests.seed(5, roll));
            reloaded.hurtAndBreak(3, p, l -> {});
            h.assertTrue(reloaded.getDamageValue() == (roll == 0 ? 14 : 13), "Incorrect wear on roll " + roll);
        }
        reloaded.setDamageValue(17);
        p.getRandom().setSeed(MedicalArmorGameTests.seed(5, 1));
        reloaded.hurtAndBreak(1, p, l -> {});
        h.assertTrue(reloaded.getDamageValue() == 17, "A single prevented point repaired existing wear");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == 24,
                "Waiting for fitted +4 max health")).thenExecute(() -> p.setItemSlot(EquipmentSlot.CHEST, worn))
                .thenWaitUntil(() -> h.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == 20,
                        "Waiting for max health bonus to disappear")).thenExecute(() -> {
                    p.discard();
                    MainRegistry.LOGGER.info("HBM_VT40_WEAR_PASS fittedOnly=true fiveOutcomes=true noFreeRepairs=true saved=true twoHearts=true firstAid={}",
                            ModList.get().isLoaded("firstaid"));
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "ppe_cyber_crab", timeoutTicks = 265)
    public static void assemblerSpawnsCyberCrabsAndTheirKillPaysTheOriginalDrop(GameTestHelper h) {
        var level = h.getLevel();
        var position = new BlockPos(2, 1, 2);
        var assembler = (CyberCrabAssemblerBlock) ModBlocks.METEOR_SPAWNER.get();
        var abs = h.absolutePos(position);
        var search = new AABB(abs.offset(-5, -2, -5), abs.offset(6, 4, 6));
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(position.offset(0, 1, 2)));
        p.setGameMode(GameType.SURVIVAL);
        var w = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        h.setBlock(position, assembler);
        h.setBlock(position.above(), Blocks.STONE);
        assembler.tick(assembler.defaultBlockState(), level, abs, level.getRandom());
        h.assertTrue(level.getEntitiesOfClass(CyberCrabEntity.class, search).isEmpty(), "Assembler spawned through solid stone");
        h.setBlock(position.above(), Blocks.AIR);
        h.assertTrue(level.getBlockTicks().hasScheduledTick(abs, assembler), "The natural assembler timer was not scheduled by vanilla");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!level.getEntitiesOfClass(CyberCrabEntity.class, search).isEmpty(),
                "Waiting for actual scheduled Cyber Crab spawn")).thenExecute(() -> {
                    boolean loot = w.get();
                    var crabs = new ArrayList<>(level.getEntitiesOfClass(CyberCrabEntity.class, search));
                    try {
                        var crab = crabs.get(0);
                        h.assertTrue(crab.getMaxHealth() == 4F && com.hbm_m.util.ContaminationUtil.isRadImmune(crab)
                                        && !crab.hurt(ModDamageSources.tau(p, p), 10F), "Crab lost its legacy attributes or immunities");
                        w.set(true, level.getServer());
                        requireDrop(h, crab, p.damageSources().playerAttack(p), 0, true);
                        requireDrop(h, crab, p.damageSources().playerAttack(p), 1, false);
                        requireDrop(h, crab, crab.damageSources().generic(), 0, false);
                        w.set(false, level.getServer());
                        requireDrop(h, crab, p.damageSources().playerAttack(p), 0, false);
                        h.assertFalse(level.getRecipeManager().getRecipes().stream()
                                .anyMatch(recipe -> recipe.getResultItem(level.registryAccess()).is(ModItems.WD40.get())), "VT-40 is not loot-only");

                        // Move the first crab clear of the mouth so only the population cap can prevent a sixth spawn.
                        crab.setPos(abs.getX() - 2, abs.getY() + 1, abs.getZ() + .5);
                        for (int i = 1; i < CyberCrabAssemblerBlock.MAX_NEARBY; i++) {
                            var more = ModEntities.CYBER_CRAB.get().create(level);
                            more.setNoAi(true);
                            more.setPos(abs.getX() - 2, abs.getY() + 1, abs.getZ() + i * .5);
                            h.assertTrue(level.addFreshEntity(more), "Failed to place population control crab");
                            crabs.add(more);
                        }
                        h.assertTrue(level.getEntitiesOfClass(CyberCrabEntity.class, search).size() == CyberCrabAssemblerBlock.MAX_NEARBY,
                                "Population-cap witness was not loaded");
                        assembler.tick(assembler.defaultBlockState(), level, abs, level.getRandom());
                        h.assertTrue(level.getEntitiesOfClass(CyberCrabEntity.class, search).size() == CyberCrabAssemblerBlock.MAX_NEARBY,
                                "Assembler exceeded the local cap");
                    } finally {
                        w.set(loot, level.getServer());
                        crabs.forEach(CyberCrabEntity::discard);
                        p.discard();
                        h.setBlock(position, Blocks.AIR);
                    }
                    MainRegistry.LOGGER.info("HBM_VT40_CRAB_PASS scheduledSpawn=true coveredMouthSafe=true cap=5 playerKillOnly=true dropRate=1/500 lootOnly=true");
                }).thenSucceed();
    }

    private static void requireDrop(GameTestHelper h, CyberCrabEntity crab, net.minecraft.world.damagesource.DamageSource damage,
                                    int roll, boolean expected) {
        var results = new ArrayList<ItemEntity>();
        crab.getRandom().setSeed(MedicalArmorGameTests.seed(500, roll));
        MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(crab, damage, results, 0, true));
        h.assertTrue(results.stream().anyMatch(drop -> drop.getItem().is(ModItems.WD40.get())) == expected,
                "Wrong VT-40 loot for roll " + roll + " and damage " + damage);
    }
}
