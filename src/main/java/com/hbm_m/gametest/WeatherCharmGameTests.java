package com.hbm_m.gametest;

import com.hbm_m.armormod.item.WeatherCharmItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.blockentity.PedestalBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.damagesource.ModDamageSources;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.NaturalMeteorEntity;
import com.hbm_m.handler.NaturalMeteorEvents;
import com.hbm_m.handler.WeatherPedestals;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class WeatherCharmGameTests {
    @GameTest(template = "empty", batch = "ppe_weather_charm")
    public static void bothWeatherCharmsCraftFitAndAffectOnlyTheSelectedPlayer(GameTestHelper h) {
        var fragment = ModItems.FRAGMENT_METEORITE.get();
        var deflect = ModItems.PROTECTION_CHARM.get();
        var prevent = ModItems.METEOR_CHARM.get();
        ProtectiveArmorModGameTests.craft(h, deflect, Map.of('M', fragment, 'D', Items.DIAMOND), " M ", "MDM", " M ");
        ProtectiveArmorModGameTests.craft(h, prevent, Map.of('M', fragment, 'D', ModItems.GEM_VOLCANIC.get()), " M ", "MDM", " M ");
        for (var item : List.of(deflect, prevent))
            h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_LEGGINGS), new ItemStack(item)), "Wrong slot accepted a charm");
        var level = h.getLevel();
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 230, 1)));
        var neighbor = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(3, 230, 1)));
        p.setGameMode(GameType.SURVIVAL); neighbor.setGameMode(GameType.SURVIVAL);
        var config = ModClothConfig.get();
        boolean enabled = config.enableNaturalMeteors;
        try {
            config.enableNaturalMeteors = true;
            long seed = 42L;
            p.getInventory().add(new ItemStack(prevent));
            loadCandidate(h, p.position(), seed, false);
            p.getRandom().setSeed(seed);
            var normal = NaturalMeteorEvents.trySpawn(level, p);
            h.assertTrue(normal != null && !normal.safeImpact(), "Carried charm changed a real natural strike");
            normal.discard();
            p.setItemSlot(EquipmentSlot.HEAD, fit(h, p, Items.IRON_HELMET, deflect));
            loadCandidate(h, p.position(), seed, true);
            p.getRandom().setSeed(seed);
            var safe = NaturalMeteorEvents.trySpawn(level, p);
            h.assertTrue(safe != null && safe.safeImpact() && safe.position().subtract(p.position()).dot(new Vec3(
                    safe.getDeltaMovement().x, 0, safe.getDeltaMovement().z)) > 8, "Deflection did not visibly travel away from the wearer");
            var reloaded = ModEntities.NATURAL_METEOR.get().create(level);
            reloaded.load(safe.saveWithoutId(new CompoundTag()));
            h.assertTrue(reloaded.safeImpact() && reloaded.getDeltaMovement().equals(safe.getDeltaMovement()), "Safe meteor state didn't survive save/load");
            safe.discard(); reloaded.discard();
            p.setItemSlot(EquipmentSlot.CHEST, fit(h, p, Items.IRON_CHESTPLATE, prevent));
            h.assertTrue(NaturalMeteorEvents.trySpawn(level, p) == null, "Chest charm failed to suppress the wearer's strike");
            loadCandidate(h, neighbor.position(), seed, false);
            neighbor.getRandom().setSeed(seed);
            var other = NaturalMeteorEvents.trySpawn(level, neighbor);
            h.assertTrue(other != null && !other.safeImpact(), "A neighbor inherited someone else's protection");
            other.discard();
            var unrelated = new LivingHurtEvent(p, p.damageSources().magic(), 8F);
            PowerArmorHandlers.onLivingHurt(unrelated);
            h.assertTrue(unrelated.getAmount() == 8F, "A meteor charm changed unrelated damage");
        } finally { config.enableNaturalMeteors = enabled; p.discard(); neighbor.discard(); }
        MainRegistry.LOGGER.info("HBM_WEATHER_CHARM_PASS paidRecipes=2 headAndChest=true carriedNoEffect=true outwardSafe=true saved=true ownerOnly=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_weather_pedestal")
    public static void pedestalCharmsApplyLegacyAreaAndRestoreOnLoad(GameTestHelper h) {
        var level = h.getLevel();
        var block = ModBlocks.PEDESTAL.get();
        var bricks = new ItemStack(Items.STONE_BRICKS);
        var crafted = WatzProgressionGameTests.craft(h, "crafting/pedestal", List.of(bricks.copy(), bricks.copy(), bricks.copy(),
                ItemStack.EMPTY, new ItemStack(Items.CHISELED_STONE_BRICKS), ItemStack.EMPTY,
                bricks.copy(), bricks.copy(), bricks.copy()));
        var first = h.absolutePos(new BlockPos(1, 218, 1));
        var second = first.east();
        var corner = first.offset(100, 23, 100);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, first.south());
        player.setGameMode(GameType.SURVIVAL);
        var cfg = ModClothConfig.get();
        boolean previous = cfg.enableNaturalMeteors;
        var fragment = new ItemStack(ModItems.PROTECTION_CHARM.get());
        var sky = new ItemStack(ModItems.METEOR_CHARM.get());
        sky.setHoverName(Component.literal("Saved meteor ward"));
        try {
            cfg.enableNaturalMeteors = true;
            level.setBlockAndUpdate(first, block.defaultBlockState());
            level.setBlockAndUpdate(second, block.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, fragment.copy());
            h.assertTrue(clickPedestal(player, first) && player.getMainHandItem().isEmpty(),
                    "Actual right-click did not place exactly one charm");
            h.assertTrue(WeatherPedestals.modeAt(level, corner) == WeatherCharmItem.Mode.DEFLECT
                            && WeatherPedestals.modeAt(level, corner.east()) == WeatherCharmItem.Mode.NONE
                            && WeatherPedestals.modeAt(level, corner.south()) == WeatherCharmItem.Mode.NONE,
                    "Legacy square boundary or height independence was lost");
            player.setPos(corner.getX() + .5, corner.getY(), corner.getZ() + .5);
            long seed = 42L;
            loadCandidate(h, player.position(), seed, true);
            player.getRandom().setSeed(seed);
            var deflected = NaturalMeteorEvents.trySpawn(level, player);
            h.assertTrue(deflected != null && deflected.safeImpact(), "The unarmored player was not protected by a placed charm");
            deflected.discard();
            h.assertTrue(WeatherCharmItem.broadcasterDamage(player, 8) == 8f, "The area charm incorrectly shielded broadcaster damage");
            player.setPos(second.getX() + .5, second.getY(), second.getZ() + 1.5);
            player.setItemInHand(InteractionHand.MAIN_HAND, sky.copy());
            h.assertTrue(clickPedestal(player, second), "Could not install the second pedestal charm");
            player.setPos(corner.getX() + .5, corner.getY(), corner.getZ() + .5);
            loadCandidate(h, player.position(), seed, false);
            player.getRandom().setSeed(seed);
            h.assertTrue(NaturalMeteorEvents.trySpawn(level, player) == null, "Meteor Charm did not win in an overlapping area");

            var prior = (PedestalBlockEntity) level.getBlockEntity(second);
            var nbt = prior.saveWithFullMetadata();
            prior.onChunkUnloaded();
            h.assertTrue(WeatherPedestals.modeAt(level, corner) == WeatherCharmItem.Mode.DEFLECT,
                    "Unloaded pedestal left an invisible protection field behind");
            level.removeBlockEntity(second);
            var restored = (PedestalBlockEntity) BlockEntity.loadStatic(second, block.defaultBlockState(), nbt);
            level.setBlockEntity(restored);
            h.assertTrue(ItemStack.matches(restored.displayedItem(), sky)
                            && WeatherPedestals.modeAt(level, corner) == WeatherCharmItem.Mode.PREVENT,
                    "Reloading a saved block entity did not restore its exact stack and area");
            player.setPos(second.getX() + .5, second.getY(), second.getZ() + 1.5);
            h.assertTrue(clickPedestal(player, second) && ItemStack.matches(player.getMainHandItem(), sky) && !restored.hasItem(),
                    "Empty-hand use did not return the exact saved charm");
            h.assertTrue(WeatherPedestals.modeAt(level, corner) == WeatherCharmItem.Mode.DEFLECT,
                    "Removing a charm did not immediately remove its protection");
            h.assertTrue(level.destroyBlock(first, true), "Could not break the occupied pedestal");
            var recovered = level.getEntitiesOfClass(ItemEntity.class, new AABB(first).inflate(1),
                    drop -> ItemStack.matches(drop.getItem(), fragment));
            h.assertTrue(recovered.size() == 1 && crafted.is(block.asItem())
                            && WeatherPedestals.modeAt(level, corner) == WeatherCharmItem.Mode.NONE,
                    "Breaking the pedestal lost/duplicated the charm or left protection active");
            recovered.forEach(ItemEntity::discard);
        } finally {
            cfg.enableNaturalMeteors = previous;
            level.removeBlock(first, false);
            level.removeBlock(second, false);
            player.discard();
        }
        MainRegistry.LOGGER.info("HBM_WEATHER_PEDESTAL_PASS crafted=true paidClick=true square100=true heightIndependent=true overlap=true noBroadcastShield=true saved=true unload=true singleReturn=true");
        h.succeed();
    }

    private static boolean clickPedestal(net.minecraft.server.level.ServerPlayer player, BlockPos pos) {
        return player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false)).consumesAction();
    }

    @GameTest(template = "empty", batch = "ppe_weather_impact")
    public static void actualDeflectedMeteorPreservesTerrainAndDropsFragmentsExactlyOnce(GameTestHelper h) {
        var level = h.getLevel();
        var p = h.absolutePos(new BlockPos(2, 265, 2));
        for (int x = -12; x <= 12; x += 12) for (int z = -12; z <= 12; z += 12) level.getChunkAt(p.offset(x, 0, z));
        var cfg = ModClothConfig.get();
        boolean enabled = cfg.enableNaturalMeteors, terrain = cfg.enableNaturalMeteorTerrainDamage;
        var grief = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean oldGrief = grief.get();
        var witness = new AABB(p).inflate(8);
        try {
            cfg.enableNaturalMeteors = cfg.enableNaturalMeteorTerrainDamage = true;
            grief.set(true, level.getServer());
            for (boolean safe : new boolean[]{true, false}) {
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                    level.setBlockAndUpdate(p.offset(x, 0, z), Blocks.WHITE_WOOL.defaultBlockState());
                var meteor = ModEntities.NATURAL_METEOR.get().create(level);
                meteor.setPos(p.getX() + .5, p.getY() + 5, p.getZ() + .5);
                meteor.setDeltaMovement(0, -2.5, 0);
                meteor.setSafeImpact(safe);
                h.assertTrue(level.addFreshEntity(meteor), "Could not add an actual meteor to the level");
                for (int i = 0; i < 4; i++) meteor.tick();
                h.assertTrue(meteor.isRemoved() && level.getBlockState(p).is(Blocks.WHITE_WOOL) == safe,
                        "Safe and ordinary impacts did not differ in terrain damage");
                var fragment = level.getEntitiesOfClass(ItemEntity.class, witness, drop -> drop.getItem().is(ModItems.FRAGMENT_METEORITE.get()));
                h.assertTrue(fragment.size() == 1 && fragment.get(0).getItem().getCount() >= 1, "Meteor impact lost or repeated its fragment drop");
                level.getEntitiesOfClass(ItemEntity.class, witness).forEach(ItemEntity::discard);
            }
        } finally { cfg.enableNaturalMeteors = enabled; cfg.enableNaturalMeteorTerrainDamage = terrain; grief.set(oldGrief, level.getServer()); }
        MainRegistry.LOGGER.info("HBM_NATURAL_METEOR_IMPACT_PASS safeTerrain=true ordinaryDamage=true realCollision=true oneFragmentDrop=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ppe_broadcast")
    public static void liveBroadcasterRespectsCharmWhileLeavingOriginalNausea(GameTestHelper h) {
        var level = h.getLevel();
        var ref = new BlockPos(2, 220, 2);
        var pos = h.absolutePos(ref);
        var center = Vec3.atCenterOf(pos);
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, pos.offset(0, 0, 17));
        var config = ModClothConfig.get();
        boolean old = config.enableCorruptedBroadcaster;
        try {
            config.enableCorruptedBroadcaster = true;
            var block = ModBlocks.BROADCASTER_PC.get();
            h.setBlock(ref, block);
            h.assertTrue(level.getBlockTicks().hasScheduledTick(pos, block), "Broadcaster did not schedule its normal pulse");
            var pigs = List.of(EntityType.PIG.create(level), EntityType.PIG.create(level), EntityType.PIG.create(level));
            for (int i = 0; i < pigs.size(); i++) {
                var pig = pigs.get(i);
                double angle = i * Math.PI / 2;
                pig.moveTo(center.x + Math.cos(angle) * 4, center.y, center.z + Math.sin(angle) * 4, 0, 0);
                pig.setItemSlot(EquipmentSlot.HEAD, switch (i) {
                    case 1 -> fit(h, p, Items.LEATHER_HELMET, ModItems.PROTECTION_CHARM.get());
                    case 2 -> fit(h, p, Items.LEATHER_HELMET, ModItems.METEOR_CHARM.get());
                    default -> new ItemStack(Items.LEATHER_HELMET);
                });
                level.getChunkAt(pig.blockPosition());
                h.assertTrue(level.addFreshEntity(pig), "Could not spawn broadcaster witness");
            }
            block.tick(block.defaultBlockState(), level, pos, level.getRandom());
            h.assertTrue(pigs.get(0).getHealth() < pigs.get(1).getHealth() && pigs.get(1).getHealth() < pigs.get(2).getHealth()
                            && pigs.get(2).getHealth() == 10 && pigs.stream().allMatch(pig -> pig.hasEffect(MobEffects.CONFUSION)),
                    "Live broadcaster failed to distinguish the charms or lost its nausea");
            config.enableCorruptedBroadcaster = false;
            pigs.get(0).removeAllEffects();
            pigs.get(0).invulnerableTime = 0;
            var hp = pigs.get(0).getHealth();
            block.tick(block.defaultBlockState(), level, pos, level.getRandom());
            h.assertTrue(pigs.get(0).getHealth() == hp && !pigs.get(0).hasEffect(MobEffects.CONFUSION), "Disabled broadcaster retained hazard");
            pigs.forEach(net.minecraft.world.entity.animal.Pig::discard);
            var chest = level.getServer().getLootData().getLootTable(RedRoomLockBlock.LOOT);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, center).create(LootContextParamSets.CHEST);
            h.assertTrue(java.util.stream.LongStream.rangeClosed(1, 512).anyMatch(seed -> chest.getRandomItems(params, seed).stream().anyMatch(stack -> stack.is(block.asItem()))),
                    "Corrupted Broadcaster had no live Red Room source");
        } finally { config.enableCorruptedBroadcaster = old; h.setBlock(ref, Blocks.AIR); p.discard(); }
        MainRegistry.LOGGER.info("HBM_CORRUPTED_BROADCAST_PASS liveBlock=true damageTiers=3 nausea=true toggle=true paidRedRoom=true");
        h.succeed();
    }

    private static void loadCandidate(GameTestHelper h, Vec3 position, long seed, boolean safe) {
        var rng = RandomSource.create(seed);
        double angle = rng.nextDouble() * Math.PI * 2;
        double distance = safe ? 56 + rng.nextDouble() * 24 : 12 + rng.nextDouble() * 80;
        h.getLevel().getChunkAt(BlockPos.containing(position.x + Math.cos(angle) * distance, 0, position.z + Math.sin(angle) * distance));
    }

    static ItemStack fit(GameTestHelper h, net.minecraft.server.level.ServerPlayer player, Item armor, Item charm) {
        var menu = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
        var center = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        center.set(new ItemStack(armor));
        var mod = new ItemStack(charm);
        h.assertTrue(menu.getSlot(ArmorModificationHelper.helmet_only).mayPlace(mod), "Armor table rejected original slot");
        menu.getSlot(ArmorModificationHelper.helmet_only).set(mod);
        return center.remove(1);
    }
}
