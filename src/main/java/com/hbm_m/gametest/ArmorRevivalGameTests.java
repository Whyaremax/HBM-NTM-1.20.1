package com.hbm_m.gametest;

import com.hbm_m.armormod.item.ArmorRevivalItem;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.handler.MedicalArmorLoot;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.radiation.PlayerHandler;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ArmorRevivalGameTests {
    @GameTest(template = "empty", batch = "ppe_revival_sources")
    public static void revivalUpgradesKeepOriginalSurvivalSources(GameTestHelper h) {
        var level = h.getLevel();
        var scrumpy = ModItems.SCRUMPY.get();
        var whiskey = ModItems.WILD_P.get();
        var loot = level.getServer().getLootData();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO))).create(LootContextParamSets.CHEST);
        for (var id : List.of(BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.DESERT_PYRAMID)) {
            var table = loot.getLootTable(id);
            h.assertTrue(table.getPool(MedicalArmorLoot.SCRUMPY_POOL) != null && rolls(table, params, scrumpy), "No Scrumpy in live " + id);
        }
        var redRoom = loot.getLootTable(RedRoomLockBlock.LOOT);
        h.assertTrue(rolls(redRoom, params, scrumpy) && rolls(redRoom, params, whiskey), "Missing original Red Room drinks");
        h.assertFalse(level.getRecipeManager().getRecipes().stream().map(recipe -> recipe.getResultItem(level.registryAccess()))
                .anyMatch(stack -> stack.is(scrumpy) || stack.is(whiskey)), "Loot-only drinks have a crafting recipe");
        var shackles = ProtectiveArmorModGameTests.craft(h, ModItems.SHACKLES.get(), Map.of('C', Items.CHAIN,
                'I', ModItems.getIngot(ModIngots.CHAINSSTEEL).get()), "CIC", "C C", "I I");
        for (var item : List.of(scrumpy, whiskey, shackles.getItem())) {
            h.assertTrue(ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_LEGGINGS), new ItemStack(item)), "Leggings rejected " + item);
            for (var bad : List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_BOOTS))
                h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(bad), new ItemStack(item)), "Wrong armor accepted " + item);
        }
        h.assertFalse(new ItemStack(whiskey).isRepairable(), "Charges can be reset by combining damaged bottles");
        MainRegistry.LOGGER.info("HBM_REVIVAL_SOURCES_PASS chestTables=2 redRoomDrinks=2 chains=4 chainsteel=3 legsOnly=true noRepair=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_revival_finite")
    public static void bottlesReviveRealHitsAndPayFiniteCharges(GameTestHelper h) {
        var p = player(h, 1);
        var config = ModClothConfig.get();
        boolean old = config.enableRadiation;
        try {
            config.enableRadiation = true;
            p.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, p, Items.IRON_LEGGINGS, ModItems.SCRUMPY.get()));
            PlayerHandler.setPlayerRads(p, config.maxPlayerRad + 100);
            PlayerHandler.inflictLethalRadiation(p);
            requireAlive(h, p);
            h.assertTrue(installed(p).isEmpty() && PlayerHandler.getPlayerRads(p) == 0, "Scrumpy did not pay for a lethal radiation revival");
            h.assertTrue(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Missing three-second revival Resistance");

            var whiskey = ModItems.WILD_P.get();
            p.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, p, Items.IRON_LEGGINGS, whiskey));
            p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            lethal(p);
            requireAlive(h, p);
            h.assertTrue(p.getOffhandItem().isEmpty() && installed(p).getDamageValue() == 0, "Held totem and fitted upgrade both paid the same hit");
            for (int use = 1; use <= 3; use++) {
                var saved = p.getItemBySlot(EquipmentSlot.LEGS).save(new CompoundTag());
                p.setItemSlot(EquipmentSlot.LEGS, ItemStack.of(saved));
                lethal(p);
                requireAlive(h, p);
                var upgrade = installed(p);
                h.assertTrue(use < 3 ? upgrade.is(whiskey) && upgrade.getDamageValue() == use : upgrade.isEmpty(),
                        "Lost or duplicated a Wild Pegasus charge at use " + use);
            }
            var carried = new ItemStack(whiskey);
            carried.getOrCreateTag().putBoolean("hbm_test_carried_revive", true);
            p.getInventory().add(carried);
            lethal(p);
            // A real death empties inventory into drops unless keepInventory is enabled.
            var found = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    p.getBoundingBox().inflate(4), entity -> entity.getItem().is(whiskey)
                            && entity.getItem().getOrCreateTag().getBoolean("hbm_test_carried_revive"));
            h.assertTrue(p.isDeadOrDying() && p.getInventory().countItem(whiskey) + found.size() == 1,
                    "A merely carried bottle revived its wearer or got consumed");
            found.forEach(net.minecraft.world.entity.item.ItemEntity::discard);
        } finally { config.enableRadiation = old; p.discard(); }
        MainRegistry.LOGGER.info("HBM_REVIVAL_FINITE_PASS scrumpyLethalRad=true vanillaTotemFirst=true wildUses=3 savedCharges=true carriedNoRevive=true aliveLimbs=true firstAid={}",
                ModList.get().isLoaded("firstaid"));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_revival_shackles")
    public static void shacklesPreserveEscalationAndDoNotCheatRadiationOrVoid(GameTestHelper h) {
        var p = player(h, 1);
        var capped = player(h, 2);
        var voidPlayer = player(h, 3);
        var config = ModClothConfig.get();
        boolean old = config.enableRadiation;
        try {
            config.enableRadiation = true;
            var shackles = ModItems.SHACKLES.get();
            for (var target : List.of(p, capped)) target.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, target, Items.IRON_LEGGINGS, shackles));
            int sum = 0;
            for (int i = 1; i <= 3; i++) {
                lethal(p);
                requireAlive(h, p);
                sum += i * i;
                h.assertTrue(ArmorRevivalItem.shacklesUses(installed(p)) == i && PlayerHandler.getPlayerRads(p) == sum
                        && !p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Wrong Shackles cost or free Resistance at use " + i);
                p.setItemSlot(EquipmentSlot.LEGS, ItemStack.of(p.getItemBySlot(EquipmentSlot.LEGS).save(new CompoundTag())));
            }
            PlayerHandler.setPlayerRads(capped, Math.min(1000F, config.maxPlayerRad));
            lethal(capped);
            h.assertTrue(capped.isDeadOrDying() && ArmorRevivalItem.shacklesUses(installed(capped)) == 0, "Over-limit Shackles still revived");
            readyForHit(p);
            PlayerHandler.setPlayerRads(p, config.maxPlayerRad + 100);
            var doomedLeggings = p.getItemBySlot(EquipmentSlot.LEGS);
            PlayerHandler.inflictLethalRadiation(p);
            h.assertTrue(p.isDeadOrDying() && ArmorRevivalItem.shacklesUses(ArmorModificationHelper.pryMod(doomedLeggings, ArmorModificationHelper.extra)) == 3,
                    "Shackles exploited the pre-totem lethal-radiation dose reset");
            voidPlayer.setItemSlot(EquipmentSlot.LEGS, MedicalArmorGameTests.fit(h, voidPlayer, Items.IRON_LEGGINGS, ModItems.SCRUMPY.get()));
            var voidLeggings = voidPlayer.getItemBySlot(EquipmentSlot.LEGS);
            voidPlayer.hurt(voidPlayer.damageSources().fellOutOfWorld(), 10_000);
            h.assertTrue(voidPlayer.isDeadOrDying() && ArmorModificationHelper.pryMod(voidLeggings, ArmorModificationHelper.extra).is(ModItems.SCRUMPY.get()),
                    "Armor revival bypassed the void or consumed Scrumpy on an unsaved death");
        } finally { config.enableRadiation = old; p.discard(); capped.discard(); voidPlayer.discard(); }
        MainRegistry.LOGGER.info("HBM_REVIVAL_SHACKLES_PASS costs=1/4/9 noResistance=true saved=true doseCap=true lethalRadBlocked=true voidBlocked=true firstAid={}",
                ModList.get().isLoaded("firstaid"));
        h.succeed();
    }

    static void readyForHit(ServerPlayer player) {
        player.invulnerableTime = 0;
        player.removeAllEffects();
    }

    static void lethal(ServerPlayer player) {
        readyForHit(player);
        player.hurt(player.damageSources().magic(), 10_000F);
    }

    private static boolean rolls(LootTable table, LootParams params, Item target) {
        return java.util.stream.LongStream.rangeClosed(1, 320).anyMatch(seed -> table.getRandomItems(params, seed).stream().anyMatch(stack -> stack.is(target)));
    }

    private static ServerPlayer player(GameTestHelper h, int x) {
        var result = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(x, 2, 1)));
        result.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(result);
        PlayerHandler.setPlayerRads(result, 0);
        return result;
    }

    private static void requireAlive(GameTestHelper h, ServerPlayer player) {
        h.assertTrue(player.isAlive() && !player.isDeadOrDying() && player.getHealth() > 0, "Revival left the player dead or at zero health");
        if (ModList.get().isLoaded("firstaid")) ArmorGameTests.assertFirstAidVitalPartsAlive(h, player);
    }

    private static ItemStack installed(ServerPlayer player) {
        return ArmorModificationHelper.pryMod(player.getItemBySlot(EquipmentSlot.LEGS), ArmorModificationHelper.extra);
    }
}
