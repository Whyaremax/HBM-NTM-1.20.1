package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.FabulousHatItem;
import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class StandaloneHeadgearGameTests {
    @GameTest(template = "empty", batch = "standalone_headgear")
    public static void maskUsesSevenPlatesAndMiningHelmetComesFromOriginalChestTypes(GameTestHelper h) {
        var p = new ItemStack(ModItems.PLATE_IRON.get());
        var e = ItemStack.EMPTY;
        var mask = WatzProgressionGameTests.craft(h, "armor/mask_of_infamy", List.of(p,p,p,p,p,p,e,p,e));
        h.assertTrue(mask.is(ModItems.MASK_OF_INFAMY.get()) && mask.getItem() instanceof ArmorItem armor
                        && armor.getEquipmentSlot() == EquipmentSlot.HEAD && armor.getDefense() == 2 && mask.getMaxDamage() == 165,
                "Crafted faceplate is not the original wearable iron mask");
        int mine = find(h, BuiltInLootTables.ABANDONED_MINESHAFT);
        int bonus = find(h, BuiltInLootTables.SPAWN_BONUS_CHEST);
        int dungeon = find(h, BuiltInLootTables.SIMPLE_DUNGEON);
        h.assertTrue(mine >= 8 && mine <= 80 && bonus >= 20 && bonus <= 100 && dungeon == 0,
                "Wrong mining helmet chest frequency: mineshafts=" + mine + ", bonus=" + bonus + ", dungeon=" + dungeon);
        MainRegistry.LOGGER.info("HBM_STANDALONE_HEADGEAR_SOURCE_PASS maskBill=7 mineshaft={} bonus={} dungeon={}", mine, bonus, dungeon);
        h.succeed();
    }

    private static int find(GameTestHelper h, ResourceLocation id) {
        var chest = h.getLevel().getServer().getLootData().getLootTable(id);
        var params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        int found = 0;
        for (int seed = 1; seed <= 256; seed++) {
            var count = chest.getRandomItems(params, seed).stream().filter(stack -> stack.is(ModItems.NO9.get()))
                    .mapToInt(ItemStack::getCount).sum();
            h.assertTrue(count <= 1, "Duplicate mining helmet in one chest roll: " + id);
            found += count;
        }
        return found;
    }

    @GameTest(templateNamespace = "hbm_m_ppe_transplant", template = "empty", batch = "fabulous_hat")
    public static void fabulousHatHasSurvivalLootAndOriginalDamageThreshold(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        zombie.setNoAi(true);
        try {
            var hat = new ItemStack(ModItems.NOSSY_HAT.get());
            h.assertTrue(hat.getItem() instanceof FabulousHatItem armor && armor.getEquipmentSlot() == EquipmentSlot.HEAD
                    && armor.getDefense() == 3 && hat.getMaxDamage() == 440 && hat.getMaxStackSize() == 1,
                    "Fabulous Hat did not retain the original alloy headgear stats");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.of(hat.save(new CompoundTag())));
            var melee = player.damageSources().mobAttack(zombie);
            h.assertTrue(!player.hurt(melee, 2F) && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS),
                    "Low blockable hit leaked through, or the hat acted like a respirator");
            var event = new LivingHurtEvent(player, melee, 5F);
            PowerArmorHandlers.onLivingHurt(event);
            h.assertTrue(event.getAmount() == 3F, "Hat did not subtract two from a larger hit");
            var magic = new LivingHurtEvent(player, player.damageSources().magic(), 5F);
            PowerArmorHandlers.onLivingHurt(magic);
            h.assertTrue(magic.getAmount() == 5F, "Hat stopped armor-bypassing damage");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, hat);
            var unworn = new LivingHurtEvent(player, melee, 5F);
            PowerArmorHandlers.onLivingHurt(unworn);
            h.assertTrue(unworn.getAmount() == 5F, "Holding the hat granted protection");

            int playerDrops = 0;
            for (var type : List.of(EntityType.ZOMBIE, EntityType.HUSK)) {
                var table = h.getLevel().getServer().getLootData().getLootTable(type.getDefaultLootTable());
                var withPlayer = new LootParams.Builder(h.getLevel())
                        .withParameter(LootContextParams.THIS_ENTITY, zombie)
                        .withParameter(LootContextParams.ORIGIN, zombie.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, player.damageSources().playerAttack(player))
                        .withParameter(LootContextParams.KILLER_ENTITY, player)
                        .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                        .create(LootContextParamSets.ENTITY);
                var withoutPlayer = new LootParams.Builder(h.getLevel())
                        .withParameter(LootContextParams.THIS_ENTITY, zombie)
                        .withParameter(LootContextParams.ORIGIN, zombie.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, zombie.damageSources().fall())
                        .create(LootContextParamSets.ENTITY);
                int count = 0;
                for (int seed = 1; seed <= 1_024; seed++) {
                    count += table.getRandomItems(withPlayer, seed).stream()
                            .filter(stack -> stack.is(ModItems.NOSSY_HAT.get())).mapToInt(ItemStack::getCount).sum();
                    h.assertTrue(table.getRandomItems(withoutPlayer, seed).stream()
                            .noneMatch(stack -> stack.is(ModItems.NOSSY_HAT.get())), "Environmental damage rolled hat loot");
                }
                h.assertTrue(count > 0 && count < 40, "Missing or overcommon dropped hat from " + type + ": " + count);
                playerDrops += count;
            }
            MainRegistry.LOGGER.info("HBM_FABULOUS_HAT_PASS damageThreshold=2 lootRolls={}", playerDrops);
            h.succeed();
        } finally {
            player.discard();
            zombie.discard();
        }
    }

    @GameTest(template = "empty", batch = "standalone_headgear")
    public static void miningHelmetBlocksSmallHitsAndLampStateBelongsToEquippedStack(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        var pig = h.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
        pig.setNoAi(true);
        try {
            var helmet = new ItemStack(ModItems.NO9.get());
            h.assertTrue(helmet.getItem() instanceof MiningHelmetItem armor && armor.getDefense() == 3
                            && armor.getEquipmentSlot() == EquipmentSlot.HEAD && !helmet.isDamageableItem() && helmet.getMaxStackSize() == 1,
                    "Wrong mining helmet equipment or legacy durability");
            player.getInventory().setItem(0, helmet.copy());
            h.assertFalse(MiningHelmetItem.setLamp(player, true), "A held but unworn helmet accepted lamp mode");
            player.setItemSlot(EquipmentSlot.HEAD, helmet);
            var melee = player.damageSources().mobAttack(pig);
            h.assertFalse(player.hurt(melee, .5F), "The mining helmet didn't cancel a real half-point hit");
            var ordinary = new LivingHurtEvent(player, melee, 3F);
            PowerArmorHandlers.onLivingHurt(ordinary);
            h.assertTrue(ordinary.getAmount() == 2.5F, "Mining helmet didn't subtract a half point");
            var magic = new LivingHurtEvent(player, player.damageSources().magic(), 3F);
            PowerArmorHandlers.onLivingHurt(magic);
            h.assertTrue(magic.getAmount() == 3F && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS),
                    "Helmet blocked armor-bypassing damage or acquired a respirator seal");
            h.assertTrue(MiningHelmetItem.setLamp(player, true) && !MiningHelmetItem.setLamp(player, true), "Lamp intent was not idempotent");
            var saved = ItemStack.of(helmet.save(new CompoundTag()));
            h.assertTrue(MiningHelmetItem.isLampOn(saved) && !MiningHelmetItem.isLampOn(player.getInventory().getItem(0)),
                    "Lamp did not survive save or leaked onto another helmet");
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.MASK_OF_INFAMY.get()));
            h.assertTrue(!MiningHelmetItem.setLamp(player, true) && !RespiratorItem.blockExposure(player, Protection.LUNG_GAS),
                    "Mask of Infamy acquired lamp support or a respirator seal");
            MainRegistry.LOGGER.info("HBM_STANDALONE_HEADGEAR_PROTECTION_PASS threshold=.5 realHitCanceled=true localLampSave=true armorBypass=true");
        } finally {
            player.discard();
            pig.discard();
        }
        h.succeed();
    }
}
