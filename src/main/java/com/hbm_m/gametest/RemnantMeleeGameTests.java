package com.hbm_m.gametest;

import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.powerarmor.RemnantArmor;
import com.hbm_m.powerarmor.RemnantMelee;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_ppe")
@PrefixGameTestTemplate(false)
public final class RemnantMeleeGameTests {
    @GameTest(template = "empty", batch = "remnant_melee_recipe")
    public static void legacyControllerHasAUsableRecipe(GameTestHelper h) {
        var motor = new ItemStack(ModItems.MOTOR.get());
        var crafted = WatzProgressionGameTests.craft(h, "armor/gun_pa_melee",
                List.of(ItemStack.EMPTY, new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()), ItemStack.EMPTY,
                        motor, new ItemStack(ModItems.WIRE_DENSE_GOLD.get()), motor));
        h.assertTrue(crafted.is(ModItems.GUN_PA_MELEE.get()) && crafted.getCount() == 1 && crafted.getMaxStackSize() == 1,
                "Wrong controller result from the original circuit, wire and motor bill");
        MainRegistry.LOGGER.info("HBM_REMNANT_MELEE_RECIPE_PASS originalBill=true controller=true");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "remnant_melee_action", timeoutTicks = 150)
    public static void controllerTimesHitsAndValidatesLiveEquipment(GameTestHelper h) {
        var level = h.getLevel();
        var platform = h.absolutePos(new BlockPos(1, 118, 1));
        var start = Vec3.atBottomCenterOf(platform);
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 7; z++) {
            level.setBlockAndUpdate(platform.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            for (int y = 0; y <= 2; y++) level.setBlockAndUpdate(platform.offset(x, y, z), Blocks.AIR.defaultBlockState());
        }
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, BlockPos.containing(start));
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(start.x, start.y, start.z, 0, 15);
        var pig = EntityType.PIG.create(level);
        if (pig == null) throw new AssertionError("Could not create melee fixture");
        pig.moveTo(start.x, start.y, start.z + 2.4, 0, 0);
        pig.setNoAi(true);
        pig.setNoGravity(true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(90);
        pig.setHealth(90);
        level.addFreshEntity(pig);
        h.onEachTick(() -> RemnantMelee.tick(player));
        var wall = BlockPos.containing(start.add(0, 1, 1));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GUN_PA_MELEE.get()));
        h.assertFalse(RemnantMelee.accept(player, false), "Controller worked without armor");
        LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.remnants());
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.NCRPA_BOOTS.get()));
        h.assertFalse(RemnantMelee.accept(player, true), "Mixed suit could ready a strike");
        LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.remnants());

        h.runAtTickTime(2, () -> {
            h.assertTrue(RemnantMelee.accept(player, false), "Matching uncharged Remnants should operate the legacy controller");
            for (int i = 0; i < 10; i++) h.assertFalse(RemnantMelee.accept(player, true), "Repeated intent restarted the attack");
        });
        h.runAtTickTime(4, () -> health(h, pig.getHealth(), 90F, "Remnants strike arrived before windup"));
        h.runAtTickTime(7, () -> health(h, pig.getHealth(), 75F, "Remnants first punch"));
        h.runAtTickTime(13, () -> health(h, pig.getHealth(), 60F, "Remnants second punch within vanilla hurt immunity"));
        h.runAtTickTime(18, () -> {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            h.assertTrue(RemnantMelee.accept(player, true), "Backhand did not start after the proper cooldown");
        });
        h.runAtTickTime(29, () -> {
            health(h, pig.getHealth(), 60F, "Backhand passed through a wall");
            h.assertTrue(level.getBlockState(wall).is(Blocks.STONE), "Controller broke the obstacle");
            level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        });
        h.runAtTickTime(40, () -> {
            LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.ranger());
            h.assertTrue(RemnantMelee.accept(player, false), "Matching NCR could not start blade combo");
        });
        h.runAtTickTime(44, () -> health(h, pig.getHealth(), 60F, "NCR blade windup reused the faster punch"));
        h.runAtTickTime(47, () -> health(h, pig.getHealth(), 45F, "NCR first blade strike"));
        h.runAtTickTime(57, () -> health(h, pig.getHealth(), 30F, "NCR second blade strike"));
        h.runAtTickTime(66, () -> h.assertTrue(RemnantMelee.accept(player, true), "NCR sweep rejected"));
        h.runAtTickTime(68, () -> player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.RPA_BOOTS.get())));
        h.runAtTickTime(74, () -> {
            health(h, pig.getHealth(), 30F, "Unequipped suit finished a queued attack");
            LegacyMetalPpeGameTests.wear(player, RemnantPpeGameTests.ranger());
            h.assertFalse(RemnantMelee.accept(player, true), "Re-equipping reset the cooldown");
        });
        h.runAtTickTime(97, () -> {
            pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(120);
            pig.setHealth(120);
            h.assertTrue(RemnantMelee.accept(player, true), "Valid heavy strike rejected");
        });
        h.runAtTickTime(102, () -> {
            RemnantMelee.tick(player); // The repeated epoch must not hit twice.
            h.assertTrue(pig.getDeltaMovement().z > 1D, "Heavy strike did not send the target away from the player");
        });
        h.runAtTickTime(104, () -> {
            health(h, pig.getHealth(), 32.5F, "NCR sweep lost its heavy damage against tough mobs or hit twice");
            for (var stack : player.getArmorSlots()) h.assertTrue(((RemnantArmor) stack.getItem()).getCharge(stack) == 0,
                    "Legacy uncharged attack changed stored power");
        });
        h.runAtTickTime(128, () -> {
            pig.moveTo(start.x, start.y, start.z + 2.4, 0, 0);
            h.assertTrue(RemnantMelee.accept(player, true), "New controller action rejected");
            player.getInventory().selected = 1;
        });
        h.runAtTickTime(136, () -> {
            health(h, pig.getHealth(), 32.5F, "Stowed controller released a queued strike");
            RemnantMelee.reset(player);
            player.discard();
            pig.discard();
            MainRegistry.LOGGER.info("HBM_REMNANT_MELEE_PASS bothCombos=true heavy=true wall=true noReplay=true swapCancels=true uncharged=true");
            h.succeed();
        });
    }

    private static void health(GameTestHelper h, float actual, float expected, String label) {
        h.assertTrue(Math.abs(actual - expected) < .001F, label + ": expected " + expected + ", saw " + actual);
    }
}
