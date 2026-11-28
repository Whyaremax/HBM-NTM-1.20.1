package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_asbestos")
@PrefixGameTestTemplate(false)
public final class AirborneAsbestosGameTests {
    @GameTest(template = "empty", batch = "airborne_asbestos", timeoutTicks = 820)
    public static void onlyAirborneAsbestosCausesCancerAndProtectiveChestplatesPreventIt(GameTestHelper h) {
        var gas = ModBlocks.GAS_ASBESTOS.get();
        BlockPos unprotected = new BlockPos(0, 220, 0);
        BlockPos coal = unprotected.east(8);
        BlockPos cleanAir = unprotected.south(2);
        var protectiveGear = List.of(ModItems.ASBESTOS_CHESTPLATE, ModItems.HAZMAT_CHESTPLATE, ModItems.PAA_CHESTPLATE);
        List<BlockPos> cloudPositions = new ArrayList<>();
        List<Zombie> protectedWitnesses = new ArrayList<>();
        for (int i = 0; i < protectiveGear.size(); i++) {
            BlockPos pos = unprotected.east(2 * (i + 1));
            cloudPositions.add(pos);
            protectedWitnesses.add(observer(h, pos, new ItemStack(protectiveGear.get(i).get())));
        }
        cloudPositions.add(unprotected);
        cloudPositions.add(unprotected.above());
        cloudPositions.forEach(pos -> h.setBlock(pos, gas));
        Zombie exposed = observer(h, unprotected, new ItemStack(Items.IRON_CHESTPLATE));
        Zombie coalWitness = observer(h, coal, ItemStack.EMPTY);
        coalWitness.noPhysics = true; // The retained legacy coal-gas block is solid and inert.
        h.setBlock(coal, ModBlocks.GAS_COAL.get());
        h.setBlock(cleanAir.below(), Blocks.STONE);
        h.setBlock(cleanAir.above(2), Blocks.STONE);

        CompoundTag legacy = new CompoundTag();
        legacy.putInt("asbestos", HbmLivingProps.MAX_ASBESTOS);
        exposed.getPersistentData().put(HbmLivingProps.KEY, legacy);
        var carriedAsbestos = new ItemStack(ModItems.getPowder(ModIngots.ASBESTOS).get(), 64);
        var carriedCoal = new ItemStack(ModItems.getPowders(ModPowders.COAL).get(), 64);
        var carriedLignite = new ItemStack(ModItems.LIGNITE_POWDER.get(), 64);
        HazardSystem.applyHazards(carriedAsbestos, coalWitness);
        HazardSystem.applyHazards(carriedCoal, coalWitness);
        HazardSystem.applyHazards(carriedLignite, coalWitness);

        var cancer = ModEffects.ASBESTOS_CANCER.get();
        double speed = exposed.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double attack = exposed.getAttributeValue(Attributes.ATTACK_DAMAGE);
        int[] doseBeforeExit = {0};
        boolean[] reentered = {false};
        h.runAtTickTime(230, () -> {
            doseBeforeExit[0] = HbmLivingProps.getAsbestos(exposed);
            h.assertTrue(doseBeforeExit[0] > 200 && doseBeforeExit[0] < 240 && !exposed.hasEffect(cancer),
                    "Fresh exposure was missing, stacked twice per tick, or used the legacy asbestos counter");
            exposed.moveTo(Vec3.atBottomCenterOf(h.absolutePos(cleanAir)));
        });
        h.runAtTickTime(260, () -> {
            h.assertTrue(HbmLivingProps.getAsbestos(exposed) == doseBeforeExit[0] && !exposed.hasEffect(cancer),
                    "Exposure advanced outside the cloud");
            exposed.moveTo(Vec3.atBottomCenterOf(h.absolutePos(unprotected)));
            reentered[0] = true;
        });
        h.onEachTick(() -> {
            for (BlockPos pos : cloudPositions) {
                if (!h.getBlockState(pos).is(gas)) h.setBlock(pos, gas);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(reentered[0] && exposed.hasEffect(cancer), "Actual unprotected cloud exposure did not cause cancer");
            h.assertTrue(protectedWitnesses.stream().allMatch(witness -> witness.isAlive()
                            && HbmLivingProps.getAsbestos(witness) == 0 && !witness.hasEffect(cancer)),
                    "An HBM protective chestplate did not block exposure on its own");
            h.assertTrue(coalWitness.isAlive() && HbmLivingProps.getAsbestos(coalWitness) == 0 && !coalWitness.hasEffect(cancer),
                    "Coal gas or carried dust caused exposure");
            h.assertTrue(Math.abs(exposed.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 0.85) < 1.0E-6
                            && Math.abs(exposed.getAttributeValue(Attributes.ATTACK_DAMAGE) - attack * 0.80) < 1.0E-6,
                    "The cancer effect does not impose the expected movement and attack penalties");

            var restored = EntityType.ZOMBIE.create(h.getLevel());
            restored.load(exposed.saveWithoutId(new CompoundTag()));
            h.assertTrue(restored.hasEffect(cancer) && restored.getEffect(cancer).getDuration() > 5_900,
                    "The cancer effect did not survive save/reload");
            MainRegistry.LOGGER.info("HBM_AIRBORNE_ASBESTOS_CANCER_PASS");
        });
    }

    private static Zombie observer(GameTestHelper h, BlockPos pos, ItemStack chestplate) {
        h.setBlock(pos.below(), Blocks.STONE);
        h.setBlock(pos.above(2), Blocks.STONE);
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setBaby(false);
        zombie.setItemSlot(EquipmentSlot.CHEST, chestplate);
        zombie.moveTo(Vec3.atBottomCenterOf(h.absolutePos(pos)));
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }
}
