package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.handler.HazmatRegistry;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;
import com.hbm_m.item.protection.RespiratorItem;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.ExpeditionArmor;
import com.hbm_m.powerarmor.PowerArmorClientState;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import com.hbm_m.worldgen.ExpeditionSiteStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;

import static com.hbm_m.gametest.LegacyMetalPpeGameTests.*;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class ExpeditionPpeGameTests {
    static List<Item> taurun() { return List.of(ModItems.TAURUN_HELMET.get(), ModItems.TAURUN_PLATE.get(), ModItems.TAURUN_LEGS.get(), ModItems.TAURUN_BOOTS.get()); }
    static List<Item> trench() { return List.of(ModItems.TRENCHMASTER_HELMET.get(), ModItems.TRENCHMASTER_PLATE.get(), ModItems.TRENCHMASTER_LEGS.get(), ModItems.TRENCHMASTER_BOOTS.get()); }

    @GameTest(template = "empty", batch = "expedition_loot")
    public static void realCacheAndKeyholeRespectLootAndOneUse(GameTestHelper h) {
        var level = h.getLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        h.assertTrue(structures.containsKey(RefStrings.resourceLocation("red_room")) && structures.containsKey(RefStrings.resourceLocation("expedition_gear_cache")),
                "The Overworld generation definitions are absent");
        var cache = new ExpeditionSiteStructure.SitePiece(h.absolutePos(new BlockPos(10, 20, 5)), false, 492);
        var room = new ExpeditionSiteStructure.SitePiece(h.absolutePos(new BlockPos(28, 29, 5)), true, 911);
        cache.placeSite(level, cache.getBoundingBox());
        room.placeSite(level, room.getBoundingBox());
        var crate = (ChestBlockEntity) level.getBlockEntity(cache.lockOrGear());
        var metadata = crate.saveWithoutMetadata();
        h.assertTrue(metadata.getString("LootTable").equals(ExpeditionSiteStructure.GEAR_LOOT.toString()) && metadata.getLong("LootTableSeed") == 492,
                "Generated cache discarded seeded loot");
        crate.unpackLootTable(null);
        var key = ItemStack.EMPTY;
        for (int i = 0; i < crate.getContainerSize(); i++) {
            if (crate.getItem(i).is(ModItems.KEY_RED_CRACKED.get())) key = crate.removeItem(i, 1);
        }
        h.assertTrue(!key.isEmpty(), "Cache had no real key");

        var pos = room.lockOrGear();
        var lock = (RedRoomLockBlock) level.getBlockState(pos).getBlock();
        var target = RedRoomLockBlock.rewardPosition(pos);
        var face = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0, .5), Direction.SOUTH, pos, false);
        var p = player(h);
        try {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
            lock.use(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, face);
            h.assertTrue(level.isEmptyBlock(target), "Wrong key opened a chest");
            p.setItemInHand(InteractionHand.MAIN_HAND, key);
            level.setBlockAndUpdate(target, Blocks.BARREL.defaultBlockState());
            lock.use(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, face);
            h.assertTrue(p.getMainHandItem().getCount() == 1 && level.getBlockState(target).is(Blocks.BARREL), "Failed opening overwrote a block or spent a key");
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            lock.use(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, face);
            var chest = (ChestBlockEntity) level.getBlockEntity(target);
            var saved = chest.saveWithoutMetadata();
            h.assertTrue(p.getMainHandItem().isEmpty() && level.getBlockState(pos).getValue(RedRoomLockBlock.OPENED)
                    && saved.getString("LootTable").equals(RedRoomLockBlock.LOOT.toString()) && saved.getLong("LootTableSeed") != 0,
                    "Successful opening did not debit one key, preserve a lock state and seed a real chest");
            room.placeSite(level, room.getBoundingBox());
            h.assertTrue(level.getBlockEntity(target) == chest && level.getBlockState(pos).getValue(RedRoomLockBlock.OPENED), "Repeated structure processing reset loot");
            chest.unpackLootTable(null);
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEY_RED_CRACKED.get()));
            lock.use(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, face);
            h.assertTrue(p.getMainHandItem().getCount() == 1 && level.isEmptyBlock(target), "Opened site could duplicate a chest");
        } finally { p.discard(); }
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(target)).create(LootContextParamSets.CHEST);
        var gear = level.getServer().getLootData().getLootTable(ExpeditionSiteStructure.GEAR_LOOT);
        var rare = level.getServer().getLootData().getLootTable(RedRoomLockBlock.LOOT);
        var found = new HashSet<Item>();
        int wins = 0, rangerWins = 0;
        for (int salt = 1; salt <= 2048; salt++) {
            if (salt <= 512) gear.getRandomItems(params, salt).forEach(item -> found.add(item.getItem()));
            var loot = rare.getRandomItems(params, salt).stream().map(ItemStack::getItem).toList();
            if (loot.stream().anyMatch(trench()::contains)) {
                h.assertTrue(loot.size() == 4 && loot.containsAll(trench()), "Rare Red Room reward broke into partial armor");
                wins++;
            }
            if (loot.stream().anyMatch(RemnantPpeGameTests.ranger()::contains)) {
                h.assertTrue(loot.size() == 4 && loot.containsAll(RemnantPpeGameTests.ranger()), "Rare NCR reward was partial or mixed");
                rangerWins++;
            }
        }
        h.assertTrue(found.containsAll(taurun()) && wins >= 45 && wins <= 130 && rangerWins >= 8 && rangerWins <= 42,
                "Survival loot lost a piece or rarity changed: " + wins + "/" + rangerWins);
        MainRegistry.LOGGER.info("HBM_EXPEDITION_LOOT_PASS paidKey=true blockedSpaceSafe=true noDup=true taurunPieces=4 rareCompleteSet={} ncrCompleteSet={}", wins, rangerWins);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "expedition_protection")
    public static void expeditionSetsUseLegacyBuffsAndDamageWithoutACharge(GameTestHelper h) throws Exception {
        var p = player(h);
        var enemy = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        enemy.setNoAi(true);
        try {
            var source = p.damageSources().mobAttack(enemy);
            var laser = new DamageSource(h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.LASER));
            var rad = new DamageSource(h.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.RADIATION));
            var step = p.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
            double prior = step.getValue();
            for (var suit : List.of(taurun(), trench())) {
                boolean trench = suit.get(1) == ModItems.TRENCHMASTER_PLATE.get();
                wear(p, suit);
                for (var type : ExpeditionArmor.Type.values()) {
                    var equipped = p.getItemBySlot(type.getSlot());
                    h.assertTrue(equipped.getItem() instanceof ExpeditionArmor armor && armor.getType() == type
                                    && !equipped.isDamageableItem() && armor.getEnchantmentValue() == (trench ? 0 : 10)
                                    && ItemStack.of(equipped.save(new CompoundTag())).is(equipped.getItem()),
                            "Wrong original indestructible armor, type, enchantment or save");
                }
                for (var hazard : Protection.values()) h.assertTrue(RespiratorItem.blockExposure(p, hazard), "Matching gear was not sealed");
                close(h, HazmatRegistry.getResistance(p), trench ? 1F : .125F, "Legacy radiation weight");
                expect(h, p, source, 22, trench ? 8.5F : 17F);
                expect(h, p, p.damageSources().onFire(), 20, trench ? 7.5F : 15F);
                expect(h, p, p.damageSources().fall(), 20, trench ? 5F : 8F);
                expect(h, p, p.damageSources().explosion(enemy, enemy), 24, trench ? 14.25F : 18F);
                expect(h, p, p.damageSources().explosion(p, p), 24, trench ? 0F : 18F);
                expect(h, p, laser, 30, trench ? 1.5F : 25.2F);
                expect(h, p, rad, 15, 15);
                verifyBonuses(p, h, prior, trench);
            }
            int dodged = 0;
            for (int roll = 0; roll < 240; roll++) {
                var event = new LivingAttackEvent(p, source, 8);
                PowerArmorHandlers.onLivingAttack(event);
                if (event.isCanceled()) dodged++;
                var certain = new LivingAttackEvent(p, p.damageSources().genericKill(), 8);
                PowerArmorHandlers.onLivingAttack(certain);
                h.assertTrue(!certain.isCanceled(), "Trenchmaster dodged a bypass source");
            }
            h.assertTrue(dodged >= 35 && dodged <= 125, "Trenchmaster's dodge was missing or permanent");
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.TAURUN_BOOTS.get()));
            ExpeditionArmor.tickStep(p);
            h.assertTrue(!ExpeditionArmor.wearsFullSet(p) && !RespiratorItem.blockExposure(p, Protection.LUNG_GAS)
                            && !PowerArmorClientState.canUseVats(p) && Math.abs(step.getValue()-prior) < .0001,
                    "Mixed gear kept the bonuses");
            expect(h, p, source, 22, 22);
            wear(p, taurun());
            boolean firstAid = ModList.get().isLoaded("firstaid");
            Object limbs = firstAid ? Class.forName("ichttt.mods.firstaid.common.util.CommonUtils").getMethod("getDamageModel", Player.class).invoke(null, p) : null;
            h.assertTrue(!firstAid || limbs != null, "Missing real First Aid model");
            float before = limbs == null ? p.getHealth() : ArmorGameTests.totalLimbHealth(limbs);
            p.hurt(source, 7);
            h.assertTrue((limbs == null ? p.getHealth() : ArmorGameTests.totalLimbHealth(limbs)) < before, "Real hurt did not reach health or limbs");
            MainRegistry.LOGGER.info("HBM_EXPEDITION_PPE_PASS firstAid={} buffs=true step=true sealed=true exactDamage=true dodge=true mixedSafe=true", firstAid);
        } finally { p.discard(); enemy.discard(); }
        h.succeed();
    }

    @SuppressWarnings("removal")
    private static void verifyBonuses(ServerPlayer p, GameTestHelper h, double base, boolean trench) {
        p.removeAllEffects();
        var equipped = p.getItemBySlot(EquipmentSlot.CHEST);
        ((ExpeditionArmor) equipped.getItem()).onArmorTick(equipped, h.getLevel(), p);
        ExpeditionArmor.tickStep(p);
        h.assertTrue(p.hasEffect(MobEffects.DAMAGE_BOOST)
                        && p.getEffect(MobEffects.DAMAGE_BOOST).getAmplifier() == (trench ? 2 : 0)
                        && p.hasEffect(MobEffects.MOVEMENT_SPEED) == trench && p.hasEffect(MobEffects.DIG_SPEED) == trench
                        && p.hasEffect(MobEffects.JUMP) == trench && PowerArmorClientState.canUseVats(p) == trench
                        && Math.abs(p.getAttributeValue(ForgeMod.STEP_HEIGHT_ADDITION.get()) - base - .4) < .0001,
                "The suit did not grant the original unpowered effects or step height");
    }

    private static ServerPlayer player(GameTestHelper h) {
        var p = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        p.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(p);
        return p;
    }
}
