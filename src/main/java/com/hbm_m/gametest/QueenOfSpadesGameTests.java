package com.hbm_m.gametest;

import com.hbm_m.armormod.item.LifeExtenderItem;
import com.hbm_m.armormod.item.QueenOfSpadesItem;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.generic.RedRoomLockBlock;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.PowerArmorHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class QueenOfSpadesGameTests {
    @GameTest(template = "empty", batch = "ppe_queen_red_room")
    public static void queenIsOnePaidRedRoomRewardNotACraft(GameTestHelper h) {
        var level = h.getLevel();
        var queen = ModItems.CARD_QOS.get();
        var lucky = findWinningPosition(level, h.absolutePos(new BlockPos(1, 2, 1)));
        var target = RedRoomLockBlock.rewardPosition(lucky);
        var lock = (RedRoomLockBlock) ModBlocks.STONE_KEYHOLE.get();
        level.setBlockAndUpdate(lucky, lock.defaultBlockState().setValue(RedRoomLockBlock.SITE, true));
        level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(target.below(), ModBlocks.BRICK_RED.get().defaultBlockState());
        var face = new BlockHitResult(Vec3.atCenterOf(lucky).add(0, 0, .5), Direction.SOUTH, lucky, false);
        var player = player(h);
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEY_RED_CRACKED.get()));
            lock.use(level.getBlockState(lucky), level, lucky, player, InteractionHand.MAIN_HAND, face);
            h.assertTrue(player.getMainHandItem().isEmpty() && level.getBlockEntity(target) instanceof ChestBlockEntity,
                    "Owed a rare chest after unlocking the site with its consumed key");
            var chest = (ChestBlockEntity) level.getBlockEntity(target);
            chest.unpackLootTable(player);
            var won = ItemStack.EMPTY;
            for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(queen)) won = chest.removeItem(i, 1);
            h.assertTrue(won.is(queen) && chest.countItem(queen) == 0 && won.getMaxStackSize() == 1,
                    "Real Red Room did not award exactly one original Queen");
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KEY_RED_CRACKED.get()));
            lock.use(level.getBlockState(lucky), level, lucky, player, InteractionHand.MAIN_HAND, face);
            h.assertTrue(level.isEmptyBlock(target) && player.getMainHandItem().getCount() == 1, "Unlocked site let the Queen roll twice");
            h.assertFalse(level.getRecipeManager().getRecipes().stream().anyMatch(r -> r.getResultItem(level.registryAccess()).is(queen)),
                    "Loot-only card gained a fabrication route");
        } finally { player.discard(); level.removeBlock(lucky, false); level.removeBlock(target.below(), false); }
        MainRegistry.LOGGER.info("HBM_QUEEN_LOOT_PASS paidCrackedKey=true openedRedRoom=true oneCard=true noDuplication=true lootOnly=true");
        h.succeed();
    }

    static BlockPos findWinningPosition(ServerLevel level, BlockPos center) {
        var loot = level.getServer().getLootData().getLootTable(RedRoomLockBlock.LOOT);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            var at = center.offset(x, 0, z);
            var target = RedRoomLockBlock.rewardPosition(at);
            long seed = (level.getSeed() ^ at.asLong()) * 0x9e3779b97f4a7c15L;
            var context = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(target))
                    .create(LootContextParamSets.CHEST);
            if (loot.getRandomItems(context, seed == 0 ? 1 : seed).stream().anyMatch(stack -> stack.is(ModItems.CARD_QOS.get()))) return at;
        }
        throw new AssertionError("No reachable Queen in 289 paid Red Room seeds");
    }

    @GameTest(template = "empty", batch = "ppe_queen_protection")
    public static void queenBlocksRealHitsBeforeLimbDamageAndShieldCost(GameTestHelper h) {
        var player = player(h);
        var queen = ModItems.CARD_QOS.get();
        var source = player.damageSources().magic();
        var voidDamage = player.damageSources().fellOutOfWorld();
        try {
            player.getInventory().setItem(1, new ItemStack(queen));
            h.assertFalse(rolled(player, source, 12, 0).isCanceled(), "Carrying the card protected a player");
            h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_LEGGINGS), new ItemStack(queen)), "Queen can be mounted in leggings");
            h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_BOOTS), new ItemStack(queen)), "Queen can be mounted in boots");
            h.assertFalse(ArmorModificationHelper.isApplicable(new ItemStack(Items.IRON_HELMET), new ItemStack(queen, 2)), "Accepted a stacked card");

            ItemStack head = fitted(h, player, Items.LEATHER_HELMET, queen, ArmorModificationHelper.helmet_only);
            head = ItemStack.of(head.save(new CompoundTag()));
            player.setItemSlot(EquipmentSlot.HEAD, head);
            h.assertTrue(QueenOfSpadesItem.isFitted(head, EquipmentSlot.HEAD), "Helmet lost its Queen after NBT reload");
            for (int roll = 0; roll < 3; roll++) {
                var hit = rolled(player, source, 512, roll);
                h.assertTrue(roll == 0 ? hit.isCanceled() && hit.getAmount() == 0 : !hit.isCanceled() && hit.getAmount() == 512,
                        "Card didn't implement precisely one winning face on an uncapped hit: " + roll);
            }
            h.assertFalse(rolled(player, voidDamage, 512, 0).isCanceled(), "Queen blocked void damage");
            h.assertFalse(rolled(player, player.damageSources().genericKill(), 512, 0).isCanceled(), "Queen blocked recovery kill command");

            var chest = fitted(h, player, Items.LEATHER_CHESTPLATE, ModItems.AUSTRALIUM_III.get(), ArmorModificationHelper.kevlar);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
            for (int i = 0; i < 160; i++) LifeExtenderItem.tickPlayer(player);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            float health = ArmorGameTests.measuredHealth(player);
            h.assertTrue(DamageRollFixture.hurt(player, source, 512, seed(0)) && player.isAlive()
                    && ArmorGameTests.measuredHealth(player) == health && player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                    && LifeExtenderItem.charge(player) == 25, "Live lucky hit bypassed Queen or still spent shield/limb health/totem");

            player.setItemSlot(EquipmentSlot.CHEST, fitted(h, player, Items.IRON_CHESTPLATE, queen, ArmorModificationHelper.helmet_only));
            h.assertTrue(rolled(player, source, 200, 1, 0).isCanceled() && !rolled(player, source, 200, 1, 2).isCanceled(),
                    "Chest and helmet cannot make two independent rolls");
            player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            h.assertTrue(rolled(player, source, 200, 0).isCanceled(), "Chest-only mounted Queen did not work");
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            h.assertTrue(DamageRollFixture.hurt(player, source, 4, seed(0)) && ArmorGameTests.measuredHealth(player) < health,
                    "A removed/carry-only card still blocked a real hit");
        } finally { player.discard(); }
        MainRegistry.LOGGER.info("HBM_QUEEN_HITS_PASS firstAid={} twoMounts=true exactOdds=true uncapped=true save=true noVoid=true realLethalHit=true shieldAndTotemIntact=true removed=true",
                ModList.get().isLoaded("firstaid"));
        h.succeed();
    }

    private static ItemStack fitted(GameTestHelper h, ServerPlayer player, Item armor, Item mod, int slot) {
        var table = new ArmorTableMenu(1, player.getInventory(), player.blockPosition());
        var center = table.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
        var input = table.getSlot(slot);
        center.set(new ItemStack(armor));
        h.assertTrue(input.mayPlace(new ItemStack(mod)), "Real table rejected " + mod + " for " + armor);
        input.set(new ItemStack(mod));
        return center.remove(1);
    }

    private static LivingHurtEvent rolled(ServerPlayer player, net.minecraft.world.damagesource.DamageSource damage, float amount, int... rolls) {
        player.getRandom().setSeed(seed(rolls));
        var event = new LivingHurtEvent(player, damage, amount);
        PowerArmorHandlers.onLivingHurt(event);
        return event;
    }

    static long seed(int... rolls) {
        for (long n = 0; n < 100_000; n++) {
            var random = RandomSource.create(n);
            boolean match = true;
            for (int roll : rolls) if (random.nextInt(3) != roll) { match = false; break; }
            if (match) return n;
        }
        throw new AssertionError("Could not model the requested card rolls");
    }

    private static ServerPlayer player(GameTestHelper h) {
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, h.absolutePos(new BlockPos(1, 2, 1)));
        player.setGameMode(GameType.SURVIVAL);
        CompatibilityGameTests.clearHeadlessPlayerSpawnProtection(player);
        return player;
    }
}
