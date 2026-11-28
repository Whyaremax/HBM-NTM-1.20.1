package com.hbm_m.gametest;

import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.entity.mob.EntityCreeperNuclear;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.handler.EntityEffectHandler;
import com.hbm_m.handler.MedicalArmorLoot;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class HeartUpgradeGameTests {
    @GameTest(template = "empty", batch = "ppe_heart_craft", timeoutTicks = 70)
    public static void allHeartUpgradesCraftAndWearWithOriginalChestSlot(GameTestHelper h) {
        var hearts = ModItems.HEART_PIECE.get();
        var container = ProtectiveArmorModGameTests.craft(h, ModItems.HEART_CONTAINER.get(), Map.of('H', hearts,
                'A', ModItems.getIngot(ModIngots.ALUMINUM).get(), 'C', ModItems.COIN_CREEPER.get()), "HAH", "ACA", "HAH");
        var booster = ProtectiveArmorModGameTests.craft(h, ModItems.HEART_BOOSTER.get(), Map.of('H', container.getItem(),
                'G', Items.GOLD_INGOT, 'M', ModItems.MORNING_GLORY.get(), 'C', ModItems.COIN_MASKMAN.get()), "GHG", "MCM", "GHG");
        ItemStack darkness = ItemStack.EMPTY;
        for (var coke : List.of(ModItems.COAL_COKE.get(), ModItems.LIGNITE_COKE.get(), ModItems.PETROLEUM_COKE.get()))
            darkness = ProtectiveArmorModGameTests.craft(h, ModItems.HEART_FAB.get(), Map.of('H', booster.getItem(),
                    'G', ModItems.BILLET_POLONIUM.get(), 'M', coke, 'C', ModItems.COIN_WORM.get()), "GHG", "MCM", "GHG");
        var diamond = ProtectiveArmorModGameTests.craft(h, ModItems.BLACK_DIAMOND.get(), Map.of('N', ModItems.NUGGET_AU198.get(),
                'I', ModItems.INK.get(), 'G', ModItems.GEM_VOLCANIC.get()), "NIN", "IGI", "NIN");

        var p = CompatibilityGameTests.makeTickedHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setNoGravity(true);
        p.setGameMode(GameType.SURVIVAL);
        var upgrades = List.of(hearts, container.getItem(), booster.getItem(), darkness.getItem(), diamond.getItem());
        double[] bonuses = {5, 20, 40, 60, 40};
        var fitted = new ArrayList<ItemStack>();
        for (int i = 0; i < bonuses.length; i++) {
            var item = upgrades.get(i);
            for (var bad : List.of(Items.IRON_HELMET, Items.IRON_LEGGINGS, Items.IRON_BOOTS))
                h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(bad), new ItemStack(item)), "Non-chest armor accepted " + item);
            var saved = ItemStack.of(MedicalArmorGameTests.fit(h, p, Items.IRON_CHESTPLATE, item).save(new CompoundTag()));
            var mods = saved.getAttributeModifiers(EquipmentSlot.CHEST).get(Attributes.MAX_HEALTH);
            h.assertTrue(mods.size() == 1 && mods.iterator().next().getAmount() == bonuses[i], "Wrong or duplicate health bonus for " + item);
            fitted.add(saved);
        }
        verifyOldHelmet(h, p, upgrades.get(3));
        p.setItemSlot(EquipmentSlot.CHEST, fitted.get(3));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == 80, "Waiting for Heart of Darkness equip"))
                .thenExecute(() -> p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY))
                .thenWaitUntil(() -> h.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == 20, "Removed Heart retained extra health"))
                .thenExecute(() -> {
                    p.discard();
                    MainRegistry.LOGGER.info("HBM_HEART_CRAFT_PASS recipes=4 bonuses=5/20/40/60/40 cokeKinds=3 chestOnly=true saved=true recoveredOldFit=true liveEquip=true firstAid={}",
                            ModList.get().isLoaded("firstaid"));
                }).thenSucceed();
    }

    private static void verifyOldHelmet(GameTestHelper h, net.minecraft.server.level.ServerPlayer p, Item upgrade) {
        var helmet = new ItemStack(Items.IRON_HELMET);
        var tag = helmet.getOrCreateTag();
        var mods = new CompoundTag();
        mods.put(ArmorModificationHelper.MOD_SLOT_KEY_PREFIX + ArmorModificationHelper.extra, new ItemStack(upgrade).save(new CompoundTag()));
        tag.put(ArmorModificationHelper.MOD_COMPOUND_KEY, mods);
        var ours = ArmorModificationHelper.MODIFIER_UUIDS.get(EquipmentSlot.HEAD.getIndex());
        var foreign = UUID.fromString("1a0b9d15-c57f-4b81-bbaa-6dac5905ef28");
        helmet.addAttributeModifier(Attributes.MAX_HEALTH, new AttributeModifier(ours, "Old HBM health", 60, AttributeModifier.Operation.ADDITION), EquipmentSlot.HEAD);
        tag.getList("AttributeModifiers", Tag.TAG_COMPOUND).getCompound(0).putBoolean(ArmorModificationHelper.MODIFIER_MARKER_KEY, true);
        helmet.addAttributeModifier(Attributes.MAX_HEALTH, new AttributeModifier(foreign, "Foreign health", 2, AttributeModifier.Operation.ADDITION), EquipmentSlot.HEAD);
        var health = helmet.getAttributeModifiers(EquipmentSlot.HEAD).get(Attributes.MAX_HEALTH);
        h.assertTrue(health.size() == 1 && health.iterator().next().getId().equals(foreign), "Saved wrong-slot upgrade active or foreign bonus stripped");
        var table = new ArmorTableMenu(1, p.getInventory(), p.blockPosition());
        var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        center.set(helmet);
        h.assertTrue(table.getSlot(ArmorModificationHelper.extra).getItem().is(upgrade), "Old wrong-slot item was not recoverable");
        table.quickMoveStack(p, ArmorModificationHelper.extra);
        var recovered = center.remove(1);
        h.assertTrue(p.getInventory().countItem(upgrade) == 1 && ArmorModificationHelper.pryMod(recovered, ArmorModificationHelper.extra).isEmpty(),
                "Recovering the invalid saved upgrade lost or duplicated it");
    }

    @GameTest(template = "empty", batch = "ppe_heart_loot")
    public static void heartPieceAndNuclearCreeperCoinHaveRealSurvivalSources(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, pos.offset(0, 0, 2));
        p.setGameMode(GameType.SURVIVAL);
        var result = ModItems.HEART_PIECE.get();
        var tableIds = List.of(BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.DESERT_PYRAMID, BuiltInLootTables.JUNGLE_TEMPLE);
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
        var rule = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean old = rule.get();
        var config = com.hbm_m.config.ModClothConfig.get();
        boolean radiation = config.enableRadiation;
        try {
            for (var id : tableIds) {
                var loot = level.getServer().getLootData().getLootTable(id);
                h.assertTrue(loot.getPool(MedicalArmorLoot.HEART_PIECE_POOL) != null
                        && java.util.stream.LongStream.range(0, 250).anyMatch(seed -> loot.getRandomItems(params, seed + 1).stream().anyMatch(s -> s.is(result))),
                        "No Heart Piece in actual " + id + " rolls");
            }
            h.assertFalse(level.getRecipeManager().getRecipes().stream().anyMatch(r -> r.getResultItem(level.registryAccess()).is(result)), "Loot-only heart acquired a recipe");
            var zombie = EntityType.ZOMBIE.create(level);
            var damage = p.damageSources().playerAttack(p);
            var loot = new ArrayList<ItemEntity>();
            rule.set(true, level.getServer());
            zombie.getRandom().setSeed(MedicalArmorGameTests.seed(1000, 0));
            MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(zombie, damage, loot, 0, true));
            h.assertTrue(loot.size() == 1 && loot.get(0).getItem().is(result), "Player hostile kill missed its 1/1,000 roll");
            loot.clear();
            zombie.getRandom().setSeed(MedicalArmorGameTests.seed(1000, 0));
            MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(zombie, zombie.damageSources().fall(), loot, 0, false));
            h.assertTrue(loot.isEmpty(), "An environmental death awarded a Heart Piece");
            zombie.discard();

            config.enableRadiation = true;
            h.setBlock(new BlockPos(1, 2, 2), ModBlocks.POLONIUM210_BLOCK.get());
            var plain = EntityType.CREEPER.create(level);
            plain.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
            for (int i = 0; i < 140 && HbmLivingProps.getRadiation(plain) < 200; i++) EntityEffectHandler.onUpdate(plain);
            h.assertTrue(HbmLivingProps.getRadiation(plain) >= 200, "Placed Polonium-210 did not expose the ordinary creeper");
            plain.getRandom().setSeed(MedicalArmorGameTests.seed(3, 0));
            EntityEffectHandler.onUpdate(plain);
            var area = new AABB(pos).inflate(2);
            var nuclear = level.getEntitiesOfClass(EntityCreeperNuclear.class, area);
            h.assertTrue(plain.isRemoved() && nuclear.size() == 1, "The live mutation did not produce one Nuclear Creeper");
            var creep = nuclear.get(0);
            creep.setNoAi(true);
            creep.setHealth(0);
            creep.getRandom().setSeed(MedicalArmorGameTests.seed(3, 0));
            creep.die(damage);
            var drops = level.getEntitiesOfClass(ItemEntity.class, area);
            h.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ModItems.COIN_CREEPER.get())), "The slayed mutant didn't drop its rolled coin");
            drops.forEach(ItemEntity::discard);
            creep.discard();
        } finally {
            rule.set(old, level.getServer());
            config.enableRadiation = radiation;
            h.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
            p.discard();
        }
        MainRegistry.LOGGER.info("HBM_HEART_LOOT_PASS chestTables=3 hostileKill=true noEnvironmentalPiece=true existingEmitter=true mutatedCreeper=true realCoinDrop=true");
        h.succeed();
    }
}
