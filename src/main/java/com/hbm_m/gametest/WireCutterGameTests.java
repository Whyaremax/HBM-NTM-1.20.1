package com.hbm_m.gametest;

import com.hbm_m.armormod.event.ArmorModificationServerEvents;
import com.hbm_m.armormod.menu.ArmorTableMenu;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.PedestalBlockEntity;
import com.hbm_m.entity.mob.EntityCreeperTainted;
import com.hbm_m.handler.CreeperDisarm;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class WireCutterGameTests {
    @GameTest(template = "empty", batch = "ppe_wire_cutter", timeoutTicks = 100)
    public static void originalWireCutterFitsArmorAndPaysOnce(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 245, 2));
        var cutter = ModItems.DEFUSER_GOLD.get();
        var crafted = ProtectiveArmorModGameTests.craft(h, cutter,
                Map.of('G', Items.GUNPOWDER, 'P', ModItems.PLATE_GOLD.get(), 'R', Items.MUSIC_DISC_CAT),
                "GPG", "PRP", "GPG");
        ProtectiveArmorModGameTests.craft(h, cutter,
                Map.of('G', Items.GUNPOWDER, 'P', ModItems.PLATE_GOLD.get(), 'R', Items.MUSIC_DISC_13),
                "GPG", "PRP", "GPG");
        for (var piece : java.util.List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS))
            h.assertTrue(ArmorModificationHelper.isApplicable(new ItemStack(piece), crafted), "Cutter rejected " + piece);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, pos);
        player.setGameMode(GameType.SURVIVAL);
        var near = creeper(h, pos.east(4));
        var far = creeper(h, pos.east(8));
        player.setItemInHand(InteractionHand.MAIN_HAND, crafted);
        h.onEachTick(() -> {
            if (level.getGameTime() % 20 != 0) return;
            try {
                var pulse = new LivingEvent.LivingTickEvent(player);
                ArmorModificationServerEvents.onWornProtectionTick(pulse);
                h.assertFalse(CreeperDisarm.isDefused(near), "A carried cutter disarmed a creeper");
                var menu = new ArmorTableMenu(1, player.getInventory(), pos);
                var input = menu.getSlot(ArmorTableMenu.SLOT_ARMOR_IN);
                input.set(new ItemStack(Items.IRON_BOOTS));
                var mod = menu.getSlot(ArmorModificationHelper.extra);
                h.assertTrue(mod.mayPlace(crafted), "Armor table rejected the cutter in the Special slot");
                mod.set(player.getMainHandItem());
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.FEET, input.remove(1));
                near.ignite();
                h.assertTrue(near.isIgnited(), "Normal creeper did not arm before protection");
                ArmorModificationServerEvents.onWornProtectionTick(pulse);
                h.assertTrue(CreeperDisarm.isDefused(near) && !near.isIgnited() && near.getSwellDir() < 0
                                && near.getHealth() == 19f && !CreeperDisarm.isDefused(far),
                        "Worn cutter did not distinguish near and far creepers or apply the one-point hit");
                ArmorModificationServerEvents.onWornProtectionTick(pulse);
                var drops = fuses(level, pos);
                h.assertTrue(drops.size() == 1 && drops.get(0).getItem().getCount() == 1,
                        "Disarming lost or duplicated the Safety Fuse");
                var reloaded = EntityType.CREEPER.create(level);
                reloaded.load(near.saveWithoutId(new CompoundTag()));
                reloaded.ignite();
                reloaded.setSwellDir(1);
                h.assertTrue(CreeperDisarm.isDefused(reloaded) && !reloaded.isIgnited() && reloaded.getSwellDir() < 0,
                        "A reloaded creeper could rearm");
                reloaded.discard();
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FIRE_CHARGE));
                player.interactOn(near, InteractionHand.MAIN_HAND);
                h.assertTrue(player.getMainHandItem().is(Items.FIRE_CHARGE) && !near.isIgnited(),
                        "A defused creeper ate a fire charge or reignited");
                EntityCreeperTainted.convertFromCreeper(near);
                var tainted = level.getEntitiesOfClass(EntityCreeperTainted.class, new AABB(pos).inflate(6));
                h.assertTrue(tainted.size() == 1 && CreeperDisarm.isDefused(tainted.get(0)), "HBM conversion restored a removed fuse");
                tainted.forEach(Creeper::discard);

                player.setPos(far.getX() - 1.5, far.getY(), far.getZ());
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEFUSER.get()));
                h.assertTrue(player.interactOn(far, InteractionHand.MAIN_HAND).consumesAction() && CreeperDisarm.isDefused(far),
                        "The handheld Defuser did not share the original creeper interaction");
                h.assertTrue(fuses(level, pos).size() == 2, "The hand operation did not drop exactly one extra fuse");
                MainRegistry.LOGGER.info("HBM_GOLD_CUTTER_PASS twoRecords=true allSlots=true carriedInert=true oneFuse=true saved=true noRearm=true conversion=true manual=true");
                h.succeed();
            } finally {
                player.discard();
                near.discard();
                far.discard();
                fuses(level, pos).forEach(ItemEntity::discard);
            }
        });
    }

    @GameTest(template = "empty", batch = "ppe_wire_cutter_pedestal", timeoutTicks = 145)
    public static void loadedPedestalDisarmsWithoutLootOrInjury(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2, 235, 2));
        var state = ModBlocks.PEDESTAL.get().defaultBlockState();
        level.setBlockAndUpdate(base, state);
        var pedestal = (PedestalBlockEntity) level.getBlockEntity(base);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, base.south());
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEFUSER_GOLD.get()));
        var click = new BlockHitResult(Vec3.atCenterOf(base).add(0, .5, 0), Direction.UP, base, false);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, click);
        h.assertTrue(pedestal.hasWireCutter() && level.getBlockTicks().hasScheduledTick(base, state.getBlock()),
                "The live pedestal did not schedule its installed cutter");
        var inside = creeper(h, base.east(24));
        var outside = creeper(h, base.east(28));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(CreeperDisarm.isDefused(inside), "Waiting for the normal pedestal block tick"))
                .thenExecute(() -> {
                    h.assertTrue(!CreeperDisarm.isDefused(outside) && inside.getHealth() == 20f && fuses(level, base.east(20)).isEmpty(),
                            "Pedestal applied wearable loot/injury or exceeded its range");
                    var result = player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, click);
                    h.assertTrue(result.consumesAction() && player.getMainHandItem().is(ModItems.DEFUSER_GOLD.get()) && !pedestal.hasItem(),
                            "Could not take the cutter off its pedestal");
                })
                .thenIdle(64)
                .thenExecute(() -> {
                    h.assertFalse(level.getBlockTicks().hasScheduledTick(base, state.getBlock()), "Empty pedestal rescheduled protection");
                    MainRegistry.LOGGER.info("HBM_GOLD_CUTTER_PEDESTAL_PASS scheduled=true range25=true noLoot=true noInjury=true inactiveWhenEmpty=true");
                    level.removeBlock(base, false);
                    inside.discard(); outside.discard(); player.discard();
                }).thenSucceed();
    }

    private static Creeper creeper(GameTestHelper h, BlockPos pos) {
        var level = h.getLevel();
        level.getChunkAt(pos);
        var creeper = EntityType.CREEPER.create(level);
        creeper.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        creeper.setNoAi(true);
        creeper.setNoGravity(true);
        h.assertTrue(level.addFreshEntity(creeper), "Could not add a creeper witness");
        return creeper;
    }

    private static java.util.List<ItemEntity> fuses(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(11),
                dropped -> dropped.getItem().is(ModItems.SAFETY_FUSE.get()));
    }
}
