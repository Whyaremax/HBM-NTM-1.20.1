package com.hbm_m.gametest;

import java.util.List;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.LaunchPadBaseBlockEntity;
import com.hbm_m.blockentity.machines.LaunchPadBlockEntity;
import com.hbm_m.blockentity.machines.MachineRadarBlockEntity;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.missile.MissileABMEntity;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.server.missile.MissileFlightSavedData;
import com.hbm_m.server.missile.MissileTrackBroadcaster;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_abm")
@PrefixGameTestTemplate(false)
public final class MissileDefenseGameTests {
    private static BlockPos elevatedPad(GameTestHelper h) {
        // GameTest structures can start underground in the default Overworld.
        // Keep the path clear without altering the missile's physics.
        return new BlockPos(15, 160 - h.absolutePos(BlockPos.ZERO).getY(), 15);
    }

    @GameTest(template = "fusion_facility", batch = "abm_normal_flight", timeoutTicks = 160)
    public static void redstoneLaunchFliesAndInterceptsWithoutSkippingAscent(GameTestHelper h) {
        var level = h.getLevel();
        var local = elevatedPad(h);
        h.setBlock(local, ModBlocks.LAUNCH_PAD.get());
        var pad = (LaunchPadBlockEntity) h.getBlockEntity(local);
        var anchor = pad.getBlockPos();
        var flights = MissileFlightSavedData.get(level.getServer());
        var incoming = ModEntities.MISSILE_NUCLEAR_CLUSTER.get().create(level);
        begin(h, flights, incoming, anchor.offset(24, 80, 0), anchor, ModItems.MISSILE_NUCLEAR_CLUSTER.get());
        pad.setEnergyStored(75_000);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE,
                new ItemStack(ModItems.MISSILE_ANTI_BALLISTIC.get()));
        h.setBlock(local.below(), Blocks.REDSTONE_BLOCK);
        h.succeedWhen(() -> {
            h.assertTrue(incoming.isRemoved() && flights.find(incoming.getUUID()).orElseThrow().phase()
                    == MissileFlightSavedData.Phase.DESTROYED, "No successful live interception yet");
            h.assertTrue(pad.getEnergyStored() == 0 && pad.getInventory().getStackInSlot(0).isEmpty(),
                    "Automatic launch didn't pay for exactly one interceptor");
        });
    }

    @GameTest(template = "fusion_facility", batch = "abm_defense", timeoutTicks = 100)
    public static void radarLinkRetainsSelectedTargetAndSuppressesNuclearImpact(GameTestHelper h) {
        var level = h.getLevel();
        var padAt = elevatedPad(h);
        var radarAt = padAt.east(10);
        h.setBlock(padAt, ModBlocks.LAUNCH_PAD.get());
        h.setBlock(radarAt, ModBlocks.RADAR.get());
        var pad = (LaunchPadBlockEntity) h.getBlockEntity(padAt);
        var radar = (MachineRadarBlockEntity) h.getBlockEntity(radarAt);
        var anchor = pad.getBlockPos();
        var flights = MissileFlightSavedData.get(level.getServer());

        var linker = new ItemStack(ModItems.RADAR_LINKER.get());
        linker.getOrCreateTag().putInt("xCoord", anchor.getX());
        linker.getOrCreateTag().putInt("yCoord", anchor.getY());
        linker.getOrCreateTag().putInt("zCoord", anchor.getZ());
        radar.getInventory().setStackInSlot(MachineRadarBlockEntity.SLOT_LINK_FIRST, linker);

        var incoming = ModEntities.MISSILE_NUCLEAR_CLUSTER.get().create(level);
        var decoy = ModEntities.MISSILE_GENERIC.get().create(level);
        var stealth = ModEntities.MISSILE_STEALTH.get().create(level);
        begin(h, flights, incoming, anchor.offset(35, 148, 0), anchor, ModItems.MISSILE_NUCLEAR_CLUSTER.get());
        begin(h, flights, decoy, anchor.offset(10, 148, 0), anchor, ModItems.MISSILE_GENERIC.get());
        begin(h, flights, stealth, anchor.offset(0, 144, 10), anchor, ModItems.MISSILE_STEALTH.get());

        pad.setEnergyStored(75_000);
        pad.getInventory().setStackInSlot(LaunchPadBaseBlockEntity.SLOT_MISSILE,
                new ItemStack(ModItems.MISSILE_ANTI_BALLISTIC.get()));
        h.assertTrue(!radar.handleLaunchCommand(0, MachineRadarBlockEntity.ACTION_LAUNCH_AT_ENTITY, stealth.getId(), 0, 0)
                && pad.getEnergyStored() == 75_000 && !pad.getInventory().getStackInSlot(0).isEmpty(),
                "Stealth target spent the interceptor or launch power");
        h.assertTrue(radar.handleLaunchCommand(0, MachineRadarBlockEntity.ACTION_LAUNCH_AT_ENTITY, incoming.getId(), 0, 0)
                && pad.getEnergyStored() == 0 && pad.getInventory().getStackInSlot(0).isEmpty(),
                "Radar-linked standard pad did not launch and pay exactly once");
        var interceptor = MissileTrackBroadcaster.getActiveMissiles(level).stream()
                .filter(m -> m instanceof MissileABMEntity && m.distanceToSqr(
                        anchor.getX() + .5D, anchor.getY(), anchor.getZ() + .5D) < 64)
                .map(MissileABMEntity.class::cast).findFirst().orElseThrow();

        var saved = interceptor.saveWithoutId(new CompoundTag());
        h.assertTrue(saved.hasUUID("ABMAssignedTarget") && saved.getUUID("ABMAssignedTarget").equals(incoming.getUUID()),
                "Radar launch did not persist the selected target UUID");
        // Start this fixture at the end of vertical ascent to isolate interception logic.
        saved.putInt("ABMActivation", 40);
        saved.putDouble("Velocity", 0);
        interceptor.load(saved);
        interceptor.setPos(anchor.getX() + .5D, incoming.getY(), incoming.getZ());
        interceptor.tick();
        h.assertTrue(interceptor.tracking == incoming && !incoming.isRemoved() && !decoy.isRemoved(),
                "Reloaded radar lock selected a nearer, different missile");

        interceptor.setPos(incoming.getX() - 5, incoming.getY(), incoming.getZ());
        interceptor.setDeltaMovement(0, 0, 0);
        interceptor.tick();
        h.assertTrue(interceptor.isRemoved() && incoming.isRemoved()
                && flights.find(interceptor.getUUID()).orElseThrow().phase() == MissileFlightSavedData.Phase.COMPLETE
                && flights.find(incoming.getUUID()).orElseThrow().phase() == MissileFlightSavedData.Phase.DESTROYED,
                "Proximity hit did not cancel the nuclear flight immediately");
        var restored = MissileFlightSavedData.load(flights.save(new CompoundTag()));
        h.assertTrue(!restored.permitsEntity(level, incoming)
                && !restored.claimImpact(level, incoming, anchor),
                "Restored destroyed flight can respawn or deliver its nuclear payload");
        for (var other : List.of(stealth, decoy)) {
            flights.abort(level, other.getUUID());
            other.discard();
        }
        h.succeed();
    }

    private static void begin(GameTestHelper h, MissileFlightSavedData flights, MissileBaseEntity missile,
                              BlockPos origin, BlockPos target, Item item) {
        ServerLevel level = h.getLevel();
        missile.initLaunch(origin.getX() + .5D, origin.getY(), origin.getZ() + .5D, target.getX(), target.getZ());
        h.assertTrue(flights.beginLaunch(level, missile, new ItemStack(item)) && level.addFreshEntity(missile),
                "Could not start fixture missile");
    }

    @GameTest(template = "fusion_facility", batch = "abm_progression", timeoutTicks = 150)
    public static void magnetronAndRadarLinkerHaveRealSurvivalRecipes(GameTestHelper h) {
        var magnetron = WatzProgressionGameTests.assemble(h, "magnetron", List.of(
                new ItemStack(ModItems.PLATE_COPPER.get(), 3), new ItemStack(ModItems.WIRE_TUNGSTEN.get(), 4)));
        h.assertTrue(magnetron.is(ModItems.MAGNETRON.get()) && magnetron.getCount() == 1,
                "Actual Assembler did not produce a Magnetron");
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        grid.setItem(0, new ItemStack(ModItems.CRT_DISPLAY.get()));
        grid.setItem(3, new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()));
        grid.setItem(6, new ItemStack(ModItems.PLATE_STEEL.get()));
        var craft = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
        h.assertTrue(craft.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m", "crafting/radar_linker"))
                && craft.assemble(grid, h.getLevel().registryAccess()).is(ModItems.RADAR_LINKER.get()),
                "Radar Linker did not craft");
        h.succeed();
    }
}
