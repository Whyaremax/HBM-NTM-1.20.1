package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.UniversalMachinePartBlock;
import com.hbm_m.block.decorations.DoorBlock;
import com.hbm_m.block.entity.doors.DoorBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.missile.MissileItem;
import com.hbm_m.missile.SiloLaunchClearance;
import com.hbm_m.server.missile.MissileFlightSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_extended")
@PrefixGameTestTemplate(false)
public final class ExtendedSiloGameTests {
    private static final BlockPos HATCH = new BlockPos(10, 8, 5);
    private static final BlockPos PAD = new BlockPos(11, 1, 5);

    @GameTest(template = "silex_beam", batch = "extended_silo")
    public static void hatchReleasesAndResealsActualCellsAtTheLegacyMilestones(GameTestHelper h) {
        h.setBlock(HATCH, ModBlocks.SILO_HATCH.get());
        var hatch = (DoorBlockEntity) h.getBlockEntity(HATCH);
        var aperture = HATCH.east();
        var ring = HATCH.east(2);
        h.assertTrue(!passable(h, HATCH) && !passable(h, aperture) && !passable(h, ring), "Closed hatch has a hole");
        hatch.open();
        tick(h, hatch, 69);
        h.assertTrue(hatch.getOpenTicks() == 69 && !passable(h, HATCH) && !passable(h, aperture), "Shaft opened before tick 70");
        hatch.load(hatch.saveWithoutMetadata());
        tick(h, hatch, 1);
        h.assertTrue(passable(h, HATCH) && passable(h, aperture) && !passable(h, ring)
                && h.getBlockState(aperture).getValue(UniversalMachinePartBlock.PASSABLE)
                && !h.getBlockState(ring).getValue(UniversalMachinePartBlock.PASSABLE), "Aperture or rim disagrees with the reloaded opening stroke");
        tick(h, hatch, 30);
        h.assertTrue(hatch.isOpen(), "Opening did not finish on tick 100");
        hatch.close();
        tick(h, hatch, 49);
        h.assertTrue(passable(h, aperture), "Closing resealed the shaft early");
        tick(h, hatch, 1);
        h.assertTrue(!passable(h, HATCH) && !passable(h, aperture), "Closing did not reseal the shaft at tick 50");
        tick(h, hatch, 50);
        h.assertTrue(hatch.getState() == 0, "Closing did not finish on tick 100");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "extended_silo")
    public static void shortRedstonePulseSurvivesReloadAndClosesLargeHatchAfterItsOpeningStroke(GameTestHelper h) {
        h.setBlock(HATCH, ModBlocks.SILO_HATCH_LARGE.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST));
        var hatch = (DoorBlockEntity) h.getBlockEntity(HATCH);
        var switchPos = HATCH.east(3).above();
        h.setBlock(switchPos, Blocks.REDSTONE_BLOCK);
        hatch.checkRedstonePower();
        tick(h, hatch, 20);
        h.setBlock(switchPos, Blocks.AIR);
        hatch.checkRedstonePower();
        h.assertTrue(hatch.getState() == 3 && hatch.getOpenTicks() == 20, "Power loss snapped the door backwards");
        hatch.load(hatch.saveWithoutMetadata());
        tick(h, hatch, 80);
        h.assertTrue(hatch.getState() == 2 && hatch.getOpenTicks() == 100 && passable(h, HATCH.east(2))
                && !passable(h, HATCH.east(3)), "Deferred redstone command or wide aperture did not survive reload");
        tick(h, hatch, 100);
        h.assertTrue(hatch.getState() == 0 && !passable(h, HATCH.east(2)), "Unpowered large hatch stayed open");
        h.succeed();
    }

    @GameTest(template = "silex_beam", batch = "extended_silo")
    public static void launchSpendAndFlightRecordOnlyAfterTheActualApertureIsOpen(GameTestHelper h) {
        h.setBlock(HATCH, ModBlocks.SILO_HATCH.get());
        h.setBlock(PAD, ModBlocks.LAUNCH_PAD.get());
        var hatch = (DoorBlockEntity) h.getBlockEntity(HATCH);
        var pad = (LaunchPadBaseBlockEntity) h.getBlockEntity(PAD);
        var missile = new ItemStack(ModItems.MISSILE_GENERIC.get());
        int cost = ((MissileItem) missile.getItem()).fuelCap;
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE, missile);
        pad.getTanks()[0].conform(ModFluids.ETHANOL.getSource());
        pad.getTanks()[1].conform(ModFluids.PEROXIDE.getSource());
        pad.getTanks()[0].fillMb(ModFluids.ETHANOL.getSource(), cost);
        pad.getTanks()[1].fillMb(ModFluids.PEROXIDE.getSource(), cost);
        pad.setEnergyStored(75_000);
        var pos = pad.getBlockPos();
        int tx = pos.getX() + 240, tz = pos.getZ() - 160;
        h.assertTrue(pad.canLaunch() && !pad.launchToCoordinate(tx, tz), "A covered pad accepted the launch");
        hatch.open();
        tick(h, hatch, 70);
        h.assertTrue(passable(h, HATCH.east()) && !pad.launchToCoordinate(tx, tz),
                "Launch proceeded while hatch moved through its final open phase");
        h.assertTrue(pad.getEnergyStored() == 75_000 && pad.getTanks()[0].getFill() == cost && pad.getTanks()[1].getFill() == cost
                && pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE).getCount() == 1,
                "Refused launch paid a resource or lost the missile");
        tick(h, hatch, 30);
        h.assertTrue(!SiloLaunchClearance.hasClearHatch(h.getLevel(), pos.east(), pos.getY() + 1), "Open hatch's frame allowed an off-center launch");
        h.assertTrue(pad.launchToCoordinate(tx, tz) && !pad.launchToCoordinate(tx, tz), "Clear launch did not commit exactly once");
        h.assertTrue(pad.getEnergyStored() == 0 && pad.getTanks()[0].isEmpty() && pad.getTanks()[1].isEmpty()
                && pad.getInventory().getStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE).isEmpty(),
                "Flight did not debit exactly the installed load");
        var spawned = h.getLevel().getEntitiesOfClass(MissileBaseEntity.class, new AABB(pos).inflate(6));
        h.assertTrue(spawned.size() == 1, "Expected exactly one spawned missile");
        var flight = spawned.get(0);
        h.assertTrue(flight.getTargetX() == tx && flight.getTargetZ() == tz, "Interlock changed the assigned target");
        // Entity age and acceleration advance in Minecraft's normal dispatcher,
        // not when a test calls the entity's tick method directly.
        h.runAfterDelay(40, () -> {
            try {
                h.assertTrue(!flight.isRemoved() && flight.getY() > hatch.getBlockPos().getY() + 1,
                        "Missile did not clear the real open shaft: " + flight.position() + ", age=" + flight.tickCount);
            } finally {
                MissileFlightSavedData.get(h.getLevel().getServer()).abort(h.getLevel(), flight.getUUID());
                flight.discard();
            }
            h.succeed();
        });
    }

    private static boolean passable(GameTestHelper h, BlockPos pos) {
        return h.getBlockState(pos).getCollisionShape(h.getLevel(), h.absolutePos(pos), CollisionContext.empty()).isEmpty();
    }
    private static void tick(GameTestHelper h, DoorBlockEntity hatch, int ticks) {
        for (int i = 0; i < ticks; i++)
            DoorBlockEntity.serverTick(h.getLevel(), hatch.getBlockPos(), hatch.getBlockState(), hatch);
    }
}
