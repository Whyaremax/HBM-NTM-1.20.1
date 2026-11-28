package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineCentrifugeBlock;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineShredderBlockEntity;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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

@GameTestHolder("hbm_m_reactor_materials")
@PrefixGameTestTemplate(false)
public final class BerylliosisGameTests {
    private static final int HEIGHT = 150;

    @GameTest(template = "empty", batch = "berylliosis", timeoutTicks = 320)
    public static void paidShredderCyclesExposeOnlyUnprotectedNearbyEntities(GameTestHelper h) {
        BlockPos at = new BlockPos(4, HEIGHT, 4);
        h.setBlock(at, ModBlocks.SHREDDER.get());
        var shredder = (MachineShredderBlockEntity) h.getBlockEntity(at);
        Zombie exposed = observer(h, at.east());
        Zombie protectedObserver = observer(h, at.north());
        Zombie behindWall = observer(h, at.west(2));
        Zombie tooFar = observer(h, at.south(5));
        h.setBlock(at.west(), Blocks.STONE);
        h.setBlock(at.west().above(), Blocks.STONE);
        protectedObserver.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.HAZMAT_HELMET.get()));
        protectedObserver.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.HAZMAT_CHESTPLATE.get()));
        protectedObserver.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.HAZMAT_LEGGINGS.get()));
        protectedObserver.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.HAZMAT_BOOTS.get()));

        var powder = ModItems.getPowder(ModIngots.BERYLLIUM).get();
        for (int i = 0; i < 5; i++) HazardSystem.applyHazards(new ItemStack(powder, 64), exposed);
        h.assertTrue(!exposed.hasEffect(ModEffects.BERYLLIOSIS.get()), "Carried beryllium dust caused berylliosis");
        var inventory = shredder.getInventory();
        inventory.setStackInSlot(0, new ItemStack(ModItems.BERYLLIUM_RAW.get(), 4));
        inventory.setStackInSlot(27, new ItemStack(ModItems.BLADE_STEEL.get()));
        inventory.setStackInSlot(28, new ItemStack(ModItems.BLADE_STEEL.get()));
        double speed = exposed.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.runAtTickTime(70, () -> {
            h.assertTrue(inventory.getStackInSlot(0).getCount() == 4 && !exposed.hasEffect(ModEffects.BERYLLIOSIS.get()),
                    "Unpowered machinery exposed a bystander or processed an input");
            shredder.setEnergyStored(1200);
        });
        h.runAtTickTime(260, () -> h.assertTrue(!exposed.hasEffect(ModEffects.BERYLLIOSIS.get()),
                "Berylliosis onset was earlier than four completed cycles"));
        h.succeedWhen(() -> {
            h.assertTrue(inventory.getStackInSlot(0).isEmpty() && inventory.getStackInSlot(9).is(powder)
                    && inventory.getStackInSlot(9).getCount() == 4 && shredder.getEnergyStored() == 0,
                    "Dust hazard altered the powered beryllium recycling invoice");
            h.assertTrue(exposed.hasEffect(ModEffects.BERYLLIOSIS.get())
                    && Math.abs(exposed.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * 0.8) < 1.0E-6,
                    "Four real beryllium cycles did not cause the movement penalty");
            h.assertTrue(!protectedObserver.hasEffect(ModEffects.BERYLLIOSIS.get())
                    && !behindWall.hasEffect(ModEffects.BERYLLIOSIS.get()) && !tooFar.hasEffect(ModEffects.BERYLLIOSIS.get()),
                    "Dust affected a protected, screened, or distant entity");
            MainRegistry.LOGGER.info("HBM_BERYLLIOSIS_SHREDDER_PASS");
        });
    }

    @GameTest(template = "empty", batch = "berylliosis", timeoutTicks = 620)
    public static void centrifugeVentsOutsideItsMultiblockOnlyAfterProducingPowder(GameTestHelper h) {
        BlockPos at = new BlockPos(4, HEIGHT, 4);
        h.setBlock(at, ModBlocks.CENTRIFUGE.get().defaultBlockState().setValue(MachineCentrifugeBlock.FACING, Direction.NORTH));
        var centrifuge = (MachineCentrifugeBlockEntity) h.getBlockEntity(at);
        Zombie exposed = observer(h, at.north(2));
        var inventory = centrifuge.getInventory();
        inventory.setStackInSlot(1, new ItemStack(ModItems.CRYSTAL_BERYLLIUM.get(), 4));
        centrifuge.setEnergyStored(4L * 145 * 25);
        // Incompatible coproduct slot prevents a cycle and must not emit a plume.
        inventory.setStackInSlot(3, new ItemStack(Items.COBBLESTONE, 64));
        h.runAtTickTime(20, () -> {
            h.assertTrue(centrifuge.getContainerData().get(0) == 0
                    && inventory.getStackInSlot(2).isEmpty() && !exposed.hasEffect(ModEffects.BERYLLIOSIS.get()),
                    "Centrifuge dust fired while its output was blocked");
            inventory.setStackInSlot(3, ItemStack.EMPTY);
        });
        h.succeedWhen(() -> {
            h.assertTrue(inventory.getStackInSlot(1).isEmpty() && inventory.getStackInSlot(2).getCount() == 16
                    && centrifuge.getEnergyStored() == 0, "Centrifuge beryllium output or energy changed");
            h.assertTrue(exposed.hasEffect(ModEffects.BERYLLIOSIS.get()), "Actual centrifuge vent failed to expose the witness");
            MainRegistry.LOGGER.info("HBM_BERYLLIOSIS_CENTRIFUGE_PASS");
        });
    }

    private static Zombie observer(GameTestHelper h, BlockPos relative) {
        h.setBlock(relative.below(), Blocks.STONE);
        // A leather helmet can break under daylight before a long processing test ends.
        // Keep a roof above the sightline instead of relying on random durability loss.
        h.setBlock(relative.above(3), Blocks.STONE);
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setBaby(false);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.moveTo(Vec3.atBottomCenterOf(h.absolutePos(relative)));
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }
}
