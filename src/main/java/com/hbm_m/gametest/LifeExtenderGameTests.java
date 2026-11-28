package com.hbm_m.gametest;

import com.hbm_m.armormod.item.LifeExtenderItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.worldgen.AustraliumDepositFilter;
import java.util.Collections;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class LifeExtenderGameTests {
    @GameTest(template = "empty", batch = "ppe_life_extender_recipe")
    public static void rareOreSmeltsIntoAnOriginalLifeExtender(GameTestHelper h) {
        var level = h.getLevel();
        var feature = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .get(RefStrings.resourceLocation("ore_australium_placed"));
        h.assertTrue(feature != null && feature.feature().value().config() instanceof OreConfiguration configuration
                        && configuration.size == 50, "The legacy Australium vein definition was not loaded");
        var restriction = feature.placement().stream().filter(AustraliumDepositFilter.class::isInstance).findFirst().orElseThrow();
        h.assertTrue(restriction.getPositions(null, level.random, new BlockPos(-450, 15, -350)).count() == 1
                        && restriction.getPositions(null, level.random, new BlockPos(-451, 15, -400)).count() == 0
                        && restriction.getPositions(null, level.random, new BlockPos(-400, 29, -349)).count() == 0,
                "Ore placement forgot the original horizontal deposit boundary");
        var ore = ModBlocks.ORE_AUSTRALIUM.get();
        h.assertTrue(ore.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                        && new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(ore.defaultBlockState())
                        && !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(ore.defaultBlockState()),
                "The ore cannot be safely mined with a survival iron pickaxe");
        var furnaceAt = new BlockPos(3, 1, 3);
        h.setBlock(furnaceAt, Blocks.BLAST_FURNACE);
        var furnace = (AbstractFurnaceBlockEntity) h.getBlockEntity(furnaceAt);
        furnace.setItem(0, new ItemStack(ore, 9));
        furnace.setItem(1, new ItemStack(Items.COAL, 2));
        for (int tick = 0; tick < 900; tick++)
            AbstractFurnaceBlockEntity.serverTick(level, furnace.getBlockPos(), furnace.getBlockState(), furnace);
        var nuggets = furnace.getItem(2);
        h.assertTrue(nuggets.is(ModItems.NUGGET_AUSTRALIUM.get()) && nuggets.getCount() == 9 && furnace.getItem(0).isEmpty(),
                "An actual fueled furnace failed to consume nine ores and produce nine nuggets");
        var ingot = WatzProgressionGameTests.craft(h, "crafting/australium_ingot_from_nuggets",
                Collections.nCopies(9, nuggets.copyWithCount(1)));
        h.assertTrue(ingot.is(ModItems.getIngot(ModIngots.AUSTRALIUM).get()), "Australium nuggets did not become one ingot");
        var steel = new ItemStack(ModItems.PLATE_WELDED_STEEL.get());
        var wire = new ItemStack(ModItems.WIRE_DENSE_GOLD.get());
        var plastic = new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get());
        var upgrade = WatzProgressionGameTests.craft(h, "armor/australium_iii",
                java.util.List.of(wire, steel, wire, plastic, ingot, plastic, steel, plastic, steel));
        h.assertTrue(upgrade.is(ModItems.AUSTRALIUM_III.get()), "Original Australium recipe did not produce the Life Extender");
        MainRegistry.LOGGER.info("HBM_LIFE_EXTENDER_RECIPE_PASS fixedDeposit=true ironPick=true fueledFurnace=9 exactIngots=true originalBill=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_life_extender_shield")
    public static void wearableShieldSpendsAndRegeneratesBeforeLimbDamage(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(2, 5, 2)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var module = new ItemStack(ModItems.AUSTRALIUM_III.get());
        player.getInventory().add(module.copy());
        try {
            ticks(player, 160);
            h.assertTrue(LifeExtenderItem.charge(player) == 0, "Carrying the tool provided a shield");
            var menu = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
            var armor = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
            var insert = menu.getSlot(ArmorModificationHelper.kevlar);
            armor.set(new ItemStack(Items.LEATHER_HELMET));
            h.assertFalse(insert.mayPlace(module), "Helmet accepted a chest-only insert");
            armor.set(new ItemStack(Items.LEATHER_CHESTPLATE));
            h.assertTrue(insert.mayPlace(module), "Chest slot rejected the original insert");
            insert.set(module);
            player.setItemSlot(EquipmentSlot.CHEST, armor.remove(1));
            ticks(player, 60);
            h.assertTrue(LifeExtenderItem.charge(player) == 0, "Shield began charging before sixty quiet ticks");
            ticks(player, 100);
            h.assertTrue(LifeExtenderItem.charge(player) == 25 && player.getMaxHealth() == 20
                    && player.getAbsorptionAmount() == 0, "Shield failed to reach the original 25 or changed health attributes");
            float health = player.getHealth();
            player.hurt(player.damageSources().magic(), 8f);
            h.assertTrue(LifeExtenderItem.charge(player) == 17 && player.getHealth() == health,
                    "A live hit damaged the wearer or did not debit the shield");
            var saved = player.saveWithoutId(new CompoundTag());
            player.getPersistentData().remove("hbm_m:life_extender");
            player.load(saved);
            h.assertTrue(LifeExtenderItem.charge(player) == 17, "Saved shield charge did not survive entity reload");
            ticks(player, 60);
            h.assertTrue(LifeExtenderItem.charge(player) == 17, "Reload skipped the post-hit delay");
            ticks(player, 1);
            h.assertTrue(Math.abs(LifeExtenderItem.charge(player) - 17.005f) < .0005f, "Recharge did not begin at the original rate");
            ticks(player, 100);
            h.assertTrue(LifeExtenderItem.charge(player) == 25, "The partially drained shield did not refill");

            var voidDamage = new LivingHurtEvent(player, player.damageSources().fellOutOfWorld(), 100);
            PowerArmorHandlers.onLivingHurt(voidDamage);
            h.assertTrue(voidDamage.getAmount() == 100 && LifeExtenderItem.charge(player) == 25, "The shield consumed or blocked void damage");
            var remainder = new LivingHurtEvent(player, player.damageSources().magic(), 28.5f);
            PowerArmorHandlers.onLivingHurt(remainder);
            h.assertTrue(remainder.getAmount() == 3.5f && LifeExtenderItem.charge(player) == 0, "An oversized hit did not pass the exact remainder");
            ticks(player, 160);
            var fitted = player.getItemBySlot(EquipmentSlot.CHEST);
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            ticks(player, 1);
            player.setItemSlot(EquipmentSlot.CHEST, fitted);
            h.assertTrue(LifeExtenderItem.charge(player) == 0, "Unequipping left shield charge available to a refit");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_LIFE_EXTENDER_SHIELD_PASS chestOnly=true carriedInert=true realHit=true exactRemainder=true delay60=true saved=true unfitCleared=true voidUntouched=true");
        h.succeed();
    }

    private static void ticks(net.minecraft.server.level.ServerPlayer player, int count) {
        for (int i = 0; i < count; i++) LifeExtenderItem.tickPlayer(player);
    }
}
